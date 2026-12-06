# US-06 — Protected layout and role-based menu (#21)

**Story:** As a user, I want a protected layout whose menu depends on my role.
**Owner:** Mohamed (delegated by Molka) · **Sprint 1** · 3 pts · Epic E2 Identity & access

## Scope
In: route guards on the application layout, a menu filtered by system role and project role, a 403 page,
the 404 page inside the layout, the project roles of the signed-in user (`GET /api/me/project-roles`).
Out: per-project menus (Sprint 2, with the board), refresh tokens (US-02).

The server stays the authority: every API keeps its own checks. The guards and the menu only spare a
user pages they cannot use.

## Who sees what
| Menu item | Route | Shown to | Otherwise |
|---|---|---|---|
| Dashboard | `/` | every signed-in user | — |
| Projects | `/projects…` | every signed-in user | — |
| Backlog, Sprints, Board | — | every signed-in user, as *coming soon* | — |
| Teams | `/teams` | an administrator, or a user who is the project manager of a team | 403 page |
| Team members | `/teams/:id` | every signed-in user (linked from the project page) | — |
| Users | `/users` | an administrator | 403 page |

## Security
- The guards and the menu are display only. The server keeps the rules: `/api/users/**` needs `ADMIN`,
  creating a team needs `ADMIN`, and managing members needs an administrator or the team's project
  manager (US-04).
- `GET /api/teams` stays readable by every signed-in user. It returns only team names and leadership,
  and the team page linked from a project needs it.
- `GET /api/me/project-roles` takes the user id from the token only, so a user can never read another
  user's roles.
- The project roles are kept per user id in memory, never in storage. Signing out, or signing in as
  someone else, loads them again.
- After sign-in, `returnUrl` must be an internal path. `//host`, `/\host` and absolute URLs send the
  user to `/`.

## API
`GET /api/me/project-roles` → `200 { "projectRoles": ["PROJECT_MANAGER", "DEVELOPER"] }`: the distinct
roles the caller holds in any team, sorted; `[]` when in no team. `401` without a valid token. Nobody can
ask for another user's roles.

## Behaviour (acceptance criteria → tests)
| # | Given / when | Then |
|---|---|---|
| 1 | Not signed in (or the session expired), open any page of the layout | redirected to `/login?returnUrl=<page>`; after sign-in, back to that page |
| 2 | Signed in, open `/login` | redirected to `/` |
| 3 | An administrator | menu shows Teams and Users |
| 4 | A project manager (not admin) | menu shows Teams, not Users |
| 5 | A developer | menu shows neither Teams nor Users |
| 6 | A non-admin types `/users`; a developer types `/teams` | 403 page with a link back to the dashboard; no API call to the page's data |
| 7 | Unknown URL | 404 page inside the layout |
| 8 | `GET /api/me/project-roles` as a PM and developer of two teams | `["DEVELOPER", "PROJECT_MANAGER"]` |
| 9 | `GET /api/me/project-roles` without a token | `401` |
| 10 | Initials in the top bar for "Mohamed Triki" | `MT` (fixes the split on whitespace) |
