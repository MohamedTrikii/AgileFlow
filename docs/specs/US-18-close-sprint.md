# US-18 — Close a sprint, unfinished items back to the backlog (#34)

**Story:** As a team lead, I want to close a sprint so that unfinished items go back to the backlog.
**Owner:** Mohamed (delegated by Molka) · **Sprint 2** · 3 pts · Epic E5 Sprint planning

## Scope
In: closing the active sprint (`ACTIVE` → `CLOSED`), sending what is not Done back to the backlog, the summary
shown before and after.
Out: the review and the retrospective themselves, the velocity history.

## Rules
| Item | On close |
|---|---|
| A `DONE` story or task | stays `DONE`, in the closed sprint: it is what the sprint delivered |
| A story not `DONE` (`TO_DO`, `IN_PROGRESS`, `IN_REVIEW`) | back to `READY`, out of the sprint, so it can be planned again |
| A task not `DONE` | back to `NEW`, out of the sprint, with its story |

- Only an `ACTIVE` sprint is closed (`409` on `state`); a closed sprint never changes again.
- Closing before the end date is allowed (the team may stop early); the dates are not compared with today.

## Summary
`{ doneStories, donePoints, returnedStories, returnedPoints }`, counted over the sprint's user stories before
they are sent back. The sprint screen shows the same counts in the confirmation, then the result.

## API
| Call | Answer |
|---|---|
| `POST /api/projects/{projectId}/sprints/{sprintId}/close` (no body) | `200` `{ summary, plan }`: the summary and the sprint's plan (US-16), now `CLOSED` with only its Done stories |

## Who may do what
| Action | Allowed |
|---|---|
| Close a sprint | the team lead of the project's team, or an administrator |

## Security
- The caller must see the project (`403`; `404` for an unknown project) and be its team's team lead or an
  administrator (`403`, nothing changed), checked before the sprint is looked up. The sprint is read from the
  project in the URL (`404` otherwise).
- The planning row is locked while the sprint closes. The items move in the same transaction as the sprint: if
  anything fails, nothing is closed and nothing moves.

## Behaviour (acceptance criteria → tests)
| # | Given / when | Then |
|---|---|---|
| 1 | Active sprint: a Done 5-point story, a 3-point story In progress with a Done task and a task In progress | `200`, `CLOSED`; summary 1 story / 5 points done, 1 story / 3 points returned |
| 2 | After closing | the Done story stays `DONE` in the sprint; the other is `READY` out of it; its Done task stays `DONE`, its other task is `NEW` out of it |
| 3 | The returned story | appears again among the Ready stories of a planned sprint |
| 4 | Close a planned or a closed sprint | `409` on `state` |
| 5 | After closing, another sprint can start | `200` |
| 6 | A developer or the product owner | `403`, still `ACTIVE`, nothing moved |
| 7 | Outsider `403`; unknown sprint or a sprint of another project | `404` |
| 8 | Sprint screen | *Close sprint* for the team lead on the active sprint; the confirmation gives the summary; afterwards the summary stays on the screen |
