@echo off
title CashCompass - Stop
color 0C

echo ============================================
echo         CashCompass - Stopping App
echo ============================================
echo.

echo Stopping Backend (port 8080)...
for /f "tokens=5" %%a in ('netstat -aon ^| find ":8080" ^| find "LISTENING"') do (
    taskkill /PID %%a /F >nul 2>&1
)
echo Done.

echo Stopping Frontend (port 5173)...
for /f "tokens=5" %%a in ('netstat -aon ^| find ":5173" ^| find "LISTENING"') do (
    taskkill /PID %%a /F >nul 2>&1
)
echo Done.

echo.
echo Both services stopped.
echo.
pause
