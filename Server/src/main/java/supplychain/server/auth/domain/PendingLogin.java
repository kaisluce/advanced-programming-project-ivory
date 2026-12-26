package supplychain.server.auth.domain;

import java.io.Serializable;
import java.time.Instant;

/**
 * Kept in the session between the password and the link: the user is NOT signed in yet.
 *
 * @param tokenHash hash of the token sent for this sign-in: the link works in this session only
 * @param failures  wrong tokens received so far
 */
public record PendingLogin(Long userId, String tokenHash, Instant sentAt, Instant expiresAt, int failures)
        implements Serializable {

    public PendingLogin withOneMoreFailure() {
        return new PendingLogin(userId, tokenHash, sentAt, expiresAt, failures + 1);
    }
}
