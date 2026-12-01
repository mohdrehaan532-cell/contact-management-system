@echo off
set LOG=%~dp0find_java.txt
set LIST=%TEMP%\cms_javas.txt
echo ===== search ===== > "%LOG%"
type nul > "%LIST%"
for %%D in ("%USERPROFILE%\eclipse" "%USERPROFILE%\.p2" "%USERPROFILE%\.vscode\extensions" "%USERPROFILE%\.jdks" "%USERPROFILE%\.antigravity" "%USERPROFILE%\.trae" "%LOCALAPPDATA%\Programs" "C:\Program Files\Java" "C:\Program Files\Eclipse Adoptium" "C:\Program Files\Microsoft" "C:\Program Files\Android" "C:\Program Files\JetBrains" "C:\Program Files\Zulu" "C:\Program Files\Amazon Corretto" "C:\Program Files (x86)\Java") do (
  if exist %%D (
    echo == %%~D >> "%LOG%"
    where /r %%D javac.exe >> "%LOG%" 2>nul
    where /r %%D java.exe >> "%LIST%" 2>nul
  )
)
echo ===== java.exe found ===== >> "%LOG%"
for /f "usebackq delims=" %%J in ("%LIST%") do (
  echo --- %%J >> "%LOG%"
  "%%J" -version >> "%LOG%" 2>&1
  "%%J" --list-modules 2>nul | findstr /b "jdk.compiler" >> "%LOG%"
)
echo ===== done ===== >> "%LOG%"
