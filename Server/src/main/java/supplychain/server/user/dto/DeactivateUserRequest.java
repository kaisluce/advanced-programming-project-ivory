package supplychain.server.user.dto;

/** Body of POST /api/users/{id}/deactivate (EF-USR-04). */
public record DeactivateUserRequest(String reason) {
}
