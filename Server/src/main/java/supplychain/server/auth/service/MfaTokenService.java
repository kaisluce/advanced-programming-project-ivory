package supplychain.server.auth.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import supplychain.server.audit.domain.AuditAction;
import supplychain.server.audit.domain.AuditOutcome;
import supplychain.server.audit.service.AuditService;
import supplychain.server.auth.domain.TokenType;
import supplychain.server.auth.repository.AccountTokenRepository;
import supplychain.server.auth.service.AccountTokenService.NewToken;
import supplychain.server.common.settings.SettingService;
import supplychain.server.user.domain.User;
import supplychain.server.user.repository.UserRepository;

import java.net.InetAddress;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/** The tokens of the sign-in links (ADR 0001). */
@Service
public class MfaTokenService {

    private final AccountTokenService accountTokenService;
    private final AccountTokenRepository accountTokenRepository;
    private final UserRepository userRepository;
    private final SettingService settings;
    private final AuditService auditService;

    public MfaTokenService(AccountTokenService accountTokenService, AccountTokenRepository accountTokenRepository,
                           UserRepository userRepository, SettingService settings, AuditService auditService) {
        this.accountTokenService = accountTokenService;
        this.accountTokenRepository = accountTokenRepository;
        this.userRepository = userRepository;
        this.settings = settings;
        this.auditService = auditService;
    }

    /** Creates a token for the user, and revokes the previous one. */
    public NewToken create(Long userId) {
        Duration validity = Duration.ofMinutes(settings.getInt("token.mfa.validity.minutes", 10));
        return accountTokenService.create(userId, TokenType.MFA_CODE, validity);
    }

    public void revoke(Long userId) {
        accountTokenService.revoke(userId, TokenType.MFA_CODE);
    }

    /**
     * Uses the token and records the sign-in, in one transaction.
     *
     * @return the user, or empty if the token or the account is refused
     */
    @Transactional
    public Optional<User> use(String tokenHash, Long userId, InetAddress ip) {
        Instant now = Instant.now();
        User user = userRepository.findByIdForUpdate(userId).orElseThrow();
        if (!user.maySignIn(now) || accountTokenRepository.use(tokenHash, userId, TokenType.MFA_CODE, now) == 0) {
            return Optional.empty();
        }
        userRepository.saveLastLogin(userId, now);
        auditService.recordSecurity(AuditAction.LOGIN_SUCCESS, AuditOutcome.SUCCESS, user, ip, null);
        return Optional.of(user);
    }
}
