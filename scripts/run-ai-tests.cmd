@echo off
rem Asks the assistant 42 test questions and checks the answers. This takes some minutes.
rem With "all", it asks 115 questions: scripts\run-ai-tests.cmd all
rem Then a second AI model, the judge, reads the answers. It gives the admin a hint which answers are bad.
rem Run it after every change of a prompt, the model or the checks. Everything must be running, also scripts\start-ai.cmd.
setlocal
rem Read the email and the password of the admin from infra\.env
for /f "usebackq eol=# tokens=1,* delims==" %%a in ("%~dp0..\infra\.env") do set "%%a=%%b"
cd /d "%~dp0.."
rem The first time, this downloads the judge (2.5 GB). The same name is in ai-tests\judge.mjs. Without it, the tests still run.
docker compose --project-directory infra --profile ai exec -T ollama ollama pull qwen3:4b-instruct
node ai-tests\run.mjs %1
