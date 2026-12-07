#!/usr/bin/env bash
# Checks that every requirement is traced to its spec, its tests and its delivery (TS-09).
# Fails when:
#   - a story (US-xx) delivered by a "Task NN" commit has no spec in docs/specs/;
#   - a spec in docs/specs/ has no row in docs/traceability.md;
#   - a test named in docs/traceability.md does not exist;
#   - a Task NN named in docs/traceability.md is not in the history;
#   - a test method named in a spec (`Class.method`) does not exist.
# Usage: scripts/quality/check-traceability.sh   (from the repository root, with the full history)
set -euo pipefail

MATRIX=docs/traceability.md
SPECS=docs/specs
errors=0
fail() {
  echo "::error::$1"
  errors=$((errors + 1))
}

[ -f "$MATRIX" ] || { echo "::error::$MATRIX is missing"; exit 1; }
tracked=$(git ls-files)
tasks=$(git log --format=%s HEAD | sed -n 's/^Task \([0-9][0-9]*\) — .*/\1/p' | awk '{print $1 + 0}' | sort -u)

# 1. Every delivered story has a spec.
while read -r story; do
  [ -z "$story" ] && continue
  ls "$SPECS/$story"-*.md >/dev/null 2>&1 || fail "$story is delivered by a Task commit but has no spec in $SPECS/"
done < <(git log --format=%s HEAD | grep '^Task [0-9]* — ' | grep -oE 'US-[0-9]{2}' | sort -u)

# 2. Every spec has a row in the matrix.
for spec in "$SPECS"/*.md; do
  name=$(basename "$spec")
  grep -q "(specs/$name)" "$MATRIX" || fail "$name has no row in $MATRIX"
done

# 3. Every test named in the matrix exists.
while read -r test; do
  case "$test" in
    *.spec.ts) pattern="/$test" ;;
    *) pattern="/$test.java" ;;
  esac
  grep -q -- "$pattern\$" <<< "$tracked" || fail "$test is named in $MATRIX but does not exist"
done < <(grep -oE '`[A-Z][A-Za-z0-9]*Test[A-Za-z0-9]*`|`[a-z][a-z0-9.-]*\.spec\.ts`' "$MATRIX" | tr -d '`' | sort -u)

# 4. Every Task named in the matrix is in the history.
while read -r task; do
  grep -qx "$((10#$task))" <<< "$tasks" || fail "Task $task is named in $MATRIX but is not in the history"
done < <(grep -E '^\| (US|TS)-[0-9]{2} ' "$MATRIX" | awk -F'|' '{gsub(/ /, "", $(NF-2)); print $(NF-2)}')

# 5. Every test method named in a spec (`Class.method`) exists in that class.
while IFS=. read -r class method; do
  file=$(grep -- "/$class.java\$" <<< "$tracked" | head -1)
  if [ -z "$file" ]; then
    fail "$class.$method is named in a spec but $class does not exist"
  elif ! grep -qE "void $method\(" "$file"; then
    fail "$class.$method is named in a spec but $class has no such test"
  fi
done < <(grep -ohE '`[A-Z][A-Za-z0-9]*Test\.[a-z][A-Za-z0-9]*`' "$SPECS"/*.md | tr -d '`' | sort -u)

if [ "$errors" -gt 0 ]; then
  echo "Traceability: $errors problem(s)."
  exit 1
fi
echo "Traceability: $(grep -cE '^\| (US|TS)-[0-9]{2} ' "$MATRIX") items traced, every spec, test and task found."
