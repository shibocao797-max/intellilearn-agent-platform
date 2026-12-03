@echo off
echo.
echo [INFO] Clean generated Maven target directories.
echo.

%~d0
cd %~dp0

cd ..
call mvn clean

pause
