# Contributing to AgileFlow

## Workflow
1. Pick an issue from the **Sprint board** (status `To do`) that is assigned to you, and move it to `In progress`.
2. Each member works on **their own branch** (`mohamed`, `amina`, …), created from `develop`. Only member branches are merged into `develop`; `develop` goes to `main` once per sprint.
   For each issue, create a branch **from your member branch**, named after the issue (its PR targets your member branch, never `develop`):
   - `feat/US-05-project-crud` — a user story or a feature
   - `fix/US-21-move-rights` — a bug fix
   - `chore/TS-04-docker-compose` — tooling, setup, docs
3. Work through the **six steps in order** (see [engineering standards](docs/engineering-standards.md)): 1 Agile & specification → 2 Design → 3 Clean code → 4 Errors → 5 Tests → 6 Security.
   Each commit uses [Conventional Commits](https://www.conventionalcommits.org/), the issue number, and names its step in the subject and in a `Step:` trailer:
   ```
   feat(sprint): add Sprint.start() with capacity rule — step 2 design (#33)

   Step: 2/6 Design
   ```
4. Open **one PR per issue into your member branch** with the PR template (`Closes #12`), move the card to `In review`.
5. The lead (@MohamedTrikii) reviews the steps in the same order. The PR is merged with **rebase and merge** (not squash) so that every step commit stays visible on the member branch, then on `develop` and `main`; the issue branch is deleted and the card goes to `Done`.
6. When your issues are done, open **one PR from your member branch into `develop`** (e.g. `mohamed → develop`). It is the only kind of PR that targets `develop`.

```
feat/US-05-project-crud ─┐
fix/US-21-move-rights   ─┼─► mohamed ─┐
chore/TS-04-docker      ─┘            ├─► develop ──(end of sprint)──► main
feat/US-02-users        ───► amina  ──┘
```

Never push to `main` or `develop` directly, never open an issue PR into `develop`, never force-push a shared branch, never commit secrets (`.env` stays local).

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
