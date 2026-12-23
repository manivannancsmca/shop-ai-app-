@echo off
rem Starts MySQL, Kafka, Schema Registry, Debezium, Redis, Mailpit and Elasticsearch in Docker,
rem and waits until all of them are ready. This can take one or two minutes.
if not exist "%~dp0..\infra\.env" (
  echo Please copy infra\.env.example to infra\.env and change the passwords.
  exit /b 1
)
docker compose --project-directory "%~dp0..\infra" up -d
if errorlevel 1 exit /b 1
docker compose --project-directory "%~dp0..\infra" up -d --wait mysql kafka schema-registry connect redis mailpit elasticsearch
if errorlevel 1 (
  echo Something did not start. The list below shows which one.
)
docker compose --project-directory "%~dp0..\infra" ps -a
