@echo off
rem Replaces ALL data of the shop with the data of a backup.
rem Example: scripts\restore-shop.cmd shop-2026-12-26_14-30-00.tar.gz
setlocal
cd /d "%~dp0.."
if "%~1"=="" (
  echo Which backup? Write its name after the command. The newest is at the top:
  dir /b /o-d backups\*.tar.gz
  exit /b 1
)
if not exist "backups\%~1" (
  echo There is no file backups\%~1
  exit /b 1
)

rem The services must not write while we change the data
for %%p in (8088 8101 8102 8103 8104 8105 8106 8107 8201 8202 8203 8204 9000) do (
  netstat -an | findstr LISTENING | findstr /c:":%%p " > nul
  if not errorlevel 1 (
    echo A service still runs on port %%p. Please close the windows of all services first.
    exit /b 1
  )
)

echo Everything that happened after this backup will be gone: orders, payments, customers, products.
set "answer="
set /p "answer=Write yes to go on: "
if /i not "%answer%"=="yes" (
  echo Nothing was changed.
  exit /b 1
)

rem Look at the whole file before we delete anything
docker compose --project-directory infra run --rm backup "tar -tzf '/backups/%~1' > /dev/null"
if errorlevel 1 (
  echo We cannot read this backup. Nothing was changed.
  exit /b 1
)

docker compose --project-directory infra stop connect schema-registry elasticsearch redis kafka mysql
if errorlevel 1 exit /b 1

rem Keep the data of now too. If this was the wrong backup, you can go back.
for /f %%t in ('powershell -NoProfile -Command "Get-Date -Format yyyy-MM-dd_HH-mm-ss"') do set "old=before-restore-%%t.tar.gz"
docker compose --project-directory infra run --rm backup "tar --sparse -I 'gzip -1' -cf /backups/%old% -C /shop ."
if errorlevel 1 (
  echo We could not save the data of now, so nothing was changed. Is the disk full?
  echo Start the shop again with scripts\start-infra.cmd
  exit /b 1
)
echo The data of now is saved: backups\%old%

docker compose --project-directory infra run --rm backup "find /shop -mindepth 2 -delete; tar -xzpf '/backups/%~1' -C /shop"
if errorlevel 1 (
  echo The restore did not work. Try it again, or go back with: scripts\restore-shop.cmd %old%
  exit /b 1
)
call scripts\start-infra.cmd
echo Restored: %~1
echo Now start the services with scripts\start-apps.cmd
