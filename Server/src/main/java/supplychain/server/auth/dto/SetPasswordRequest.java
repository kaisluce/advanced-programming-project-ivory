package supplychain.server.auth.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body of POST /api/v1/auth/activate and /api/v1/auth/reset-password: the token of the link and the
 * chosen password. PasswordPolicy checks the password, to answer with a clear message.
 */
public record SetPasswordRequest(
        @NotNull @Pattern(regexp = "[A-Za-z0-9_-]{43}") String token,
        @NotNull @Size(max = 1000) String password) {

    /** Without the secrets, so that they never reach a log (EF-AUD-03). */
    @Override
    public String toString() {
        return "SetPasswordRequest[]";
    }
}
