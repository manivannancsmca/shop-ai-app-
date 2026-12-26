@echo off
rem Tells Debezium which outbox tables to read.
rem Run this once, after all services have started and created their tables.
rem It is safe to run it again.
for %%n in (product order inventory payment identity) do (
  curl -s -o NUL -w "%%n-outbox: HTTP %%{http_code}" -X PUT -H "Content-Type: application/json" ^
    --data "@%~dp0..\infra\connect\%%n-outbox.json" ^
    http://localhost:18083/connectors/%%n-outbox/config
  echo.
)
