# US-23 — Dashboard: sprint progress, burndown, late items (#39)

**Story:** As a project manager, I want a dashboard with sprint progress, burndown and late items.
**Owner:** Mohamed · **Sprint 2** · 5 pts · Epic E7 Dashboard

## Scope
In: one page per project showing the current sprint's progress in points, its burndown day by day, its items by
state and its late items.
Out: velocity across sprints, workload per member, exports.

## Which sprint
The **active** sprint; when none is active, the **last closed** one (latest end date), so the team still sees
how the last sprint ended. No sprint started yet: the dashboard says so.

## Indicators
| Indicator | Definition |
|---|---|
| Progress | Done points / total points of the sprint's user stories, and Done stories / stories |
| Burndown | For each day from the sprint's start to its end: the points of the sprint's stories not yet Done at the end of that day (a story counts as done on the day of its `doneAt`, US-22). Done after the end date, or on an unknown day, counts on the last day. Days after today have no value. The ideal line goes straight from the total on the first day to 0 on the last |
| Items by state | The sprint's stories and tasks counted per board column: To do, In progress, In review, Done |
| Late items | The sprint's stories and tasks not Done once the sprint's end date has passed (today after the end date); `0` before |

- Days are calendar days in UTC, the server's clock.
- A closed sprint keeps only its Done stories (US-18): its burndown shows what it delivered, ending at 0.

## API
| Call | Answer |
|---|---|
| `GET /api/projects/{projectId}/dashboard` | `200` `{ projectId, projectKey, projectName, today, sprint, progress, burndown[], byState, lateItems }`; without any started sprint `sprint` is `null`, `burndown` is empty and the counts are 0 |

`progress` is `{ donePoints, totalPoints, doneStories, totalStories }`; each burndown day is
`{ date, remaining, ideal }` (`remaining` `null` after today); `byState` is `{ TO_DO, IN_PROGRESS, IN_REVIEW,
DONE }`.

## Who may do what
| Action | Allowed |
|---|---|
| See the dashboard | every member of the project's team, or an administrator |

## Security
- The caller must see the project (`403`; `404` for an unknown project). Only the project's own sprints and
  items are read.

## Behaviour (acceptance criteria → tests)
| # | Given / when | Then |
|---|---|---|
| 1 | Active sprint of 10 days, stories of 5, 3 and 2 points; the 3 done on day 2; today is day 4 | progress 3/10 points, 1/3 stories; burndown 10, 7, 7, 7 then `null`; ideal from 10 to 0 |
| 2 | Its stories and tasks | counted per state |
| 3 | Today after the end date with 2 items not Done | `lateItems` 2; before the end, 0 |
| 4 | No active sprint, one closed | the closed sprint is shown |
| 5 | No sprint started | `sprint` `null`, empty burndown, zeros |
| 6 | A developer `200`; outsider `403`; unknown project `404` | |
| 7 | Dashboard page | progress tiles, burndown chart (actual and ideal, with a table for screen readers), items by state, late items; reachable from the project page |
