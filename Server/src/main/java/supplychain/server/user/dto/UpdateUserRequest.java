package supplychain.server.user.dto;

import supplychain.server.user.domain.Role;

/**
 * Body of PUT /api/users/{id} (EF-USR-03).
 *
 * <p>No status field on purpose: the status only changes through /deactivate and /reactivate (EF-USR-09).
 * {@code version} is the value the client read, to detect concurrent edits (EF-USR-08).
 */
public record UpdateUserRequest(
        String email,
        String firstName,
        String lastName,
        String phone,
        Role role,
        Long siteId,
        Long regionId,
        Long supplierId,
        Long version) {
}
