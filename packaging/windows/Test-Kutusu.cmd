@echo off
if not exist "%~dp0data\test-kutusu\" (
  echo Once Yerel-Baslat.cmd dosyasini calistirin.
  pause
  exit /b 1
)
start "" "%~dp0data\test-kutusu"
