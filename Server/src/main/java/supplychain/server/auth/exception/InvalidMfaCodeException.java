package supplychain.server.auth.exception;

/** Wrong, used or expired sign-in token, or no pending sign-in: answers 401. */
public class InvalidMfaCodeException extends RuntimeException {
}
