@echo off
title Contact Management System - Web
cd /d "%~dp0src"
set "JBIN="
for /d %%D in ("%USERPROFILE%\.p2\pool\plugins\org.eclipse.justj.openjdk.hotspot.jre.full.win32.x86_64_*") do (
  if exist "%%D\jre\bin\javac.exe" set "JBIN=%%D\jre\bin\"
)
"%JBIN%javac" *.java
if errorlevel 1 (
  pause
  exit /b
)
start "" cmd /c "timeout /t 2 >nul & start http://localhost:8080"
"%JBIN%java" WebServer
pause
