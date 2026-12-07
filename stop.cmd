@echo off
rem Stop the AgileFlow stack.
rem Usage: stop.cmd [--reset]
rem   --reset  also delete the database volume, i.e. ALL data (asks for confirmation)
setlocal EnableExtensions
cd /d "%~dp0"

if "%~1"=="" goto stop
if /i "%~1"=="--reset" goto reset
if /i "%~1"=="--help" goto help
if /i "%~1"=="-h" goto help
echo Unknown option: %~1 (see --help)
exit /b 1

:help
echo Usage: stop.cmd [--reset]
echo   --reset  also delete the database volume, i.e. ALL data (asks for confirmation)
exit /b 0

:stop
docker compose down
if errorlevel 1 exit /b 1
echo AgileFlow is stopped. Data is kept; start again with start.cmd
exit /b 0

:reset
set "ANSWER="
set /p "ANSWER=This deletes ALL AgileFlow data (postgres-data volume). Type 'yes' to continue: "
if /i not "%ANSWER%"=="yes" (
  echo Cancelled.
  exit /b 1
)
docker compose down -v
if errorlevel 1 exit /b 1
echo AgileFlow is stopped and its database is deleted.
exit /b 0
