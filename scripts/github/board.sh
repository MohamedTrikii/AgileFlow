#!/usr/bin/env bash
# Move an issue's card on the "AgileFlow — Scrum" board.
# Usage: scripts/github/board.sh <issue-number> "<status>"
#   status: Backlog | Ready | To do | In progress | In review | Done
set -euo pipefail
OWNER="MohamedTrikii"; REPO="MohamedTrikii/AgileFlow"; TITLE="AgileFlow — Scrum"
[ $# -eq 2 ] || { sed -n '2,4p' "$0"; exit 2; }
num="$1"; status="$2"
read -r pnum pid < <(gh project list --owner "$OWNER" --limit 100 --format json \
  --jq ".projects[] | select(.title == \"$TITLE\") | [.number, .id] | @tsv" | head -1)
[ -n "${pid:-}" ] || { echo "Project '$TITLE' not found" >&2; exit 1; }
read -r fid oid < <(gh project field-list "$pnum" --owner "$OWNER" --format json \
  --jq ".fields[] | select(.name == \"Status\") | [.id, (.options[] | select(.name == \"$status\") | .id)] | @tsv")
[ -n "${oid:-}" ] || { echo "Unknown status '$status'" >&2; exit 1; }
item="$(gh project item-add "$pnum" --owner "$OWNER" --url "https://github.com/$REPO/issues/$num" --format json --jq .id)"
gh project item-edit --id "$item" --project-id "$pid" --field-id "$fid" --single-select-option-id "$oid" >/dev/null
echo "#$num → $status"
