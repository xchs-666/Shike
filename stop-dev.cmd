@echo off
setlocal
powershell.exe -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\stop-dev.ps1" %*
if errorlevel 1 (
    echo.
    echo Stopping failed. The window will stay open so you can read the error.
    pause
    exit /b 1
)
