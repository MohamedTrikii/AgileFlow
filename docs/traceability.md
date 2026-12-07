# Traceability — from requirement to delivery (TS-09, #83)

Each row follows one backlog item through the SDLC: its issue (the requirement), its spec (the acceptance
criteria, numbered), the automated tests that check them, the numbered commit that delivered it on `develop`,
and the release that shipped it. A spec's *Behaviour* table lists its criteria; the tests below are the classes
that cover them.

`scripts/quality/check-traceability.sh` runs in the CI and fails when:
- a story (`US-xx`) delivered by a `Task NN` commit on `develop` has no spec in `docs/specs/`;
- a spec in `docs/specs/` has no row here;
- a test file named here does not exist in the repository;
- a `Task NN` named here is not on `develop`.

Tech items (`TS-xx`) need a spec only when they change behaviour a user can see (TS-06 has one); their proof is
the CI itself.

## User stories
| Item | Issue | Spec | Backend tests | Frontend tests | Task | Release |
|---|---|---|---|---|---|---|
| US-01 Sign in with a JWT | #15 | [US-01](specs/US-01-login.md) | `AuthApiIntegrationTest`, `AuthServiceTest`, `JwtTokenIssuerTest`, `AdminBootstrapTest`, `SecurityIntegrationTest` | `login.spec.ts`, `auth.service.spec.ts`, `auth.interceptor.spec.ts` | 06 | v0.1.0 |
| US-02 User administration | #17 | [US-02](specs/US-02-user-admin.md) | `UserApiIntegrationTest`, `UserServiceTest`, `AppUserTest` | `users-page.spec.ts` | 10 | v0.1.0 |
| US-03 Teams | #18 | [US-03](specs/US-03-teams.md) | `TeamApiIntegrationTest`, `TeamServiceTest` | `teams-page.spec.ts` | 10 | v0.1.0 |
| US-04 Team members | #19 | [US-04](specs/US-04-team-members.md) | `TeamTest`, `TeamServiceTest`, `TeamApiIntegrationTest` | `team-members-page.spec.ts` | 10 | v0.1.0 |
| US-05 Projects | #20 | [US-05](specs/US-05-project.md) | `ProjectApiIntegrationTest`, `ProjectServiceTest`, `ProjectTest` | `project-form.spec.ts`, `project.service.spec.ts`, `project-detail.spec.ts` | 12 | v0.1.0 |
| US-06 Protected layout, role-based menu | #21 | [US-06](specs/US-06-protected-layout.md) | `SecurityIntegrationTest`, `TeamApiIntegrationTest` | `access.spec.ts`, `access.service.spec.ts`, `guards.spec.ts`, `shell.spec.ts` | 16 | v0.1.0 |
| US-07 Epics and features | #22 | [US-07](specs/US-07-epics-features.md) | `WorkItemTest`, `BacklogApiIntegrationTest` | `work-item-dialog.spec.ts` | 13 | v0.1.0 |
| US-08 User stories | #23 | [US-08](specs/US-08-user-stories.md) | `WorkItemTest`, `BacklogApiIntegrationTest` | `work-item-dialog.spec.ts` | 14 | v0.1.0 |
| US-09 Tasks | #24 | [US-09](specs/US-09-tasks.md) | `WorkItemTest`, `BacklogApiIntegrationTest` | `backlog-page.spec.ts`, `work-item-dialog.spec.ts` | 15 | v0.1.0 |
| US-10 Hierarchy rules | #25 | [US-10](specs/US-10-hierarchy.md) | `HierarchyValidatorTest`, `WorkItemTest`, `GlobalExceptionHandlerTest` | — | 08 | v0.1.0 |
| US-11 Ranked backlog | #26 | [US-11](specs/US-11-ranked-backlog.md) | `BacklogRankingTest`, `BacklogApiIntegrationTest` | `backlog-page.spec.ts`, `backlog.model.spec.ts` | 19 | v0.2.0 |
| US-13 Ready and back to New | #28 | [US-13](specs/US-13-ready.md) | `DefinitionOfReadyTest`, `WorkItemTest`, `BacklogApiIntegrationTest` | `backlog-page.spec.ts`, `work-item-dialog.spec.ts` | 20 | v0.2.0 |
| US-14 Releases | #30 | [US-14](specs/US-14-releases.md) | `ReleaseTest`, `ScheduleTest`, `PlanningApiIntegrationTest` | `release-dialog.spec.ts`, `planning-forms.spec.ts`, `project-detail.spec.ts` | 21 | v0.2.0 |
| US-15 Sprints with a capacity | #31 | [US-15](specs/US-15-sprints.md) | `SprintTest`, `ScheduleTest`, `PlanningApiIntegrationTest` | `sprint-dialog.spec.ts`, `planning-page.spec.ts` | 22 | v0.2.0 |
| US-16 Plan Ready items in a sprint | #32 | [US-16](specs/US-16-sprint-planning.md) | `WorkItemPlanningTest`, `SprintPlanningApiIntegrationTest` | `planning-page.spec.ts`, `planning.model.spec.ts` | 24 | v0.2.0 |
| US-17 Start a sprint | #33 | [US-17](specs/US-17-start-sprint.md) | `SprintTest`, `SprintPlanningApiIntegrationTest` | `sprint-page.spec.ts`, `planning.model.spec.ts` | 25 | v0.2.0 |
| US-18 Close a sprint | #34 | [US-18](specs/US-18-close-sprint.md) | `SprintTest`, `WorkItemPlanningTest`, `SprintPlanningApiIntegrationTest` | `sprint-page.spec.ts`, `planning-page.spec.ts` | 26 | v0.2.0 |
| US-19 Assignee and backup | #35 | [US-19](specs/US-19-assignment.md) | `WorkItemAssignmentTest`, `AssignmentApiIntegrationTest` | `assign-dialog.spec.ts`, `backlog-page.spec.ts`, `backlog.model.spec.ts` | 23 | v0.2.0 |
| US-20 Kanban board | #36 | [US-20](specs/US-20-board.md) | `BoardApiIntegrationTest` | `board-page.spec.ts`, `board.model.spec.ts` | 27 | v0.2.0 |
| US-21 Move my item on the board | #37 | [US-21](specs/US-21-move-cards.md) | `WorkItemBoardMoveTest`, `BoardApiIntegrationTest` | `board-page.spec.ts`, `board.model.spec.ts` | 28 | v0.2.0 |
| US-22 The product owner accepts a story | #38 | [US-22](specs/US-22-accept-story.md) | `WorkItemAcceptTest`, `BoardApiIntegrationTest` | `board-page.spec.ts` | 29 | v0.2.0 |
| US-23 Dashboard | #39 | [US-23](specs/US-23-dashboard.md) | `SprintIndicatorsTest`, `DashboardApiIntegrationTest` | `dashboard.model.spec.ts`, `project-dashboard-page.spec.ts` | 30 | v0.2.0 |

## Tech items
| Item | Issue | Spec | Proof | Task | Release |
|---|---|---|---|---|---|
| TS-01 Repository, templates, Scrum board | #10 | — | Templates in `.github/`, board helpers in `scripts/github/` | 01 | v0.1.0 |
| TS-02 Backend skeleton | #11 | — | `AgileFlowApplicationTests`, `GlobalExceptionHandlerTest` | 02 | v0.1.0 |
| TS-03 Frontend skeleton | #12 | — | `app.spec.ts`, `api.service.spec.ts` | 03 | v0.1.0 |
| TS-04 Docker Compose stack | #13 | — | CI job *Docker images build*, `docker compose config` | 04 | v0.1.0 |
| TS-05 GitHub Actions CI | #14 | — | `.github/workflows/ci.yml` on every PR | 05 | v0.1.0 |
| TS-06 API gateway | #16 | [TS-06](specs/TS-06-gateway.md) | `GatewayIntegrationTest`, `BackendDownIntegrationTest`, `FixedWindowRateLimiterTest`, `JwtPropertiesTest` | 07 | v0.1.0 |
| TS-08 End-to-end test, README, demo | #41 | [e2e checklist](e2e-checklist.md) | 50 / 50 checks on a fresh stack, run log in the checklist | 31 | v0.2.0 |
