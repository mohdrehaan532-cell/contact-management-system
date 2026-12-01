@echo off
setlocal
set "JBIN="
for /d %%D in ("%USERPROFILE%\.p2\pool\plugins\org.eclipse.justj.openjdk.hotspot.jre.full.win32.x86_64_*") do (
  if exist "%%D\jre\bin\javac.exe" set "JBIN=%%D\jre\bin\"
)
"%JBIN%javac.exe" %*
