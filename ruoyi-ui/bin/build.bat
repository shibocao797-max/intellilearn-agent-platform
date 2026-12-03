@echo off
echo.
echo [INFO] Build the web application and generate the dist directory.
echo.

%~d0
cd %~dp0

cd ..
npm run build:prod

pause
