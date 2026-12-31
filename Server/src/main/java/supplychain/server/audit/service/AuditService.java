package supplychain.server.audit.service;

import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import supplychain.server.audit.domain.Actor;
import supplychain.server.audit.domain.AuditAction;
import supplychain.server.audit.domain.AuditCategory;
import supplychain.server.audit.domain.AuditEvent;
import supplychain.server.audit.domain.AuditOutcome;
import supplychain.server.audit.repository.AuditEventRepository;
import supplychain.server.user.domain.Role;
import supplychain.server.user.domain.User;

import java.net.InetAddress;
import java.time.Instant;
import java.util.List;
import java.util.Map;

/** Records the events of the audit log. */
@Service
public class AuditService {

    private final AuditEventRepository auditEventRepository;

    public AuditService(AuditEventRepository auditEventRepository) {
        this.auditEventRepository = auditEventRepository;
    }

    /**
     * @param actor  null when nobody is identified
     * @param reason short code, or null; never a value typed by the user
     */
    @Transactional
    public void recordSecurity(AuditAction action, AuditOutcome outcome, User actor, InetAddress ip, String reason) {
        auditEventRepository.save(new AuditEvent(
                AuditCategory.SECURITY,
                action,
                outcome,
                actor == null ? null : actor.getId(),
                actor == null ? null : actor.getRole(),
                null,
                null,
                ip,
                reason == null ? Map.of() : Map.of("reason", reason)));
    }

    /** An action done on an account, by its owner or by an administrator. */
    @Transactional
    public void recordOnAccount(AuditAction action, Long actorId, Role actorRole, Long targetUserId, InetAddress ip) {
        auditEventRepository.save(new AuditEvent(AuditCategory.SECURITY, action, AuditOutcome.SUCCESS,
                actorId, actorRole, "USER", targetUserId, ip, Map.of()));
    }

    /**
     * A business action done by an administrator on an account (EF-AUD-02).
     *
     * @param details what changed; never a password or a token
     */
    @Transactional
    public void recordUserManagement(AuditAction action, Actor actor, Long targetUserId, Map<String, Object> details) {
        auditEventRepository.save(new AuditEvent(AuditCategory.BUSINESS, action, AuditOutcome.SUCCESS,
                actor.id(), actor.role(), "USER", targetUserId, actor.ip(), details));
    }

    /** Wrong current passwords typed by this user to change the password. */
    @Transactional(readOnly = true)
    public long countFailedPasswordChanges(Long userId, Instant since) {
        return auditEventRepository.countByActionAndOutcomeAndActorUserIdAndOccurredAtAfter(
                AuditAction.PASSWORD_CHANGED, AuditOutcome.FAILURE, userId, since);
    }

    /** @param path path of the request, without its parameters */
    @Transactional
    public void recordAccessDenied(Long actorId, Role actorRole, InetAddress ip, String method, String path) {
        auditEventRepository.save(new AuditEvent(AuditCategory.SECURITY, AuditAction.ACCESS_DENIED,
                AuditOutcome.DENIED, actorId, actorRole, null, null, ip, Map.of("method", method, "path", path)));
    }

    @Transactional(readOnly = true)
    public long countAccessDenied(Long actorId, Instant since) {
        return auditEventRepository.countByActionAndActorUserIdAndOccurredAtAfter(
                AuditAction.ACCESS_DENIED, actorId, since);
    }

    /** Dates of the last failed sign-ins from this address, most recent first. */
    @Transactional(readOnly = true)
    public List<Instant> lastLoginFailures(InetAddress ip, Instant since, int limit) {
        return auditEventRepository.findLastDates(AuditAction.LOGIN_FAILURE, ip, since, Limit.of(limit));
    }
}
