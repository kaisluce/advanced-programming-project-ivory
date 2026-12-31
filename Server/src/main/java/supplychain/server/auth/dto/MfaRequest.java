package supplychain.server.auth.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** Body of POST /api/v1/auth/mfa: the token of the link, 32 random bytes in Base64url. */
public record MfaRequest(@NotNull @Pattern(regexp = "[A-Za-z0-9_-]{43}") String token) {

    /** Without the token, so that it never reaches a log (EF-AUD-03). */
    @Override
    public String toString() {
        return "MfaRequest[]";
    }
}
