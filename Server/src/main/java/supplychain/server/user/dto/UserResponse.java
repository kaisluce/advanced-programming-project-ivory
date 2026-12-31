package supplychain.server.user.dto;

import supplychain.server.user.domain.Role;
import supplychain.server.user.domain.User;
import supplychain.server.user.domain.UserStatus;

import java.time.Instant;

/** What the API returns for a user. Never exposes the password hash or the login counters. */
public record UserResponse(
        Long id,
        String email,
        String firstName,
        String lastName,
        String phone,
        Role role,
        UserStatus status,
        Long siteId,
        Long regionId,
        Long supplierId,
        Instant lastLoginAt,
        Instant deactivatedAt,
        String deactivationReason,
        Instant createdAt,
        Instant updatedAt,
        Long version) {

    public static UserResponse from(User user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getPhone(),
                user.getRole(),
                user.getStatus(),
                user.getSiteId(),
                user.getRegionId(),
                user.getSupplierId(),
                user.getLastLoginAt(),
                user.getDeactivatedAt(),
                user.getDeactivationReason(),
                user.getCreatedAt(),
                user.getUpdatedAt(),
                user.getVersion());
    }
}
