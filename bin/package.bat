@echo off
echo.
echo [INFO] Package the web application as WAR/JAR files.
echo.

%~d0
cd %~dp0

cd ..
call mvn clean package -Dmaven.test.skip=true

pause
