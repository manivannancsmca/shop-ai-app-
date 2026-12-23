@echo off
rem Tells Debezium which outbox table to read.
rem Run this once, after product-command-service has started and created its tables.
curl -s -X PUT -H "Content-Type: application/json" ^
  --data "@%~dp0..\infra\connect\product-outbox.json" ^
  http://localhost:18083/connectors/product-outbox/config
echo.
