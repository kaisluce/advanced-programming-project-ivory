package supplychain.server.auth.exception;

/** Answers 400 and not 401: the user is still signed in. */
public class WrongCurrentPasswordException extends RuntimeException {

    public WrongCurrentPasswordException() {
        super("The current password is wrong.");
    }
}
