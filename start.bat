@echo off
title CashCompass Launcher
color 0A

echo ============================================
echo         CashCompass - Starting App
echo ============================================
echo.

:: Step 1 - Start MySQL if not running
echo [1/3] Checking MySQL...
net start MySQL80 >nul 2>&1
if %errorlevel%==0 (
    echo       MySQL started successfully.
) else (
    echo       MySQL already running.
)
echo.

:: Step 2 - Start Backend in new window
echo [2/3] Starting Backend (Spring Boot)...
start "CashCompass Backend" cmd /k "cd /d C:\Project_CashCompass\backend && mvn spring-boot:run"
echo       Backend starting at http://localhost:8080
echo       (wait ~15 seconds for it to fully load)
echo.

:: Step 3 - Wait for backend then start Frontend
echo [3/3] Starting Frontend (React + Vite)...
timeout /t 15 /nobreak >nul
start "CashCompass Frontend" cmd /k "cd /d C:\Project_CashCompass\frontend && npm run dev"
echo       Frontend starting at http://localhost:5173
echo.

:: Open browser
timeout /t 5 /nobreak >nul
echo Opening browser...
start http://localhost:5173

echo.
echo ============================================
echo   CashCompass is running!
echo   Frontend : http://localhost:5173
echo   Backend  : http://localhost:8080
echo ============================================
echo.
echo You can close this window. The app keeps running
echo in the two terminal windows that opened.
echo.
pause
