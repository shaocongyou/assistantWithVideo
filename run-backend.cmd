@echo off
chcp 65001 > nul
setlocal enabledelayedexpansion

echo ========================================
echo   AssistantWithVideo Backend
echo ========================================
echo.

:: 检查端口 8081
echo [检查] 端口 8081...
netstat -ano | findstr ":8081 " | findstr "LISTENING" > nul
if not errorlevel 1 (
    echo [错误] 端口 8081 已被占用！
    echo 请先关闭占用该端口的程序，或运行:
    echo   netstat -ano ^| findstr ":8081"
    echo   taskkill /PID ^<PID^> /F
    pause
    exit /b 1
)
echo [OK] 端口 8081 可用

:: 检查 Docker
echo.
echo [检查] Docker 服务...
docker info > nul 2>&1
if errorlevel 1 (
    echo [错误] Docker 未运行！请先启动 Docker Desktop
    pause
    exit /b 1
)
echo [OK] Docker 正在运行

:: 检查 Redis
echo.
echo [检查] Redis...
docker ps --format "{{.Names}}" | findstr /i "redis" > nul
if errorlevel 1 (
    echo [启动] Redis...
    docker compose -f ..\assistantGateway\src\main\docker\redis.yml up -d
    timeout /t 3 /nobreak > nul
) else (
    echo [OK] Redis 正在运行
)

:: 检查 Consul（服务注册需要）
echo [检查] Consul...
docker ps --format "{{.Names}}" | findstr /i "consul" > nul
if errorlevel 1 (
    echo [警告] Consul 未运行！服务注册可能失败
    echo 请先启动 Gateway 的 Docker 服务
)

:: 检查 MySQL
echo [检查] MySQL...
docker ps --format "{{.Names}}" | findstr /i "mysql" > nul
if errorlevel 1 (
    echo [警告] MySQL 未运行！数据库连接可能失败
)

:: 准备日志目录
for /f "tokens=2 delims==" %%a in ('wmic os get localdatetime /value') do set datetime=%%a
set YEAR=%datetime:~0,4%
set MONTH=%datetime:~4,2%
set DAY=%datetime:~6,2%
set HOUR=%datetime:~8,2%
set MINUTE=%datetime:~10,2%
set LOG_DIR=log\%YEAR%-%MONTH%-%DAY%
set LOG_FILE=%LOG_DIR%\backend-%HOUR%%MINUTE%.log

if not exist "%LOG_DIR%" mkdir "%LOG_DIR%"

echo.
echo ========================================
echo Log: %LOG_FILE%
echo URL: http://localhost:8081
echo.
echo Press Ctrl+C to stop
echo ========================================
echo.

powershell -Command ".\mvnw.cmd spring-boot:run 2>&1 | Tee-Object -FilePath '%LOG_FILE%'"
