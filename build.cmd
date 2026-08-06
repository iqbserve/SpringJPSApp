@echo off

echo Building: web-app...
call npm run build --prefix ./web-app

echo Building: server-app...
call mvn install -f ./server-app

echo Building: samples...
call mvn install -f ./sample

echo Done!
pause