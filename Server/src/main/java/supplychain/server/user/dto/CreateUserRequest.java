package supplychain.server.user.dto;

import supplychain.server.user.domain.Role;

/** Body of POST /api/users (EF-USR-02). Only one of siteId / regionId / supplierId, depending on the role. */
public record CreateUserRequest(
        String email,
        String firstName,
        String lastName,
        String phone,
        Role role,
        Long siteId,
        Long regionId,
        Long supplierId) {
}
