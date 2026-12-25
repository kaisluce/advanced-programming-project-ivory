package supplychain.server.auth.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import supplychain.server.auth.domain.AuthenticatedUser;
import supplychain.server.auth.dto.CurrentUserResponse;
import supplychain.server.auth.dto.LoginRequest;
import supplychain.server.auth.dto.MfaRequest;
import supplychain.server.auth.dto.PendingLoginResponse;
import supplychain.server.auth.service.AuthService;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    /** GET /api/v1/auth/csrf: reading the token is what writes its cookie. */
    @GetMapping("/csrf")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void csrf(CsrfToken csrfToken) {
        csrfToken.getToken();
    }

    /** POST /api/v1/auth/login: step 1, the password. The user is not signed in yet. */
    @PostMapping("/login")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public PendingLoginResponse login(@RequestBody @Valid LoginRequest body, HttpServletRequest request) {
        return authService.login(body.email(), body.password(), request);
    }

    /** POST /api/v1/auth/mfa/resend: no body, the pending sign-in is in the session. */
    @PostMapping("/mfa/resend")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public PendingLoginResponse resend(HttpServletRequest request) {
        return authService.resend(request);
    }

    /** POST /api/v1/auth/mfa: step 2, the token of the link. */
    @PostMapping("/mfa")
    public CurrentUserResponse verifyMfa(@RequestBody @Valid MfaRequest body,
                                         HttpServletRequest request, HttpServletResponse response) {
        return authService.verifyMfaCode(body.token(), request, response);
    }

    /** GET /api/v1/auth/me */
    @GetMapping("/me")
    public CurrentUserResponse me(@AuthenticationPrincipal AuthenticatedUser principal) {
        return authService.currentUser(principal);
    }

    /** POST /api/v1/auth/logout */
    @PostMapping("/logout")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(@AuthenticationPrincipal AuthenticatedUser principal, HttpServletRequest request) {
        authService.logout(principal, request);
    }
}
