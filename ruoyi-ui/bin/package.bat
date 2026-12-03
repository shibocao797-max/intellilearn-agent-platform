@echo off
echo.
echo [INFO] Install web dependencies in the node_modules directory.
echo.

%~d0
cd %~dp0

cd ..
npm install --registry=https://registry.npmmirror.com

pause
