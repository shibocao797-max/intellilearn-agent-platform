@echo off
echo.
echo [INFO] Start the web application with the Vue CLI development server.
echo.

%~d0
cd %~dp0

cd ..
npm run dev

pause
