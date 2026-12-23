@echo off
rem Starts the website at http://localhost:5173. The first time, it also downloads the libraries.
cd /d "%~dp0..\frontend"
if not exist node_modules call npm ci
call npm run dev
