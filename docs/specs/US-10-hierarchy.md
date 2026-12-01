# US-10 — Hierarchy rules enforced (#25)

**Story:** As a product owner, I want the hierarchy rules enforced so that the backlog stays clean.
**Owner:** Mohamed · **Sprint 1** · 3 pts · Epic E4 Product backlog

## Scope
In: the rule "which work item type may sit under which", owned by the domain (`backlog/domain`), and its 400 answer.
Out: the work item entity, its table and endpoints (US-07 epics/features, US-08 stories, US-09 tasks). Those stories call the validator before saving; they do not repeat the rule.

## Rule
```
project backlog
└── Epic                 (no parent)
    └── Feature          (parent: an epic)
        └── User story   (parent: a feature)
            └── Task     (parent: a user story)
```
Bugs and change requests (US-12, Sprint 2) will add their own line to this table.

## Behaviour (acceptance criteria → tests)
| # | Given / when | Then |
|---|---|---|
| 1 | Epic without parent, feature under an epic, story under a feature, task under a story | Accepted |
| 2 | Epic under anything (no epic in an epic) | `400`, field `parentId`, "An epic cannot have a parent: it sits directly in the project backlog" |
| 3 | Feature under a feature (no feature in a feature), a story or a task | `400`, field `parentId`, "A feature must be placed under an epic, not under a feature" (the parent type named) |
| 4 | Feature, story or task without parent | `400`, field `parentId`, "A user story must be placed under a feature" |
| 5 | Every other type pair | `400` with the expected parent type and the given one |
| 6 | All 20 combinations (4 types × no parent + 4 parent types) | Covered by unit tests |

## How to use it (US-07, US-08, US-09)
```java
HierarchyValidator.checkParent(WorkItemType.USER_STORY, parent == null ? null : parent.getType());
```
`HierarchyViolationException` is a `BusinessRuleException`, so `GlobalExceptionHandler` already answers `400` with `fieldErrors: [{field: "parentId", message}]`.
