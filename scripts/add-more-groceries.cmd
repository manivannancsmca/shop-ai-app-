@echo off
rem Adds 200 more products, to test the search and the pages. The shop must be running. It is safe to run it again.
rem It takes some minutes, because the api-gateway allows only 2 calls per second.
setlocal
rem Read the admin login from infra\.env (lines starting with # are skipped)
for /f "usebackq eol=# tokens=1,* delims==" %%a in ("%~dp0..\infra\.env") do set "%%a=%%b"
node "%~dp0groceries\add-groceries.mjs" more-products.json
