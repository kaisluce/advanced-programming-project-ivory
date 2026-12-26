package supplychain.server.user.dto;

/**
 * Answer of POST /api/users.
 *
 * @param activationEmailSent false when the mail service is down: the account exists, send the link again later
 */
public record CreatedUserResponse(UserResponse user, boolean activationEmailSent) {
}
