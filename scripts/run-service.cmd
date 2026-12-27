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
rem Maven has a list of files that it deletes before it compiles again. If another program (VS Code) writes into "target"
rem at the same time, application.yml can be on this list too, and then the service does not start.
rem Without the list, Maven deletes nothing and compiles all classes again.
if exist "target\maven-status" rmdir /s /q "target\maven-status"
rem Use little memory, because we run many services on one computer
set "MAVEN_OPTS=-Xmx128m"
set "JVM_ARGUMENTS=-Xmx256m"

rem Is Grafana running (scripts\start-monitoring.cmd)? Then the agent watches this service.
curl -s -o NUL --max-time 2 http://127.0.0.1:4318
if errorlevel 1 goto run
echo The monitoring is on.
set "JVM_ARGUMENTS=%JVM_ARGUMENTS% -javaagent:../../infra/monitoring/opentelemetry-javaagent.jar"
set "OTEL_SERVICE_NAME=%~1"
rem Send the numbers every 15 seconds, not every minute, so we see them soon
set "OTEL_METRIC_EXPORT_INTERVAL=15000"
rem The SQL is in the trace already. Without this, Hibernate adds many more lines.
set "OTEL_INSTRUMENTATION_HIBERNATE_ENABLED=false"
rem A search text (?q=...) can be the name or email of a customer, so the traces show only q=REDACTED
set "OTEL_INSTRUMENTATION_SANITIZATION_URL_EXPERIMENTAL_SENSITIVE_QUERY_PARAMETERS=q"

:run
call .\mvnw.cmd spring-boot:run "-Dspring-boot.run.jvmArguments=%JVM_ARGUMENTS%"
