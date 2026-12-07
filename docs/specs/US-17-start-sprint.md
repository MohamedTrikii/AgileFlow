# US-17 — Start a sprint: load ≤ capacity, one active sprint (#33)

**Story:** As a team lead, I want to start a sprint only if its load ≤ capacity and no other sprint is active.
**Owner:** Mohamed · **Sprint 2** · 5 pts · Epic E5 Sprint planning

## Scope
In: the start of a sprint (`PLANNED` → `ACTIVE`) and the checks before it, the *Start sprint* action on the
sprint screen with its error messages.
Out: the board of the active sprint (US-20), closing it (US-18).

## Rules (checked in this order)
| # | Rule | Refused with |
|---|---|---|
| 1 | The sprint is `PLANNED` | `409` on `state` |
| 2 | No other sprint of the project is `ACTIVE` | `409` on `state`, naming the active sprint |
| 3 | At least one story is planned in it | `409` on `load` |
| 4 | Its load is at most its capacity (equal is fine) | `409` on `load`, with the load, the capacity and the gap |

Once started, the sprint's content no longer changes (US-16) and its stories move on the board (US-21).
The sprint's dates are not compared with today: a team may start a day late or early.

## API
| Call | Answer |
|---|---|
| `POST /api/projects/{projectId}/sprints/{sprintId}/start` (no body) | `200` with the sprint's plan (US-16), the sprint now `ACTIVE` |

## Who may do what
| Action | Allowed |
|---|---|
| Start a sprint | the team lead of the project's team, or an administrator |

## Security
- The caller must see the project (`403`; `404` for an unknown project) and be its team's team lead or an
  administrator (`403`, nothing changed), checked before the sprint is looked up. The sprint is read from the
  project in the URL (`404` otherwise).
- The planning row is locked while the sprint starts, so two sprints started at the same time cannot both
  become active; the database also keeps at most one `ACTIVE` sprint per project (V15).

## Behaviour (acceptance criteria → tests)
| # | Given / when | Then |
|---|---|---|
| 1 | Sprint 1 (capacity 30) holding 21 points | `200`, `ACTIVE` |
| 2 | Load equal to the capacity (30 / 30) | `200`, `ACTIVE` (limit) |
| 3 | Load 36, capacity 30 | `409` on `load`: "36 points planned for a capacity of 30: take 6 points out" |
| 4 | Sprint 2 while Sprint 1 is active | `409` on `state`, naming Sprint 1 |
| 5 | An empty sprint | `409` on `load` |
| 6 | An active or closed sprint | `409` on `state` |
| 7 | A developer or the product owner | `403`, still `PLANNED` |
| 8 | Outsider `403`; unknown sprint or a sprint of another project | `404` |
| 9 | Sprint screen | *Start sprint* for the team lead on a planned sprint, after a confirmation; a refusal shows its reason; once started, the state reads *Active* and the lists no longer change |
