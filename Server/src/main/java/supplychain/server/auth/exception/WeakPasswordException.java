package supplychain.server.auth.exception;

/** The chosen password breaks the password policy (EF-AUTH-06): answers 400 with the reason. */
public class WeakPasswordException extends RuntimeException {

    public WeakPasswordException(String message) {
        super(message);
    }
}
