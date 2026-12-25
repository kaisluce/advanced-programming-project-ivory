package supplychain.server.auth.exception;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.csrf.CsrfException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import supplychain.server.auth.domain.AuthenticatedUser;
import supplychain.server.auth.service.AccessDeniedService;
import supplychain.server.auth.service.ClientIp;

/** Turns the sign-in and access errors into ProblemDetail bodies (SEC-08). */
@RestControllerAdvice
public class AuthExceptionHandler {

    private final AccessDeniedService accessDeniedService;

    public AuthExceptionHandler(AccessDeniedService accessDeniedService) {
        this.accessDeniedService = accessDeniedService;
    }

    /** The body is the same whatever the cause, so that it never tells which accounts exist (SEC-09). */
    @ExceptionHandler({InvalidCredentialsException.class, InvalidMfaCodeException.class, AuthenticationException.class})
    public ProblemDetail handleUnauthorized() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "Authentication failed.");
    }

    /** A missing CSRF token is not a forbidden action: it is refused, but not recorded. */
    @ExceptionHandler(AccessDeniedException.class)
    public ProblemDetail handleForbidden(AccessDeniedException exception, HttpServletRequest request) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (!(exception instanceof CsrfException)
                && authentication != null
                && authentication.getPrincipal() instanceof AuthenticatedUser user) {
            accessDeniedService.record(user, ClientIp.of(request), request.getMethod(), request.getRequestURI());
        }
        return ProblemDetail.forStatusAndDetail(HttpStatus.FORBIDDEN, "The request was refused.");
    }

    @ExceptionHandler({WeakPasswordException.class, WrongCurrentPasswordException.class})
    public ProblemDetail handleRefusedPassword(RuntimeException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(MailUnavailableException.class)
    public ProblemDetail handleMailUnavailable(MailUnavailableException exception) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, exception.getMessage());
    }
}
