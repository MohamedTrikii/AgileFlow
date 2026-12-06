# US-08 — User stories (#23)

**Story:** As a product owner, I want to create user stories under a feature with story points and acceptance criteria.
**Owner:** Mohamed · **Sprint 1** · 5 pts · Epic E4 Product backlog

## Scope
In: creating and editing user stories under a feature (US-07 endpoints and dialog), their story points and acceptance criteria, stories shown under their feature in the backlog.
Out: the Definition of Ready check (US-13: Ready needs points and criteria), tasks (US-09).

## Data — added to `work_item`
| Field | Rule |
|---|---|
| `storyPoints` | optional at creation; when given, one of `1, 2, 3, 5, 8, 13` (Fibonacci; above 8 the team splits the story, see CONTRIBUTING) |
| `acceptanceCriteria` | optional at creation, at most 4000 characters, trimmed |
| both | only a user story has them: any other type sending them gets `400` |

Points and criteria stay optional here because US-13 is the gate that requires them to mark the story Ready.

## Behaviour (acceptance criteria → tests)
| # | Given / when | Then |
|---|---|---|
| 1 | PO creates a story under a feature with 5 points and criteria | `201`, state `NEW`, points and criteria returned |
| 2 | Story under an epic, a story, or without parent | `400` on `parentId` (US-10) |
| 3 | Story points 4, 0 or 21 | `400` on `storyPoints` |
| 4 | Story points 1 and 13 | accepted (limits) |
| 5 | An epic or a feature with story points or criteria | `400` on the field |
| 6 | Edit points and criteria | `200` |
| 7 | A member who is not the PO | `403` (US-07 rule) |
| 8 | Backlog page | stories under their feature with their points; *+ Story* on each feature |
