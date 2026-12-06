# US-05 — Project CRUD (#20)

**Story:** As a project manager, I want to create and edit a project for my team so that its planning is ready.
**Owner:** Molka (draft) · Mohamed (finished) · **Sprint 1** · 3 pts · Epic E3 Teams & projects

## Scope
In: create, read, edit and delete a project; its link to one team; the planning created with it; the projects list (search + status filter), detail page and form; the dashboard counters.
Out: releases and sprints inside the planning (US-14, US-15); moving a project to another team.

## Data
| Field | Rule |
|---|---|
| `name` | required, 3–120 characters, trimmed |
| `key` | required, 2–10 letters or digits starting with a letter, stored in upper case, unique |
| `description` | optional, at most 2000 characters |
| `status` | `PLANNED` (default), `ACTIVE`, `ON_HOLD`, `COMPLETED`, `ARCHIVED` |
| `startDate`, `endDate` | optional; when both are set, `endDate ≥ startDate` |
| `teamId` | required on creation, the team must exist; fixed afterwards |
| `planningId` | created with the project, one planning per project |

## Who may do what
| Action | Allowed |
|---|---|
| Create a project for team T | an administrator, or the project manager of T |
| Edit or delete a project | an administrator, or the project manager of its team |
| List, see, count projects | an administrator sees all; another user sees the projects of the teams they belong to |

## Behaviour (acceptance criteria → tests)
| # | Given / when | Then |
|---|---|---|
| 1 | PM of team T creates a project for T with a valid body | `201`, `Location` header, status `PLANNED`, `planningId` set, `teamId = T` |
| 2 | Key `agf` | stored as `AGF` |
| 3 | Key already used (any case) | `409`, field `key` |
| 4 | End date before start date | `400`, field `endDate` |
| 5 | End date equal to start date | accepted (limit) |
| 6 | No `teamId`, or an unknown team | `400` on `teamId` / `404` |
| 7 | A member of T who is not its PM creates or edits | `403` |
| 8 | A user outside T reads a project of T | `403` |
| 9 | A user lists projects | only those of their teams; an admin sees all |
| 10 | Delete | `204`, the planning is deleted with it |
| 11 | Unknown project id | `404` |
