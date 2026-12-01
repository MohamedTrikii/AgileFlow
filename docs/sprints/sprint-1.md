# Sprint 1 — 2026-12-01 → 2026-12-07

**Sprint goal:** foundations, login + API gateway, users, teams & projects, backlog hierarchy.

Work reaches `develop` through reviewed PRs; `develop` is merged into `main` once, at the end of the sprint.

| Issue | Item | Owner | Status | PR |
|---|---|---|---|---|
| #10 | TS-01 Repository setup | Mohamed | In review | #54 |
| #11 | TS-02 Spring Boot skeleton | Amina | In review | #55 |
| #12 | TS-03 Angular skeleton | Molka | In review | #56 |
| #13 | TS-04 Docker Compose | Mohamed | In review | #57 |
| #14 | TS-05 GitHub Actions CI | Tasnime | In review | #58 |
| #15 | US-01 Login with email and password (JWT) | Mohamed | In review | #60 |
| #16 | TS-06 Edge layer: Spring Cloud Gateway | Mohamed | In review | see #16 |
| #25 | US-10 Hierarchy rules enforced | Mohamed | In review | see #25 |
| #17 | US-02 Users | Amina | To do | |
| #18 | US-03 Teams | Amina | To do | |
| #19 | US-04 Members & roles | Amina | To do | |
| #20 | US-05 Project CRUD | Molka | In progress | |
| #21 | US-06 Protected layout, role-based menu | Molka | To do | |
| #22 | US-07 Epics & features | Tasnime | To do | |
| #23 | US-08 User stories | Tasnime | To do | |
| #24 | US-09 Tasks | Molka | To do | |

## Ready for the team
- **Login (US-01):** `POST /api/auth/login` returns a JWT; the frontend stores it and sends it on every API call. US-02 adds user administration on top of `app_user`; US-06 adds the route guard and the role-based menu (roles are in the token's `roles` claim).
- **Gateway (TS-06):** every API call goes through the gateway on `:8080` (spec [TS-06-gateway.md](../specs/TS-06-gateway.md)). New endpoints under `/api/**` are routed and token-checked with no gateway change.
- **Hierarchy (US-10):** US-07, US-08 and US-09 call `HierarchyValidator.checkParent(type, parentType)` before saving a work item (spec [US-10-hierarchy.md](../specs/US-10-hierarchy.md)); a wrong parent already answers 400 on `parentId`.
