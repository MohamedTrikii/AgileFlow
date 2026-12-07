# Sprint 2 — 2026-12-08 → 2026-12-14

**Sprint goal:** a team can plan and run a sprint end to end. The product owner ranks the backlog and marks
items Ready, the team lead plans them into a sprint within its capacity, the team moves them on a Kanban
board, the product owner accepts them, and the project manager follows the burndown. R1 is complete and
demonstrable.

**Team:** Mohamed (the team delegated the remaining work on 2026-12-06).
**Capacity:** Sprint 1 velocity was 57 points. The commitment is the 13 *Must* items (49 points); the 3
*Should* items (7 points) are a stretch, taken only once every Must is Done.

## Commitment, in delivery order
Each item builds on the ones above it.

| # | Issue | Item | Points | Priority | Builds on | Status | PR |
|---|---|---|---|---|---|---|---|
| 1 | #26 | US-11 Ranked backlog tree, reorder by drag and drop | 5 | Must | US-07 to US-10 | Done | #75 |
| 2 | #28 | US-13 Mark an item Ready, or send it back to New | 3 | Must | US-11 | Done | #76 |
| 3 | #30 | US-14 Releases in the project planning | 2 | Must | US-05 | Done | #77 |
| 4 | #31 | US-15 Sprints inside a release, with a capacity | 3 | Must | US-14 | Done | #78 |
| 5 | #35 | US-19 Assignee and backup on a story or task | 3 | Must | US-04, US-09 | In review | |
| 6 | #32 | US-16 Plan Ready items in a sprint, load against capacity | 5 | Must | US-13, US-15 | In review | |
| 7 | #33 | US-17 Start a sprint: load ≤ capacity, one active sprint | 5 | Must | US-16 | In review | |
| 8 | #34 | US-18 Close a sprint, unfinished items back to the backlog | 3 | Must | US-17 | In review | |
| 9 | #36 | US-20 Kanban board of the active sprint | 5 | Must | US-17, US-19 | In review | |
| 10 | #37 | US-21 Move my item forward or back on the board | 5 | Must | US-20 | In review | |
| 11 | #38 | US-22 The product owner accepts a story in review | 3 | Must | US-21 | In review | |
| 12 | #39 | US-23 Dashboard: sprint progress, burndown, late items | 5 | Must | US-09, US-21 | In review | |
| 13 | #41 | TS-08 End-to-end test of the main scenario, README, demo | 2 | Must | all | In progress | |
| | | **Committed** | **49** | | | | |

*In review*: built in the six steps and merged into `mohamed`, waiting for its pull request into `develop`.

### Stretch (Should)
| Issue | Item | Points | Builds on |
|---|---|---|---|
| #27 | US-12 Report a bug or a change request | 2 | US-11 |
| #40 | US-24 Late items flagged after their due date | 2 | US-19, US-23 |
| #29 | TS-07 Nginx load balancer in front of two stateless API instances | 3 | TS-06 |

## Definition of Ready, checked
Every committed item has a "As a… I want…" story under its feature, testable acceptance criteria, an estimate
of 5 or less, and known dependencies (column *Builds on*). The spec written in step 1 of each story turns its
criteria into numbered test cases.

## Risks
| Risk | Mitigation |
|---|---|
| One developer, 49 points in 7 days | Delivery order follows the dependencies, so each merged item is usable; the stretch stays out until every Must is Done |
| The state machine (New → Ready → planned → in progress → review → Done) spans US-13, US-16, US-21 and US-22 | Specify every state and transition in US-13's spec, then extend the same rule in each later story |
| Integration tests only run on CI (no local Docker) | Domain rules stay in pure unit tests that run locally; push small PRs early |

## Ceremonies
| When | What |
|---|---|
| 2026-12-08 | Sprint Planning (#51) |
| Each day | Board updated; one PR per finished story into `develop` |
| 2026-12-13 | No new story after this day: finish, merge, prepare the demo |
| 2026-12-14 | Sprint Review and Retrospective (#52), then `release/sprint-2` → `main`, tag `v0.2.0` |
