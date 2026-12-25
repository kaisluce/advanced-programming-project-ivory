package supplychain.server.audit.domain;

/** Values of audit_events.action recorded so far: security events, then business events. */
public enum AuditAction {
    LOGIN_SUCCESS,
    LOGIN_FAILURE,
    LOGOUT,
    ACCOUNT_LOCKED,
    RATE_LIMITED,
    MFA_FAILURE,
    ACCOUNT_ACTIVATED,
    PASSWORD_RESET_REQUESTED,
    PASSWORD_CHANGED,
    ACCESS_DENIED,

    USER_CREATED,
    USER_MODIFIED,
    ROLE_CHANGED,
    USER_DEACTIVATED,
    USER_REACTIVATED
}
