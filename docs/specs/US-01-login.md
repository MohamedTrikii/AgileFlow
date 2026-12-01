# US-01 — Log in with email and password (#15)

**Story:** As a user, I want to log in with my email and password so that I get a JWT and access the app.
**Owner:** Mohamed · **Sprint 1** · 5 pts · Epic E2 Identity & access

## Scope
In: `POST /api/auth/login`, BCrypt password check, signed JWT, login page, token storage, token sent on API calls, logout, first administrator created from configuration.
Out (other issues): user administration (US-02), route guard and role-based menu (US-06), gateway validation and rate limit (TS-06).

## Data
`app_user`: `id`, `email` (unique, stored lower-case, ≤ 254), `password_hash` (BCrypt), `full_name` (≤ 120), `role` (`ADMIN` | `OPERATOR` | `FINANCE`), `active`, `created_at`, `updated_at`.
The first administrator is created at start-up from `ADMIN_EMAIL` / `ADMIN_PASSWORD` when the table is empty (no sign-up exists before US-02).

## Behaviour (acceptance criteria → tests)
| # | Given / when | Then |
|---|---|---|
| 1 | Active user, right email + password | `200` `{accessToken, tokenType: "Bearer", expiresIn, user{id, email, fullName, roles}}` |
| 2 | Email in another case (`Admin@X.io`) | Same as 1 (emails are case-insensitive) |
| 3 | Wrong password | `401` "Invalid email or password" |
| 4 | Unknown email | `401`, **same message** as 3 (no user enumeration) |
| 5 | Deactivated user, right password | `401`, same message |
| 6 | Missing / blank / malformed email or blank password | `400` with `fieldErrors` |
| 7 | Token content | Signed HS256; `sub` = user id, `email`, `roles` = [system role], `iss` = agileflow, `exp` = now + configured lifetime |
| 8 | Call to `/api/**` without token, with an expired or tampered token | `401` (`ApiError` JSON) |
| 9 | Call to `/api/**` with a valid token | Request served |
| 10 | Public endpoints | `/api/auth/login`, `/actuator/health`, Swagger UI and API docs stay reachable without token |
| 11 | Password storage | Only the BCrypt hash is stored; the password is never logged or returned |
| 12 | UI login | Valid credentials → redirected to the page asked for (or the dashboard), name shown in the header |
| 13 | UI errors | 401 → "Invalid email or password"; server unreachable → clear message; fields validated before sending |
| 14 | UI logout | Token removed, back to the login page; next API call has no token |
| 15 | UI expired session | A 401 from the API clears the session and opens the login page |

## Non-functional
- JWT secret from `JWT_SECRET` (≥ 32 bytes, start-up fails otherwise); lifetime `JWT_EXPIRATION` (default 1 h).
- Token kept in `sessionStorage` (cleared when the tab closes) and sent only to our API.
