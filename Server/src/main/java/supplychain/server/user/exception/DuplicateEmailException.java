package supplychain.server.user.exception;

import supplychain.server.user.domain.User;
import supplychain.server.user.domain.UserStatus;

/** The e-mail belongs to another account, active or not (EF-USR-06): answers 409. */
public class DuplicateEmailException extends RuntimeException {

    private final Long existingUserId;
    private final UserStatus existingStatus;

    public DuplicateEmailException(User existing) {
        super("This e-mail already belongs to an account.");
        this.existingUserId = existing.getId();
        this.existingStatus = existing.getStatus();
    }

    /** The other account was created at the same moment: the database refused this one. */
    public DuplicateEmailException(Throwable cause) {
        super("This e-mail already belongs to an account.", cause);
        this.existingUserId = null;
        this.existingStatus = null;
    }

    /** Null when unknown. */
    public Long getExistingUserId() {
        return existingUserId;
    }

    /** Null when unknown. */
    public UserStatus getExistingStatus() {
        return existingStatus;
    }
}
