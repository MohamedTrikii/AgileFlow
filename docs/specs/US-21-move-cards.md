# US-21 — Move my item forward or back on the board (#37)

**Story:** As an assignee or backup, I want to move my item forward or back on the board.
**Owner:** Mohamed (delegated by Molka) · **Sprint 2** · 5 pts · Epic E6 Kanban & tracking

## Scope
In: moving a story or a task of the active sprint one column forward or back, by drag and drop or with the
card's buttons; a task's last step to Done.
Out: accepting a story (`IN_REVIEW` → `DONE`, the product owner, US-22), the burndown (US-23).

## Moves
| From | Forward | Back |
|---|---|---|
| `TO_DO` | `IN_PROGRESS` | — |
| `IN_PROGRESS` | `IN_REVIEW` | `TO_DO` |
| `IN_REVIEW` | task: `DONE`; story: — (the product owner accepts it, US-22) | `IN_PROGRESS` |
| `DONE` | — | — (Done never changes) |

- One column at a time: To do → In review in one move is refused.
- Only an item of the project's **active** sprint moves (`409` on `state` otherwise: a planned sprint has not
  started, a closed one never changes).
- A task is Done when its own work is finished; the product owner accepts the story (US-22) once all its tasks
  are Done.
- The request names the state the card had on the caller's board (`from`). If the item has moved since (by
  the backup, in another tab), the move is refused with `409` on `state` and the board shows the item where it
  now is: a stale board never moves an item twice.

## API
| Call | Answer |
|---|---|
| `POST /api/projects/{projectId}/board/items/{itemId}/forward` `{ from }` | `200` with the board (US-20) after the move |
| `POST /api/projects/{projectId}/board/items/{itemId}/back` `{ from }` | `200` with the board after the move |

- `from` missing → `400` on `from`.
- A move the table does not allow, an item out of the active sprint, or `from` not the item's state → `409`
  on `state`.

## Who may do what
| Action | Allowed |
|---|---|
| Move an item | its assignee or its backup only (not the team lead, the product owner nor an administrator) |

`canMove` on each card (US-20) tells the board which cards the caller may drag.

## Security
- The caller must see the project (`403`; `404` for an unknown project). The item is read from the project in
  the URL (`404` otherwise). Who may move it is checked before its state (`403`, nothing changed).
- The item's row is locked while it moves, so two moves of the same item run one after the other and the
  second one is compared with the state the first one left.

## Behaviour (acceptance criteria → tests)
| # | Given / when | Then |
|---|---|---|
| 1 | The assignee moves a story To do → In progress → In review, then back to In progress | `200` each time; the board shows it in its new column |
| 2 | The backup moves it | `200` |
| 3 | The assignee moves a task In review → Done | `200`, `DONE` |
| 4 | Forward a story In review; back from To do; any move of a Done item | `409` on `state`, unchanged |
| 5 | `from` is not the item's state (stale board) | `409` on `state`, unchanged |
| 6 | An item of a planned sprint, or out of any sprint | `409` on `state` |
| 7 | The team lead, the product owner, an administrator, another developer | `403`, unchanged |
| 8 | Outsider `403`; unknown item or an item of another project `404`; no `from` `400` | |
| 9 | Board page | the caller's cards can be dragged to the next or the previous column, or moved with their arrow buttons; other columns refuse the drop; after a move the board shows the server's answer; a refused move says why and shows the board as the server has it |
