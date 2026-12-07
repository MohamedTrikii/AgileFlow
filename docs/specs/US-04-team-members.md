# US-04 — Team members with a project role (#19)

**Story:** As a project manager, I want to add members with a project role and assign the team lead and the
product owner.
**Owner:** Amina (built) · Mohamed (spec written afterwards, TS-09) · **Sprint 1** · 5 pts · Epic E3 Teams & projects

> Written in Sprint 3 from the issue, the code and its tests, so that every delivered story has a spec
> (TS-09, #83). It describes the behaviour as delivered.

## Scope
In: add a member with a project role, change a member's role, remove a member, list the members and the users
who can still be added; the caller's own project roles; the *Team members* page.
Out: creating teams (US-03); system roles (US-02).

## Project roles
| Role | Holders per team |
|---|---|
| `PROJECT_MANAGER` | at most one |
| `PRODUCT_OWNER` | at most one |
| `TEAM_LEAD` | at most one |
| `DEVELOPER` | any number |

A team shows which of the three leadership roles are still missing; it is complete when each has a holder.

## API
| Method and path | Result |
|---|---|
| `GET /api/teams/{teamId}/members` | `200`, the members with their roles |
| `GET /api/teams/{teamId}/available-users` | `200`, active users not yet in the team |
| `POST /api/teams/{teamId}/members` | `201`, `{ userId, projectRole }` |
| `PATCH /api/teams/{teamId}/members/{userId}/role` | `200`, `{ projectRole }` |
| `DELETE /api/teams/{teamId}/members/{userId}` | `204` |
| `GET /api/me/project-roles` | `200`, the caller's distinct project roles over all their teams, sorted |

## Who may do what
| Action | Allowed |
|---|---|
| Add, change the role of, remove a member; list the users who can be added | an administrator, or the project manager of that team |
| See the members | an administrator, or a member of that team |

## Behaviour (acceptance criteria → tests)
| # | Given / when | Then | Tests |
|---|---|---|---|
| 1 | The team's project manager adds a developer, then promotes them to team lead | `201`, then `200` | `TeamApiIntegrationTest.projectManagerAssignsRolesEnforcesUniquenessAndBlocksUnauthorizedUsers`, `TeamServiceTest.teamProjectManagerCanAddAndPromoteMembers` |
| 2 | A second project manager, product owner or team lead | `409`, field `projectRole` | `TeamTest.rejectsSecondProjectManagerProductOwnerOrTeamLead`, `TeamApiIntegrationTest.projectManagerAssignsRolesEnforcesUniquenessAndBlocksUnauthorizedUsers` |
| 3 | Several developers | accepted | `TeamTest.enforcesAtMostOnePmPoAndTeamLeadWhileAllowingMultipleDevelopers` |
| 4 | The same user twice | `409`, field `userId` | `TeamTest.rejectsAddingSameUserTwiceOrDeactivatedUser` |
| 5 | A deactivated user | `400`, field `userId` | `TeamTest.rejectsAddingSameUserTwiceOrDeactivatedUser` |
| 6 | Change a role, remove a member | the leadership shown as complete or missing follows | `TeamTest.changeRoleAndRemoveMemberUpdateLeadershipState` |
| 7 | Remove a user who is not a member | `404` | `TeamTest.removeUnknownMemberThrowsNotFound` |
| 8 | A member who is not the project manager, or an outsider, manages members | `403` | `TeamServiceTest.nonPmNonAdminCannotAddChangeOrRemoveMembers`, `TeamApiIntegrationTest.projectManagerAssignsRolesEnforcesUniquenessAndBlocksUnauthorizedUsers` |
| 9 | An outsider lists the members | `403` | `TeamApiIntegrationTest.teamDetailsAndMembersAreRefusedToUsersOutsideTheTeam` |
| 10 | My project roles; a user in no team; no token | distinct roles sorted; empty; `401` | `TeamApiIntegrationTest.myProjectRolesAreTheDistinctRolesOfAllMyTeamsSorted`, `…someoneInNoTeamHasNoProjectRole`, `…myProjectRolesNeedASignedInUser` |
| 11 | *Team members* page | leadership slots, add and remove for the project manager | `team-members-page.spec.ts` |
