package supplychain.server.auth.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import supplychain.server.alert.service.AlertService;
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
import java.util.List;

/** Counts the failed sign-ins, locks the accounts and limits the IP addresses (EF-AUD-05, SEC-10). */
@Service
public class LoginAttemptService {

    private final UserRepository userRepository;
    private final SettingService settings;
    private final AuditService auditService;
    private final AlertService alertService;

    public LoginAttemptService(UserRepository userRepository, SettingService settings,
                               AuditService auditService, AlertService alertService) {
        this.userRepository = userRepository;
        this.settings = settings;
        this.auditService = auditService;
        this.alertService = alertService;
    }

    /** @return seconds to wait before a new attempt from this address, 0 if it is not blocked */
    @Transactional(readOnly = true)
    public long secondsBeforeRetry(InetAddress ip) {
        int maxFailures = settings.getInt("security.ip.failures", 20);
        Duration window = Duration.ofMinutes(settings.getInt("security.ip.window.minutes", 15));
        Instant now = Instant.now();

        List<Instant> failures = auditService.lastLoginFailures(ip, now.minus(window), maxFailures);
        if (failures.size() < maxFailures) {
            return 0;
        }
        // The address is free again when the oldest of these failures leaves the window.
        Instant freeAt = failures.getLast().plus(window);
        return Math.max(1, Duration.between(now, freeAt).toSeconds() + 1);
    }

    @Transactional
    public void recordRateLimited(InetAddress ip) {
        auditService.recordSecurity(AuditAction.RATE_LIMITED, AuditOutcome.DENIED, null, ip, null);
        alertService.raiseSecurity("SECURITY:IP:" + ip.getHostAddress(), "Too many failed sign-ins",
                "Too many failed sign-ins from one IP address.", null);
    }

    @Transactional
    public void recordUnknownEmail(InetAddress ip) {
        auditService.recordSecurity(AuditAction.LOGIN_FAILURE, AuditOutcome.FAILURE, null, ip, "UNKNOWN_EMAIL");
    }

    /** Counts the failure, and locks the account when there are too many in a row. */
    @Transactional
    public void recordWrongPassword(Long userId, InetAddress ip) {
        User user = userRepository.findByIdForUpdate(userId).orElseThrow();
        auditService.recordSecurity(AuditAction.LOGIN_FAILURE, AuditOutcome.FAILURE, user, ip, "WRONG_PASSWORD");

        Instant now = Instant.now();
        if (user.getStatus() != UserStatus.ACTIVE || user.isLocked(now)) {
            return;
        }

        int count = continuesSeries(user, now) ? user.getFailedLoginCount() + 1 : 1;
        Instant lockedUntil = null;
        if (count >= settings.getInt("security.lockout.failures", 5)) {
            lockedUntil = now.plus(Duration.ofMinutes(settings.getInt("security.lockout.duration.minutes", 15)));
            auditService.recordSecurity(AuditAction.ACCOUNT_LOCKED, AuditOutcome.SUCCESS, user, ip, null);
            alertService.raiseSecurity("SECURITY:USER:" + userId, "Account locked",
                    "Account locked after too many failed sign-ins.", userId);
        }
        userRepository.saveLoginFailure(userId, count, now, lockedUntil);
    }

    /**
     * Called when the password is right. Checks the account again with the row locked, because
     * other attempts may have locked it while the password was being checked.
     *
     * @return false if the account may not sign in
     */
    @Transactional
    public boolean recordRightPassword(Long userId, InetAddress ip) {
        User user = userRepository.findByIdForUpdate(userId).orElseThrow();
        if (!user.maySignIn(Instant.now())) {
            auditService.recordSecurity(AuditAction.LOGIN_FAILURE, AuditOutcome.FAILURE, user, ip, "ACCOUNT_REFUSED");
            return false;
        }
        userRepository.resetLoginFailures(userId);
        return true;
    }

    /** Is the last failure recent, and not followed by a lock that has ended since? */
    private boolean continuesSeries(User user, Instant now) {
        Duration window = Duration.ofMinutes(settings.getInt("security.lockout.window.minutes", 15));
        return user.getLockedUntil() == null
                && user.getLastFailedLoginAt() != null
                && user.getLastFailedLoginAt().isAfter(now.minus(window));
    }
}
