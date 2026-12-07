# US-03 — Teams (#18)

**Story:** As an administrator, I want to create a team so that a project can be given to it.
**Owner:** Amina (built) · Mohamed (visibility fix in TS-08, spec written afterwards, TS-09) · **Sprint 1** · 2 pts ·
Epic E3 Teams & projects

> Written in Sprint 3 from the issue, the code and its tests, so that every delivered story has a spec
> (TS-09, #83). It describes the behaviour as delivered, including the visibility rule fixed in TS-08 (#41).

## Scope
In: create a team, optionally with its project manager; list the teams; see one team; the *Teams* page.
Out: members and their roles (US-04); renaming or deleting a team.

## Data
| Field | Rule |
|---|---|
| `name` | required, at most 100 characters, trimmed, unique (any case) |
| `projectManagerId` | optional on creation: that user becomes the team's project manager (US-04 rules apply) |

## API
| Method and path | Result |
|---|---|
| `POST /api/teams` | `201`, the team with its members |
| `GET /api/teams` | `200`, the teams the caller may see |
| `GET /api/teams/{teamId}` | `200`, the team with its members and leadership, or `403` / `404` |

## Who may do what
| Action | Allowed |
|---|---|
| Create a team | an administrator |
| List teams | an administrator sees every team; another user sees only the teams they belong to |
| See a team and its members | an administrator, or a member of that team (the member list holds emails) |

## Behaviour (acceptance criteria → tests)
| # | Given / when | Then | Tests |
|---|---|---|---|
| 1 | A non-administrator creates a team | `403` | `TeamApiIntegrationTest.onlyAdminCanCreateTeamAndNameMustBeUnique` |
| 2 | Admin creates *Core* | `201`, the team | `TeamApiIntegrationTest.onlyAdminCanCreateTeamAndNameMustBeUnique` |
| 3 | A second team named *core* | `409`, field `name` | `TeamApiIntegrationTest.onlyAdminCanCreateTeamAndNameMustBeUnique`, `TeamServiceTest.createTeamRejectsDuplicateName` |
| 4 | Created with a project manager | that user is a member with the role `PROJECT_MANAGER` | `TeamServiceTest.createTeamWithInitialPmPersistsMember` |
| 5 | A user lists teams | only their own teams; an administrator gets all | `TeamApiIntegrationTest.aUserSeesOnlyTheTeamsTheyBelongTo` |
| 6 | A user outside team T opens T | `403` | `TeamApiIntegrationTest.teamDetailsAndMembersAreRefusedToUsersOutsideTheTeam` |
| 7 | *Teams* page | list and create form for an administrator; a user in no team is told they are in no team yet; error with retry | `teams-page.spec.ts` |
