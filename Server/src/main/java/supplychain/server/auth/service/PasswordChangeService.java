package supplychain.server.auth.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import supplychain.server.audit.domain.AuditAction;
import supplychain.server.audit.domain.AuditOutcome;
import supplychain.server.audit.service.AuditService;
import supplychain.server.common.settings.SettingService;
import supplychain.server.user.domain.User;
import supplychain.server.user.domain.UserStatus;
import supplychain.server.user.repository.UserRepository;

import java.net.InetAddress;
import java.time.Duration;
import java.time.Instant;

/** Change of password by a signed-in user (EF-AUTH-08): one transaction. */
@Service
public class PasswordChangeService {

    /** Returned instead of an exception, which would cancel the audit event of the refusal. */
    public enum Result {
        CHANGED,
        WRONG_PASSWORD,
        TOO_MANY_ATTEMPTS
    }

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final AccountTokenService accountTokenService;
    private final AuditService auditService;
    private final SettingService settings;

    public PasswordChangeService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                                 AccountTokenService accountTokenService, AuditService auditService,
                                 SettingService settings) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.accountTokenService = accountTokenService;
        this.auditService = auditService;
        this.settings = settings;
    }

    /** Same limits as the sign-in: someone who finds an open session must not be able to guess the password. */
    @Transactional
    public Result change(Long userId, String currentPassword, String newPassword, InetAddress ip) {
        User user = userRepository.findByIdForUpdate(userId).orElseThrow();
        long failures = auditService.countFailedPasswordChanges(userId, Instant.now().minus(window()));
        if (failures >= settings.getInt("security.lockout.failures", 5)) {
            return Result.TOO_MANY_ATTEMPTS;
        }
        if (user.getStatus() != UserStatus.ACTIVE
                || user.getPasswordHash() == null
                || !passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            auditService.recordSecurity(
                    AuditAction.PASSWORD_CHANGED, AuditOutcome.FAILURE, user, ip, "WRONG_CURRENT_PASSWORD");
            return Result.WRONG_PASSWORD;
        }
        user.changePassword(passwordEncoder.encode(newPassword));
        accountTokenService.revokeAll(userId);
        auditService.recordOnAccount(AuditAction.PASSWORD_CHANGED, userId, user.getRole(), userId, ip);
        return Result.CHANGED;
    }

    public Duration window() {
        return Duration.ofMinutes(settings.getInt("security.lockout.window.minutes", 15));
    }
}
