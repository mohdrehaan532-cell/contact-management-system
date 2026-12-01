@echo off
set LOG=%~dp0setup_check.txt
cd /d "%~dp0src"
set "JBIN="
for /d %%D in ("%USERPROFILE%\.p2\pool\plugins\org.eclipse.justj.openjdk.hotspot.jre.full.win32.x86_64_*") do (
  if exist "%%D\jre\bin\javac.exe" set "JBIN=%%D\jre\bin\"
)
if not defined JBIN (
  where javac >nul 2>nul
  if errorlevel 1 set "NOJDK=1"
)
echo JBIN=%JBIN% > "%LOG%"
"%JBIN%java" -version >> "%LOG%" 2>&1
"%JBIN%javac" *.java >> "%LOG%" 2>&1
echo compile exit code %errorlevel% >> "%LOG%"
(echo 1& echo Ravi Kumar& echo 9876543210& echo ravi@gmail.com& echo Hyderabad& echo 1& echo X& echo 9876543210& echo 3& echo 2& echo ra& echo 7) > "%TEMP%\cms_input.txt"
"%JBIN%java" Main < "%TEMP%\cms_input.txt" >> "%LOG%" 2>&1
del contacts.csv 2>nul
echo ===== done ===== >> "%LOG%"
