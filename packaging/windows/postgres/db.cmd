@echo off
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File "%~dp0db.ps1" %*
exit /b %ERRORLEVEL%
