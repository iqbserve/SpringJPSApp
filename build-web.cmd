@echo off

echo Building: web-app...
call npm run build --prefix ./web-app

echo Done!
pause