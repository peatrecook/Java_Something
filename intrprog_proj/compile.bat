@echo off
cd /d "%~dp0"

if exist bin (
    rmdir /s /q bin 2>nul
)
if not exist bin mkdir bin

javac -encoding UTF-8 -d bin src\common\Protocol.java src\server\*.java src\client\*.java
if %ERRORLEVEL% NEQ 0 (
    echo Compile failed.
    exit /b 1
)
echo Compiled successfully.
exit /b 0
