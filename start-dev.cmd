@echo off
setlocal
powershell.exe -NoLogo -NoProfile -ExecutionPolicy Bypass -File "%~dp0scripts\start-dev.ps1" %*
if errorlevel 1 (
    echo.
    echo Startup failed. The window will stay open so you can read the error.
    pause
    exit /b 1
)
echo.
echo Services are running. Open http://127.0.0.1:5173
echo To stop all services, double-click stop-dev.cmd or run .\stop-dev.cmd.
echo Press any key to close this window.
pause >nul
