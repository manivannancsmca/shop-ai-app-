@echo off
rem Starts all applications and the website. Each one gets its own window.
rem Run scripts\start-infra.cmd first.
for %%s in (identity-service product-command-service product-query-service cart-service inventory-service order-service payment-service notification-service rag-service api-gateway) do (
  start "%%s" cmd /k call "%~dp0run-service.cmd" %%s
)
start "website" cmd /k call "%~dp0start-website.cmd"
