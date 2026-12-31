package supplychain.server.auth.service;

import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import supplychain.server.audit.domain.AuditAction;
import supplychain.server.audit.service.AuditService;
import supplychain.server.auth.domain.AccountToken;
import supplychain.server.auth.domain.AuthenticatedUser;
import supplychain.server.auth.domain.TokenType;
import supplychain.server.auth.exception.InvalidMfaCodeException;
import supplychain.server.auth.repository.AccountTokenRepository;
import supplychain.server.auth.service.AccountTokenService.NewToken;
import supplychain.server.common.settings.SettingService;
import supplychain.server.user.domain.User;
import supplychain.server.user.domain.UserStatus;
import supplychain.server.user.repository.UserRepository;

import java.net.InetAddress;
import java.time.Duration;
import java.time.Instant;

/** Database part of the activation and reset links: one transaction per method. */
@Service
public class PasswordLinkService {

    private final UserRepository userRepository;
    private final AccountTokenRepository accountTokenRepository;
    private final AccountTokenService accountTokenService;
    private final PasswordEncoder passwordEncoder;
    private final SettingService settings;
    private final AuditService auditService;

    public PasswordLinkService(UserRepository userRepository, AccountTokenRepository accountTokenRepository,
                               AccountTokenService accountTokenService, PasswordEncoder passwordEncoder,
                               SettingService settings, AuditService auditService) {
        this.userRepository = userRepository;
        this.accountTokenRepository = accountTokenRepository;
        this.accountTokenService = accountTokenService;
        this.passwordEncoder = passwordEncoder;
        this.settings = settings;
        this.auditService = auditService;
    }

    /** The user and the token to send. */
    public record PasswordLink(User user, NewToken token) {
    }

    @Transactional
    public PasswordLink prepareActivation(Long userId) {
        User user = lockUser(userId);
        requireStatus(user, UserStatus.PENDING, "Only a pending account can be activated.");
        Duration validity = Duration.ofHours(settings.getInt("token.activation.validity.hours", 72));
        return new PasswordLink(user, accountTokenService.create(userId, TokenType.ACTIVATION, validity));
    }

    /** The current password stops working now, before the user chooses another one (EF-AUTH-05). */
    @Transactional
    public PasswordLink prepareReset(Long userId, AuthenticatedUser admin, InetAddress ip) {
        User user = lockUser(userId);
        requireStatus(user, UserStatus.ACTIVE, "Only the password of an active account can be reset.");
        user.clearPassword();
        accountTokenService.revokeAll(userId);
        Duration validity = Duration.ofHours(settings.getInt("token.reset.validity.hours", 24));
        NewToken token = accountTokenService.create(userId, TokenType.PASSWORD_RESET, validity);
        auditService.recordOnAccount(AuditAction.PASSWORD_RESET_REQUESTED, admin.id(), admin.role(), userId, ip);
        return new PasswordLink(user, token);
    }

    /** PENDING becomes ACTIVE, with the password chosen by the user (EF-AUTH-04). */
    @Transactional
    public void activate(String token, String password, InetAddress ip) {
        User user = useToken(token, TokenType.ACTIVATION, UserStatus.PENDING);
        user.activate(passwordEncoder.encode(password));
        auditService.recordOnAccount(AuditAction.ACCOUNT_ACTIVATED, user.getId(), user.getRole(), user.getId(), ip);
    }

    @Transactional
    public void resetPassword(String token, String password, InetAddress ip) {
        User user = useToken(token, TokenType.PASSWORD_RESET, UserStatus.ACTIVE);
        user.changePassword(passwordEncoder.encode(password));
        auditService.recordOnAccount(AuditAction.PASSWORD_CHANGED, user.getId(), user.getRole(), user.getId(), ip);
    }

    /** Same refusal for a wrong, used, revoked or expired token, and for an account in another status. */
    private User useToken(String token, TokenType type, UserStatus expectedStatus) {
        String tokenHash = AccountTokenService.hash(token);
        AccountToken accountToken = accountTokenRepository.findByTokenHashAndTokenType(tokenHash, type)
                .orElseThrow(InvalidMfaCodeException::new);
        User user = lockUser(accountToken.getUserId());
        if (user.getStatus() != expectedStatus
                || accountTokenRepository.use(tokenHash, user.getId(), type, Instant.now()) == 0) {
            throw new InvalidMfaCodeException();
        }
        return user;
    }

    private User lockUser(Long userId) {
        return userRepository.findByIdForUpdate(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private void requireStatus(User user, UserStatus status, String message) {
        if (user.getStatus() != status) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, message);
        }
    }
}
