# Sprint 1 — 2026-12-01 → 2026-12-07

**Sprint goal:** foundations, login + API gateway, users, teams & projects, backlog hierarchy.
**Result:** goal reached. 16 / 16 items Done, 57 / 57 points. Released as **v0.1.0**.

Each finished task is merged into its member branch with its name and number, then reaches `develop` through a
PR. `develop` reaches `main` through `release/sprint-1` (see [CONTRIBUTING](../../CONTRIBUTING.md#release-at-the-end-of-a-sprint)).
From 2026-12-06 the team delegated the remaining items to Mohamed.

| Issue | Item | Points | Planned owner | Delivered by | Status | PR |
|---|---|---|---|---|---|---|
| #10 | TS-01 Repository setup | 2 | Mohamed | Mohamed | Done | #63 |
| #11 | TS-02 Spring Boot skeleton | 3 | Amina | Mohamed | Done | #63 |
| #12 | TS-03 Angular skeleton | 3 | Molka | Mohamed | Done | #63 |
| #13 | TS-04 Docker Compose | 3 | Mohamed | Mohamed | Done | #63 |
| #14 | TS-05 GitHub Actions CI | 2 | Tasnime | Mohamed | Done | #63 |
| #15 | US-01 Login with email and password (JWT) | 5 | Mohamed | Mohamed | Done | #63 |
| #16 | TS-06 Edge layer: Spring Cloud Gateway | 5 | Mohamed | Mohamed | Done | #63 |
| #25 | US-10 Hierarchy rules enforced | 3 | Mohamed | Mohamed | Done | #63 |
| #17 | US-02 Users | 5 | Amina | Amina | Done | #65 |
| #18 | US-03 Teams | 2 | Amina | Amina | Done | #65 |
| #19 | US-04 Members & roles | 5 | Amina | Amina | Done | #65 |
| #20 | US-05 Project CRUD | 3 | Molka | Mohamed | Done | #66 |
| #22 | US-07 Epics & features | 5 | Tasnime | Mohamed | Done | #67 |
| #23 | US-08 User stories | 5 | Tasnime | Mohamed | Done | #68 |
| #24 | US-09 Tasks | 3 | Molka | Mohamed | Done | #69 |
| #21 | US-06 Protected layout, role-based menu | 3 | Molka | Mohamed | Done | #70 |

## Sprint review
- **Demo path:** sign in → Teams (admin) → create a team, add a PM, a PO and developers → Projects → create a
  project for the team → Backlog → epic → feature → user story (points, criteria) → tasks (remaining hours,
  added by a developer).
- **Access:** the menu and the routes follow the system role and the project role (US-06). Every rule is checked
  again on the server.
- **Quality:** every PR passed the full CI: backend on PostgreSQL (Testcontainers, 180 tests at #70), gateway,
  frontend (lint, unit tests, build) and Docker images. Each story shipped as six step commits.
- **Not done:** nothing. Sprint 2 starts from a backlog where tasks already exist, ready for planning (US-16) and
  the board (US-20).

## Retrospective
### What went well
- Writing the spec first (step 1) settled the rules before the code: who may do what, limits, error fields.
- Running CI on PostgreSQL caught two mapping bugs that tests without a database would have missed
  (`story_points` SMALLINT, project search).

### What to improve
- Local runs depend on Docker and enough memory: the integration tests only run on CI.
- Some styles are duplicated across feature pages (`.panel`, `.banner.error` in teams, users, team members).

### Actions
- [ ] Move the remaining duplicated panel and banner styles to `styles.scss` (tech debt, Sprint 2).
- [ ] Add a `docker compose` profile for the integration tests so they can run locally (Sprint 2, TS-08).

## Ready for Sprint 2
- **Login (US-01) and access (US-06):** `AccessService` and the rules in `core/auth/access.ts`. A new page
  gets its menu item and its guard from one rule.
- **Gateway (TS-06):** new endpoints under `/api/**` are routed and token-checked with no gateway change.
- **Backlog (US-07 to US-10):** `WorkItem` is the base for states (US-13), sprint planning (US-16) and the
  board (US-20). A task's `remainingHours` feeds the burndown (US-23).
