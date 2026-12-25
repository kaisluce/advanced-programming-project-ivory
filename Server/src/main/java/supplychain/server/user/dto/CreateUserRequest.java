package supplychain.server.user.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import supplychain.server.user.domain.Role;

/**
 * Body of POST /api/users. Only one of siteId / regionId / supplierId, depending on the role:
 * UserService checks it (RG-USR-02). The lengths are those of the columns.
 */
public record CreateUserRequest(
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 100) @Pattern(regexp = NO_CONTROL, message = NO_CONTROL_MESSAGE) String firstName,
        @NotBlank @Size(max = 100) @Pattern(regexp = NO_CONTROL, message = NO_CONTROL_MESSAGE) String lastName,
        @Size(max = 30) @Pattern(regexp = NO_CONTROL, message = NO_CONTROL_MESSAGE) String phone,
        @NotNull Role role,
        Long siteId,
        Long regionId,
        Long supplierId) {

    /** No line break, tab or other control character. */
    static final String NO_CONTROL = "\\P{Cntrl}*";
    static final String NO_CONTROL_MESSAGE = "must not contain control characters";
}
