package supplychain.server.auth.domain;

/** Allowed values of account_tokens.token_type */
public enum TokenType {
    ACTIVATION,
    PASSWORD_RESET,
    MFA_CODE
}
