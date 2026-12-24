@echo off
rem Starts the AI model and the assistant "Ask Kadai". The shop works without them.
rem Run scripts\start-infra.cmd and scripts\start-apps.cmd first.
docker compose --project-directory "%~dp0..\infra" --profile ai up -d --wait ollama
if errorlevel 1 exit /b 1
rem The first time, this downloads two models. The same names are in the application.yml files.
rem llama3.2:3b writes the answers (2 GB). nomic-embed-text searches products and help documents by meaning (0.3 GB).
docker compose --project-directory "%~dp0..\infra" --profile ai exec ollama ollama pull nomic-embed-text
if errorlevel 1 exit /b 1
docker compose --project-directory "%~dp0..\infra" --profile ai exec ollama ollama pull llama3.2:3b
if errorlevel 1 exit /b 1
rem This one counts the tokens, and has the settings and the off switch of the admin
start "ai-governance-service" cmd /k call "%~dp0run-service.cmd" ai-governance-service
rem This one offers the products and orders to the assistant
start "commerce-mcp-server" cmd /k call "%~dp0run-service.cmd" commerce-mcp-server
start "ai-assistant-service" cmd /k call "%~dp0run-service.cmd" ai-assistant-service
