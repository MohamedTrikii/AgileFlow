#!/usr/bin/env sh
# Start the AgileFlow stack (postgres, backend, gateway, frontend) with Docker Compose.
# Usage: ./start.sh [--no-build] [--db-port]
#   --no-build  start the existing images, without rebuilding them
#   --db-port   also expose PostgreSQL on 127.0.0.1 (docker-compose.db-port.yml)
set -eu
cd "$(dirname "$0")"

build="--build"
files="-f docker-compose.yml"
for arg in "$@"; do
  case "$arg" in
    --no-build) build="" ;;
    --db-port)  files="$files -f docker-compose.db-port.yml" ;;
    -h|--help)  sed -n '2,5p' "$0" | sed 's/^# \{0,1\}//'; exit 0 ;;
    *) echo "Unknown option: $arg (see --help)" >&2; exit 1 ;;
  esac
done

if ! command -v docker >/dev/null 2>&1; then
  echo "Docker is not installed. Install Docker Desktop (or Docker Engine + Compose v2)." >&2
  exit 1
fi
if ! docker info >/dev/null 2>&1; then
  echo "Docker is not running. Start Docker Desktop and try again." >&2
  exit 1
fi

if [ ! -f .env ]; then
  cp .env.example .env
  echo "Created .env from .env.example."
  echo "  -> Change POSTGRES_PASSWORD, JWT_SECRET and ADMIN_PASSWORD in .env before sharing this machine."
fi

env_value() {
  value=$(grep -E "^$1=" .env 2>/dev/null | tail -n 1 | cut -d= -f2- | tr -d '\r')
  echo "${value:-$2}"
}

echo "Starting AgileFlow (first build can take a few minutes)..."
# --wait returns once every service is healthy, or fails if one is not.
# shellcheck disable=SC2086
if ! docker compose $files up -d $build --wait --wait-timeout 300; then
  echo "" >&2
  echo "A service did not become healthy. Check: docker compose ps  /  docker compose logs <service>" >&2
  exit 1
fi

frontend_port=$(env_value FRONTEND_PORT 4200)
gateway_port=$(env_value GATEWAY_PORT 8080)
echo ""
echo "AgileFlow is running:"
echo "  Application  http://localhost:$frontend_port"
echo "  API          http://localhost:$gateway_port/api"
echo "  Swagger UI   http://localhost:$gateway_port/swagger-ui.html"
echo "Stop it with ./stop.sh"
