# US-13 — Mark an item Ready, or send it back to New (#28)

**Story:** As a product owner, I want to mark an item Ready, or send it back to New.
**Owner:** Mohamed (delegated by Tasnime) · **Sprint 2** · 3 pts · Epic E4 Product backlog

## Scope
In: the whole life cycle of a backlog item (the states and who moves an item between them, so that US-16,
US-17, US-18, US-21 and US-22 only add their own transitions), the two transitions of this story
(New → Ready, Ready → New), the Definition of Ready check, the badges and buttons in the backlog.
Out: the transitions of the later stories (implemented there).

## Life cycle
```
             US-13                  US-16                US-21                   US-21               US-22
NEW ──── mark Ready ───► READY ──── plan ────► TO_DO ◄────────► IN_PROGRESS ◄────────► IN_REVIEW ──── accept ───► DONE
 ▲                         │  ▲                  │                                                     (final)
 └────── back to New ──────┘  └──── unplan (US-16), sprint closed while not Done (US-18) ──────────────────┘
```
| State | Means |
|---|---|
| `NEW` | written, not yet ready to be planned |
| `READY` | meets the Definition of Ready; may be planned in a sprint |
| `TO_DO` | planned in a sprint, not started |
| `IN_PROGRESS` | being worked on |
| `IN_REVIEW` | finished, waiting for the product owner |
| `DONE` | accepted by the product owner; never changes again |

Which types move:
- **User story**: the full cycle.
- **Task**: never `READY`. It follows its story into a sprint (US-16), then moves on the board (US-21).
- **Epic and feature**: stay `NEW`. They group work; their progress is shown, not stored (US-23).

## Definition of Ready (checked by the server)
A user story becomes `READY` only if:
| Field | Rule |
|---|---|
| `storyPoints` | set, and at most 8 (a 13 must be split first) |
| `acceptanceCriteria` | set |

From `READY` onwards a story keeps meeting it. An edit that would break it (remove the points or the
criteria, set 13) is refused with the same `409`.

## API
| Call | From → to | Answer |
|---|---|---|
| `POST /api/projects/{projectId}/work-items/{id}/ready` | `NEW` → `READY` | `200` with the item |
| `POST /api/projects/{projectId}/work-items/{id}/back-to-new` | `READY` → `NEW` | `200` with the item |

- A story that does not meet the Definition of Ready → `409`. `fieldErrors` names every field that fails.
- A transition from any other state, or on a type that does not take it → `409` on `state`.

## Who may do what
| Action | Allowed |
|---|---|
| Mark Ready, send back to New | the product owner of the project's team, or an administrator |
| See the states | every member of the team |

## Security
- The server decides every transition. The caller must see the project (`403`) and be its team's product
  owner or an administrator (`403`, state unchanged). The item is read from the project in the URL (`404`
  otherwise).
- Authorization is checked before the state and the Definition of Ready. A refusal therefore tells someone
  who is not the product owner nothing about the story.
- The database enforces the same rules (V10): a story past `NEW` always meets the Definition of Ready, and
  epics, features and tasks cannot be put in a state they never take, even by a direct SQL write.

## Behaviour (acceptance criteria → tests)
| # | Given / when | Then |
|---|---|---|
| 1 | PO marks a story with 5 points and criteria Ready | `200`, state `READY` |
| 2 | Story without points and without criteria | `409`; `fieldErrors` on `storyPoints` and `acceptanceCriteria` |
| 3 | Story with 13 points | `409` on `storyPoints` (split it first) |
| 4 | PO sends a Ready story back to New | `200`, state `NEW` |
| 5 | Mark a Ready story Ready again; send a New story back to New | `409` on `state` |
| 6 | Mark an epic, a feature or a task Ready | `409` on `state` |
| 7 | PO removes the criteria of a Ready story, or sets 13 points | `409`; the story is unchanged |
| 8 | A developer of the team marks a story Ready | `403` |
| 9 | Someone outside the team | `403`; another project's item → `404` |
| 10 | Backlog page | a state badge on every story; *Mark Ready* on a New story, *Back to New* on a Ready one, for the PO only; the 409 message lists the missing fields; filter by state offers every state |
