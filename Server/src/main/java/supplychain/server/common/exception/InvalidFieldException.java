package supplychain.server.common.exception;

/** A field breaks a business rule that the annotations of the DTO cannot check: answers 400. */
public class InvalidFieldException extends RuntimeException {

    private final transient FieldProblem problem;

    public InvalidFieldException(String field, String message) {
        super(field + " " + message);
        this.problem = new FieldProblem(field, message);
    }

    public FieldProblem getProblem() {
        return problem;
    }
}
