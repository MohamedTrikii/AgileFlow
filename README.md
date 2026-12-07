# AgileFlow

AgileFlow is an Agile project management application: product backlog (epic → feature → story → task), releases and sprints, Kanban board, dashboard.

## Repository layout
| Folder | Content |
|---|---|
| `backend/` | Spring Boot 3 API (Java 21, PostgreSQL, Flyway) |
| `frontend/` | Angular application (Angular Material, Tailwind) |
| `docs/` | Documentation and sprint notes |
| `scripts/github/` | GitHub Scrum setup and board helpers |
| `.github/` | Issue and PR templates, CODEOWNERS, CI |

## Branches
- `main` — protected, always deployable; every change arrives through a reviewed, squash-merged PR.
- `develop` — integration branch for release preparation.
- `feat/…`, `fix/…`, `chore/…`, `ci/…` — one branch per issue, e.g. `feat/US-05-project-crud`.

See [CONTRIBUTING.md](CONTRIBUTING.md) for commits, PRs and the Definition of Ready / Done.

## How to run
Setup instructions arrive with the backend, frontend and Docker Compose (TS-02, TS-03, TS-04).
