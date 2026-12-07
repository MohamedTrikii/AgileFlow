# US-16 — Plan Ready items in a sprint, load against capacity (#32)

**Story:** As a team lead, I want to plan Ready items in a sprint and remove them, seeing load against capacity.
**Owner:** Mohamed (delegated by Amina) · **Sprint 2** · 5 pts · Epic E5 Sprint planning

## Scope
In: putting a Ready user story in a planned sprint and taking it out, its tasks following it, the load of each
sprint, the sprint planning screen (Ready stories ↔ sprint) with its load bar.
Out: starting the sprint and the capacity check (US-17), closing it (US-18), changing a sprint once started.

## Life cycle (from US-13)
| Transition | From → to | Who |
|---|---|---|
| Plan | story `READY` → `TO_DO`, in the sprint; each of its tasks `NEW` → `TO_DO`, in the same sprint | team lead |
| Unplan | story `TO_DO` → `READY`, out of the sprint; each of its tasks `TO_DO` → `NEW`, out of it | team lead |

- Only a user story is planned; its tasks follow it, and a task added later to a planned story joins its sprint
  in `TO_DO`. An epic, a feature or a task on its own → `409` on `state`.
- Only a `READY` story is planned (`409` on `state`); only a story of this sprint is unplanned (`409`).
- Items are planned in and removed from a `PLANNED` sprint only (`409` on `state`): once started, the sprint's
  content is what the team committed to.
- A story in a sprint stays meeting the Definition of Ready (US-13 already keeps it).

## Load
The **load** of a sprint is the sum of the story points of its user stories. Planning beyond the capacity is
allowed, so the team lead can see the gap; starting such a sprint is refused (US-17).

## Data — `work_item.sprint_id` (V14)
| Rule |
|---|
| An item is in a sprint exactly when its state is past `READY` (`TO_DO` to `DONE`) |
| The sprint is of the item's project (checked by the server) |

## API
| Call | Answer |
|---|---|
| `GET /api/projects/{projectId}/sprints/{sprintId}` | `200` `{ projectId, projectKey, projectName, canManage, sprint, stories[], candidates[] }`: the sprint with its `load`, its stories by backlog order, the Ready stories that may be planned, by backlog order |
| `POST /api/projects/{projectId}/sprints/{sprintId}/items` with `{ workItemId }` | `200` with the same view |
| `DELETE /api/projects/{projectId}/sprints/{sprintId}/items/{workItemId}` | `200` with the same view |
| `GET /api/projects/{projectId}/planning` | each sprint now carries its `load` |

## Who may do what
| Action | Allowed |
|---|---|
| Plan and unplan | the team lead of the project's team, or an administrator |
| See a sprint and its load | every member of the team |

## Security
- The caller must see the project (`403`; `404` for an unknown project) and, to plan, be its team's team lead or
  an administrator (`403`, nothing changed). This is checked before the sprint and the item are looked up.
- The sprint and the item are read from the project in the URL (`404` otherwise): an item of another project is
  never planned here.
- Only `workItemId` is read from the body. The state always changes through the transition, never from the body.
- The planning row is locked while a sprint's content changes, so two plans of the same story cannot both pass.
  The database keeps the sprint and the state in step (V14), even for a direct SQL write.

## Behaviour (acceptance criteria → tests)
| # | Given / when | Then |
|---|---|---|
| 1 | Team lead plans a Ready 5-point story with 2 tasks in Sprint 1 (capacity 30) | `200`; story and tasks `TO_DO`; load 5 |
| 2 | Plan a New story, an epic, a feature or a task | `409` on `state` |
| 3 | Plan a story that is already in a sprint | `409` on `state` |
| 4 | Unplan the story | `200`; story `READY`, tasks `NEW`, out of the sprint; load 0 |
| 5 | Unplan a story of another sprint, or not planned | `409` |
| 6 | Plan beyond the capacity (31 points in 30) | `200`; load 31 shown over capacity |
| 7 | A task created under a planned story | `TO_DO`, in the story's sprint |
| 8 | Plan in or unplan from an `ACTIVE` or `CLOSED` sprint | `409` on `state` |
| 9 | A developer or the product owner plans | `403`, nothing changed |
| 10 | Outsider `403`; unknown sprint, a sprint or item of another project | `404` |
| 11 | Sprint planning screen | Ready stories on the left, the sprint's stories on the right, moved by buttons or drag and drop for the team lead; a load bar Σ points / capacity, red above the capacity; the planning page shows each sprint's load and opens this screen |
