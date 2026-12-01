# Contributing to AgileFlow

## Workflow
1. Pick an issue from the **Sprint board** (status `To do`) that is assigned to you, and move it to `In progress`.
2. Create a branch from `develop`, named after the issue (PRs target `develop`; `develop` goes to `main` once per sprint):
   - `feat/US-05-project-crud` — a user story or a feature
   - `fix/US-21-move-rights` — a bug fix
   - `chore/TS-04-docker-compose` — tooling, setup, docs
3. Work through the **six steps in order** (see [engineering standards](docs/engineering-standards.md)): 1 Agile & specification → 2 Design → 3 Clean code → 4 Errors → 5 Tests → 6 Security.
   Each commit uses [Conventional Commits](https://www.conventionalcommits.org/), the issue number, and names its step in the subject and in a `Step:` trailer:
   ```
   feat(sprint): add Sprint.start() with capacity rule — step 2 design (#33)

   Step: 2/6 Design
   ```
4. Open **one PR per issue** with the PR template (`Closes #12`), move the card to `In review`.
5. The lead (@MohamedTrikii) reviews the steps in the same order. The PR is merged with **rebase and merge** (not squash) so that every step commit stays visible on `develop`, then on `main` after the sprint merge; the branch is deleted and the card goes to `Done`.

Never push to `main` or `develop` directly, never force-push a shared branch, never commit secrets (`.env` stays local).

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
