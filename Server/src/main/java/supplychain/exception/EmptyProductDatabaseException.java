package supplychain.exception;

public class EmptyProductDatabaseException extends RuntimeException {
    public EmptyProductDatabaseException(String message) {
        super(message);
    }

    public EmptyProductDatabaseException(String message, Throwable cause) {
        super(message, cause);
    }
}
