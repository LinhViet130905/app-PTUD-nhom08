@echo off
title MockBank Local Server (Port 3001)
cd /d "%~dp0"
echo Dang khoi dong MockBank Server...
node server.js
pause
