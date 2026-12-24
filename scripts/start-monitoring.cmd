@echo off
rem Starts Grafana, which shows logs, numbers and traces of all services. The shop works without it.
rem Run it after scripts\start-infra.cmd and before scripts\start-apps.cmd.
set "AGENT=%~dp0..\infra\monitoring\opentelemetry-javaagent.jar"
if exist "%AGENT%" goto start
rem The first time, this downloads the agent (25 MB). It sits inside each service, watches it, and sends the data.
rem First to another name, so a broken download is never used
curl -fL -o "%AGENT%.part" https://repo1.maven.org/maven2/io/opentelemetry/javaagent/opentelemetry-javaagent/2.34.0/opentelemetry-javaagent-2.34.0.jar
if errorlevel 1 exit /b 1
move "%AGENT%.part" "%AGENT%" >NUL
:start
docker compose --project-directory "%~dp0..\infra" --profile monitoring up -d --wait monitoring
if errorlevel 1 exit /b 1
echo Grafana: http://localhost:3300
echo Services that were started without Grafana send nothing. Close their windows and start them again.
