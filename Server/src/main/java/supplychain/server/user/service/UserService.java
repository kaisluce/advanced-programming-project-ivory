package supplychain.server.user.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import supplychain.server.audit.domain.Actor;
import supplychain.server.audit.domain.AuditAction;
import supplychain.server.audit.service.AuditService;
import supplychain.server.auth.service.AccountTokenService;
import supplychain.server.auth.service.SessionService;
import supplychain.server.common.exception.InvalidFieldException;
import supplychain.server.user.domain.Role;
import supplychain.server.user.domain.User;
import supplychain.server.user.domain.UserStatus;
import supplychain.server.user.dto.CreateUserRequest;
import supplychain.server.user.dto.UpdateUserRequest;
import supplychain.server.user.dto.UserResponse;
import supplychain.server.user.exception.DuplicateEmailException;
import supplychain.server.user.repository.UserRepository;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@Transactional(readOnly = true)
public class UserService {

    private static final String EMAIL_INDEX = "uq_users_email_ci";

    /** Foreign keys of the users table, and the field each one checks. */
    private static final Map<String, String> ATTACHMENT_KEYS = Map.of(
            "fk_users_site", "siteId",
            "fk_users_region", "regionId",
            "fk_users_supplier", "supplierId");

    private final UserRepository userRepository;
    private final SessionService sessionService;
    private final AccountTokenService accountTokenService;
    private final AuditService auditService;

    public UserService(UserRepository userRepository, SessionService sessionService,
                       AccountTokenService accountTokenService, AuditService auditService) {
        this.userRepository = userRepository;
        this.sessionService = sessionService;
        this.accountTokenService = accountTokenService;
        this.auditService = auditService;
    }

    public Page<UserResponse> search(String q, Role role, UserStatus status, Long siteId, Pageable pageable) {
        String pattern = "%" + (q == null ? "" : q.trim().toLowerCase()) + "%";
        return userRepository.search(pattern, role, status, siteId, pageable).map(UserResponse::from);
    }

    public UserResponse get(Long id) {
        return UserResponse.from(findUser(id));
    }

    @Transactional
    public UserResponse create(CreateUserRequest request, Actor actor) {
        String email = request.email().trim();
        checkAttachment(request.role(), request.siteId(), request.regionId(), request.supplierId());
        checkEmailIsFree(email, null);
        User user = save(new User(
                email,
                request.firstName(),
                request.lastName(),
                request.phone(),
                request.role(),
                request.siteId(),
                request.regionId(),
                request.supplierId()));
        auditService.recordUserManagement(AuditAction.USER_CREATED, actor, user.getId(), auditedValues(user));
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse update(Long id, UpdateUserRequest request, Actor actor) {
        boolean lastAdministrator = isLastActiveAdministrator(id);
        User user = findUser(id);
        // The administrator edited an older version than the one in the database (EF-USR-08). A change saved
        // between this check and the end of the transaction is caught by @Version, with the same answer.
        if (!request.version().equals(user.getVersion())) {
            throw new OptimisticLockingFailureException("User " + id + " was changed in the meantime");
        }
        String email = request.email().trim();
        checkOwnRightsAreUnchanged(user, request, actor);
        if (lastAdministrator && request.role() != Role.ADMIN) {
            throw conflict("The last active administrator cannot lose this role.");
        }
        checkAttachment(request.role(), request.siteId(), request.regionId(), request.supplierId());
        checkEmailIsFree(email, id);

        String previousEmail = user.getEmail();
        Role previousRole = user.getRole();
        Map<String, Object> before = auditedValues(user);
        user.setEmail(email);
        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());
        user.setPhone(request.phone());
        user.setRole(request.role());
        user.setSiteId(request.siteId());
        user.setRegionId(request.regionId());
        user.setSupplierId(request.supplierId());
        // Flushed now so that the response carries the new version and updatedAt.
        UserResponse response = UserResponse.from(save(user));

        Map<String, Object> changes = changes(before, auditedValues(user));
        if (!changes.isEmpty()) {
            auditService.recordUserManagement(AuditAction.USER_MODIFIED, actor, id, changes);
        }
        if (previousRole != user.getRole()) {
            auditService.recordUserManagement(AuditAction.ROLE_CHANGED, actor, id,
                    oldAndNew(previousRole, user.getRole()));
        }
        // The sessions hold the e-mail and the role: the user signs in again to get the new ones.
        if (!previousEmail.equals(user.getEmail()) || previousRole != user.getRole()) {
            sessionService.endAll(previousEmail);
        }
        return response;
    }

    @Transactional
    public UserResponse deactivate(Long id, String reason, Actor actor) {
        if (id.equals(actor.id())) {
            throw conflict("You cannot deactivate your own account.");
        }
        boolean lastAdministrator = isLastActiveAdministrator(id);
        User user = findUser(id);
        if (user.getStatus() == UserStatus.INACTIVE) {
            throw conflict("This account is already inactive.");
        }
        if (lastAdministrator) {
            throw conflict("The last active administrator cannot be deactivated.");
        }
        user.deactivate(reason.trim());
        UserResponse response = UserResponse.from(save(user));
        auditService.recordUserManagement(AuditAction.USER_DEACTIVATED, actor, id, Map.of("reason", reason.trim()));
        accountTokenService.revokeAll(id);
        sessionService.endAll(user.getEmail());
        return response;
    }

    /** Only for an INACTIVE account: a PENDING one becomes ACTIVE through its activation link. */
    @Transactional
    public UserResponse reactivate(Long id, Actor actor) {
        User user = findUser(id);
        if (user.getStatus() != UserStatus.INACTIVE) {
            throw conflict("Only an inactive account can be reactivated.");
        }
        user.reactivate();
        UserResponse response = UserResponse.from(save(user));
        auditService.recordUserManagement(AuditAction.USER_REACTIVATED, actor, id, Map.of());
        return response;
    }

    /** @param id account being edited, or null for a new one */
    private void checkEmailIsFree(String email, Long id) {
        userRepository.findByEmailIgnoreCase(email)
                .filter(existing -> !existing.getId().equals(id))
                .ifPresent(existing -> {
                    throw new DuplicateEmailException(existing);
                });
    }

    /** The attachment depends on the role, and the others must be empty (RG-USR-02). */
    private void checkAttachment(Role role, Long siteId, Long regionId, Long supplierId) {
        checkAttachmentField("siteId", siteId, role == Role.PHARMACIST);
        checkAttachmentField("regionId", regionId, role == Role.REGIONAL_PLANNER);
        checkAttachmentField("supplierId", supplierId, role == Role.PARTNER);
    }

    private void checkAttachmentField(String field, Long value, boolean required) {
        if (required && value == null) {
            throw new InvalidFieldException(field, "is required for this role");
        }
        if (!required && value != null) {
            throw new InvalidFieldException(field, "must be empty for this role");
        }
    }

    /** Writes the user now. The database has the last word on the unique e-mail and on the attachments. */
    private User save(User user) {
        try {
            return userRepository.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            String message = String.valueOf(e.getMostSpecificCause().getMessage());
            if (message.contains(EMAIL_INDEX)) {
                throw new DuplicateEmailException(e);
            }
            ATTACHMENT_KEYS.forEach((key, field) -> {
                if (message.contains(key)) {
                    throw new InvalidFieldException(field, "does not exist");
                }
            });
            throw e;
        }
    }

    /** Nobody changes their own role or attachment (RG-ACC-04): 403, recorded as ACCESS_DENIED. */
    private void checkOwnRightsAreUnchanged(User user, UpdateUserRequest request, Actor actor) {
        boolean unchanged = user.getRole() == request.role()
                && Objects.equals(user.getSiteId(), request.siteId())
                && Objects.equals(user.getRegionId(), request.regionId())
                && Objects.equals(user.getSupplierId(), request.supplierId());
        if (user.getId().equals(actor.id()) && !unchanged) {
            throw new AccessDeniedException("A user cannot change their own role or attachment");
        }
    }

    /** Call it before loading the user: the rows must be locked first, then read (EF-USR-05). */
    private boolean isLastActiveAdministrator(Long id) {
        if (userRepository.findRoleById(id).orElse(null) != Role.ADMIN) {
            return false;
        }
        List<User> administrators = userRepository.findByRoleAndStatusForUpdate(Role.ADMIN, UserStatus.ACTIVE);
        return administrators.size() == 1 && administrators.getFirst().getId().equals(id);
    }

    /** The values kept in the audit log, by field name. */
    private Map<String, Object> auditedValues(User user) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("email", user.getEmail());
        values.put("firstName", user.getFirstName());
        values.put("lastName", user.getLastName());
        values.put("phone", user.getPhone());
        values.put("role", user.getRole());
        values.put("siteId", user.getSiteId());
        values.put("regionId", user.getRegionId());
        values.put("supplierId", user.getSupplierId());
        return values;
    }

    /** Only the fields that changed, each with its old and new value (EF-USR-03). */
    private Map<String, Object> changes(Map<String, Object> before, Map<String, Object> after) {
        Map<String, Object> changes = new LinkedHashMap<>();
        after.forEach((field, value) -> {
            if (!Objects.equals(before.get(field), value)) {
                changes.put(field, oldAndNew(before.get(field), value));
            }
        });
        return changes;
    }

    private Map<String, Object> oldAndNew(Object oldValue, Object newValue) {
        Map<String, Object> values = new LinkedHashMap<>();
        values.put("old", oldValue);
        values.put("new", newValue);
        return values;
    }

    private ResponseStatusException conflict(String message) {
        return new ResponseStatusException(HttpStatus.CONFLICT, message);
    }

    private User findUser(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }
}
