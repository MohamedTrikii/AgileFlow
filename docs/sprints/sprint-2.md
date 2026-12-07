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
| 5 | #35 | US-19 Assignee and backup on a story or task | 3 | Must | US-04, US-09 | Done | #79 |
| 6 | #32 | US-16 Plan Ready items in a sprint, load against capacity | 5 | Must | US-13, US-15 | Done | #79 |
| 7 | #33 | US-17 Start a sprint: load ≤ capacity, one active sprint | 5 | Must | US-16 | Done | #79 |
| 8 | #34 | US-18 Close a sprint, unfinished items back to the backlog | 3 | Must | US-17 | Done | #80 |
| 9 | #36 | US-20 Kanban board of the active sprint | 5 | Must | US-17, US-19 | Done | #80 |
| 10 | #37 | US-21 Move my item forward or back on the board | 5 | Must | US-20 | Done | #80 |
| 11 | #38 | US-22 The product owner accepts a story in review | 3 | Must | US-21 | Done | #81 |
| 12 | #39 | US-23 Dashboard: sprint progress, burndown, late items | 5 | Must | US-09, US-21 | Done | #81 |
| 13 | #41 | TS-08 End-to-end test of the main scenario, README, demo | 2 | Must | all | Done | #82 |
| | | **Committed** | **49** | | | | |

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
| 2026-12-14 | Planned Sprint Review and Retrospective (#52), then the `Sprint 2 — v0.2.0` commit on `main`, tag `v0.2.0` |

Every Must was Done on 2026-12-07, so the review, the retrospective and the release were held that day.

## Sprint review
- **Delivered:** the 13 Must items, **49 of 49 points**. Velocity: 49 (Sprint 1: 57, with four members).
- **Demo path** ([demo script](../demo-script.md), [checklist](../e2e-checklist.md)): the product owner ranks
  the backlog and marks a story Ready → the team lead plans it into a sprint within its capacity and starts it
  → the developer moves the tasks across the board → the product owner accepts the story → the dashboard shows
  5 of 5 points and the burndown at 0 → the sprint is closed.
- **End-to-end run:** 50 / 50 checks on a fresh stack (run log of the checklist). Screenshots in the README.
- **Quality:** each item shipped as six step commits, through a PR with the full CI green (backend on
  PostgreSQL with Testcontainers, gateway, frontend lint / tests / build, Docker images).
- **Security fixed during TS-08:** any signed-in user could list every team and read another team's members;
  now only an administrator or a member sees a team. The frontend nginx runs as a non-root user, and no default
  database password is in Git.
- **Not done:** the stretch items US-12 (#27), US-24 (#40) and TS-07 (#29) were not started; they go back to the
  product backlog for Sprint 3.

## Retrospective
### What went well
- Delivering in dependency order: every merged item was usable on its own, and the board, the acceptance and
  the dashboard reused the same state machine specified in US-13.
- The end-to-end run on a fresh stack found real issues before the release: a stale *Soon* menu, a jagged ideal
  line, crowded day labels, and the team visibility hole.

### What to improve
- One developer means no independent review: the PRs were checked by CI only.
- Several stories were grouped in one PR (#79, #80, #81), which makes a review longer than 30 minutes.
- The history of `develop` and `main` was hard to read (merge commits); it was rewritten on 2026-12-07 as one
  numbered commit per task and one commit per sprint, with scripts so that it stays that way.

### Actions
- [ ] Sprint 3: one PR per story again, integrated with `scripts/git/integrate-task.sh`.
- [ ] Run the end-to-end checklist on a fresh stack before each sprint commit on `main`, and log it.
- [ ] Ask a teammate for an async review of the security-sensitive PRs (access rules, gateway).
