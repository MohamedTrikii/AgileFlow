# US-07 — Epics and features (#22)

**Story:** As a product owner, I want to create epics and features under an epic.
**Owner:** Mohamed · **Sprint 1** · 5 pts · Epic E4 Product backlog

## Scope
In: the `work_item` table shared by every backlog item type, creating and editing epics and features, the backlog page of a project (epics with their features).
Out: user stories (US-08), tasks (US-09), ranking and drag and drop (US-11), the Ready state (US-13), deleting an item.

## Data — one table for every backlog item
| Field | Rule |
|---|---|
| `type` | `EPIC`, `FEATURE`, `USER_STORY`, `TASK`; fixed after creation |
| `parentId` | follows US-10 (epic: none, feature: an epic, …); the parent must be in the same project; fixed after creation |
| `title` | required, 3–200 characters, trimmed |
| `description` | optional, at most 4000 characters |
| `priority` | required: `MUST`, `SHOULD`, `COULD`, `WONT` (MoSCoW, as in the product backlog) |
| `state` | `NEW` on creation (Ready arrives with US-13) |
| `projectId` | the project whose backlog holds the item |

## Who may do what
| Action | Allowed |
|---|---|
| Create or edit an epic or a feature | an administrator, or the product owner of the project's team |
| See the backlog of a project | an administrator, or a member of the project's team |

## Behaviour (acceptance criteria → tests)
| # | Given / when | Then |
|---|---|---|
| 1 | PO creates an epic without parent | `201`, state `NEW` |
| 2 | Epic with a parent | `400` on `parentId` (US-10 message) |
| 3 | Feature under an epic of the same project | `201` |
| 4 | Feature without parent, or under a feature | `400` on `parentId` |
| 5 | Parent in another project, or unknown | `400` on `parentId` / `404` |
| 6 | Title of 2 or 201 characters, no priority | `400` on the field |
| 7 | Edit title, description, priority | `200`; type and parent unchanged |
| 8 | A team member who is not the PO creates or edits | `403` |
| 9 | A user outside the team reads the backlog | `403` |
| 10 | Backlog page | epics, each with its features, priority and state |
