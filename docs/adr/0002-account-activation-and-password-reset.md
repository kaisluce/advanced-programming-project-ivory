# ADR 0002 – Account activation and password reset

- **Status:** Proposed, to be validated by the team
- **Date:** 2026-12-26
- **Requirements:** EF-AUTH-04, 05, 06 · EF-AUD-06 · SEC-01, 17, 20 · RG-ACC-03, RG-ACC-05

## Decision

Both links reuse the tokens of [ADR 0001](0001-sign-in-password-and-email-link.md): 32 random bytes, only the SHA-256 stored in `account_tokens`, single use, token after the `#` of the link.

| | Activation | Reset |
|---|---|---|
| Triggered by | `POST /api/users` (or `POST /api/users/{id}/activation-link` to send it again) | `POST /api/users/{id}/password-reset` |
| Account must be | `PENDING` | `ACTIVE`, otherwise 409 |
| Validity | `token.activation.validity.hours` (72) | `token.reset.validity.hours` (24) |
| Page | `/activate` | `/reset-password` |
| Completed by | `POST /api/v1/auth/activate` | `POST /api/v1/auth/reset-password` |
| Audit | `ACCOUNT_ACTIVATED` | `PASSWORD_RESET_REQUESTED`, then `PASSWORD_CHANGED` |

- A reset erases the password, ends the sessions and revokes the other links **before** the e-mail is sent. If the e-mail fails (503), the administrator asks again.
- If the activation e-mail fails, the account is kept and the answer holds `activationEmailSent: false`.
- After choosing a password, the user signs in the usual way: the link alone never opens a session.
- Password policy: 12 to 128 characters, not in `common-passwords.txt`. It is checked before the token, so a refused password does not use up the link.
- **Password hash:** bcrypt reads 72 bytes at most, less than 128 characters. New passwords go through SHA-256, then bcrypt with cost 12, stored with the prefix `{bcrypt-sha256}`. The `{bcrypt}` hashes still work.
- **Refused actions:** each 403 of a signed-in user is audited as `ACCESS_DENIED`; the third within 10 minutes raises a SECURITY alert. A missing CSRF token is not counted.

## Alternatives considered

- **Argon2id:** no length limit, but needs one more library, and checking the existing bcrypt hashes would take a different time than the dummy hash used for unknown e-mails (SEC-09).
- **Refusing passwords over 72 bytes:** contradicts EF-AUTH-06.
