package supplychain.server.auth.dto;

import java.time.Instant;

/** Answer of the password step: the link was sent, and works until expiresAt. */
public record PendingLoginResponse(Instant expiresAt) {
}
