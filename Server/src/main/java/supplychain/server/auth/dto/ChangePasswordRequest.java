package supplychain.server.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Body of POST /api/v1/auth/password. PasswordPolicy checks the new password. */
public record ChangePasswordRequest(
        @NotBlank @Size(max = 128) String currentPassword,
        @NotNull @Size(max = 1000) String newPassword) {

    /** Without the passwords, so that they never reach a log (EF-AUD-03). */
    @Override
    public String toString() {
        return "ChangePasswordRequest[]";
    }
}
