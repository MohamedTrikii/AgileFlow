# US-19 — Assignee and backup on a story or task (#35)

**Story:** As a team lead, I want to give a story or task an assignee and a backup.
**Owner:** Mohamed (delegated by Amina) · **Sprint 2** · 3 pts · Epic E6 Kanban & tracking

## Scope
In: who works on a user story or a task (an assignee, and a backup who takes over when the assignee is away),
choosing them among the team's members, showing them in the backlog.
Out: what the assignee and the backup may then do with the item (moves on the board, US-21), workload per
member, notifications.

## Data — `work_item`
| Field | Rule |
|---|---|
| `assignee` | optional; an active member of the project's team (`400` on `assigneeId`) |
| `backup` | optional; needs an assignee (`400` on `backupId`); an active member of the project's team (`400`); never the assignee (`400` on `backupId`) |
| — | only a user story or a task has them (`400` on `assigneeId` for an epic or a feature) |

Sending no assignee and no backup clears both. Each assignment replaces the previous one as a whole: the team
lead always sends the pair.

The database keeps the backup different from the assignee, never without an assignee, and only on stories and
tasks (V13). Whether someone belongs to the team is checked by the server, since memberships change.

## API
| Call | Answer |
|---|---|
| `PUT /api/projects/{projectId}/work-items/{id}/assignment` with `{ assigneeId, backupId }` (both optional) | `200` with the item |
| `GET /api/projects/{projectId}/backlog` | every item carries `assignee` and `backup` (`{ id, fullName }` or `null`); the backlog carries `canAssign` and `members` (the team's active members, by name) |

## Who may do what
| Action | Allowed |
|---|---|
| Assign, change or clear the assignee and the backup | the team lead of the project's team, or an administrator |
| See them | every member of the team |

## Security
- The caller must see the project (`403`; `404` for an unknown project) and be its team's team lead or an
  administrator (`403`, nothing changed). This is checked before the item and the users are looked up, so a
  refusal tells nothing about them.
- The item is read from the project in the URL (`404` otherwise). A user id that is not an active member of this
  project's team is refused the same way whether the user exists or not (`400`), so the endpoint cannot be used
  to find out who has an account.
- Only `assigneeId` and `backupId` are read from the body.

## Behaviour (acceptance criteria → tests)
| # | Given / when | Then |
|---|---|---|
| 1 | Team lead assigns Karim (developer) with Nour (product owner) as backup on a story | `200`; the backlog shows both |
| 2 | Same on a task | `200` |
| 3 | Assignee or backup outside the team, deactivated, or unknown | `400` on that field |
| 4 | Backup = assignee | `400` on `backupId` |
| 5 | A backup without an assignee | `400` on `backupId` |
| 6 | Assign on an epic or a feature | `400` on `assigneeId` |
| 7 | Empty body | `200`; assignee and backup cleared |
| 8 | A developer or the product owner assigns | `403`, nothing changed |
| 9 | Outsider `403`; unknown project, unknown item or an item of another project | `404` |
| 10 | Backlog page | the assignee (and backup) on each story and task; *Assign* opens two member pickers, for the team lead only; the backup picker never offers the chosen assignee |
