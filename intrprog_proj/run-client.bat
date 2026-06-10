@echo off
cd /d "%~dp0"
title Kmeet Chat Client

where java >nul 2>&1
if %ERRORLEVEL% NEQ 0 (
    echo ERROR: Java is not installed or not on PATH.
    pause
    exit /b 1
)

call compile.bat
if %ERRORLEVEL% NEQ 0 (
    echo.
    echo ERROR: Compile failed.
    pause
    exit /b 1
)

java -cp bin client.ChatClient
if %ERRORLEVEL% NEQ 0 (
    echo.
    echo Client exited with an error. Is the server running?
    pause
)
