@echo off
chcp 65001 >nul
setlocal enabledelayedexpansion

echo ========================================
echo Git 无效修改清理工具 v2.0
echo ========================================
echo.

rem 计数器
set /a total=0
set /a reset=0

rem 步骤1: 检查并清空暂存区
git diff --cached --name-only >nul 2>&1
if not errorlevel 1 (
    echo [步骤1/3] 检测到暂存区有文件，正在规范化换行符...
    git add --renormalize . >nul 2>&1
    git reset HEAD >nul 2>&1
    echo [完成] 暂存区已清空并规范化换行符
    echo.
)

rem 步骤2: 检查工作区文件
echo [步骤2/3] 正在检查工作区文件...
echo.

for /f "usebackq delims=" %%f in (`git status --porcelain ^| findstr /R "^ M"`) do (
    set /a total+=1
    set "line=%%f"
    set "file=!line:~3!"

    rem 检查文件是否有实际 diff
    git diff "!file!" >nul 2>&1
    if errorlevel 1 (
        set /a reset+=1
        echo   [-] !file!
    ) else (
        echo   [+] !file!
    )
)

rem 步骤3: 执行重置操作
echo.
echo [步骤3/3] 正在执行重置操作...
echo.

for /f "usebackq delims=" %%f in (`git status --porcelain ^| findstr /R "^ M"`) do (
    set "line=%%f"
    set "file=!line:~3!"

    rem 检查文件是否有实际 diff
    git diff "!file!" >nul 2>&1
    if errorlevel 1 (
        git reset "!file!" >nul 2>&1
    )
)

set /a remaining=total-reset
echo.
echo ========================================
echo 统计：
echo   检查: !total! 个文件
echo   重置: !reset! 个文件
echo   保留: !remaining! 个文件
echo ========================================

rem 显示当前状态
echo.
echo 当前修改的文件：
git diff --name-only 2>nul | findstr /V ""
if errorlevel 1 (
    echo   (无修改文件)
)

rem 显示未跟踪文件
echo.
echo 未跟踪的新文件：
git ls-files --others --exclude-standard | findstr /V ""
if errorlevel 1 (
    echo   (无新文件)
)

echo.
echo [提示] 现在可以执行 git add 和 git commit 了
echo.
pause
