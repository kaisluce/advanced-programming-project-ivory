# API documentation

**[Open the documentation in Swagger UI](https://petstore.swagger.io/?url=https://raw.githubusercontent.com/kaisluce/advanced-programming-project-ivory/main/docs/openapi/openapi.yaml)**: parameters, bodies, answers and errors of every route.

GitHub shows [`openapi.yaml`](openapi.yaml) as plain code. The link above opens the version of the `main` branch in the public Swagger UI. It is for reading only: "Try it out" does not reach our server.

## Authentication

| Method | Route | Access | Purpose |
|--------|-------|--------|---------|
| `GET` | `/api/v1/auth/csrf` | Public | Get the CSRF cookie |
| `POST` | `/api/v1/auth/login` | Public | Step 1: check the password, send the sign-in link |
| `POST` | `/api/v1/auth/mfa/resend` | Pending sign-in | Send a new sign-in link |
| `POST` | `/api/v1/auth/mfa` | Pending sign-in | Step 2: complete the sign-in with the token of the link |
| `POST` | `/api/v1/auth/activate` | Public, with the token of the link | Choose the first password of a new account |
| `POST` | `/api/v1/auth/reset-password` | Public, with the token of the link | Choose a new password after a reset |
| `POST` | `/api/v1/auth/password` | Signed in | Change one's own password |
| `GET` | `/api/v1/auth/me` | Signed in | Get the signed-in user |
| `POST` | `/api/v1/auth/logout` | Signed in | Sign out |

## Users

| Method | Route | Access | Purpose |
|--------|-------|--------|---------|
| `GET` | `/api/users` | `ADMIN` | Search the users |
| `POST` | `/api/users` | `ADMIN` | Create a user and send the activation link |
| `GET` | `/api/users/{id}` | `ADMIN` | Get a user |
| `PUT` | `/api/users/{id}` | `ADMIN` | Update a user |
| `POST` | `/api/users/{id}/deactivate` | `ADMIN` | Deactivate a user |
| `POST` | `/api/users/{id}/reactivate` | `ADMIN` | Reactivate a user |
| `POST` | `/api/users/{id}/activation-link` | `ADMIN` | Send the activation link again |
| `POST` | `/api/users/{id}/password-reset` | `ADMIN` | Reset the password and send a link to choose another |

Every `POST` and `PUT` carries the value of the `XSRF-TOKEN` cookie in the `X-XSRF-TOKEN` header.

When a route changes, update `openapi.yaml` and these tables in the same pull request.
