@echo off
rem Asks the assistant about 40 test questions and checks the answers. This takes some minutes.
rem Run it after every change of a prompt, the model or the checks. Everything must be running, also scripts\start-ai.cmd.
setlocal
rem Read the email and the password of the admin from infra\.env
for /f "usebackq eol=# tokens=1,* delims==" %%a in ("%~dp0..\infra\.env") do set "%%a=%%b"
cd /d "%~dp0.."
node ai-tests\run.mjs
