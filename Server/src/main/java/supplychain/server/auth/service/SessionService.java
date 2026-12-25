package supplychain.server.auth.service;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.session.FindByIndexNameSessionRepository;
import org.springframework.session.Session;
import org.springframework.stereotype.Service;
import supplychain.server.auth.domain.AuthenticatedUser;
import supplychain.server.auth.domain.PendingLogin;
import supplychain.server.common.settings.SettingService;
import supplychain.server.user.domain.User;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** Everything that reads or writes the server session (SEC-02). The browser only holds its cookie. */
@Service
public class SessionService {

    /** Session attribute: instant after which the session ends, even if it is still used (EF-AUTH-03). */
    public static final String ABSOLUTE_EXPIRY = "ABSOLUTE_EXPIRY";

    private static final String PENDING_LOGIN = "PENDING_LOGIN";

    private final HttpSessionSecurityContextRepository securityContextRepository =
            new HttpSessionSecurityContextRepository();
    private final FindByIndexNameSessionRepository<? extends Session> sessionRepository;
    private final SettingService settings;

    public SessionService(FindByIndexNameSessionRepository<? extends Session> sessionRepository,
                          SettingService settings) {
        this.sessionRepository = sessionRepository;
        this.settings = settings;
    }

    /** Starts a new session, with a new id (against session fixation), that is not signed in. */
    public void startPending(HttpServletRequest request, PendingLogin pendingLogin) {
        end(request);
        request.getSession(true).setAttribute(PENDING_LOGIN, pendingLogin);
    }

    /** Keeps the same session: a new link was sent, or a wrong token was received. */
    public void updatePending(HttpServletRequest request, PendingLogin pendingLogin) {
        request.getSession().setAttribute(PENDING_LOGIN, pendingLogin);
    }

    public Optional<PendingLogin> findPending(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session == null
                ? Optional.empty()
                : Optional.ofNullable((PendingLogin) session.getAttribute(PENDING_LOGIN));
    }

    /** Signs the user in: from now on, Spring Security finds the user in the session. */
    public void signIn(HttpServletRequest request, HttpServletResponse response, User user) {
        HttpSession session = request.getSession();
        request.changeSessionId();
        session.removeAttribute(PENDING_LOGIN);
        session.setMaxInactiveInterval((int) Duration.ofMinutes(
                settings.getInt("session.idle-timeout.minutes", 30)).toSeconds());
        session.setAttribute(ABSOLUTE_EXPIRY,
                Instant.now().plus(Duration.ofHours(settings.getInt("session.absolute-timeout.hours", 8))));

        AuthenticatedUser principal = new AuthenticatedUser(user.getId(), user.getEmail(), user.getRole());
        Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
                principal, null, List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole())));
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
        // Spring Security does not save it by itself for a hand-written sign-in.
        securityContextRepository.saveContext(context, request, response);
    }

    /** Ends the session on the server: its cookie is worth nothing afterwards (EF-AUTH-02). */
    public void end(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
    }

    /** Ends the sessions of a user in the other browsers, and keeps the one of this request. */
    public void endOthers(HttpServletRequest request, String email) {
        String currentId = request.getSession().getId();
        sessionRepository.findByPrincipalName(email).keySet().stream()
                .filter(id -> !id.equals(currentId))
                .forEach(sessionRepository::deleteById);
    }

    /** Ends every session of a user, in all browsers (RG-ACC-05). */
    public void endAll(String email) {
        sessionRepository.findByPrincipalName(email).keySet().forEach(sessionRepository::deleteById);
    }
}
