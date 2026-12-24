@echo off
rem Fills the shop with sample groceries. The shop must be running. It is safe to run it again.
setlocal
rem Read the admin login from infra\.env (lines starting with # are skipped)
for /f "usebackq eol=# tokens=1,* delims==" %%a in ("%~dp0..\infra\.env") do set "%%a=%%b"
node "%~dp0groceries\add-groceries.mjs"
