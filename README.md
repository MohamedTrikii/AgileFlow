# AgileFlow

AgileFlow is an Agile project management application: product backlog (epic → feature → story → task), releases and sprints, Kanban board, dashboard.

## Repository layout
| Folder | Content |
|---|---|
| `backend/` | Spring Boot 3 API (Java 21, PostgreSQL, Flyway) |
| `gateway/` | Spring Cloud Gateway: single API entry point (routing, token check, CORS, rate limit) |
| `frontend/` | Angular application (Angular Material, Tailwind) |
| `docs/` | Documentation and sprint notes |
| `scripts/github/` | GitHub Scrum setup and board helpers |
| `.github/` | Issue and PR templates, CODEOWNERS, CI |

## Branches
- `main` — protected; holds the initial commit, then one merge from `develop` at the end of each sprint (Sprint 1, Sprint 2, …).
- `develop` — integration branch: only the **member branches** are merged here, through one reviewed PR per member.
- `mohamed`, `amina`, … — one branch per team member, created from `develop`; it collects that member's issue branches.
- `feat/…`, `fix/…`, `chore/…`, `ci/…` — one branch per issue, created from the member's branch and merged back into it by PR, e.g. `feat/US-05-project-crud` → `mohamed`.

See [CONTRIBUTING.md](CONTRIBUTING.md) for commits, PRs and the Definition of Ready / Done.

## Run with Docker
Requirements: Docker Desktop (or Docker Engine + Compose v2).

```bash
cp .env.example .env            # then change POSTGRES_PASSWORD
docker compose up -d --build    # build and start postgres, backend, gateway, frontend
docker compose ps               # all four should be "healthy"
```

| Action | Command |
|---|---|
| Start (no rebuild) | `docker compose up -d` |
| Stop (keeps data) | `docker compose down` |
| Logs | `docker compose logs -f backend` (or `gateway`, `frontend`, `postgres`) |
| Rebuild one service | `docker compose up -d --build backend` |
| Open psql | `docker compose exec postgres psql -U agileflow -d agileflow` |
| Expose the DB on 127.0.0.1:5432 | `docker compose -f docker-compose.yml -f docker-compose.db-port.yml up -d` |
| **Reset the database** | `docker compose down -v` — ⚠️ deletes the `postgres-data` volume, i.e. **all data** |

| URL | What |
|---|---|
| http://localhost:4200 | Frontend (nginx; `/api` is proxied to the gateway) |
| http://localhost:8080/api | API through the gateway (127.0.0.1 only) |
| http://localhost:8080/swagger-ui.html | Swagger UI (through the gateway) |
| http://localhost:8080/actuator/health | Gateway health |
| `backend:8080` | Backend, internal network only: `docker compose exec backend wget -qO- localhost:8080/actuator/health` |
| `postgres:5432` | Database, internal network only (no published port) |

Environment variables are documented in [.env.example](.env.example).
