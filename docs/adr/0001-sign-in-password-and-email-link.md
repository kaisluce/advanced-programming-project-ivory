# ADR 0001 – Sign-in: password, then a single-use link sent by e-mail

- **Status:** Proposed, to be validated by the team
- **Date:** 2026-12-11
- **Requirements:** EF-AUTH-01, 02, 03, 07, 09 · SEC-01, 02, 03, 08, 09, 10, 17, 20 · RG-ACC-01, RG-ACC-05 · EF-AUD-03, 05
- **Diagram:** [`docs/uml/sequence/seq0-sign-in.puml`](../uml/sequence/seq0-sign-in.puml)

## Context

The specification requires sign-in with a professional e-mail and a password (EF-AUTH-01), and lists a second factor received by e-mail as an extension (EF-AUTH-09). The team wants sign-in to end with a token received by e-mail.

A sign-in by e-mail link alone ("magic link") was ruled out: it removes the password, which breaks EF-AUTH-01, SEC-01 and two of the tests S2 makes mandatory (wrong password → 401, five wrong passwords → account locked).

The database (`prisma/migrations/0_init`) already holds what this needs:

| Table | Used for |
|-------|----------|
| `users` | `password_hash`, `status`, `failed_login_count`, `last_failed_login_at`, `locked_until`, `last_login_at` |
| `account_tokens` | type `MFA_CODE`; only the SHA-256 of the token is stored; single use (`used_at`); revocable (`revoked_at`); at most one live token per user and type (`uq_tokens_one_live`) |
| `spring_session`, `spring_session_attributes` | server sessions (Spring Session JDBC), which can be deleted per user |
| `app_settings` | lockout thresholds (`security.lockout.*`, `security.ip.*`), session timeouts (`session.*`) |
| `audit_events` | `LOGIN_SUCCESS`, `LOGIN_FAILURE`, `LOGOUT`, `ACCOUNT_LOCKED`, `MFA_FAILURE`, `RATE_LIMITED` |

## Decision

Every sign-in takes two steps, for every account:

1. **E-mail and password.** If they are right, the server e-mails a single-use link. The session is then in a "second factor pending" state: it is **not** authenticated yet.
2. **Link from the e-mail**, opened in the same browser. The frontend page sends the token to the API, which completes the sign-in.

### Endpoints

All under `/api/v1/auth`, JSON. Every `POST` needs the CSRF header (SEC-03).

| Request | Body | Success | Errors |
|---------|------|---------|--------|
| `GET /csrf` | – | 204, sets the `XSRF-TOKEN` cookie | – |
| `POST /login` | `{ "email", "password" }` | 202 `{ "expiresAt" }`: link sent | 400 invalid body · 401 · 429 + `Retry-After` · 503 e-mail not sent |
| `POST /mfa/resend` | – | 202 `{ "expiresAt" }` | 401 no pending sign-in · 429 + `Retry-After` · 503 |
| `POST /mfa` | `{ "token" }` | 200 current user | 400 · 401 |
| `GET /me` | – | 200 current user | 401 |
| `POST /logout` | – | 204 | – |

Current user: `{ id, email, firstName, lastName, role, siteId, regionId, supplierId }`. Never the password hash, the counters or a token.

Errors are ProblemDetail bodies (RFC 9457, SEC-08). Every 401 of this API has **the same body**, whatever the cause: unknown e-mail, wrong password, account `PENDING` or `INACTIVE`, locked account, bad token (EF-AUTH-07, SEC-09).

### Step 1 – e-mail and password

- Spring Security `AuthenticationManager` with a `DaoAuthenticationProvider` and a `UserDetailsService` that loads the user by e-mail, case-insensitive. For an unknown e-mail, `DaoAuthenticationProvider` still checks the password against a dummy hash, so the response time stays comparable (SEC-09).
- Password encoder (SEC-01): a `DelegatingPasswordEncoder` whose default is bcrypt with cost 12. The `{bcrypt}` prefix stored with each hash allows a later switch to Argon2id without resetting every password.
- Only an `ACTIVE` account whose `locked_until` is empty or past may sign in (RG-ACC-05).
- **Wrong password:** `failed_login_count + 1` and audit `LOGIN_FAILURE`. After `security.lockout.failures` (5) failures within `security.lockout.window.minutes` (15): `locked_until = now + security.lockout.duration.minutes` (15), audit `ACCOUNT_LOCKED`, SECURITY alert (EF-AUD-05).
- **Too many failures from one IP:** after `security.ip.failures` (20) within `security.ip.window.minutes` (15): 429 with `Retry-After`, audit `RATE_LIMITED` (SEC-10).
- **Right password:** reset `failed_login_count`; give the session a new id (`request.changeSessionId()`, against session fixation); store in the session only the user id and the expiry of the pending step; create and e-mail the token; answer 202.

### The e-mail token

- 32 random bytes from `SecureRandom` (256 bits; SEC-20 asks for at least 128), encoded in Base64url without padding: 43 characters.
- Stored as the SHA-256 hex of the token in `account_tokens.token_hash`, with `token_type = 'MFA_CODE'` and `expires_at = now + token.mfa.validity.minutes` (10). The token itself is never stored, logged or audited (EF-AUD-03).
- One live token per user: before inserting a new one (resend or new sign-in), set `revoked_at` on the previous one **in the same transaction**, otherwise `uq_tokens_one_live` rejects the insert.
- Link: `{APP_FRONTEND_URL}/login/verify#token=<token>`. The token sits in the fragment (after `#`), which browsers never send to a server, so it stays out of access logs, proxies and `Referer` headers (SEC-17). The page removes it from the address bar as soon as it reads it.
- The e-mail is sent during the request, through `NotificationPort`, and not through `notification_outbox`: the user is waiting, and the outbox must never hold a secret. If sending fails, revoke the token and answer 503; the user can try again.
- Resend: at most one e-mail per `token.mfa.resend.cooldown.seconds` (60) for a pending sign-in, otherwise 429 with `Retry-After`.

### Step 2 – the token

- The token is accepted only if its hash exists, its type is `MFA_CODE`, it is neither used, revoked nor expired, **and** it belongs to the user whose password step is pending in **this** session. A link opened in another browser is refused: it can only complete the sign-in it was sent for.
- **Success**, in one transaction: set `used_at` and `last_login_at`, audit `LOGIN_SUCCESS`. Then give the session a new id again and save the `SecurityContext` in the session. Spring Security does not save it on its own for a hand-written login endpoint: use `HttpSessionSecurityContextRepository.saveContext(...)`. Set the session idle timeout from `session.idle-timeout.minutes` (30) and store the absolute expiry, `session.absolute-timeout.hours` (8) after sign-in, as a session attribute checked on every request (EF-AUTH-03).
- **Failure:** 401 and audit `MFA_FAILURE`. After `token.mfa.max-attempts` (5) failures for the same pending sign-in, revoke the token and drop the pending state: the user starts again from step 1.

### Sessions and sign-out

- Spring Session JDBC (tables already created by `0_init`). Cookie `HttpOnly`, `Secure`, `SameSite=Strict` (SEC-02). The session principal name is the user's e-mail.
- Sign-out: invalidate the session and audit `LOGOUT`; reusing the old cookie gives 401 (EF-AUTH-02).
- Deactivating a user (EF-USR-04) deletes their sessions through `FindByIndexNameSessionRepository.findByPrincipalName(email)` (RG-ACC-05).
- The frontend keeps no token in `localStorage` or `sessionStorage`: the session cookie is all it has (SEC-17).

### Spring Security configuration

- Deny by default (RG-ACC-01). Open without a session: `GET /api/v1/auth/csrf`, `POST /api/v1/auth/login`, `POST /api/v1/auth/mfa`, `POST /api/v1/auth/mfa/resend`, `GET /actuator/health`. Everything else needs an authenticated session.
- CSRF: `CookieCsrfTokenRepository.withHttpOnlyFalse()`. The frontend reads the `XSRF-TOKEN` cookie and sends it back in the `X-XSRF-TOKEN` header. Because it sends the raw cookie value, set `CsrfTokenRequestAttributeHandler` as the request handler: the default XOR handler expects a masked value and answers 403. The `GET /csrf` endpoint only has to read the `CsrfToken` request attribute so that the cookie is written.
- No form login and no HTTP Basic. A request without a session gets a 401 ProblemDetail (custom `AuthenticationEntryPoint`), a forbidden one a 403 ProblemDetail (custom `AccessDeniedHandler`), never a redirect.

### Where the code goes

| Package | Content |
|---------|---------|
| `security.config` | `SecurityFilterChain`, `PasswordEncoder`, `AuthenticationManager`, entry point and access-denied handler |
| `security.authentication` | auth controller, authentication service, e-mail token service, `AccountToken` entity and repository, request and response records, `UserDetailsService` |
| `security.lockout` | failure counting, account lock, IP limit |
| `user` | `User` entity and `UserRepository`, which already exist (to move into `user.domain` and `user.repository`) |
| `common.notification` | `NotificationPort` and its e-mail adapter (`JavaMailSender`), as in the component diagram |
| `audit` | recording of the security events |

### Configuration

| Where | Values |
|-------|--------|
| `Server/.env` → `application.properties` | `MAIL_HOST`, `MAIL_PORT` (Mailpit in development), `MAIL_FROM`, `APP_FRONTEND_URL` (to build the link), `SESSION_COOKIE_SECURE` |
| `app_settings` (migration `add_mfa_token_settings`) | `token.mfa.validity.minutes` = 10, `token.mfa.max-attempts` = 5, `token.mfa.resend.cooldown.seconds` = 60 |

## Consequences

- Two factors for every account: EF-AUTH-09 is delivered, and every password requirement and test of the specification still applies.
- No secret is ever stored or logged in clear. The link works once, for ten minutes, in one browser.
- Nobody can sign in when the mail service is down. In development and for the demo, Mailpit runs in `docker compose` (inbox on <http://localhost:8025>).
- The link must be opened in the browser where the password was typed. A user who reads e-mail on a phone and signs in on a computer has to open the e-mail on the computer.
- Tests replace `NotificationPort` with a fake that keeps the last token sent, to complete the second step.

## Alternatives considered

- **E-mail link without a password:** rejected, see Context.
- **Six-digit code typed by the user:** works on any device, but a short code can be guessed, so it needs strict attempt limits. The team asked for a link. A code can be added later with the same table and flow.
- **Spring Security's built-in one-time-token login and multi-factor support:** less code, but built around server-rendered forms and redirects, and its default JDBC token store keeps the token in clear, against SEC-20. Explicit REST endpoints keep the flow readable and testable with MockMvc.

## Test scenarios

To be written by the team (CT-08: the code of the tests stays the team's).

| # | Scenario | Expected |
|---|----------|----------|
| 1 | Wrong password | 401, `LOGIN_FAILURE` audited, no token created |
| 2 | Unknown e-mail | Same status and body as #1, comparable response time |
| 3 | Right password on a `PENDING` or `INACTIVE` account | Same 401 as #1, no e-mail |
| 4 | Five wrong passwords in a row | Account locked 15 min, `ACCOUNT_LOCKED` audited; the right password then gives 401 |
| 5 | Right password | 202; one live `MFA_CODE` row whose hash is 64 hex characters; one e-mail sent; `GET /me` still 401 |
| 6 | Right token, same session | 200 with the current user; `used_at` set; `LOGIN_SUCCESS` audited; session id changed; `GET /me` → 200 |
| 7 | Same token a second time | 401 |
| 8 | Expired token | 401 |
| 9 | Valid token sent from another session | 401; the token still works in its own session |
| 10 | Five wrong tokens | Pending sign-in dropped, token revoked, `MFA_FAILURE` audited |
| 11 | Resend | Previous token revoked, the new one works; a second resend within 60 s → 429 with `Retry-After` |
| 12 | `POST` without the CSRF header | 403 |
| 13 | Sign-out, then reuse of the old cookie | 401 |
| 14 | Logs and `audit_events` after scenarios 1 to 11 | No password, token or link found |
| 15 | User deactivated while signed in | Their next request → 401 |
