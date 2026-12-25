@echo off
setlocal
set "LOCAL_PACKAGE=%~dp0.local\windows\Yerel-Baslat.cmd"
if not exist "%LOCAL_PACKAGE%" (
  echo Yerel Windows calisma paketi .local\windows klasorunde bulunamadi.
  echo README.md dosyasindaki yerel kurulum adimlarini izleyin.
  exit /b 1
)
call "%LOCAL_PACKAGE%" %*
exit /b %ERRORLEVEL%
