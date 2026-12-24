@echo off
rem Stops the containers. Data is kept.
docker compose --project-directory "%~dp0..\infra" --profile ai --profile monitoring stop
