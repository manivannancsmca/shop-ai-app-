@echo off
rem Asks the assistant 41 test questions and checks the answers. This takes some minutes.
rem With "all", it asks 109 questions: scripts\run-ai-tests.cmd all
rem Run it after every change of a prompt, the model or the checks. Everything must be running, also scripts\start-ai.cmd.
setlocal
rem Read the email and the password of the admin from infra\.env
for /f "usebackq eol=# tokens=1,* delims==" %%a in ("%~dp0..\infra\.env") do set "%%a=%%b"
cd /d "%~dp0.."
node ai-tests\run.mjs %1
