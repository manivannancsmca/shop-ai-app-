@echo off
rem Starts MySQL, Kafka, Schema Registry, Debezium and Elasticsearch in Docker.
if not exist "%~dp0..\infra\.env" (
  echo Please copy infra\.env.example to infra\.env and change the passwords.
  exit /b 1
)
docker compose --project-directory "%~dp0..\infra" up -d
docker compose --project-directory "%~dp0..\infra" ps -a
