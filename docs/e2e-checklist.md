# End-to-end checklist — the main scenario (TS-08, #41)

The R1 scenario, run by hand on a **fresh** stack before each release: login → backlog → sprint → board → Done →
dashboard. Each row names who acts, what they do and what must happen. Tick the *Result* column during the run
and note the date, the commit and anything that failed at the bottom.

## Before the run
- [ ] `docker compose down -v` (or `stop --reset`), then `docker compose up -d --build`: the four services are
      healthy (`docker compose ps`).
- [ ] http://localhost:4200 opens the sign-in page; http://localhost:8080/swagger-ui.html lists the *Board* and
      *Dashboard* endpoints.
- [ ] The browser runs with a clean session (private window).

## Scenario
| # | Who | Action | Expected | Result |
|---|---|---|---|---|
| 1 | Admin | Sign in with `ADMIN_EMAIL` / `ADMIN_PASSWORD` | The dashboard and the admin menu |  |
| 2 | Admin | Create three users: Lina (lead), Nour (product owner), Karim (developer) | Listed under *Users*, active |  |
| 3 | Admin | Create the team *Core* with Lina as team lead, Nour as product owner, Karim as developer | The team shows its three members and roles |  |
| 4 | Admin | Create the project *AgileFlow* (key `AGF`) for the team *Core* | The project page, with *Backlog*, *Planning*, *Board* and *Dashboard* |  |
| 5 | Nour | Sign in; in the backlog add an epic, a feature under it, a user story of 5 points with acceptance criteria | The tree epic → feature → story, ranked |  |
| 6 | Karim | Sign in; add two tasks of 4 h and 2 h under the story | The tasks under the story with their hours |  |
| 7 | Nour | Mark the story Ready | Badge *Ready*; a story without points or criteria is refused, naming the field |  |
| 8 | Lina | In the planning add the release *R1* and a 2-week sprint *Sprint 1*, capacity 20 | The sprint under the release, *0 / 20 pts* |  |
| 9 | Lina | Assign the story to Karim with Nour as backup, and each task to Karim | Avatars *KD* on the story and the tasks |  |
| 10 | Lina | Open the sprint, drag the story into it | Load *5 / 20*; the tasks follow the story |  |
| 11 | Lina | Start the sprint | *Active*; starting a second sprint is refused |  |
| 12 | Karim | Open the board | Three cards in *To do*; arrows on Karim's cards only |  |
| 13 | Karim | Drag each task to *In progress*, then *In review*, then *Done* | One column per move; a drop two columns away is refused |  |
| 14 | Karim | Move the story to *In progress*, then *In review* | No forward arrow in *In review*: the product owner accepts |  |
| 15 | Nour | Open the board; accept the story | Confirmation, then the story in *Done* |  |
| 16 | Nour | Open the story in the backlog | No *Edit*, *Assign* nor *Add task*: a Done item never changes |  |
| 17 | Lina | Open the dashboard | *5 of 5 pts*, burndown from 5 to 0 today, *Done 3*, nothing late |  |
| 18 | Lina | Close the sprint | Summary *1 story / 5 points done*; the planning shows *5 of 5 pts delivered* |  |
| 19 | Karim | Try the admin pages by URL; Lina tries to accept a story | Refused (`403` page / message), nothing changed |  |

## Run log
| Date | Commit | Who ran it | Result | Notes |
|---|---|---|---|---|
| 2026-12-07 | `edabb7b` (TS-08, before the run log) | Mohamed, scripted with Playwright | **50 / 50 checks passed**, rows 1–19 | Fresh stack (`down -v`, `up --build`) run as a second Compose project on ports 4300 / 8180, so `CORS_ALLOWED_ORIGINS=http://localhost:4300`. Rows 2–4 and 8 set up through the API; rows 5–19 checked through the API and in the browser (board drag, accept dialog, dashboard, `/forbidden`). Screenshots in [screenshots/](screenshots/). |
