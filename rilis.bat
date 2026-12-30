@echo off
rem Rilis versi baru Ingat DEN. Panduan: UPDATER.md
title Rilis Ingat DEN
cd /d "%~dp0"
node tools\release.mjs
if errorlevel 1 goto selesai
start "" "https://github.com/Danzel5005/Ingat-DEN/actions"
:selesai
echo.
pause
