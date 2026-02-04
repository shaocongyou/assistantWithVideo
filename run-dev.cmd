@echo off
chcp 65001 > nul

for /f "tokens=2 delims==" %%a in ('wmic os get localdatetime /value') do set datetime=%%a
set YEAR=%datetime:~0,4%
set MONTH=%datetime:~4,2%
set DAY=%datetime:~6,2%
set DATE_FOLDER=%YEAR%-%MONTH%-%DAY%

set HOUR=%datetime:~8,2%
set MINUTE=%datetime:~10,2%
set LOG_DIR=log\%DATE_FOLDER%
set LOG_FILE=%LOG_DIR%\app-%HOUR%%MINUTE%.log

if not exist "%LOG_DIR%" (
    mkdir "%LOG_DIR%"
)

echo ========================================
echo   AssistantWithVideo Microservice
echo ========================================
echo.

echo Checking Redis...
docker ps --filter "name=redis" --format "{{.Names}}" | findstr /i "redis" > nul
if errorlevel 1 (
    echo Starting Redis...
    docker compose -f ..\assistantGateway\src\main\docker\redis.yml up -d
    timeout /t 2 /nobreak > nul
) else (
    echo Redis is running
)
echo.

echo Backend log: %LOG_FILE%
echo Frontend: http://localhost:9061
echo Backend:  http://localhost:8081
echo.
echo Press Ctrl+C to stop
echo ========================================
echo.

start "" /B .\mvnw.cmd spring-boot:run > "%LOG_FILE%" 2>&1
call npm run start
