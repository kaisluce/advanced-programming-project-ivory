package supplychain.server.auth.service;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.stereotype.Service;
import supplychain.server.audit.domain.Actor;
import supplychain.server.auth.domain.AuthenticatedUser;
import supplychain.server.auth.domain.TokenType;
import supplychain.server.auth.exception.MailUnavailableException;
import supplychain.server.auth.exception.WrongCurrentPasswordException;
import supplychain.server.auth.service.PasswordLinkService.PasswordLink;
import supplychain.server.common.exception.TooManyRequestsException;
import supplychain.server.common.notification.NotificationPort;
import supplychain.server.user.dto.CreateUserRequest;
import supplychain.server.user.dto.CreatedUserResponse;
import supplychain.server.user.dto.UserResponse;
import supplychain.server.user.service.UserService;

import java.net.InetAddress;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Activation of an account and reset of a password, by a link sent by e-mail (EF-AUTH-04, EF-AUTH-05).
 *
 * Not transactional on purpose: the e-mail is sent once the token is saved for good.
 */
@Service
public class AccountService {

    private static final Logger log = LoggerFactory.getLogger(AccountService.class);
    private static final DateTimeFormatter EXPIRY_FORMAT =
            DateTimeFormatter.ofPattern("d MMMM yyyy, HH:mm 'UTC'", Locale.ENGLISH).withZone(ZoneOffset.UTC);

    private final UserService userService;
    private final PasswordLinkService passwordLinkService;
    private final AccountTokenService accountTokenService;
    private final PasswordPolicy passwordPolicy;
    private final PasswordChangeService passwordChangeService;
    private final SessionService sessionService;
    private final NotificationPort notificationPort;
    private final String frontendUrl;

    public AccountService(UserService userService, PasswordLinkService passwordLinkService,
                          AccountTokenService accountTokenService, PasswordPolicy passwordPolicy,
                          PasswordChangeService passwordChangeService, SessionService sessionService,
                          NotificationPort notificationPort, @Value("${app.frontend-url}") String frontendUrl) {
        this.userService = userService;
        this.passwordLinkService = passwordLinkService;
        this.accountTokenService = accountTokenService;
        this.passwordPolicy = passwordPolicy;
        this.passwordChangeService = passwordChangeService;
        this.sessionService = sessionService;
        this.notificationPort = notificationPort;
        this.frontendUrl = frontendUrl;
    }

    /** If the e-mail cannot be sent, the account is kept and the answer says so: the link can be sent again. */
    public CreatedUserResponse createUser(CreateUserRequest request, Actor actor) {
        UserResponse user = userService.create(request, actor);
        try {
            sendActivationLink(user.id());
            return new CreatedUserResponse(user, true);
        } catch (MailUnavailableException e) {
            log.warn("Activation e-mail of user {} not sent", user.id());
            return new CreatedUserResponse(user, false);
        }
    }

    /** Sends a new activation link; the previous one stops working. */
    public void sendActivationLink(Long userId) {
        send(passwordLinkService.prepareActivation(userId), TokenType.ACTIVATION, "Activate your account", """
                Hello %s,

                An account was created for you. Open this link to choose your password:

                %s

                It works once, until %s.
                """, "/activate");
    }

    /** Invalidates the password, ends the sessions and sends the link. The administrator never sees the password. */
    public void requestPasswordReset(Long userId, AuthenticatedUser admin, InetAddress ip) {
        PasswordLink link = passwordLinkService.prepareReset(userId, admin, ip);
        sessionService.endAll(link.user().getEmail());
        send(link, TokenType.PASSWORD_RESET, "Choose a new password", """
                Hello %s,

                An administrator reset your password. Open this link to choose a new one:

                %s

                It works once, until %s.
                """, "/reset-password");
    }

    public void activate(String token, String password, InetAddress ip) {
        passwordPolicy.check(password);
        passwordLinkService.activate(token, password, ip);
    }

    public void resetPassword(String token, String password, InetAddress ip) {
        passwordPolicy.check(password);
        passwordLinkService.resetPassword(token, password, ip);
    }

    /** The user stays signed in here, and is signed out of the other browsers. */
    public void changePassword(AuthenticatedUser user, String currentPassword, String newPassword,
                               HttpServletRequest request) {
        passwordPolicy.check(newPassword);
        switch (passwordChangeService.change(user.id(), currentPassword, newPassword, ClientIp.of(request))) {
            case CHANGED -> sessionService.endOthers(request, user.email());
            case WRONG_PASSWORD -> throw new WrongCurrentPasswordException();
            case TOO_MANY_ATTEMPTS ->
                    throw new TooManyRequestsException(passwordChangeService.window().toSeconds());
        }
    }

    private void send(PasswordLink link, TokenType type, String subject, String text, String page) {
        // After the #, the token is never sent to a server by the browser (SEC-17).
        String url = frontendUrl + page + "#token=" + link.token().value();
        try {
            notificationPort.send(link.user().getEmail(), subject, text.formatted(
                    link.user().getFirstName(), url, EXPIRY_FORMAT.format(link.token().expiresAt())));
        } catch (MailException e) {
            accountTokenService.revoke(link.user().getId(), type);
            throw new MailUnavailableException("The e-mail could not be sent.", e);
        }
    }
}
