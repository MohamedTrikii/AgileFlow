# TS-06 — Edge layer: Spring Cloud Gateway (#16)

**Item:** Spring Cloud Gateway in front of the API: routing, token validation, CORS, rate limit.
**Owner:** Mohamed · **Sprint 1** · 5 pts · Epic E1 Platform foundation

## Scope
In: `gateway/` Spring Boot module (Spring Cloud Gateway, WebFlux), routes to the backend, JWT check at the edge, CORS for the frontend, per-client rate limit, `ApiError` answers for edge failures, Docker Compose and CI wiring.
Out: load balancing over several backend instances (Sprint 2, "load balancer"), role checks (each service keeps its own authorisation), distributed rate limit (Redis) — one gateway instance is enough for R1.

## Topology
```
browser ──► frontend (nginx :4200) ──/api──► gateway (:8080) ──► backend (:8080, internal only) ──► postgres (internal only)
ng serve ──────────────────────────────────► gateway (127.0.0.1:8080)
```
The backend no longer publishes a port: every API call goes through the gateway. The backend still validates the token itself (defence in depth).

## Routes
| Path | Target | Token |
|---|---|---|
| `POST /api/auth/login` | backend | public |
| `/api/**` | backend | required |
| `/swagger-ui.html`, `/swagger-ui/**`, `/v3/api-docs/**` | backend | public (`GET`) |
| `/actuator/health/**` | gateway itself | public |

## Behaviour (acceptance criteria → tests)
| # | Given / when | Then |
|---|---|---|
| 1 | `/api/**` with a valid token | Forwarded to the backend with its `Authorization` header; backend answer returned unchanged |
| 2 | `/api/**` without token, with an expired, tampered or foreign-issuer token | `401` `ApiError` from the gateway, the backend is not called |
| 3 | `POST /api/auth/login` without token | Forwarded |
| 4 | Swagger UI, API docs, gateway health without token | Reachable |
| 5 | CORS preflight from an allowed origin (`CORS_ALLOWED_ORIGINS`) | `200` with `Access-Control-Allow-Origin` = that origin |
| 6 | CORS preflight from another origin | `403` |
| 7 | More than `LOGIN_RATE_LIMIT` logins per minute from one client | `429` `ApiError` with `Retry-After` |
| 8 | More than `API_RATE_LIMIT` API calls per minute from one client | `429` `ApiError` with `Retry-After` |
| 9 | Unknown path with a valid token | `404` `ApiError` |
| 10 | Backend unreachable | `503` `ApiError` "The service is temporarily unavailable", no internal detail |

## Non-functional
- Same `JWT_SECRET` (≥ 32 bytes, start-up fails otherwise) and issuer `agileflow` as the backend.
- Client = the address the frontend's nginx puts in `X-Forwarded-For`, otherwise the TCP peer. The gateway port is published on `127.0.0.1` only, so nobody else can forge that header.
- CORS is owned by the gateway: the `Origin` header is not forwarded, so the backend never adds a second set of CORS headers.
- Defaults: `LOGIN_RATE_LIMIT=10`, `API_RATE_LIMIT=600` (per client, per minute).
