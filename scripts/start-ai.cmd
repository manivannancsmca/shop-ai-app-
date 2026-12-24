@echo off
rem Starts the AI model and the assistant "Ask Kadai". The shop works without them.
rem Run scripts\start-infra.cmd and scripts\start-apps.cmd first.
docker compose --project-directory "%~dp0..\infra" --profile ai up -d --wait ollama
if errorlevel 1 exit /b 1
rem The first time, this downloads the model (2 GB). The same name is in application.yml.
docker compose --project-directory "%~dp0..\infra" --profile ai exec ollama ollama pull llama3.2:3b
if errorlevel 1 exit /b 1
start "ai-assistant-service" cmd /k call "%~dp0run-service.cmd" ai-assistant-service
