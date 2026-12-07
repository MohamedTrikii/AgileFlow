#!/usr/bin/env bash
# Publishes the increment of sprint N on main as one commit, "Sprint N — v0.N.0", and tags it.
# The commit holds exactly the files of develop at the end of the sprint; its parent is the previous sprint
# on main, and its message lists the tasks of the sprint (trailer "Sprint: N" on develop).
# It only builds the commit and the tag locally; it never pushes.
#
# Usage: scripts/git/release-sprint.sh <N>
set -euo pipefail

if [ $# -ne 1 ]; then
  sed -n '2,7p' "$0" | sed 's/^# \{0,1\}//'
  exit 2
fi
sprint=$1 version="v0.$1.0"

git fetch -q origin --tags
if git rev-parse -q --verify "refs/tags/$version" >/dev/null; then
  echo "error: $version already exists" >&2
  exit 1
fi
if [ "$(git rev-parse origin/main^{tree})" = "$(git rev-parse origin/develop^{tree})" ]; then
  echo "error: develop has nothing that main lacks" >&2
  exit 1
fi

tasks=$(git log --reverse --format='%H' origin/develop | while read -r c; do
  if git log -1 --format=%B "$c" | grep -qx "Sprint: $sprint"; then
    git log -1 --format='- %s' "$c"
  fi
done)
if [ -z "$tasks" ]; then
  echo "error: no task on develop has the trailer 'Sprint: $sprint'" >&2
  exit 1
fi

message=$(printf '%s\n\n%s\n%s\n\n%s\n%s\n' \
  "Sprint $sprint — $version" \
  "The increment of Sprint $sprint, as reviewed. Tasks delivered:" \
  "$tasks" \
  "Sprint: $sprint" \
  "Release: $version")

commit=$(git commit-tree "$(git rev-parse origin/develop^{tree})" -p origin/main -m "$message")
git branch -f main "$commit"
git tag -a "$version" -m "AgileFlow $version — Sprint $sprint increment" "$commit"
git log -1 --format='%h %s%n%n%b' main
echo "main -> $(git rev-parse --short main), tag $version."
echo "Check them, then publish with: git push origin main $version && gh release create $version --verify-tag"
