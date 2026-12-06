# Contributing to AgileFlow

## Branches
Each member works on **one branch named after them**, created from `develop`:

| Member | Branch |
|---|---|
| @MohamedTrikii | `mohamed` |
| @aminakallel | `amina` |
| @MolkaBoukhris1 | `molka` |
| @Tasnimekammoun | `tasnime` |

```
mohamed ─┐
amina   ─┤
molka   ─┼─► develop ──(end of sprint)──► main
tasnime ─┘
```

- Only member branches exist on GitHub. Each finished task is merged into the member's branch with its name and number (`US-03 Teams (#18)`).
- As soon as a task is finished, the member opens a PR from their branch into `develop` (`amina → develop`); several finished tasks may share one PR (max 3, reviewable in under 30 minutes).
- At the end of each sprint, `develop` reaches `main` through a release branch (see [Release](#release-at-the-end-of-a-sprint)).

### Current mode (since 2026-12-06)
The team has delegated the remaining work to @MohamedTrikii. Until the team takes tasks again, the same flow
applies with one exception: with no other member to review, @MohamedTrikii merges his own PR into `develop`
once **every CI job is green** and the six steps are in the PR's checklist. The other member branches are
left untouched.

Step-by-step guide for the team (in French, with every git command): **[docs/guide-branches-equipe.md](docs/guide-branches-equipe.md)**.

## Workflow
1. Pick an issue from the **Sprint board** (status `To do`) that is assigned to you, and move it to `In progress` only when you start coding it.
2. Update your branch from `develop` (`git pull origin develop`), then create a local task branch from it (`git switch -c US-03-teams`). Task branches stay local and are never pushed.
3. Work through the **six steps in order** (see [engineering standards](docs/engineering-standards.md)): 1 Agile & specification → 2 Design → 3 Clean code → 4 Errors → 5 Tests → 6 Security.
   Each commit uses [Conventional Commits](https://www.conventionalcommits.org/), the issue number, and names its step in the subject and in a `Step:` trailer:
   ```
   feat(sprint): add Sprint.start() with capacity rule — step 2 design (#33)

   Step: 2/6 Design
   ```
4. When the task is finished, merge it into your branch with its name and number, and push (the card moves to `In review` only once its PR is open):
   ```
   git switch amina
   git merge --no-ff US-03-teams -m "US-03 Teams (#18)"
   git branch -d US-03-teams
   git push
   ```
5. As soon as the task is finished, open **a PR from your branch into `develop`** with the PR template, one `Closes #…` line per task, and another member as reviewer. Group several tasks only if they are all finished, done the same day or related, and the PR stays under 30 minutes of review (max 3 tasks). One open PR per member at a time.
6. **Another member** (never the author) reviews the steps in the same order and merges with a **merge commit**, so every step commit stays visible on `develop`, then on `main`; the cards go to `Done`. The member branch is kept. `develop` reaches `main` once per sprint, after the Sprint Review, through a release branch approved by @MohamedTrikii (code owner of `main`).

Never push to `main` or `develop` directly, never push to another member's branch, never force-push a shared branch, never commit secrets (`.env` stays local).

## Release at the end of a sprint
After the Sprint Review, the increment of sprint N is released (Git Flow):

1. Cut `release/sprint-N` from `develop`. Only the sprint document and release fixes go on it, never a new feature.
2. Open a PR `release/sprint-N → main` titled `Release Sprint N — vX.Y.0`, listing the issues delivered.
3. When CI is green, merge it with a merge commit, then tag the merge commit on `main`: `vX.Y.0` (`v0.1.0` for
   Sprint 1, `v0.2.0` for Sprint 2), with a GitHub release whose notes list the stories.
4. Merge `main` back into `develop` (PR `main → develop`) so that both share the release commit, then delete
   `release/sprint-N`.

```
develop ──► release/sprint-N ──► main (tag vX.Y.0)
   ▲                               │
   └────────── back-merge ─────────┘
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
