@echo off
title Contact Management System
cd /d "%~dp0src"
set "JBIN="
for /d %%D in ("%USERPROFILE%\.p2\pool\plugins\org.eclipse.justj.openjdk.hotspot.jre.full.win32.x86_64_*") do (
  if exist "%%D\jre\bin\javac.exe" set "JBIN=%%D\jre\bin\"
)
if not defined JBIN (
  where javac >nul 2>nul
  if errorlevel 1 set "NOJDK=1"
)
if defined NOJDK (
  echo [ERROR] Java JDK not found. Install JDK 17 or later from https://adoptium.net
  pause
  exit /b
)
"%JBIN%javac" *.java
if errorlevel 1 (
  pause
  exit /b
)
cls
"%JBIN%java" Main
pause
