@echo off
rem Copies all data of the shop into one file in the folder "backups".
rem The databases stand still for some seconds, so all parts of the copy are from the same moment.
rem Nothing is lost in this time: the services wait, and then they go on.
setlocal
cd /d "%~dp0.."
if not exist backups mkdir backups
for /f %%t in ('powershell -NoProfile -Command "Get-Date -Format yyyy-MM-dd_HH-mm-ss"') do set "name=shop-%%t.tar.gz"

docker compose --project-directory infra pause mysql kafka redis elasticsearch
if errorlevel 1 (
  echo There is no backup. Is the shop running? Is another backup running?
  echo If the shop hangs, run: docker compose --project-directory infra unpause
  exit /b 1
)
rem "--sparse" skips the empty parts of the files. Kafka has 2 GB of them, so this makes the pause much shorter.
rem The file gets its real name only at the end. So a half file never looks like a good backup.
docker compose --project-directory infra run --rm backup "tar --sparse -I 'gzip -1' -cf /backups/new.part -C /shop ."
set "result=%errorlevel%"
docker compose --project-directory infra unpause mysql kafka redis elasticsearch
if not "%result%"=="0" (
  echo The backup did not work. Is the disk full?
  exit /b 1
)

rem Can we read the whole file again?
docker compose --project-directory infra run --rm backup "tar -tzf /backups/new.part > /dev/null"
if errorlevel 1 (
  echo The backup file is broken.
  exit /b 1
)
ren backups\new.part %name%

rem Keep the 100 newest backups. With one every 15 minutes, this is a little more than one day.
for /f "skip=100" %%f in ('dir /b /o-n backups\shop-*.tar.gz') do del "backups\%%f"
echo Saved: backups\%name%
