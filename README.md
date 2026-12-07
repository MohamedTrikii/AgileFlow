# AgileFlow

AgileFlow is an Agile project management application: product backlog (epic → feature → story → task), releases and sprints, Kanban board, dashboard.

**Status:** release R1 (`v0.2.0`, Sprints 1–2): sign-in and administration, teams and projects, ranked backlog,
releases and sprints, sprint planning, Kanban board, acceptance by the product owner, dashboard with burndown.

## Repository layout
| Folder | Content |
|---|---|
| `backend/` | Spring Boot 3 API (Java 21, PostgreSQL, Flyway) |
| `gateway/` | Spring Cloud Gateway: single API entry point (routing, token check, CORS, rate limit) |
| `frontend/` | Angular application (Angular Material, Tailwind) |
| `docs/` | Documentation: sprint plans, specs per story, [engineering standards](docs/engineering-standards.md), [e2e checklist](docs/e2e-checklist.md), [demo script](docs/demo-script.md) |
| `scripts/github/` | GitHub Scrum setup and board helpers |
| `.github/` | Issue and PR templates, CODEOWNERS, CI |

## Branches
- `main` — protected; the initial commit, then **one commit per sprint**: `Sprint 1 — v0.1.0`, `Sprint 2 — v0.2.0`, … each tagged and released.
- `develop` — **one numbered commit per finished task**, in delivery order: `Task 01 — TS-01 …` to `Task 31 — TS-08 …`. Each message explains the task and lists its original step commits.
- `<ID>-<short-name>` — one branch per task (`TS-09-traceability`), started from `develop`, where its six step commits are made and reviewed through a PR, then deleted once integrated.

```
main     ● initial ── ● Sprint 1 — v0.1.0 ── ● Sprint 2 — v0.2.0
develop  ● initial ── ● Task 01 … ● Task 17 ── ● Task 18 … ● Task 31
```

## Screenshots
The main scenario of [docs/e2e-checklist.md](docs/e2e-checklist.md), on a fresh stack (run of 2026-12-08, 50 / 50 checks passed).

| Sprint planning | Board |
|---|---|
| ![Sprint planning: the story planned in Sprint 1, 5 of 20 points](docs/screenshots/04-sprint-planning.png) | ![Board of the active sprint, arrows on the developer's own cards](docs/screenshots/05-board.png) |
| **Product owner accepts the story** | **Dashboard** |
| ![The product owner accepts the story in review](docs/screenshots/06-board-accept.png) | ![Dashboard: 5 of 5 points, burndown to 0](docs/screenshots/07-dashboard.png) |

All screenshots: [docs/screenshots](docs/screenshots).

Team guide (FR): [docs/guide-branches-equipe.md](docs/guide-branches-equipe.md). See [CONTRIBUTING.md](CONTRIBUTING.md) for commits, PRs and the Definition of Ready / Done.

## Quick start
Requirements: Docker Desktop (or Docker Engine + Compose v2), running.

| | Windows | Linux / macOS / Git Bash |
|---|---|---|
| Start | `start.cmd` | `./start.sh` |
| Stop (keeps data) | `stop.cmd` | `./stop.sh` |

`start` creates `.env` from `.env.example` if it is missing, builds and starts the four services, waits until all of them are healthy (up to 5 minutes), then prints the URLs. Open http://localhost:4200 and sign in with `ADMIN_EMAIL` / `ADMIN_PASSWORD` from `.env`.

| Option | Effect |
|---|---|
| `start --no-build` | Start the existing images without rebuilding them (faster) |
| `start --db-port` | Also expose PostgreSQL on `127.0.0.1:5432` for psql, DBeaver, IntelliJ |
| `stop --reset` | ⚠️ Also delete the database volume, i.e. **all data** (asks you to type `yes`) |
| `--help` | Show the options of either script |

Before sharing the machine or the stack, change `POSTGRES_PASSWORD`, `JWT_SECRET` (`openssl rand -base64 48`) and `ADMIN_PASSWORD` in `.env`.

## Run with Docker
The commands the scripts wrap, for finer control.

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
