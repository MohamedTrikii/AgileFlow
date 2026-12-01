# AgileFlow — gateway

Spring Cloud Gateway 4.3 (WebFlux) · Spring Boot 3.5 · Java 21. The single entry point of the API (spec: [docs/specs/TS-06-gateway.md](../docs/specs/TS-06-gateway.md)).

| Concern | Where |
|---|---|
| Routes `/api/**`, Swagger and API docs → backend | `application.yml` |
| JWT check (signature, expiry, issuer) — 401 `ApiError` | `security/SecurityConfig` |
| CORS for the frontend (`Origin` is not forwarded) | `config/GatewayConfig` |
| Rate limit per client (login and API) — 429 `ApiError` + `Retry-After` | `ratelimit/` |
| 404 / 503 as `ApiError`, no internal detail | `error/GatewayErrorAttributes` |

## Run locally (without Docker)
The gateway listens on 8080, so start the backend on another port first:
```bash
(cd ../backend && SERVER_PORT=8081 JWT_SECRET=... ./mvnw spring-boot:run)
JWT_SECRET=... ./mvnw spring-boot:run          # same secret as the backend
```
| Variable | Default |
|---|---|
| `BACKEND_URL` | `http://localhost:8081` |
| `JWT_SECRET` | none — required, ≥ 32 bytes, same as the backend |
| `CORS_ALLOWED_ORIGINS` | `http://localhost:4200` (comma-separated) |
| `LOGIN_RATE_LIMIT` / `API_RATE_LIMIT` | `10` / `600` calls per client per minute |
| `SERVER_PORT` | `8080` |

## Test
```bash
./mvnw verify   # unit tests + gateway tests against a stub backend (no Docker needed)
```
