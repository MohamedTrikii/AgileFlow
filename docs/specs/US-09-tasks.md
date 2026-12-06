# US-09 — Tasks (#24)

**Story:** As a team member, I want to split a user story into tasks with remaining hours.
**Owner:** Mohamed · **Sprint 1** · 3 pts · Epic E4 Product backlog

## Scope
In: creating and editing tasks under a user story with their remaining hours, tasks shown under their story in the backlog.
Out: assignee and backup (US-19), moving a task on the board (US-21), burndown from the remaining hours (US-23).

## Data — added to `work_item`
| Field | Rule |
|---|---|
| `remainingHours` | required for a task, between 0 and 999.5, in steps of 0.5 hour; refused on every other type |

## Who may do what
| Action | Allowed |
|---|---|
| Create or edit a task | any member of the project's team, or an administrator (the team splits its own work) |
| Epics, features, user stories | unchanged: the product owner or an administrator (US-07) |

## Behaviour (acceptance criteria → tests)
| # | Given / when | Then |
|---|---|---|
| 1 | A developer of the team creates a task under a story with 6 hours | `201`, state `NEW` |
| 2 | Task under a feature, an epic or without parent | `400` on `parentId` (US-10) |
| 3 | Remaining hours 0 and 999.5 | accepted (limits) |
| 4 | Remaining hours −1, 1000, 2.25, or missing | `400` on `remainingHours` |
| 5 | Remaining hours on a story | `400` on `remainingHours` |
| 6 | The developer edits the remaining hours | `200` |
| 7 | The developer creates an epic, a feature or a story | `403` (unchanged) |
| 8 | A user outside the team creates a task | `403` |
| 9 | Backlog page | tasks under their story with their hours; *+ Task* for every member |
