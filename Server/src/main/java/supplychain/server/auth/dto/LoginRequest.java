package supplychain.server.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Body of POST /api/v1/auth/login */
public record LoginRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 128) String password) {

    /** Without the password, so that it never reaches a log (EF-AUD-03). */
    @Override
    public String toString() {
        return "LoginRequest[email=" + email + "]";
    }
}
