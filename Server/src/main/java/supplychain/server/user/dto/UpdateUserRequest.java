package supplychain.server.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import supplychain.server.user.domain.Role;

import static supplychain.server.user.dto.CreateUserRequest.NO_CONTROL;
import static supplychain.server.user.dto.CreateUserRequest.NO_CONTROL_MESSAGE;

/**
 * Body of PUT /api/users/{id}
 *
 * No status field on purpose: the status only changes through /deactivate and /reactivate
 * {@code version} is the value the client read, to detect concurrent edits (EF-USR-08)
 */
public record UpdateUserRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 100) @Pattern(regexp = NO_CONTROL, message = NO_CONTROL_MESSAGE) String firstName,
        @NotBlank @Size(max = 100) @Pattern(regexp = NO_CONTROL, message = NO_CONTROL_MESSAGE) String lastName,
        @Size(max = 30) @Pattern(regexp = NO_CONTROL, message = NO_CONTROL_MESSAGE) String phone,
        @NotNull Role role,
        Long siteId,
        Long regionId,
        Long supplierId,
        @NotNull Long version) {
}
