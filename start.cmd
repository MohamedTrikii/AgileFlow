@echo off
rem Start the AgileFlow stack (postgres, backend, gateway, frontend) with Docker Compose.
rem Usage: start.cmd [--no-build] [--db-port]
rem   --no-build  start the existing images, without rebuilding them
rem   --db-port   also expose PostgreSQL on 127.0.0.1 (docker-compose.db-port.yml)
setlocal EnableExtensions
cd /d "%~dp0"

set "BUILD=--build"
set "FILES=-f docker-compose.yml"

:parse
if "%~1"=="" goto checks
if /i "%~1"=="--no-build" (set "BUILD=" & shift & goto parse)
if /i "%~1"=="--db-port" (set "FILES=%FILES% -f docker-compose.db-port.yml" & shift & goto parse)
if /i "%~1"=="--help" goto help
if /i "%~1"=="-h" goto help
echo Unknown option: %~1 (see --help)
exit /b 1

:help
echo Usage: start.cmd [--no-build] [--db-port]
echo   --no-build  start the existing images, without rebuilding them
echo   --db-port   also expose PostgreSQL on 127.0.0.1
exit /b 0

:checks
where docker >nul 2>&1
if errorlevel 1 (
  echo Docker is not installed. Install Docker Desktop.
  exit /b 1
)
docker info >nul 2>&1
if errorlevel 1 (
  echo Docker is not running. Start Docker Desktop and try again.
  exit /b 1
)

if not exist .env (
  copy /y .env.example .env >nul
  echo Created .env from .env.example.
  echo   -^> Change POSTGRES_PASSWORD, JWT_SECRET and ADMIN_PASSWORD in .env before sharing this machine.
)

set "FRONTEND_PORT=4200"
set "GATEWAY_PORT=8080"
for /f "usebackq tokens=1,* delims==" %%A in (".env") do (
  if "%%A"=="FRONTEND_PORT" set "FRONTEND_PORT=%%B"
  if "%%A"=="GATEWAY_PORT" set "GATEWAY_PORT=%%B"
)

echo Starting AgileFlow (first build can take a few minutes)...
rem --wait returns once every service is healthy, or fails if one is not.
docker compose %FILES% up -d %BUILD% --wait --wait-timeout 300
if errorlevel 1 (
  echo.
  echo A service did not become healthy. Check: docker compose ps  /  docker compose logs ^<service^>
  exit /b 1
)

echo.
echo AgileFlow is running:
echo   Application  http://localhost:%FRONTEND_PORT%
echo   API          http://localhost:%GATEWAY_PORT%/api
echo   Swagger UI   http://localhost:%GATEWAY_PORT%/swagger-ui.html
echo Stop it with stop.cmd
endlocal
