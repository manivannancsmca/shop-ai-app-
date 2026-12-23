@echo off
rem Starts all applications. Each one gets its own window.
rem Run scripts\start-infra.cmd first.
for %%s in (product-command-service product-query-service inventory-service order-service payment-service) do (
  start "%%s" cmd /k call "%~dp0run-service.cmd" %%s
)
