# Demo script — Sprint 2 Review (R1)

**Length:** about 12 minutes. **Goal:** show that a team can plan and run a sprint end to end in AgileFlow.
**Setup, before the audience arrives:**
- The stack runs fresh with the steps 1 to 6 of [the end-to-end checklist](e2e-checklist.md) already done.
- Three browser profiles are signed in: Lina (team lead), Nour (product owner) and Karim (developer).
- The sprint is **not** started yet.

| Time | Who (window) | Show | Say |
|---|---|---|---|
| 0:00 | — | The project page *AGF* | "R1 promised one thing: a team plans and runs a sprint in AgileFlow, from backlog to Done. Here is that path, with three people." |
| 0:45 | Nour | Backlog: the tree, drag a story up, filter by type | "The product owner ranks the backlog. Order is saved on the server; a refused move puts the tree back." |
| 2:00 | Nour | Mark a story Ready; try one without criteria | "Ready is checked by the server: points at most 8, acceptance criteria. The refusal names what is missing." |
| 3:00 | Lina | Planning: release R1, Sprint 1 with capacity 20 | "The team lead plans releases and sprints. Dates cannot overlap." |
| 4:00 | Lina | Sprint page: drag stories in, the load bar fills, assign Karim | "The load is compared with the capacity. The tasks follow their story." |
| 5:00 | Lina | Start the sprint; show that over capacity is refused | "A sprint starts only within its capacity, and only one sprint is active at a time." |
| 6:00 | Karim | Board: drag a task one column, show the arrows | "Only the assignee or the backup moves a card, one column at a time. If someone moved it meanwhile, the board says so and refreshes." |
| 7:30 | Karim | Tasks to Done, story to In review | "A task finishes itself; a story waits for the product owner." |
| 8:30 | Nour | Board: the story shows *Accept*; accept it | "Accepting is the product owner's. The story must have all its tasks Done, and after that it never changes." |
| 9:30 | Lina | Dashboard: progress, burndown, columns, late items; the table view | "The burndown comes from the day each story was accepted. The chart has a table view and a keyboard tooltip." |
| 10:30 | Lina | Close the sprint: the summary | "Closing sends what is not Done back to the backlog, Ready to plan again; what is Done stays with the sprint." |
| 11:30 | — | Swagger UI, the CI run | "Every rule is enforced by the API and covered by tests against PostgreSQL. Questions?" |

## If something goes wrong
| Symptom | Recovery |
|---|---|
| A service is not healthy | `docker compose ps`, `docker compose logs api`; restart with `docker compose up -d` |
| A wrong state during the demo | Continue with a second story prepared in the backlog |
| No network for the browser profiles | Use one window and sign out and in; the order of the script stays the same |
