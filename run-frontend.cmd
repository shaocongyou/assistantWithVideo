@echo off
chcp 65001 > nul

echo ========================================
echo   AssistantWithVideo Frontend (Webpack)
echo ========================================
echo.

:: 检查端口 9061
echo [检查] 端口 9061...
netstat -ano | findstr ":9061 " | findstr "LISTENING" > nul
if not errorlevel 1 (
    echo [错误] 端口 9061 已被占用！
    echo 请先关闭占用该端口的程序
    pause
    exit /b 1
)
echo [OK] 端口 9061 可用

:: 检查后端是否运行
echo.
echo [检查] AssistantWithVideo 后端 (8081)...
netstat -ano | findstr ":8081 " | findstr "LISTENING" > nul
if errorlevel 1 (
    echo [警告] 后端未运行！API 调用可能失败
    echo 建议先启动 run-backend.cmd
)

echo.
echo ========================================
echo URL: http://localhost:9061
echo.
echo This frontend exposes learning module
echo for Gateway via Module Federation.
echo.
echo Press Ctrl+C to stop
echo ========================================
echo.

call npm run start
