package supplychain.server.user.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Body of POST /api/users/{id}/deactivate: the reason is mandatory (EF-USR-04). PostgreSQL refuses the character 0. */
public record DeactivateUserRequest(
        @NotBlank @Size(max = 500) @Pattern(regexp = "[^\\x00]*", message = "must not contain the character 0")
        String reason) {
}
