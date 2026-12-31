package supplychain.server.common.exception;

/** One wrong field of a request, listed in the "errors" of the 400 answers. Never repeats the value sent. */
public record FieldProblem(String field, String message) {
}
