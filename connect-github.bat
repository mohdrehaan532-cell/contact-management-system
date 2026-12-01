@echo off
title Connect to GitHub
cd /d "%~dp0"
set LOG=%~dp0connect-github.txt
echo Connecting this folder to GitHub... (a browser sign-in window may open - please allow it)
echo == start > "%LOG%"
if not exist ".git" git init -b main >> "%LOG%" 2>&1
git config user.name "mohammed rehaan" >> "%LOG%" 2>&1
git config user.email "mohdrehaan532-cell@users.noreply.github.com" >> "%LOG%" 2>&1
git remote remove origin >nul 2>&1
git remote add origin https://mohdrehaan532-cell@github.com/mohdrehaan532-cell/contact-management-system.git >> "%LOG%" 2>&1
git add . >> "%LOG%" 2>&1
git commit -m "Add Contact Management System: console app + Hospital Contact Directory website" >> "%LOG%" 2>&1
echo == pull >> "%LOG%"
git pull origin main --allow-unrelated-histories --no-edit >> "%LOG%" 2>&1
echo == push >> "%LOG%"
git push -u origin main >> "%LOG%" 2>&1
echo == result >> "%LOG%"
git status -sb >> "%LOG%" 2>&1
git log --oneline -5 >> "%LOG%" 2>&1
git ls-files >> "%LOG%" 2>&1
echo == done >> "%LOG%"
type "%LOG%"
echo.
echo Finished. You can close this window.
pause
