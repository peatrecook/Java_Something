@echo off
cd /d "%~dp0"
title Kmeet Chat Server

echo ========================================
echo   Kmeet Chat Server
echo ========================================
echo.

where java >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    echo ERROR: Java is not installed or not on PATH.
    echo Install JDK 17+ and try again.
    echo.
    pause
    exit /b 1
)

echo Stopping any old server on port 5000...
for /f "tokens=5" %%a in ('netstat -ano 2^>nul ^| findstr ":5000" ^| findstr "LISTENING"') do (
    echo   Stopping PID %%a
    taskkill /PID %%a /F >nul 2>&1
)

echo.
echo Compiling...
call compile.bat
if %ERRORLEVEL% NEQ 0 (
    echo.
    echo ERROR: Compile failed.
    echo.
    pause
    exit /b 1
)

echo.
echo Starting server on port 5000...
echo Leave this window open while clients are connected.
echo Press Ctrl+C to stop the server.
echo.

java -cp bin server.ChatServer
set EXIT_CODE=%ERRORLEVEL%

echo.
if %EXIT_CODE% NEQ 0 (
    echo Server exited with error code %EXIT_CODE%.
) else (
    echo Server stopped.
)
echo.
pause
