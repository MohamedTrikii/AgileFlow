# US-22 — The product owner accepts a story in review (#38)

**Story:** As a product owner, I want to accept a story in review so that it becomes Done.
**Owner:** Mohamed (delegated by Tasnime) · **Sprint 2** · 3 pts · Epic E6 Kanban & tracking

## Scope
In: accepting a story of the active sprint (`IN_REVIEW` → `DONE`), the date it was done, the rule that a Done
item never changes again, the *Accept* button on the board.
Out: rejecting with a comment (the team moves the story back, US-21), the burndown itself (US-23).

## Rules
- Only a **user story** that is `IN_REVIEW`, in the project's **active** sprint, is accepted (`409` on `state`
  otherwise).
- All its tasks must be `DONE` (`409` on `state`, naming how many are still open): a story is finished when
  its work is.
- On accept the story is `DONE` and its `doneAt` is set. A task reaching `DONE` on the board (US-21) gets its
  `doneAt` too. The burndown (US-23) counts the points of the stories done each day.

### A Done item never changes
| Action on a `DONE` item | Answer |
|---|---|
| Edit it (US-08, US-09) | `409` on `state` |
| Assign it (US-19) | `409` on `state` |
| Move it on the board (US-21) | `409` on `state` (already) |
| Create a task under a Done story | `409` on `state` |
| Close its sprint (US-18) | it stays `DONE` in the sprint (already) |

## API
| Call | Answer |
|---|---|
| `POST /api/projects/{projectId}/board/items/{itemId}/accept` (no body) | `200` with the board (US-20) after the accept |

Each board card gains `openTasks` (a story's tasks not yet Done; `0` for a task) and `canAccept` (the caller
may accept it now: product owner or administrator, a story in review, no open task).

## Who may do what
| Action | Allowed |
|---|---|
| Accept a story | the product owner of the project's team, or an administrator |

## Security
- The caller must see the project (`403`; `404` for an unknown project). The story is read from the project in
  the URL (`404` otherwise) under a row lock. Who may accept is checked before the state (`403`, unchanged).
- The tasks are counted in the same transaction as the accept.

## Behaviour (acceptance criteria → tests)
| # | Given / when | Then |
|---|---|---|
| 1 | A story in review whose tasks are all Done; the product owner accepts | `200`, `DONE`, `doneAt` set; it shows in *Done* |
| 2 | An administrator accepts | `200` |
| 3 | A task still open | `409` on `state`, "1 task is not Done", unchanged |
| 4 | A story To do or In progress, a task, a Done story, a story of a planned sprint | `409` on `state` |
| 5 | Edit, assign a Done story; create a task under it | `409` on `state` |
| 6 | A task moved to Done on the board | `doneAt` set |
| 7 | The team lead, a developer (even the assignee) | `403`, unchanged |
| 8 | Outsider `403`; unknown item or item of another project `404` | |
| 9 | Board page | a story card says how many of its tasks are open; *Accept* on a story in review for the product owner once none is, with a confirmation; the board after the accept shows it in *Done* |
