# US-15 — Sprints inside a release, with a capacity (#31)

**Story:** As a team lead, I want to create sprints inside a release with a capacity.
**Owner:** Mohamed (delegated by Amina) · **Sprint 2** · 3 pts · Epic E5 Sprint planning

## Scope
In: the `sprint` table under a release, creating sprints, the sprints of each release on the planning page.
Out: planning items in a sprint and its load (US-16), starting a sprint (US-17), closing it (US-18), editing or
deleting a sprint.

## Data — `sprint`
| Field | Rule |
|---|---|
| `name` | required, 3–80 characters, trimmed; unique in the project, case ignored (`409`) |
| `goal` | optional, at most 500 characters, trimmed; empty means none |
| `startDate`, `endDate` | required; `endDate` strictly after `startDate`; at most 4 weeks (28 days, both dates included) |
| — | inside the dates of its release (`400`) |
| — | the sprints of a project never overlap (`409`): a sprint ends before the next one starts |
| `capacity` | required, whole story points from 1 to 999; a decimal is refused, not rounded (`400`) |
| `state` | `PLANNED` when created; `ACTIVE` (US-17) and `CLOSED` (US-18) come later |

A sprint lasts at most one month in Scrum; four weeks keeps the length the same from one sprint to the next.

## API
| Call | Answer |
|---|---|
| `POST /api/projects/{projectId}/releases/{releaseId}/sprints` with `{ name, goal, startDate, endDate, capacity }` | `201` with the sprint |
| `GET /api/projects/{projectId}/planning` | each release now carries its `sprints[]`, by start date |

A sprint answers `{ id, releaseId, name, goal, startDate, endDate, capacity, state }`.

## Who may do what
| Action | Allowed |
|---|---|
| Create a sprint | the team lead of the project's team, or an administrator |
| See the sprints | every member of the project's team, or an administrator |

## Security
- The caller must see the project (`403`; `404` for an unknown project) and, to create a sprint, be its team's
  team lead or an administrator (`403`, nothing created). This is checked before the release is looked up, so
  a refusal tells nothing about the project's releases.
- The release is read from the planning of the project in the URL: a release of another project is a `404`.
- Only the fields above are read from the body; `state`, `releaseId` and `planningId` are not among them, so a
  sprint always starts `PLANNED` in the release of the URL. A value that cannot be read answers its field, never
  the value itself.
- The planning row is locked while a sprint is compared with the others, so two sprints created at the same time
  cannot overlap. The database keeps the names unique in the project, the dates and length, the capacity and
  the states, even for a direct SQL write; a sprint's planning is always its release's planning.

## Behaviour (acceptance criteria → tests)
| # | Given / when | Then |
|---|---|---|
| 1 | Team lead creates "Sprint 1", 2027-01-04 to 2027-01-15, capacity 30, in R1 (2027-01-04 to 2027-02-26) | `201`, state `PLANNED` |
| 2 | Name missing, 2 or 81 characters; goal of 501; a date missing; capacity missing, 0 or 1000 | `400` on that field |
| 3 | End on or before the start; 29 days long | `400` on `endDate` |
| 4 | Starting 2027-01-03 or ending 2027-02-27 in R1 | `400` on `startDate` / `endDate` |
| 5 | A second "sprint 1" in the project, even in another release | `409` on `name` |
| 6 | A sprint sharing even one day with another | `409` on `startDate`, naming the other sprint |
| 7 | The planning | each release lists its sprints by start date |
| 8 | A developer or the product owner creates a sprint | `403` |
| 9 | Outsider `403`; unknown project or release, or a release of another project | `404` |
| 10 | Planning page | each release shows its sprints with dates, capacity and state; *New sprint* on each release for the team lead only |
