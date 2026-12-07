#!/usr/bin/env sh
# Stop the AgileFlow stack.
# Usage: ./stop.sh [--reset]
#   --reset  also delete the database volume, i.e. ALL data (asks for confirmation)
set -eu
cd "$(dirname "$0")"

case "${1:-}" in
  "")
    docker compose down
    echo "AgileFlow is stopped. Data is kept; start again with ./start.sh"
    ;;
  --reset)
    printf "This deletes ALL AgileFlow data (postgres-data volume). Type 'yes' to continue: "
    read -r answer
    if [ "$answer" != "yes" ]; then
      echo "Cancelled."
      exit 1
    fi
    docker compose down -v
    echo "AgileFlow is stopped and its database is deleted."
    ;;
  -h|--help) sed -n '2,4p' "$0" | sed 's/^# \{0,1\}//' ;;
  *) echo "Unknown option: $1 (see --help)" >&2; exit 1 ;;
esac
