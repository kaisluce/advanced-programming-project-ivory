package supplychain.server.auth.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.filter.OncePerRequestFilter;
import supplychain.server.auth.service.SessionService;

import java.io.IOException;
import java.time.Instant;

/** Ends a session some hours after the sign-in, even if it is still used (EF-AUTH-03). */
public class AbsoluteTimeoutFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        HttpSession session = request.getSession(false);
        if (session != null
                && session.getAttribute(SessionService.ABSOLUTE_EXPIRY) instanceof Instant expiry
                && !expiry.isAfter(Instant.now())) {
            session.invalidate();
        }
        chain.doFilter(request, response);
    }
}
