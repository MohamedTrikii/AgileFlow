# Sprint 3 — 2026-12-08 → 2026-12-14

**Sprint goal:** the project respects every SDLC standard, and the CI proves it. Requirements are traced to their
tests, test coverage is enforced, clean code and security are checked by tools, and the main scenario runs end to
end on each PR. The R1 leftovers are then built under these checks.

**Team:** Mohamed.
**Capacity:** Sprint 2 velocity was 49 points. The commitment is 26 points: the five SDLC items come first because
every later change must pass them.

## Commitment, in delivery order
| # | Issue | Item | Points | Priority | Builds on | Status | PR |
|---|---|---|---|---|---|---|---|
| 1 | #83 | TS-09 Requirements traced from backlog to tests and delivery | 3 | Must | specs of Sprints 1–2 | To do | |
| 2 | #85 | TS-11 Clean code checked by tools: formatting and static analysis | 3 | Must | TS-05 CI | To do | |
| 3 | #84 | TS-10 Test coverage measured and enforced in CI | 3 | Must | TS-11 | To do | |
| 4 | #86 | TS-12 Security checked on every PR: SAST, dependencies, images, secrets | 5 | Must | TS-05 CI | To do | |
| 5 | #87 | TS-13 End-to-end scenario run in CI on each PR | 5 | Must | TS-08 | To do | |
| 6 | #27 | US-12 Report a bug or a change request | 2 | Should | US-11 | To do | |
| 7 | #40 | US-24 Late items flagged after their due date | 2 | Should | US-19, US-23 | To do | |
| 8 | #29 | TS-07 Nginx load balancer in front of two stateless API instances | 3 | Should | TS-06 | To do | |
| | | **Committed** | **26** | | | | |

## The SDLC, phase by phase
What each phase requires, and the check that proves it. Before this sprint, the right-hand column was a review
habit; at the end of it, every row is a CI check that blocks a PR.

| Phase | Standard | Proof (after this sprint) | Item |
|---|---|---|---|
| Requirements | Every story has a spec with testable criteria; each criterion names a test | `docs/traceability.md`, traceability check in CI | TS-09 |
| Design | Domain first, layers, dependencies inwards (engineering standards, step 2) | Static analysis rules, review | TS-11 |
| Implementation | Clean code: naming, size, formatting, no dead code | Formatter and static analysis in CI | TS-11 |
| Testing | Unit, integration on PostgreSQL, frontend, end to end; refusal and limit cases | Coverage thresholds, end-to-end job | TS-10, TS-13 |
| Security | No secret in Git, no known vulnerable dependency, no unsafe pattern, least privilege | CodeQL, dependency audit, image scan, secret scan | TS-12 |
| Release | One numbered commit per task, one commit per sprint, tagged | `scripts/git/*`, release notes | done in Task 31 |
| Maintenance | Dependencies kept up to date, vulnerabilities reported | Dependabot, `SECURITY.md` | TS-12 |

## Definition of Ready, checked
Each item has a description, testable acceptance criteria, an estimate of 5 or less and known dependencies
(column *Builds on*). The SDLC items carry their criteria in their issues (#83 to #87).

## Risks
| Risk | Mitigation |
|---|---|
| New checks flag existing code | Each finding is fixed or justified in writing; a threshold is set from measured values and never lowered without a reason |
| One large reformat commit hides real changes | The reformat is its own commit in TS-11, with no other change |
| CI gets slow (CodeQL, image scan, end to end) | Parallel jobs, caches for Maven, npm and Playwright browsers |

## Ceremonies
| When | What |
|---|---|
| 2026-12-07 | Sprint Planning (#89) |
| Each day | Board updated; one PR per item into `develop`, integrated as `Task NN` |
| 2026-12-14 | Sprint Review and Retrospective (#88), then `Sprint 3 — v0.3.0` on `main`, tag `v0.3.0` |
