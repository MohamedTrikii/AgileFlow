# Contributing to AgileFlow

## Workflow
1. Pick an issue from the **Sprint board** (status `To do`) that is assigned to you, and move it to `In progress`.
2. Create a branch from `develop`, named after the issue (PRs target `develop`; `develop` goes to `main` once per sprint):
   - `feat/US-05-project-crud` — a user story or a feature
   - `fix/US-21-move-rights` — a bug fix
   - `chore/TS-04-docker-compose` — tooling, setup, docs
3. Commit with [Conventional Commits](https://www.conventionalcommits.org/) and the issue number:
   `feat(project): add project CRUD API (#12)` · `fix(board): forbid moves by non-assignees (#33)` · `chore(ci): cache Maven dependencies (#14)`
4. Open **one PR per issue** with the PR template (`Closes #12`), move the card to `In review`.
5. The lead (@MohamedTrikii) reviews. The PR is **squash-merged**, the branch deleted, the card goes to `Done`.

Never push to `main` or `develop` directly, never force-push a shared branch, never commit secrets (`.env` stays local).

## Definition of Ready
A backlog item can enter a sprint when:
- it is written as "As a… I want… so that…" under a feature;
- its acceptance criteria are testable;
- it is estimated (1, 2, 3, 5, 8 — split it if bigger);
- its dependencies are known;
- an assignee is chosen.

## Definition of Done
An item is done when:
- it was developed on a feature branch and merged through a reviewed PR approved by the lead (squash merge);
- CI is green (build, lint, tests);
- the business rules have unit tests;
- the acceptance criteria were checked on `docker compose up`;
- Swagger is up to date;
- the issue is closed and its card is in `Done`.

## Board
Status flow: `Backlog → Ready → To do → In progress → In review → Done`.
