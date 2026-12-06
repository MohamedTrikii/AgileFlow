# US-14 — Releases in the project planning (#30)

**Story:** As a team lead, I want to create releases in the project planning.
**Owner:** Mohamed (delegated by Amina) · **Sprint 2** · 2 pts · Epic E5 Sprint planning

## Scope
In: the `project_release` table (RELEASE is an SQL keyword) under a project's planning, creating releases,
the planning page of a project listing its releases.
Out: sprints inside a release (US-15), editing or deleting a release (later, when a release can hold work).

## Data — `project_release`
| Field | Rule |
|---|---|
| `name` | required, 3–80 characters, trimmed; unique in the project, case ignored (`409`) |
| `startDate`, `endDate` | required, between 2000-01-01 and 2999-12-31; `endDate` strictly after `startDate` |
| — | inside the project's dates when the project has them |
| — | the releases of a project never overlap (`409`): a release ends before the next one starts |

## API
| Call | Answer |
|---|---|
| `GET /api/projects/{projectId}/planning` | `200 { projectId, projectKey, projectName, canManage, releases[] }`, releases by start date |
| `POST /api/projects/{projectId}/releases` with `{ name, startDate, endDate }` | `201` with the release |

## Who may do what
| Action | Allowed |
|---|---|
| Create a release | the team lead of the project's team, or an administrator |
| See the planning | every member of the project's team, or an administrator |

## Security
- The server decides who plans. The caller must see the project (`403`; `404` for an unknown project) and,
  to create a release, be its team's team lead or an administrator (`403`, nothing created).
- Authorization is checked before the release is compared with the others: a refusal does not reveal the
  names or dates of the existing releases.
- Only `name`, `startDate` and `endDate` are read from the body. The release goes to the planning of the
  project in the URL; an `id`, `planningId` or `projectId` in the body is ignored.
- Two releases created at the same time cannot both pass the checks: the service locks the planning row
  while it compares. The database's unique index on `(planning_id, lower(name))` and its `end_date >
  start_date` check hold even for a direct SQL write.
- Dates are limited to 2000–2999, so that no value outside PostgreSQL's range reaches the database.

## Behaviour (acceptance criteria → tests)
| # | Given / when | Then |
|---|---|---|
| 1 | Team lead creates "R1" from 2027-01-04 to 2027-02-26 | `201` |
| 2 | Name missing, 2 or 81 characters; a date missing | `400` on that field |
| 3 | End on or before the start | `400` on `endDate` |
| 4 | Project from 2027-01-01 to 2027-06-30, release starting 2026-12-20 or ending 2027-07-01 | `400` on `startDate` / `endDate` |
| 5 | A second "r1" in the same project; the same name in another project | `409` on `name`; `201` |
| 6 | A release overlapping an existing one, even by one day | `409` on `startDate`, naming the other release |
| 7 | The planning of a project | releases by start date; `canManage` true only for the team lead or an admin |
| 8 | A developer or the product owner creates a release | `403` |
| 9 | Someone outside the team reads the planning or creates a release | `403`; unknown project `404` |
| 10 | Planning page | linked from the project; *New release* for the team lead only; each release with its dates and length in weeks |
