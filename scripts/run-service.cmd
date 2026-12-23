@echo off
rem Builds and starts one service. Example: scripts\run-service.cmd product-command-service
setlocal
if "%~1"=="" (
  echo Usage: scripts\run-service.cmd SERVICE-NAME
  exit /b 1
)
if not exist "%~dp0..\services\%~1" (
  echo There is no service called %~1
  exit /b 1
)

rem Read the passwords from infra\.env (lines starting with # are skipped)
for /f "usebackq eol=# tokens=1,* delims==" %%a in ("%~dp0..\infra\.env") do set "%%a=%%b"

cd /d "%~dp0..\services\%~1"
rem Use little memory, because we run many services on one computer
set "MAVEN_OPTS=-Xmx128m"
call .\mvnw.cmd spring-boot:run "-Dspring-boot.run.jvmArguments=-Xmx256m"
