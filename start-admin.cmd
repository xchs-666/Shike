@echo off
setlocal
powershell.exe -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\start-admin.ps1" %*
if errorlevel 1 (
    echo.
    echo Admin console failed to start. The window will stay open so you can read the error.
    pause
    exit /b 1
)
