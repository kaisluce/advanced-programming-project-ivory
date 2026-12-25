package supplychain.server.auth.service;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.mail.MailException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import supplychain.server.audit.domain.AuditAction;
import supplychain.server.audit.domain.AuditOutcome;
import supplychain.server.audit.service.AuditService;
import supplychain.server.auth.domain.AuthenticatedUser;
import supplychain.server.auth.domain.PendingLogin;
import supplychain.server.auth.dto.CurrentUserResponse;
import supplychain.server.auth.dto.PendingLoginResponse;
import supplychain.server.auth.exception.InvalidCredentialsException;
import supplychain.server.auth.exception.InvalidMfaCodeException;
import supplychain.server.auth.exception.MailUnavailableException;
import supplychain.server.auth.service.AccountTokenService.NewToken;
import supplychain.server.common.exception.TooManyRequestsException;
import supplychain.server.common.notification.NotificationPort;
import supplychain.server.common.settings.SettingService;
import supplychain.server.user.domain.User;
import supplychain.server.user.domain.UserStatus;
import supplychain.server.user.repository.UserRepository;

import java.net.InetAddress;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/**
 * The two steps of the sign-in (ADR 0001): the password, then the link sent by e-mail.
 *
 * Not transactional on purpose: a refused sign-in throws an exception, which would cancel
 * the failure count and the audit event. Each service called here has its own transaction.
 */
@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final LoginAttemptService loginAttemptService;
    private final MfaTokenService mfaTokenService;
    private final SessionService sessionService;
    private final NotificationPort notificationPort;
    private final AuditService auditService;
    private final SettingService settings;
    private final String frontendUrl;

    /** Compared with the password when the account has none, so that the answer takes as long (SEC-09). */
    private final String dummyHash;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder,
                       LoginAttemptService loginAttemptService, MfaTokenService mfaTokenService,
                       SessionService sessionService, NotificationPort notificationPort,
                       AuditService auditService, SettingService settings,
                       @Value("${app.frontend-url}") String frontendUrl) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.loginAttemptService = loginAttemptService;
        this.mfaTokenService = mfaTokenService;
        this.sessionService = sessionService;
        this.notificationPort = notificationPort;
        this.auditService = auditService;
        this.settings = settings;
        this.frontendUrl = frontendUrl;
        this.dummyHash = passwordEncoder.encode("no account has this password");
    }

    /** Step 1: checks the password, then sends the link. */
    public PendingLoginResponse login(String email, String password, HttpServletRequest request) {
        InetAddress ip = ClientIp.of(request);
        checkIpLimit(ip);

        User user = checkPassword(email, password, ip).orElseThrow(InvalidCredentialsException::new);
        PendingLogin pendingLogin = createPendingLogin(user, 0);
        sessionService.startPending(request, pendingLogin);
        return new PendingLoginResponse(pendingLogin.expiresAt());
    }

    /** Sends a new link for the sign-in pending in this session; the previous one stops working. */
    public PendingLoginResponse resend(HttpServletRequest request) {
        PendingLogin pendingLogin = findLivePending(request).orElseThrow(InvalidMfaCodeException::new);

        Instant nextAllowed = pendingLogin.sentAt()
                .plusSeconds(settings.getInt("token.mfa.resend.cooldown.seconds", 60));
        long wait = Duration.between(Instant.now(), nextAllowed).toSeconds() + 1;
        if (Instant.now().isBefore(nextAllowed)) {
            throw new TooManyRequestsException(wait);
        }

        User user = userRepository.findById(pendingLogin.userId())
                .filter(found -> found.maySignIn(Instant.now()))
                .orElseThrow(InvalidMfaCodeException::new);
        PendingLogin renewed = createPendingLogin(user, pendingLogin.failures());
        sessionService.updatePending(request, renewed);
        return new PendingLoginResponse(renewed.expiresAt());
    }

    /** Step 2: checks the token of the link, then signs the user in. */
    public CurrentUserResponse verifyMfaCode(String token, HttpServletRequest request, HttpServletResponse response) {
        InetAddress ip = ClientIp.of(request);
        Optional<PendingLogin> pendingLogin = findLivePending(request);
        if (pendingLogin.isEmpty()) {
            auditService.recordSecurity(AuditAction.MFA_FAILURE, AuditOutcome.FAILURE, null, ip, "NO_PENDING_LOGIN");
            throw new InvalidMfaCodeException();
        }

        PendingLogin pending = pendingLogin.get();
        String tokenHash = AccountTokenService.hash(token);
        Optional<User> user = tokenHash.equals(pending.tokenHash())
                ? mfaTokenService.use(tokenHash, pending.userId(), ip)
                : Optional.empty();
        if (user.isEmpty()) {
            recordWrongToken(pending, request, ip);
            throw new InvalidMfaCodeException();
        }

        sessionService.signIn(request, response, user.get());
        return CurrentUserResponse.from(user.get());
    }

    /** The user is read again from the database, to show the current values. */
    public CurrentUserResponse currentUser(AuthenticatedUser principal) {
        return userRepository.findById(principal.id())
                .filter(user -> user.getStatus() == UserStatus.ACTIVE)
                .map(CurrentUserResponse::from)
                .orElseThrow(InvalidCredentialsException::new);
    }

    public void logout(AuthenticatedUser principal, HttpServletRequest request) {
        sessionService.end(request);
        User user = userRepository.findById(principal.id()).orElse(null);
        auditService.recordSecurity(AuditAction.LOGOUT, AuditOutcome.SUCCESS, user, ClientIp.of(request), null);
    }

    /** @return the user, or empty if the e-mail, the password or the account is refused */
    private Optional<User> checkPassword(String email, String password, InetAddress ip) {
        Optional<User> user = userRepository.findByEmailIgnoreCase(email);
        String storedHash = user.map(User::getPasswordHash).orElse(dummyHash);
        boolean matches = passwordEncoder.matches(password, storedHash);

        if (user.isEmpty()) {
            loginAttemptService.recordUnknownEmail(ip);
            return Optional.empty();
        }
        Long userId = user.get().getId();
        if (!matches) {
            loginAttemptService.recordWrongPassword(userId, ip);
            return Optional.empty();
        }
        return loginAttemptService.recordRightPassword(userId, ip) ? user : Optional.empty();
    }

    /** Creates the token and sends the link. */
    private PendingLogin createPendingLogin(User user, int failures) {
        NewToken token = mfaTokenService.create(user.getId());
        try {
            sendSignInLink(user, token);
        } catch (MailException e) {
            mfaTokenService.revoke(user.getId());
            throw new MailUnavailableException("The sign-in e-mail could not be sent.", e);
        }
        return new PendingLogin(user.getId(), token.hash(), Instant.now(), token.expiresAt(), failures);
    }

    private void sendSignInLink(User user, NewToken token) {
        // After the #, the token is never sent to a server by the browser (SEC-17).
        String link = frontendUrl + "/login/verify#token=" + token.value();
        long minutes = settings.getInt("token.mfa.validity.minutes", 10);
        notificationPort.send(user.getEmail(), "Your sign-in link", """
                Hello %s,

                Open this link to finish signing in, in the browser where you typed your password:

                %s

                It works once, for %d minutes.
                If you did not try to sign in, ignore this e-mail and tell your administrator.
                """.formatted(user.getFirstName(), link, minutes));
    }

    private Optional<PendingLogin> findLivePending(HttpServletRequest request) {
        return sessionService.findPending(request)
                .filter(pending -> pending.expiresAt().isAfter(Instant.now()));
    }

    /** After too many wrong tokens, the user starts again from the password. */
    private void recordWrongToken(PendingLogin pendingLogin, HttpServletRequest request, InetAddress ip) {
        User user = userRepository.findById(pendingLogin.userId()).orElse(null);
        auditService.recordSecurity(AuditAction.MFA_FAILURE, AuditOutcome.FAILURE, user, ip, "WRONG_TOKEN");

        PendingLogin updated = pendingLogin.withOneMoreFailure();
        if (updated.failures() >= settings.getInt("token.mfa.max-attempts", 5)) {
            mfaTokenService.revoke(pendingLogin.userId());
            sessionService.end(request);
        } else {
            sessionService.updatePending(request, updated);
        }
    }

    private void checkIpLimit(InetAddress ip) {
        long wait = loginAttemptService.secondsBeforeRetry(ip);
        if (wait == 0) {
            return;
        }
        try {
            loginAttemptService.recordRateLimited(ip);
        } catch (DataIntegrityViolationException e) {
            // Another request raised the same alert at the same time: once is enough.
        }
        throw new TooManyRequestsException(wait);
    }
}
