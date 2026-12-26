package supplychain.server.auth.dto;

import supplychain.server.user.domain.Role;
import supplychain.server.user.domain.User;

/** The signed-in user. Never holds the password hash, the login counters or a token. */
public record CurrentUserResponse(
        Long id,
        String email,
        String firstName,
        String lastName,
        Role role,
        Long siteId,
        Long regionId,
        Long supplierId) {

    public static CurrentUserResponse from(User user) {
        return new CurrentUserResponse(
                user.getId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getRole(),
                user.getSiteId(),
                user.getRegionId(),
                user.getSupplierId());
    }
}
