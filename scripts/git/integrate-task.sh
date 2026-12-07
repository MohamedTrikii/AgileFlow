#!/usr/bin/env bash
# Adds one finished task to develop as a single numbered commit: "Task NN — <label> (#issue)".
# The commit takes the exact files of the reviewed branch (its CI is green) and lists its original commits.
# It only builds the commit and points the local develop at it; it never pushes.
#
# Usage: scripts/git/integrate-task.sh <NN> "<label>" <issue> <sprint> <pr> [source]
#   source: the reviewed branch; by default the head branch of the PR. It must start from origin/develop.
# Example: scripts/git/integrate-task.sh 33 "TS-09 Requirements traced to tests and delivery" 83 3 91
set -euo pipefail

if [ $# -lt 5 ]; then
  sed -n '2,9p' "$0" | sed 's/^# \{0,1\}//'
  exit 2
fi
num=$1 label=$2 issue=$3 sprint=$4 pr=$5
source=${6:-origin/$(gh pr view "$pr" --json headRefName -q .headRefName)}

git fetch -q origin
if ! git merge-base --is-ancestor origin/develop "$source"; then
  echo "error: $source does not start from origin/develop; rebase it first" >&2
  exit 1
fi
if git log --format=%s origin/develop | grep -q "^Task $num "; then
  echo "error: Task $num is already on develop" >&2
  exit 1
fi

commits=$(git log --no-merges --reverse --format='- %s' "origin/develop..$source")
if [ -z "$commits" ]; then
  echo "error: $source has nothing that develop lacks" >&2
  exit 1
fi
title=$(gh issue view "$issue" --json title -q .title 2>/dev/null || echo "$label")

message=$(printf '%s\n\n%s\n\n%s\n%s\n\n%s\n%s\n%s\n%s\n' \
  "Task $num — $label (#$issue)" \
  "$title" \
  "What this task delivered, in its original commits:" \
  "$commits" \
  "Task: $num" \
  "Sprint: $sprint" \
  "Pull request: #$pr" \
  "Refs: #$issue")

commit=$(git commit-tree "$(git rev-parse "$source^{tree}")" -p origin/develop -m "$message")
git branch -f develop "$commit"
git log -1 --stat --format='%h %s%n' develop | tail -n 3
echo
echo "develop -> $(git rev-parse --short develop). Check it, then publish with: git push origin develop"
