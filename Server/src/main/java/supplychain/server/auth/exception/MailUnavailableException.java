package supplychain.server.auth.exception;

/** An e-mail could not be sent: answers 503. */
public class MailUnavailableException extends RuntimeException {

    public MailUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}
