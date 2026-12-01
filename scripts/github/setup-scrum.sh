#!/usr/bin/env bash
# AgileFlow — GitHub Scrum setup.
# Turns the product backlog into labels, milestones, epics with sub-issues, backlog issues,
# ceremony issues, a Projects v2 board and branch protection on main.
#
# Usage:
#   scripts/github/setup-scrum.sh             # dry run (default): prints what would be done
#   scripts/github/setup-scrum.sh --apply     # does it
# Options:
#   --skip-project      do not touch the GitHub Project
#   --skip-protection   do not touch branch protection
# Teammates' GitHub usernames (empty = issue created unassigned):
#   AMINA_USERNAME=... TASNIME_USERNAME=... MOLKA_USERNAME=... scripts/github/setup-scrum.sh --apply
#
# Idempotent: anything that already exists (label, milestone, issue with the same ID prefix,
# sub-issue link, project, field, view, project item) is reused and never overwritten.
# Requires: gh (authenticated, scopes repo + project). No jq needed (uses gh --jq).

set -uo pipefail

OWNER="MohamedTrikii"
REPO_NAME="AgileFlow"
REPO="$OWNER/$REPO_NAME"
PROJECT_TITLE="AgileFlow — Scrum"

LEAD_USERNAME="MohamedTrikii"
AMINA_USERNAME="${AMINA_USERNAME:-aminakallel}"
TASNIME_USERNAME="${TASNIME_USERNAME:-Tasnimekammoun}"
MOLKA_USERNAME="${MOLKA_USERNAME:-MolkaBoukhris1}"

APPLY=0; SKIP_PROJECT=0; SKIP_PROTECTION=0
for arg in "$@"; do
  case "$arg" in
    --apply) APPLY=1 ;;
    --dry-run) APPLY=0 ;;
    --skip-project) SKIP_PROJECT=1 ;;
    --skip-protection) SKIP_PROTECTION=1 ;;
    -h|--help) sed -n '2,18p' "$0"; exit 0 ;;
    *) echo "Unknown option: $arg" >&2; exit 2 ;;
  esac
done

TMP="$(mktemp -d)"; trap 'rm -rf "$TMP"' EXIT
CACHE="$TMP/issues.tsv"

log()  { printf '%s\n' "$*"; }
step() { printf '\n=== %s ===\n' "$*"; }
plan() { if [ "$APPLY" = 1 ]; then printf '  + %s\n' "$*"; else printf '  [dry-run] %s\n' "$*"; fi; }
warn() { printf '  ! %s\n' "$*" >&2; WARNINGS+=("$*"); }
WARNINGS=()
REPORT=()

# ---------------------------------------------------------------------------
# Data
# ---------------------------------------------------------------------------
# code|name|epic label|release|description
EPICS="$(cat <<'EOF'
E1|Platform foundation|platform|R1|Repository, Spring Boot and Angular skeletons, Docker Compose, CI, API gateway, load balancer, release.
E2|Identity & access|identity|R1|Login with JWT, user administration, role-based layout.
E3|Teams & projects|teams-projects|R1|Teams, members with project roles (PM, PO, team lead, developer), projects.
E4|Product backlog|backlog|R1|Work item hierarchy epic → feature → story → task, ranking, bugs/CR, Definition of Ready.
E5|Sprint planning|sprint-planning|R1|Releases, sprints with capacity, planning Ready items, start and close rules.
E6|Kanban & tracking|kanban|R1|Assignee + backup, Kanban board, moves with rights, PO acceptance.
E7|Dashboard|dashboard|R1|Sprint progress, burndown, late items.
E8|Delegation (R2)|delegation|R2|Delegate an item, accept/refuse/cancel, history.
E9|Budget (R3)|budget|R3|Project budget, budget requests, approval by the financial officer, follow-up.
EOF
)"

# id|type|epic|feature|title|pts|priority|milestone|member|areas|acceptance (;)|tasks (·)
BACKLOG="$(cat <<'EOF'
TS-01|tech|E1|Project setup|Set up the repository: backend/, frontend/, docs/, branch strategy (main/develop/feature), PR template|2|Must|Sprint 1|Mohamed|devops,docs|Folders exist; README explains how to run; main protected; PR template and issue templates added|Create folders and README · Protect main, create develop · Add PR and issue templates
TS-02|tech|E1|Project setup|Create the Spring Boot skeleton (layers, PostgreSQL, Flyway, OpenAPI/Swagger)|3|Must|Sprint 1|Amina|backend|App starts; packages api/application/domain/infrastructure; Flyway V1 runs; Swagger UI reachable|Spring Initializr project (Web, JPA, Validation, Security, Flyway) · Layered packages · Swagger UI · First Flyway migration
TS-03|tech|E1|Project setup|Create the Angular skeleton (TypeScript, Angular Material, Tailwind, app shell, API service)|3|Must|Sprint 1|Molka|frontend|App starts; Angular Router; HttpClient service with environment base URL; Angular Material theme; ESLint/Prettier|Angular CLI project (standalone components) · Angular Material + Tailwind · App shell: sidebar, header, routes · API service + environments · Lint and format
TS-04|tech|E1|Project setup|Docker Compose: PostgreSQL, backend, frontend|3|Must|Sprint 1|Mohamed|devops|docker compose up starts the 3 services; DB data in a volume; .env.example provided|Dockerfile backend · Dockerfile frontend · docker-compose.yml + volume · Document the commands
TS-05|tech|E1|Project setup|GitHub Actions CI: build and test backend and frontend on every PR|2|Must|Sprint 1|Tasnime|devops|Workflow runs on PR; Maven tests and npm build must pass before merge|Backend job (Maven) · Frontend job (npm ci, build, lint) · Required status check on main
US-01|story|E2|Authentication|As a user, I want to log in with my email and password so that I get a JWT and access the app|5|Must|Sprint 1|Mohamed|backend,frontend|Passwords hashed (BCrypt); wrong credentials → 401; token holds user id and roles; login page + token storage + logout|POST /api/auth/login · BCrypt + JWT service · Login page · Store token, attach it to requests, logout · Unit tests
TS-06|tech|E1|Edge (gateway & load balancer)|Edge layer: Spring Cloud Gateway (routing, token validation, CORS, rate limit)|5|Must|Sprint 1|Mohamed|backend|All API calls go through the gateway; invalid or missing token → 401 except /auth/login; CORS for the front|Gateway module · Routes to the API · JWT filter in the gateway · CORS + rate limiting
US-02|story|E2|User administration|As an administrator, I want to create, edit and deactivate users and set their system role|5|Must|Sprint 1|Amina|backend,frontend|Only ADMIN; email unique; roles ADMIN/OPERATOR/FINANCE; deactivated user cannot log in; users page with table and form|User CRUD endpoints · Role check · Users page (table + form) · Tests
US-03|story|E3|Team management|As an administrator, I want to create a team so that a project can be given to it|2|Must|Sprint 1|Amina|backend,frontend|Only ADMIN; team name required and unique; list of teams|POST/GET /api/teams · Teams page
US-04|story|E3|Team management|As a project manager, I want to add members with a project role and assign the team lead and the product owner|5|Must|Sprint 1|Amina|backend,frontend|Roles PROJECT_MANAGER, PRODUCT_OWNER, TEAM_LEAD, DEVELOPER; exactly one PM, one PO, one team lead per team; a user is once per team|TeamMember entity + migration · Add / remove / change role endpoints · Rule: one PM, PO, team lead · Team members screen · Tests
US-05|story|E3|Project management|As a project manager, I want to create and edit a project for my team so that its planning is ready|3|Must|Sprint 1|Molka|backend,frontend|Name, description, dates; linked to one team; a Planning is created with the project; projects list and detail page|Project CRUD endpoints · Auto-create Planning · Projects list + detail pages
US-06|story|E2|Authentication|As a user, I want a protected layout whose menu depends on my role|3|Should|Sprint 1|Molka|backend,frontend|Unauthenticated user goes to login; menu items by system and project role; 403 page|Route guard · Role-based menu · 403 / 404 pages
US-07|story|E4|Work item hierarchy|As a product owner, I want to create epics and features under an epic|5|Must|Sprint 1|Tasnime|backend,frontend|Epic has no parent; feature must have an epic parent; title, description, priority|WorkItem entity (single table) + migration · Create epic / feature endpoints · Backlog forms
US-08|story|E4|Work item hierarchy|As a product owner, I want to create user stories under a feature with story points and acceptance criteria|5|Must|Sprint 1|Tasnime|backend,frontend|Story parent must be a feature; story points in Fibonacci; acceptance criteria text; state New on creation|Create / edit story endpoint · Story form · Tests
US-09|story|E4|Work item hierarchy|As a team member, I want to split a user story into tasks with remaining hours|3|Must|Sprint 1|Molka|backend,frontend|Task parent must be a story; remaining hours ≥ 0; tasks shown under their story|Create task endpoint · Tasks list inside story detail
US-10|story|E4|Work item hierarchy|As a product owner, I want the hierarchy rules enforced so that the backlog stays clean|3|Must|Sprint 1|Mohamed|backend,frontend|No epic in an epic, no feature in a feature; wrong parent type → 400 with a clear message; covered by unit tests|HierarchyValidator in the domain · Error handling (400) · Unit tests for every type
US-11|story|E4|Backlog management|As a product owner, I want to see the backlog as a ranked tree and reorder it by drag and drop|5|Must|Sprint 2|Tasnime|backend,frontend|Tree epic → feature → story; rank saved; filters by type, state, priority|PATCH rank endpoint · Backlog tree view · Drag and drop · Filters
US-12|story|E4|Backlog management|As a team member, I want to report a bug or a change request|2|Should|Sprint 2|Molka|backend,frontend|Bug has severity; change request has justification; both start in New|Endpoints · Report form
US-13|story|E4|Backlog management|As a product owner, I want to mark an item Ready, or send it back to New|3|Must|Sprint 2|Tasnime|backend,frontend|Only the PO; Ready needs story points and acceptance criteria (Definition of Ready); else 409 with the missing fields|markReady / backToNew in the domain · Endpoints + PO check · Buttons and badges in the backlog
TS-07|tech|E1|Edge (gateway & load balancer)|Nginx load balancer in front of two stateless API instances|3|Should|Sprint 2|Mohamed|devops|Compose runs 2 API instances; Nginx round-robin; health checks; no session in memory|nginx.conf upstream · Scale API to 2 in Compose · Health endpoint
US-14|story|E5|Releases & sprints|As a team lead, I want to create releases in the project planning|2|Must|Sprint 2|Amina|backend,frontend|Name, start, end; end after start; listed in the planning page|Release endpoints · Planning page: releases
US-15|story|E5|Releases & sprints|As a team lead, I want to create sprints inside a release with a capacity|3|Must|Sprint 2|Amina|backend,frontend|Sprint dates inside the release; capacity in story points > 0; state Planned|Sprint endpoints · Create sprint form
US-16|story|E5|Sprint lifecycle|As a team lead, I want to plan Ready items in a sprint and remove them, seeing load against capacity|5|Must|Sprint 2|Amina|backend,frontend|Only Ready items can be planned → state To do; unplan → Ready; load bar shows Σ points / capacity|plan / unplan in Sprint · Endpoints · Sprint planning screen (backlog ↔ sprint) · Load bar
US-17|story|E5|Sprint lifecycle|As a team lead, I want to start a sprint only if its load ≤ capacity and no other sprint is active|5|Must|Sprint 2|Mohamed|backend,frontend|Load > capacity → 409 with the gap; one active sprint per project; only the team lead|Sprint.start() rule · PlanningService.startSprint (transactional) · Error messages in the UI · Tests
US-18|story|E5|Sprint lifecycle|As a team lead, I want to close a sprint so that unfinished items go back to the backlog|3|Must|Sprint 2|Molka|backend,frontend|State Closed; items not Done → Ready, out of the sprint; summary shown|Sprint.close() · Endpoint · Close dialog with summary
US-19|story|E6|Assignment|As a team lead, I want to give a story or task an assignee and a backup|3|Must|Sprint 2|Amina|backend,frontend|Both must be team members; backup ≠ assignee; shown on the card|Assign endpoint · Member pickers
US-20|story|E6|Kanban board|As a team member, I want a Kanban board of the active sprint|5|Must|Sprint 2|Molka|backend,frontend|Columns To do / In progress / In review / Done; cards show type, points, assignee; refresh after a move|GET board endpoint · Board page with columns · Cards
US-21|story|E6|Kanban board|As an assignee or backup, I want to move my item forward or back on the board|5|Must|Sprint 2|Mohamed|backend,frontend|Only assignee or backup (else 403); To do ↔ In progress ↔ In review; drag and drop|moveForward / moveBack in the domain · Endpoints + rights · Drag and drop on the board · Tests
US-22|story|E6|Kanban board|As a product owner, I want to accept a story in review so that it becomes Done|3|Must|Sprint 2|Tasnime|backend,frontend|Only the PO; In review → Done; a Done item cannot change any more|accept() + Done invariant · Accept button on the card · Tests
US-23|story|E7|Indicators|As a project manager, I want a dashboard with sprint progress, burndown and late items|5|Must|Sprint 2|Mohamed|backend,frontend|Done vs total points; burndown chart per day; items by state; late items count|DashboardService queries · Dashboard endpoint · Charts page
US-24|story|E7|Indicators|As a team member, I want late items flagged when their due date has passed|2|Should|Sprint 2|Molka|backend,frontend|isLate(today) in the domain; red badge on cards and in the backlog|isLate() · Badge on cards
TS-08|tech|E1|Project setup|Release: end-to-end test of the main scenario, README and demo|2|Must|Sprint 2|Mohamed|docs,devops|Scenario login → backlog → sprint → board → done works on a fresh Compose; README with screenshots|E2E checklist · README + screenshots · Demo script
US-25|story|E8|Delegation|As an assignee, I want to delegate an item to another team member|3|Should|Bonus (R2/R3)|Amina|backend,frontend|Only the assignee; receiver is a team member; reason optional; state Sent|Delegation entity + migration · Send endpoint · Delegate dialog
US-26|story|E8|Delegation|As a receiver, I want to accept or refuse a delegation|3|Should|Bonus (R2/R3)|Amina|backend,frontend|Accept → receiver becomes assignee; refuse (with reason) → nothing changes; sender can cancel while Sent|accept / refuse / cancel · My delegations page
US-27|story|E8|Delegation|As a project manager, I want to see the delegation history of an item|2|Could|Bonus (R2/R3)|Tasnime|backend,frontend|List with sender, receiver, dates and status in the item detail|History endpoint · History panel
US-28|story|E9|Budget|As a project manager, I want to set the project budget|2|Should|Bonus (R2/R3)|Molka|backend,frontend|Total budget ≥ 0, edited by the PM only|Budget field + migration · Edit form
US-29|story|E9|Budget|As a team member, I want to request a budget for a work item|3|Should|Bonus (R2/R3)|Molka|backend,frontend|Amount > 0 and justification required; state Submitted|BudgetRequest entity · Submit endpoint · Request form
US-30|story|E9|Budget|As a financial officer, I want to approve or reject a budget request with a comment|5|Should|Bonus (R2/R3)|Mohamed|backend,frontend|Only FINANCE role; rejected automatically if amount > remaining budget; comment required on reject|approve / reject rules · Endpoints · Requests inbox for the officer · Tests
US-31|story|E9|Budget|As a project manager or financial officer, I want to follow the budget: total, engaged, consumed, remaining|3|Could|Bonus (R2/R3)|Tasnime|backend,frontend|Figures computed from requests; shown on the project page|Budget summary query · Budget card
EOF
)"

# title|milestone|date|kind
CEREMONIES="$(cat <<'EOF'
Sprint 1 — Planning|Sprint 1|2026-12-01|planning
Sprint 1 — Review & Retrospective|Sprint 1|2026-12-07|review
Sprint 2 — Planning|Sprint 2|2026-12-08|planning
Sprint 2 — Review & Retrospective|Sprint 2|2026-12-14|review
EOF
)"

# name|color|description
LABELS="$(cat <<'EOF'
type: user story|1D76DB|A backlog item written from the user's point of view
type: tech|5319E7|Technical task: setup, tooling, infrastructure, ceremony
type: bug|D73A4A|Something does not work as expected
type: epic|3E4B9E|A large body of work split into features and stories
priority: must|B60205|MoSCoW — Must have
priority: should|FBCA04|MoSCoW — Should have
priority: could|C2E0C6|MoSCoW — Could have
area: backend|0E8A16|Spring Boot / Java / PostgreSQL
area: frontend|E99695|Angular / Angular Material / Tailwind
area: devops|006B75|Docker, CI/CD, infrastructure
area: docs|0075CA|Documentation
epic: platform|BFD4F2|E1 Platform foundation
epic: identity|BFD4F2|E2 Identity & access
epic: teams-projects|BFD4F2|E3 Teams & projects
epic: backlog|BFD4F2|E4 Product backlog
epic: sprint-planning|BFD4F2|E5 Sprint planning
epic: kanban|BFD4F2|E6 Kanban & tracking
epic: dashboard|BFD4F2|E7 Dashboard
epic: delegation|BFD4F2|E8 Delegation (R2)
epic: budget|BFD4F2|E9 Budget (R3)
release: R1|0B3D91|Release 1 — core Scrum workflow
release: R2|5A32A3|Release 2 — delegation
release: R3|8B5A00|Release 3 — budget
blocked|000000|Waiting on something else
needs review|FBCA04|Ready for the lead's review
good first issue|7057FF|Good for newcomers
EOF
)"

# title|due|description
MILESTONES="$(cat <<'EOF'
Sprint 1|2026-12-07|2026-12-01 → 2026-12-07. Goal: foundations, login + API gateway, users, teams & projects, backlog hierarchy (epic → feature → story → task).
Sprint 2|2026-12-14|2026-12-08 → 2026-12-14. Goal: ranked backlog & Ready, releases & sprints, Kanban, PO acceptance, dashboard, load balancer, demo — R1 complete.
Bonus (R2/R3)|2026-12-14|Only if time is left: delegation (R2) and budget requests (R3).
EOF
)"

DOR_MD='- [ ] Written as "As a… I want… so that…" under a feature
- [ ] Acceptance criteria testable
- [ ] Estimated (1, 2, 3, 5, 8)
- [ ] Dependencies known
- [ ] Assignee chosen'

DOD_MD='- [ ] Feature branch → reviewed PR approved by the lead → squash-merged
- [ ] CI green (build, lint, tests)
- [ ] Unit tests for the business rules
- [ ] Acceptance criteria checked on `docker compose up`
- [ ] Swagger updated
- [ ] Issue closed and card in Done'

# ---------------------------------------------------------------------------
# Helpers
# ---------------------------------------------------------------------------
username_of() {
  case "$1" in
    Mohamed) printf '%s' "$LEAD_USERNAME" ;;
    Amina)   printf '%s' "$AMINA_USERNAME" ;;
    Tasnime) printf '%s' "$TASNIME_USERNAME" ;;
    Molka)   printf '%s' "$MOLKA_USERNAME" ;;
  esac
}
epic_field() { # epic_field E4 2 -> column 2 of the epic row
  printf '%s\n' "$EPICS" | awk -F'|' -v c="$1" -v n="$2" '$1==c {print $n}'
}
epic_title() { printf '[EPIC] %s %s' "$1" "$(epic_field "$1" 2)"; }
issue_title() { printf '[%s] %s' "$1" "$2"; }

refresh_cache() {
  gh api --paginate "repos/$REPO/issues?state=all&per_page=100" \
    --jq '.[] | select(.pull_request == null) | [.number, .id, .node_id, .html_url, .title] | @tsv' > "$CACHE" 2>/dev/null || : > "$CACHE"
}
# find_issue <exact-title-prefix> -> "number<TAB>id<TAB>node_id<TAB>url" or empty
find_issue() {
  awk -F'\t' -v p="$1" 'index($5, p) == 1 { print $1"\t"$2"\t"$3"\t"$4; exit }' "$CACHE"
}
gql_str() { local s=${1//\\/\\\\}; s=${s//\"/\\\"}; printf '"%s"' "$s"; }
gql() { gh api graphql -f query="$1" "${@:2}"; }

declare -A ASSIGNABLE
assignable() { # GET /repos/{r}/assignees/{user} → 204 if the user can be assigned
  if [ -z "${ASSIGNABLE[$1]:-}" ]; then
    gh api "repos/$REPO/assignees/$1" >/dev/null 2>&1 && ASSIGNABLE[$1]=yes || ASSIGNABLE[$1]=no
  fi
  [ "${ASSIGNABLE[$1]}" = yes ]
}

# create_issue <title> <bodyfile> <labels csv> <milestone|''> <assignee|''>  -> prints number
create_issue() {
  local args=(issue create -R "$REPO" --title "$1" --body-file "$2" --label "$3")
  [ -n "$4" ] && args+=(--milestone "$4")
  if [ -n "$5" ]; then
    if assignable "$5"; then args+=(--assignee "$5")
    else warn "@$5 is not assignable yet (invitation not accepted?): '$1' created unassigned — re-run the script later to assign it"; fi
  fi
  local url
  if ! url="$(gh "${args[@]}" 2>"$TMP/err")"; then
    warn "issue create failed for '$1': $(tr '\n' ' ' < "$TMP/err")"; return 1
  fi
  local num="${url##*/}"
  local meta; meta="$(gh api "repos/$REPO/issues/$num" --jq '[.number, .id, .node_id, .html_url, .title] | @tsv')"
  printf '%s\n' "$meta" >> "$CACHE"
  printf '%s' "$num"
  sleep 1   # stay under GitHub's content-creation secondary rate limit
}

# ---------------------------------------------------------------------------
# 0. Checks
# ---------------------------------------------------------------------------
step "Checks"
gh auth status >/dev/null 2>&1 || { echo "gh is not authenticated. Run: gh auth login" >&2; exit 1; }
SCOPES="$(gh auth status 2>&1 | grep -i 'token scopes' || true)"
log "  repo: $REPO   mode: $([ "$APPLY" = 1 ] && echo APPLY || echo DRY-RUN)"
log "  $SCOPES" | sed 's/^ *- */  /'
if [ "$SKIP_PROJECT" = 0 ] && ! printf '%s' "$SCOPES" | grep -q "'project'"; then
  warn "token lacks the 'project' scope: run 'gh auth refresh -s project' — skipping the Project step"
  SKIP_PROJECT=1
fi
gh repo view "$REPO" --json name >/dev/null 2>&1 || { echo "Cannot access $REPO" >&2; exit 1; }
refresh_cache

# Points check
log "  Backlog check:"
printf '%s\n' "$BACKLOG" | awk -F'|' '
  { n++; t+=$6; key=$9"|"$8; p[key]+=$6; m[$9]=1 }
  END {
    printf "    %d items, %d points\n", n, t
    split("Mohamed Amina Tasnime Molka", who, " ")
    for (i=1;i<=4;i++) { w=who[i]; printf "    %-8s S1 %2d + S2 %2d (+%d bonus)\n", w, p[w"|Sprint 1"], p[w"|Sprint 2"], p[w"|Bonus (R2/R3)"] }
  }'
UNASSIGNED_MEMBERS=()
for m in Amina Tasnime Molka; do [ -z "$(username_of "$m")" ] && UNASSIGNED_MEMBERS+=("$m"); done
[ ${#UNASSIGNED_MEMBERS[@]} -gt 0 ] && log "  No GitHub username for: ${UNASSIGNED_MEMBERS[*]} → their issues will be unassigned"

# Collaborators: an issue on a private repo can only be assigned to a collaborator.
step "Collaborators"
for m in Amina Tasnime Molka; do
  u="$(username_of "$m")"; [ -z "$u" ] && continue
  if gh api "repos/$REPO/collaborators/$u" >/dev/null 2>&1; then
    log "  = @$u ($m) is a collaborator"
  elif [ -n "$(gh api "repos/$REPO/invitations" --jq ".[] | select(.invitee.login == \"$u\") | .id" 2>/dev/null)" ]; then
    log "  = @$u ($m) already invited (invitation pending — they must accept it before being assignable)"
  else
    plan "invite @$u ($m) as collaborator (write)"
    if [ "$APPLY" = 1 ]; then
      gh api -X PUT "repos/$REPO/collaborators/$u" -f permission=push >/dev/null 2>"$TMP/err" \
        && log "    invitation sent — @$u must accept it (github.com/$REPO/invitations) before being assignable" \
        || warn "invite @$u: $(cat "$TMP/err")"
    fi
  fi
done

# ---------------------------------------------------------------------------
# 1. Labels
# ---------------------------------------------------------------------------
step "Labels"
EXISTING_LABELS="$(gh label list -R "$REPO" --limit 300 --json name --jq '.[].name')"
L_NEW=0; L_REUSED=0
while IFS='|' read -r name color desc; do
  if printf '%s\n' "$EXISTING_LABELS" | grep -qxF "$name"; then
    L_REUSED=$((L_REUSED+1)); log "  = $name (exists, reused)"
  else
    L_NEW=$((L_NEW+1)); plan "label '$name' #$color"
    if [ "$APPLY" = 1 ]; then
      gh label create "$name" -R "$REPO" --color "$color" --description "$desc" >/dev/null 2>"$TMP/err" \
        || warn "label '$name': $(cat "$TMP/err")"
    fi
  fi
done <<< "$LABELS"
REPORT+=("Labels: $L_NEW created, $L_REUSED reused")

# ---------------------------------------------------------------------------
# 2. Milestones
# ---------------------------------------------------------------------------
step "Milestones"
EXISTING_MS="$(gh api "repos/$REPO/milestones?state=all&per_page=100" --jq '.[].title')"
while IFS='|' read -r title due desc; do
  if printf '%s\n' "$EXISTING_MS" | grep -qxF "$title"; then
    log "  = $title (exists, reused)"
  else
    plan "milestone '$title' due $due"
    if [ "$APPLY" = 1 ]; then
      gh api "repos/$REPO/milestones" -f title="$title" -f description="$desc" -f due_on="${due}T12:00:00Z" >/dev/null 2>"$TMP/err" \
        || warn "milestone '$title': $(cat "$TMP/err")"
    fi
  fi
done <<< "$MILESTONES"

# ---------------------------------------------------------------------------
# 3. Epic issues
# ---------------------------------------------------------------------------
step "Epics"
declare -A EPIC_NUM
while IFS='|' read -r code name elabel release desc; do
  title="$(epic_title "$code")"
  found="$(find_issue "$title")"
  if [ -n "$found" ]; then
    EPIC_NUM[$code]="${found%%$'\t'*}"; log "  = #${EPIC_NUM[$code]} $title (exists, reused)"; continue
  fi
  body="$TMP/epic-$code.md"
  {
    printf '## %s %s\n\n%s\n\n' "$code" "$name" "$desc"
    printf '**Release:** %s\n\n## Features\n' "$release"
    printf '%s\n' "$BACKLOG" | awk -F'|' -v c="$code" '$3==c { if (!(($4) in seen)) { seen[$4]=1; order[++n]=$4 } items[$4]=items[$4] (items[$4]?", ":"") $1 }
      END { for (i=1;i<=n;i++) printf "- **%s** — %s\n", order[i], items[order[i]] }'
    printf '\nThe backlog items are attached below as **sub-issues**.\n'
  } > "$body"
  plan "epic issue '$title'"
  if [ "$APPLY" = 1 ]; then
    num="$(create_issue "$title" "$body" "type: epic,epic: $elabel,release: $release" "" "")" && EPIC_NUM[$code]="$num" && log "    → #$num"
  else
    EPIC_NUM[$code]="?"
  fi
done <<< "$EPICS"

# ---------------------------------------------------------------------------
# 4. Backlog issues
# ---------------------------------------------------------------------------
step "Backlog issues"
declare -A ITEM_NUM
B_NEW=0; B_REUSED=0
while IFS='|' read -r id type epic feature title pts prio ms member areas ac tasks; do
  ititle="$(issue_title "$id" "$title")"
  found="$(find_issue "[$id]")"
  if [ -n "$found" ]; then
    ITEM_NUM[$id]="${found%%$'\t'*}"; B_REUSED=$((B_REUSED+1)); log "  = #${ITEM_NUM[$id]} [$id] (exists, reused)"
    # Only fills a missing assignee; never replaces one that is already set.
    want="$(username_of "$member")"
    if [ -n "$want" ] && [ -z "$(gh issue view "${ITEM_NUM[$id]}" -R "$REPO" --json assignees --jq '.assignees[].login')" ]; then
      plan "assign #${ITEM_NUM[$id]} [$id] to @$want"
      [ "$APPLY" = 1 ] && { gh issue edit "${ITEM_NUM[$id]}" -R "$REPO" --add-assignee "$want" >/dev/null 2>"$TMP/err" || warn "assign #${ITEM_NUM[$id]}: $(cat "$TMP/err")"; }
    fi
    continue
  fi
  release="$(epic_field "$epic" 4)"; elabel="$(epic_field "$epic" 3)"
  labels="type: $([ "$type" = story ] && echo 'user story' || echo tech),priority: ${prio,,},epic: $elabel,release: $release"
  IFS=',' read -ra arr <<< "$areas"; for a in "${arr[@]}"; do labels+=",area: $a"; done
  assignee="$(username_of "$member")"
  body="$TMP/$id.md"
  {
    printf '| | |\n|---|---|\n'
    printf '| **Epic** | #%s %s %s |\n' "${EPIC_NUM[$epic]}" "$epic" "$(epic_field "$epic" 2)"
    printf '| **Feature** | %s |\n| **Story points** | %s |\n| **Priority** | %s |\n| **Sprint** | %s |\n| **Owner** | %s |\n\n' \
      "$feature" "$pts" "$prio" "$ms" "$member${assignee:+ (@$assignee)}"
    printf '## Description\n%s\n\n' "$title"
    printf '## Acceptance criteria\n'
    printf '%s\n' "$ac" | tr ';' '\n' | sed 's/^ *//; s/ *$//; /^$/d; s/^/- [ ] /'
    printf '\n## Tasks\n'
    printf '%s\n' "$tasks" | sed 's/ · /\n/g' | sed 's/^ *//; s/ *$//; /^$/d; s/^/- [ ] /'
    printf '\n## Definition of Done\n%s\n' "$DOD_MD"
  } > "$body"
  B_NEW=$((B_NEW+1))
  plan "$ititle  [$pts pts · $ms · ${assignee:-unassigned}]"
  if [ "$APPLY" = 1 ]; then
    num="$(create_issue "$ititle" "$body" "$labels" "$ms" "$assignee")" && ITEM_NUM[$id]="$num" && log "    → #$num"
  fi
done <<< "$BACKLOG"
REPORT+=("Backlog issues: $B_NEW created, $B_REUSED reused")

# ---------------------------------------------------------------------------
# 5. Sub-issues (epic → backlog items)
# ---------------------------------------------------------------------------
step "Sub-issues"
SUB_FALLBACK=0
if [ "$APPLY" = 1 ]; then
  for code in E1 E2 E3 E4 E5 E6 E7 E8 E9; do
    enum="${EPIC_NUM[$code]:-}"; [ -z "$enum" ] && continue
    existing="$(gh api --paginate "repos/$REPO/issues/$enum/sub_issues?per_page=100" --jq '.[].number' 2>/dev/null || true)"
    fallback_list=""
    while IFS='|' read -r id _ epic _; do
      [ "$epic" = "$code" ] || continue
      cnum="${ITEM_NUM[$id]:-}"; [ -z "$cnum" ] && continue
      if printf '%s\n' "$existing" | grep -qx "$cnum"; then continue; fi
      cid="$(awk -F'\t' -v n="$cnum" '$1==n {print $2; exit}' "$CACHE")"
      if gh api -X POST "repos/$REPO/issues/$enum/sub_issues" -F sub_issue_id="$cid" >/dev/null 2>"$TMP/err"; then
        log "  + #$cnum → epic #$enum"
      else
        warn "sub-issue #$cnum → #$enum failed: $(tr '\n' ' ' < "$TMP/err")"
        fallback_list+="- [ ] #$cnum"$'\n'; SUB_FALLBACK=1
      fi
    done <<< "$BACKLOG"
    if [ -n "$fallback_list" ]; then
      cur="$(gh issue view "$enum" -R "$REPO" --json body --jq .body)"
      printf '%s\n\n## Backlog items\n%s' "$cur" "$fallback_list" > "$TMP/fb.md"
      gh issue edit "$enum" -R "$REPO" --body-file "$TMP/fb.md" >/dev/null && log "  ~ epic #$enum: task-list fallback added"
    fi
  done
else
  plan "attach each backlog issue to its epic via POST /repos/$REPO/issues/{epic}/sub_issues"
fi
[ "$SUB_FALLBACK" = 1 ] && REPORT+=("Sub-issues: some links fell back to task lists (see warnings)")

# ---------------------------------------------------------------------------
# 6. Ceremony issues
# ---------------------------------------------------------------------------
step "Scrum ceremonies"
declare -A CER_NUM
while IFS='|' read -r title ms date kind; do
  found="$(find_issue "$title")"
  if [ -n "$found" ]; then CER_NUM[$title]="${found%%$'\t'*}"; log "  = #${CER_NUM[$title]} $title (exists, reused)"; continue; fi
  body="$TMP/cer.md"
  if [ "$kind" = planning ]; then
    goal="$(printf '%s\n' "$MILESTONES" | awk -F'|' -v m="$ms" '$1==m {print $3}')"
    cat > "$body" <<EOF
**Date:** $date · **Facilitator:** @$LEAD_USERNAME · **Milestone:** $ms

## Sprint goal
$goal

## Checklist
- [ ] Sprint goal agreed by the team
- [ ] Every item in the sprint meets the Definition of Ready
- [ ] Capacity per member checked against the committed points
- [ ] Commitment: items moved to \`To do\` on the board, assignees set
- [ ] Dependencies and risks noted below

## Commitment
| Member | Items | Points |
|---|---|---|
| Mohamed | | |
| Amina | | |
| Tasnime | | |
| Molka | | |

## Risks / dependencies
-
EOF
  else
    cat > "$body" <<EOF
**Date:** $date · **Facilitator:** @$LEAD_USERNAME · **Milestone:** $ms

## Sprint review
- [ ] Demo of every Done item on a fresh \`docker compose up\`
- [ ] Sprint goal reached? (yes / partly / no)
- [ ] Done points vs committed points:
- [ ] Unfinished items moved back to the backlog (Ready)

## Retrospective
### What went well
-
### What to improve
-
### Actions (owner + issue)
- [ ]
EOF
  fi
  plan "ceremony issue '$title' (@$LEAD_USERNAME, $ms)"
  if [ "$APPLY" = 1 ]; then
    num="$(create_issue "$title" "$body" "type: tech" "$ms" "$LEAD_USERNAME")" && CER_NUM[$title]="$num" && log "    → #$num"
  fi
done <<< "$CEREMONIES"

# ---------------------------------------------------------------------------
# 7. GitHub Project (Projects v2)
# ---------------------------------------------------------------------------
step "GitHub Project"
PROJECT_URL=""
declare -A FID OPT ITER FTYPE
load_fields() {
  FID=(); OPT=(); ITER=(); FTYPE=()
  local q='query($id:ID!){ node(id:$id){ ... on ProjectV2 { fields(first:50){ nodes{
    ... on ProjectV2FieldCommon { id name dataType }
    ... on ProjectV2SingleSelectField { options { id name } }
    ... on ProjectV2IterationField { configuration { iterations { id title } } } } } } } }'
  while IFS=$'\t' read -r kind a b c d; do
    case "$kind" in
      F) FID[$a]="$b"; FTYPE[$a]="$c" ;;
      O) OPT["$a|$b"]="$c" ;;
      I) ITER["$a|$b"]="$c" ;;
    esac
  done < <(gql "$q" -F id="$PID" --jq '.data.node.fields.nodes[] |
      (["F", .name, .id, .dataType] | @tsv),
      ((.options // [])[] as $o | ["O", .name, $o.name, $o.id] | @tsv),
      ((.configuration.iterations // [])[] as $i | ["I", .name, $i.title, $i.id] | @tsv)')
}
opts_literal() { # "Name:COLOR:desc;..." -> GraphQL option list
  local out="" IFS=';' item n c d
  for item in $1; do
    IFS=':' read -r n c d <<< "$item"
    out+="{name:$(gql_str "$n"),color:$c,description:$(gql_str "$d")},"
  done
  printf '[%s]' "${out%,}"
}
EPIC_OPTS="$(printf '%s\n' "$EPICS" | awk -F'|' '{printf "%s%s %s:BLUE:%s", (NR>1?";":""), $1, $2, $2}')"
AREA_OPTS="Full-stack:PURPLE:Backend + frontend;Backend:GREEN:Spring Boot;Frontend:PINK:Angular;DevOps:BLUE:Docker and CI;Docs:GRAY:Documentation"
PRIO_OPTS="Must:RED:Must have;Should:YELLOW:Should have;Could:GRAY:Could have"
STATUS_OPTS="Backlog:GRAY:Not yet ready for a sprint;Ready:BLUE:Meets the Definition of Ready;To do:YELLOW:Planned in the current sprint;In progress:ORANGE:Being worked on;In review:PURPLE:PR open, waiting for review;Done:GREEN:Meets the Definition of Done"

if [ "$SKIP_PROJECT" = 1 ]; then
  log "  skipped"
elif [ "$APPLY" = 0 ]; then
  plan "find or create user project '$PROJECT_TITLE', link it to $REPO"
  plan "Status options: Backlog, Ready, To do, In progress, In review, Done"
  plan "fields: Story points (number), Priority, Epic, Area (single select), Sprint (iteration: Sprint 1 2026-12-01 7d, Sprint 2 2026-12-08 7d)"
  plan "add every issue; set Status (S1 → To do, S2 → Ready, Bonus/epics → Backlog), points, priority, epic, area, sprint — only for items new to the project"
  plan "views: Sprint board (board, sprint:@current), Product backlog (table), By member (board), Roadmap (roadmap)"
else
  read -r PNUM PID PROJECT_URL < <(gh project list --owner "$OWNER" --limit 100 --format json \
     --jq ".projects[] | select(.title == \"$PROJECT_TITLE\") | [.number, .id, .url] | @tsv" | head -1)
  if [ -z "${PID:-}" ]; then
    read -r PNUM PID PROJECT_URL < <(gh project create --owner "$OWNER" --title "$PROJECT_TITLE" --format json --jq '[.number, .id, .url] | @tsv')
    log "  + project #$PNUM created: $PROJECT_URL"
    gql "mutation{ updateProjectV2(input:{projectId:\"$PID\", shortDescription:$(gql_str "AgileFlow Scrum board — Sprint 1 & 2 (R1), bonus R2/R3")}){ projectV2{ id } } }" >/dev/null 2>&1 || true
  else
    log "  = project #$PNUM exists, reused: $PROJECT_URL"
  fi
  gh project link "$PNUM" --owner "$OWNER" --repo "$REPO" >/dev/null 2>&1 && log "  + linked to $REPO" || log "  = already linked to $REPO (or link refused)"

  load_fields
  # Status options
  cur_status="$(for k in "${!OPT[@]}"; do [[ $k == Status\|* ]] && printf '%s\n' "${k#Status|}"; done | sort | tr '\n' ',')"
  want_status="$(printf 'Backlog\nDone\nIn progress\nIn review\nReady\nTo do\n' | tr '\n' ',')"
  if [ "$cur_status" != "$want_status" ]; then
    if [ -n "$(gh project item-list "$PNUM" --owner "$OWNER" --limit 1 --format json --jq '.items[0].id // empty')" ]; then
      warn "Status field has other options and the project already has items: not changing them (would clear values)"
    else
      gql "mutation{ updateProjectV2Field(input:{fieldId:\"${FID[Status]}\", singleSelectOptions:$(opts_literal "$STATUS_OPTS")}){ projectV2Field{ ... on ProjectV2SingleSelectField { id } } } }" >/dev/null 2>"$TMP/err" \
        && log "  + Status options set" || warn "Status options: $(cat "$TMP/err")"
    fi
  else
    log "  = Status options already set"
  fi
  # Custom fields
  mkfield() { # name type extra
    if [ -n "${FID[$1]:-}" ]; then log "  = field '$1' exists"; return; fi
    gql "mutation{ createProjectV2Field(input:{projectId:\"$PID\", name:$(gql_str "$1"), dataType:$2 $3}){ projectV2Field{ ... on ProjectV2FieldCommon { id } } } }" >/dev/null 2>"$TMP/err" \
      && log "  + field '$1' ($2)" || warn "field '$1': $(tr '\n' ' ' < "$TMP/err")"
  }
  mkfield "Story points" NUMBER ""
  mkfield "Priority" SINGLE_SELECT ", singleSelectOptions:$(opts_literal "$PRIO_OPTS")"
  mkfield "Epic" SINGLE_SELECT ", singleSelectOptions:$(opts_literal "$EPIC_OPTS")"
  mkfield "Area" SINGLE_SELECT ", singleSelectOptions:$(opts_literal "$AREA_OPTS")"
  mkfield "Sprint" ITERATION ', iterationConfiguration:{startDate:"2026-12-01", duration:7, iterations:[{title:"Sprint 1", startDate:"2026-12-01", duration:7},{title:"Sprint 2", startDate:"2026-12-08", duration:7}]}'
  load_fields
  [ -z "${FID[Sprint]:-}" ] && warn "Sprint iteration field missing: add it in the UI (Settings → + New field → Iteration 'Sprint', start 2026-12-01, 1 week); the milestone is used meanwhile"

  # Items already in the project (never overwrite their values)
  declare -A IN_PROJECT
  while read -r n; do [ -n "$n" ] && IN_PROJECT[$n]=1; done < <(gh project item-list "$PNUM" --owner "$OWNER" --limit 500 --format json --jq '.items[].content.number // empty')

  set_item() { # number status points prio epicopt areaopt sprint
    local num=$1 node itemid m=""
    node="$(awk -F'\t' -v n="$num" '$1==n {print $3; exit}' "$CACHE")"
    [ -z "$node" ] && { warn "no node id for #$num"; return; }
    itemid="$(gql "mutation{ addProjectV2ItemById(input:{projectId:\"$PID\", contentId:\"$node\"}){ item{ id } } }" --jq '.data.addProjectV2ItemById.item.id' 2>"$TMP/err")" \
      || { warn "add #$num to project: $(cat "$TMP/err")"; return; }
    if [ -n "${IN_PROJECT[$num]:-}" ]; then log "  = #$num already in project (values kept)"; return; fi
    upd() { m+="$1: updateProjectV2ItemFieldValue(input:{projectId:\"$PID\", itemId:\"$itemid\", fieldId:\"$2\", value:{$3}}){ clientMutationId } "; }
    [ -n "$2" ] && [ -n "${OPT[Status|$2]:-}" ]       && upd s "${FID[Status]}" "singleSelectOptionId:\"${OPT[Status|$2]}\""
    [ -n "$3" ] && [ -n "${FID[Story points]:-}" ]     && upd p "${FID[Story points]}" "number:$3"
    [ -n "$4" ] && [ -n "${OPT[Priority|$4]:-}" ]     && upd r "${FID[Priority]}" "singleSelectOptionId:\"${OPT[Priority|$4]}\""
    [ -n "$5" ] && [ -n "${OPT[Epic|$5]:-}" ]         && upd e "${FID[Epic]}" "singleSelectOptionId:\"${OPT[Epic|$5]}\""
    [ -n "$6" ] && [ -n "${OPT[Area|$6]:-}" ]         && upd a "${FID[Area]}" "singleSelectOptionId:\"${OPT[Area|$6]}\""
    [ -n "$7" ] && [ -n "${ITER[Sprint|$7]:-}" ]      && upd i "${FID[Sprint]}" "iterationId:\"${ITER[Sprint|$7]}\""
    if [ -n "$m" ]; then
      gql "mutation{ $m }" >/dev/null 2>"$TMP/err" && log "  + #$num added ($2)" || warn "fields of #$num: $(tr '\n' ' ' < "$TMP/err")"
    else
      log "  + #$num added"
    fi
  }
  status_for() { case "$1" in "Sprint 1") echo "To do" ;; "Sprint 2") echo "Ready" ;; *) echo "Backlog" ;; esac; }
  area_for() { case "$1" in backend,frontend) echo Full-stack ;; backend) echo Backend ;; frontend) echo Frontend ;; devops*) echo DevOps ;; docs*) echo Docs ;; esac; }
  sprint_for() { case "$1" in "Sprint 1"|"Sprint 2") echo "$1" ;; esac; }

  for code in E1 E2 E3 E4 E5 E6 E7 E8 E9; do
    [ -n "${EPIC_NUM[$code]:-}" ] && set_item "${EPIC_NUM[$code]}" Backlog "" "" "$code $(epic_field "$code" 2)" "" ""
  done
  while IFS='|' read -r id type epic feature title pts prio ms member areas ac tasks; do
    [ -n "${ITEM_NUM[$id]:-}" ] && set_item "${ITEM_NUM[$id]}" "$(status_for "$ms")" "$pts" "$prio" "$epic $(epic_field "$epic" 2)" "$(area_for "$areas")" "$(sprint_for "$ms")"
  done <<< "$BACKLOG"
  while IFS='|' read -r title ms date kind; do
    [ -n "${CER_NUM[$title]:-}" ] && set_item "${CER_NUM[$title]}" "$(status_for "$ms")" "" "" "" "" "$(sprint_for "$ms")"
  done <<< "$CEREMONIES"

  # Views
  EXISTING_VIEWS="$(gql 'query($id:ID!){ node(id:$id){ ... on ProjectV2 { views(first:50){ nodes{ name } } } } }' -F id="$PID" --jq '.data.node.views.nodes[].name')"
  mkview() { # name layout filter
    if printf '%s\n' "$EXISTING_VIEWS" | grep -qxF "$1"; then log "  = view '$1' exists"; return; fi
    local vid
    vid="$(gql "mutation{ createProjectV2View(input:{projectId:\"$PID\", name:$(gql_str "$1"), layout:$2}){ projectV2View{ id } } }" --jq '.data.createProjectV2View.projectV2View.id' 2>"$TMP/err")" \
      || { warn "view '$1': $(tr '\n' ' ' < "$TMP/err")"; return; }
    log "  + view '$1' ($2)"
    if [ -n "$3" ]; then
      gql "mutation{ updateProjectV2View(input:{viewId:\"$vid\", filter:$(gql_str "$3")}){ projectV2View{ id } } }" >/dev/null 2>"$TMP/err" \
        && log "    filter: $3" || warn "filter of view '$1': $(tr '\n' ' ' < "$TMP/err")"
    fi
  }
  mkview "Sprint board" BOARD_LAYOUT "sprint:@current"
  mkview "Product backlog" TABLE_LAYOUT "-status:Done"
  mkview "By member" BOARD_LAYOUT ""
  mkview "Roadmap" ROADMAP_LAYOUT ""
  REPORT+=("Project: $PROJECT_URL")
fi

# ---------------------------------------------------------------------------
# 8. Branch protection on main
# ---------------------------------------------------------------------------
step "Branch protection (main)"
PROTECTION_JSON='{
  "required_status_checks": { "strict": false, "contexts": [] },
  "enforce_admins": false,
  "required_pull_request_reviews": { "dismiss_stale_reviews": true, "require_code_owner_reviews": true, "required_approving_review_count": 1 },
  "restrictions": null,
  "allow_force_pushes": false,
  "allow_deletions": false
}'
if [ "$SKIP_PROTECTION" = 1 ]; then
  log "  skipped"
elif [ "$APPLY" = 0 ]; then
  plan "PUT branches/main/protection: PR required, 1 code-owner approval, dismiss stale reviews, no force push, no deletion, status checks empty (add CI checks after TS-05)"
else
  if out="$(printf '%s' "$PROTECTION_JSON" | gh api -X PUT "repos/$REPO/branches/main/protection" --input - 2>&1)"; then
    log "  + protection applied on main"; REPORT+=("Branch protection: applied on main")
  else
    warn "branch protection refused: $(printf '%s' "$out" | tr '\n' ' ' | cut -c1-300)"
    REPORT+=("Branch protection: NOT applied (see warnings)")
  fi
fi

# ---------------------------------------------------------------------------
# Summary
# ---------------------------------------------------------------------------
step "Summary"
for r in "${REPORT[@]}"; do log "  $r"; done
if [ "$APPLY" = 1 ]; then
  refresh_cache
  log "  Issues in $REPO:"
  sort -n "$CACHE" | awk -F'\t' '{ printf "    #%-3s %s\n", $1, $5 }'
fi
[ ${#UNASSIGNED_MEMBERS[@]} -gt 0 ] && log "  Unassigned (no username yet): ${UNASSIGNED_MEMBERS[*]}"
if [ ${#WARNINGS[@]} -gt 0 ]; then
  log "  Warnings:"; for w in "${WARNINGS[@]}"; do log "   - $w"; done
fi
[ "$APPLY" = 0 ] && log "  Dry run only. Re-run with --apply to make the changes."
exit 0
