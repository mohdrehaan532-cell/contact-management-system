@echo off
cd /d "%~dp0"
set LOG=%~dp0git_check.txt
echo == where git > "%LOG%"
where git >> "%LOG%" 2>&1
echo == version >> "%LOG%"
git --version >> "%LOG%" 2>&1
echo == user.name >> "%LOG%"
git config --global user.name >> "%LOG%" 2>&1
echo == user.email >> "%LOG%"
git config --global user.email >> "%LOG%" 2>&1
echo == credential.helper >> "%LOG%"
git config --global credential.helper >> "%LOG%" 2>&1
git config --system credential.helper >> "%LOG%" 2>&1
echo == done >> "%LOG%"
