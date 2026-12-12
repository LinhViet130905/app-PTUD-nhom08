@echo off
title MockBank Server & Ngrok Launcher
cd /d "%~dp0"
echo Dang khoi dong MockBank Server (Port 3001)...
start "MockBank Server (Port 3001)" cmd /k "cd /d ""%~dp0"" && node server.js"
timeout /t 2 /nobreak > nul
echo Dang khoi dong Ngrok HTTPS Tunnel (Port 3001)...
start "Ngrok Tunnel (Port 3001)" cmd /k "ngrok http 3001"
echo Da mo 2 cua so cho MockBank Server va Ngrok Tunnel.
echo Xem URL HTTPS cong khai tai: http://127.0.0.1:4040
pause
