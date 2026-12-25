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
import supplychain.server.auth.dto.ChangePasswordRequest;
import supplychain.server.auth.dto.CurrentUserResponse;
import supplychain.server.auth.dto.LoginRequest;
import supplychain.server.auth.dto.MfaRequest;
import supplychain.server.auth.dto.PendingLoginResponse;
import supplychain.server.auth.dto.SetPasswordRequest;
import supplychain.server.auth.service.AccountService;
import supplychain.server.auth.service.AuthService;
import supplychain.server.auth.service.ClientIp;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private final AuthService authService;
    private final AccountService accountService;

    public AuthController(AuthService authService, AccountService accountService) {
        this.authService = authService;
        this.accountService = accountService;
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

    /** POST /api/v1/auth/activate: first password of a new account. The user then signs in. */
    @PostMapping("/activate")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void activate(@RequestBody @Valid SetPasswordRequest body, HttpServletRequest request) {
        accountService.activate(body.token(), body.password(), ClientIp.of(request));
    }

    /** POST /api/v1/auth/reset-password: new password, after a reset by an administrator. */
    @PostMapping("/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void resetPassword(@RequestBody @Valid SetPasswordRequest body, HttpServletRequest request) {
        accountService.resetPassword(body.token(), body.password(), ClientIp.of(request));
    }

    /** POST /api/v1/auth/password: the signed-in user changes the password, and gives the current one. */
    @PostMapping("/password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changePassword(@AuthenticationPrincipal AuthenticatedUser principal,
                               @RequestBody @Valid ChangePasswordRequest body, HttpServletRequest request) {
        accountService.changePassword(principal, body.currentPassword(), body.newPassword(), request);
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
