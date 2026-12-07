# US-20 — Kanban board of the active sprint (#36)

**Story:** As a team member, I want a Kanban board of the active sprint.
**Owner:** Mohamed (delegated by Molka) · **Sprint 2** · 5 pts · Epic E6 Kanban & tracking

## Scope
In: the board of the project's active sprint, its four columns and its cards, reloading it.
Out: moving cards (US-21), accepting a story (US-22), the burndown (US-23).

## Board
| Column | Items in state |
|---|---|
| To do | `TO_DO` |
| In progress | `IN_PROGRESS` |
| In review | `IN_REVIEW` |
| Done | `DONE` |

- The cards are the user stories and tasks of the active sprint, in backlog order (a task right after its story).
- A card shows its type, its title, its story points (story) or remaining hours (task), its assignee (initials,
  or *Unassigned*) and, for a task, the title of its story.
- No active sprint: the board says so and points to the planning.

## API
| Call | Answer |
|---|---|
| `GET /api/projects/{projectId}/board` | `200` `{ projectId, projectKey, projectName, sprint, cards[] }`; `sprint` is the active sprint with its load, or `null` (then `cards` is empty); each card is `{ item, storyTitle, canMove }` |

`canMove` tells whether the caller may move the card (US-21): the server decides, the board only shows it.

## Who may do what
| Action | Allowed |
|---|---|
| See the board | every member of the project's team, or an administrator |

## Security
- The caller must see the project (`403`; `404` for an unknown project). Only the project's own active sprint is
  read: the board never shows another project's items.

## Behaviour (acceptance criteria → tests)
| # | Given / when | Then |
|---|---|---|
| 1 | An active sprint with a story To do, its task In progress, and a Done story | `200`; the sprint and the three cards, each with its state |
| 2 | A task card | carries its story's title |
| 3 | No active sprint (none started, or the last one closed) | `200`, `sprint` `null`, no card |
| 4 | Planned stories of another, not started, sprint | not on the board |
| 5 | A developer of the team | `200` |
| 6 | Outsider `403`; unknown project `404` | |
| 7 | Board page | four columns *To do*, *In progress*, *In review*, *Done* with their card count; cards with type, points or hours and assignee; *Refresh*; without an active sprint, a message and a link to the planning; *Board* is reachable from the project page |
