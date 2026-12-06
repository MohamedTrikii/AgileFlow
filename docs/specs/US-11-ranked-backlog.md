# US-11 — Ranked backlog tree, reorder by drag and drop (#26)

**Story:** As a product owner, I want to see the backlog as a ranked tree and reorder it by drag and drop.
**Owner:** Mohamed (delegated by Tasnime) · **Sprint 2** · 5 pts · Epic E4 Product backlog

## Scope
In: a rank among siblings, the backlog listed by rank, moving an item to another position among its
siblings (drag and drop, or *Move up* / *Move down* from the keyboard), filters by type, state and priority.
Out: moving an item under another parent (parents stay fixed, US-07), the Ready state itself (US-13).

## Data — added to `work_item`
| Field | Rule |
|---|---|
| `rank` | position among the siblings: the items with the same parent in the same project (epics share the project root). It starts at 0, and the server keeps it gapless. A new item goes last. |

Migration V9 ranks the existing items of each sibling group by id, so the current order is kept.

## API
`PATCH /api/projects/{projectId}/work-items/{id}/rank` with `{ "rank": 0 }` moves the item to that position
among its siblings. The server renumbers the group from 0 and answers `200` with the whole group in its new
order. Two reorders of the same group are applied one after the other (the group is locked), so no rank is
ever shared.

## Who may do what
| Action | Allowed |
|---|---|
| Reorder epics, features, user stories | the product owner of the project's team, or an administrator |
| Reorder tasks | any member of the project's team, or an administrator (as editing tasks, US-09) |

## Security
- The server checks every move: the item is read from the project in the URL (another project's item is a
  `404`), and the caller must be allowed to edit its type (`403` otherwise, order unchanged).
- The group that is locked and renumbered comes from the stored item's parent, never from the request. A
  caller therefore cannot lock or reorder another project's backlog.
- The lock lasts only as long as one transaction on one sibling group.
- A rank that is not an integer, or that overflows one, is a malformed request (`400`).

## Behaviour (acceptance criteria → tests)
| # | Given / when | Then |
|---|---|---|
| 1 | Backlog with several epics, features, stories | listed by rank inside each parent; a new item is last among its siblings |
| 2 | PO moves the third feature of an epic to rank 0 | `200`; the group comes back as 0, 1, 2 in the new order; the backlog shows that order after a reload |
| 3 | Rank −1, rank ≥ number of siblings, or no rank | `400` on `rank` |
| 4 | Moving inside one group | the parent and the ranks of every other group are unchanged |
| 5 | A developer moves a task; moves a story | `200`; `403` |
| 6 | Someone outside the team moves an item | `403` |
| 7 | Item of another project | `404` |
| 8 | Filters by type, state, priority | the tree shows the matching items with their ancestors, dimmed when they do not match themselves; dragging is off while a filter is on, and the page says so |
| 9 | Keyboard | *Move up* / *Move down* on each item the user may reorder, disabled at the ends of its group |
| 10 | The move fails (network, 403) | the tree goes back to the server's order and shows the error |
