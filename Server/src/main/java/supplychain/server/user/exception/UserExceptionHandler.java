package supplychain.server.user.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class UserExceptionHandler {

    /**
     * Tells which field is wrong and which account has the e-mail, so that the screen can offer to
     * reactivate it. Only administrators reach these routes: nothing is revealed to anyone else.
     */
    @ExceptionHandler(DuplicateEmailException.class)
    public ProblemDetail handleDuplicateEmail(DuplicateEmailException exception) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, exception.getMessage());
        problem.setProperty("field", "email");
        if (exception.getExistingUserId() != null) {
            problem.setProperty("existingUserId", exception.getExistingUserId());
            problem.setProperty("existingStatus", exception.getExistingStatus());
        }
        return problem;
    }
}
