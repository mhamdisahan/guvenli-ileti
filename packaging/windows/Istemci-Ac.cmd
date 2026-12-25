@echo off
setlocal
set "KRIPTO_BACKEND_URL=%~1"
if not defined KRIPTO_BACKEND_URL set "KRIPTO_BACKEND_URL=http://127.0.0.1:16060"
start "" "%~dp0Windows-Istemci\GuvenliIleti.exe"
