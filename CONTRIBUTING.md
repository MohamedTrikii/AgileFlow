# Contributing to AgileFlow

## Branches
| Branch | What it holds |
|---|---|
| `main` | The initial commit, then one commit per sprint: `Sprint N — v0.N.0`, tagged and released |
| `develop` | One numbered commit per finished task: `Task NN — <label> (#issue)` |
| `<ID>-<short-name>` | One branch per task (`TS-09-traceability`, `US-12-report-bug`), started from `develop`, pushed for its PR, deleted once integrated |

```
develop  ● Task 32 ─────────────────── ● Task 33 ──── ● Task 34
              └─ TS-09-traceability ─┘  (PR, CI, review)
```

Since 2026-12-07 each task has its own branch and its own PR into `develop`. A task commit on `develop` is
built from the reviewed files (see step 6), so a long-lived branch per member would drift from `develop` after
every task; a fresh branch per task always starts from the latest `develop` and never needs a force push. The
former member branches (`mohamed`, `amina`, `molka`, `tasnime`) are kept as they are.

### Current mode (since 2026-12-06)
The team has delegated the remaining work to @MohamedTrikii. With no other member to review, he integrates his
own PR once **every CI job is green** and the six steps are in the PR's checklist.

Step-by-step guide for the team (in French, with every git command): **[docs/guide-branches-equipe.md](docs/guide-branches-equipe.md)**.

## Workflow
1. Pick an issue from the **Sprint board** (status `To do`) that is assigned to you, and move it to `In progress` when you start it.
2. Create the task branch from the latest `develop`:
   ```
   git fetch origin
   git switch -c TS-09-traceability origin/develop
   ```
3. Work through the **six steps in order** (see [engineering standards](docs/engineering-standards.md)): 1 Agile & specification → 2 Design → 3 Clean code → 4 Errors → 5 Tests → 6 Security.
   Each commit uses [Conventional Commits](https://www.conventionalcommits.org/), the issue number, and names its step in the subject and in a `Step:` trailer:
   ```
   feat(sprint): add Sprint.start() with capacity rule — step 2 design (#33)

   Step: 2/6 Design
   ```
4. Push the branch and open **one PR into `develop`** with the PR template and `Closes #…`; the card moves to `In review`. If `develop` moved meanwhile, rebase the branch on it (it is yours alone):
   ```
   git push -u origin TS-09-traceability
   gh pr create --base develop --head TS-09-traceability --title "TS-09 … (#83)"
   ```
5. **Another member** (never the author) reviews the steps in the same order.
6. When CI is green and the review approves, the task enters `develop` as **one numbered commit** with exactly the reviewed files:
   ```
   scripts/git/integrate-task.sh 33 "TS-09 Requirements traced to tests and delivery" 83 3 91 origin/TS-09-traceability
   git push origin develop
   ```
   The commit is titled `Task NN — <label> (#issue)`; its message lists the original step commits and the trailers `Task`, `Sprint`, `Pull request`, `Refs`. The PR is then closed with a link to that commit, the issue closed, the card moved to `Done`, and the task branch deleted.

`develop` and `main` only receive the commits built by `scripts/git/integrate-task.sh` (after an approved PR with green CI) and `scripts/git/release-sprint.sh` (after the Sprint Review). Never push to someone else's branch, never force-push `develop` or `main`, never commit secrets (`.env` stays local).

## Release at the end of a sprint
After the Sprint Review, the increment of sprint N becomes **one commit on `main`**, `Sprint N — v0.N.0`. Its files
are exactly those of `develop` at the end of the sprint, its parent is the previous sprint, and its message lists
the sprint's tasks (`Sprint: N` trailer on `develop`).

1. The sprint document (`docs/sprints/sprint-N.md`) holds the review and the retrospective, as the last task of
   the sprint.
2. Build the commit and the annotated tag, check them, then publish them with a GitHub release:
   ```
   scripts/git/release-sprint.sh 2
   git push origin main v0.2.0
   gh release create v0.2.0 --verify-tag --notes-file notes.md
   ```
3. Close the sprint milestone; items not done go back to the product backlog.

```
develop  ● Task 01 … ● Task 17 ──────────── ● Task 18 … ● Task 31
                         │ same files                       │ same files
main     ● initial ──── ● Sprint 1 — v0.1.0 ─────────────── ● Sprint 2 — v0.2.0
```

## Definition of Ready
A backlog item can enter a sprint when:
- it is written as "As a… I want… so that…" under a feature;
- its acceptance criteria are testable;
- it is estimated (1, 2, 3, 5, 8 — split it if bigger);
- its dependencies are known;
- an assignee is chosen.

## Definition of Done
See [Definition of Done](docs/engineering-standards.md#definition-of-done) in the engineering standards.

## Board
Status flow: `Backlog → Ready → To do → In progress → In review → Done`.
