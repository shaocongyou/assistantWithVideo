# PowerShell 接口测试脚本编写规范

## 概述

使用 PowerShell 脚本测试 REST API 接口，支持日志输出到指定文件夹，按日期分类管理。

## 脚本模板

```powershell
# API 测试脚本模板
# 使用方法: .\test-xxx-api.ps1

$baseUrl = "http://localhost:8081/api"

$headers = @{
    "Content-Type" = "application/json"
}

# ========== 日志配置 ==========
$dateStr = (Get-Date).ToString("yyyy-MM-dd")
$timeStr = (Get-Date).ToString("HHmm")

# 创建日志目录
$logDir = "接口测试\$dateStr"
if (-not (Test-Path $logDir)) {
    New-Item -ItemType Directory -Path $logDir -Force | Out-Null
}

# 日志文件路径
$logFile = "$logDir\xxx-$timeStr.log"

Write-Host "测试日志将保存到: $logFile" -ForegroundColor Yellow

# 日志函数
function Log {
    param([string]$message, [string]$color = "White")
    Write-Host $message -ForegroundColor $color
    Add-Content -Path $logFile -Value $message
}

Log "========== XXX API 测试 =========="
Log "测试时间: $(Get-Date -Format 'yyyy-MM-dd HH:mm:ss')"
Log ""

# ========== 测试用例 ==========

# 测试 1: GET 请求示例
Log "`n========== 1. 测试名称 ==========" "Cyan"
try {
    $result = Invoke-RestMethod -Uri "$baseUrl/xxx" -Method Get -Headers $headers
    Log "成功: $($result | ConvertTo-Json -Depth 3)" "Green"
} catch {
    Log "失败: $_" "Red"
}

# 测试 2: POST 请求示例
Log "`n========== 2. 测试名称 ==========" "Cyan"
$body = @{
    field1 = "value1"
    field2 = "value2"
} | ConvertTo-Json -Depth 2

try {
    $result = Invoke-RestMethod -Uri "$baseUrl/xxx" -Method Post -Headers $headers -Body $body
    Log "成功: $($result | ConvertTo-Json)" "Green"
    $resultId = $result.id  # 保存 ID 供后续测试使用
} catch {
    Log "失败: $_" "Red"
}

# 测试 3: PUT 请求示例
Log "`n========== 3. 测试名称 ==========" "Cyan"
$updateBody = @{
    newField = "newValue"
} | ConvertTo-Json

try {
    $result = Invoke-RestMethod -Uri "$baseUrl/xxx/$resultId" -Method Put -Headers $headers -Body $updateBody
    Log "成功: $($result | ConvertTo-Json)" "Green"
} catch {
    Log "失败: $_" "Red"
}

# 测试 4: DELETE 请求示例
Log "`n========== 4. 测试名称 ==========" "Cyan"
try {
    Invoke-RestMethod -Uri "$baseUrl/xxx/$resultId" -Method Delete -Headers $headers
    Log "删除成功!" "Green"
} catch {
    Log "删除失败: $_" "Red"
}

Log "`n========== 测试完成! ==========" "Cyan"
Log "日志已保存到: $logFile"
```

## 关键要点

### 1. 日志目录结构

```
接口测试/
├── 2026-02-01/
│   ├── file-tree-0930.log
│   └── video-qa-1045.log
├── 2026-02-02/
│   └── file-tree-1420.log
```

### 2. 日志函数

```powershell
function Log {
    param([string]$message, [string]$color = "White")
    Write-Host $message -ForegroundColor $color      # 控制台输出（带颜色）
    Add-Content -Path $logFile -Value $message       # 写入文件
}
```

### 3. 颜色规范

| 颜色   | 用途     |
| ------ | -------- |
| Cyan   | 测试标题 |
| Green  | 成功结果 |
| Red    | 失败结果 |
| Yellow | 提示信息 |
| White  | 普通信息 |

### 4. HTTP 请求方法

```powershell
# GET
Invoke-RestMethod -Uri $url -Method Get -Headers $headers

# POST
Invoke-RestMethod -Uri $url -Method Post -Headers $headers -Body $jsonBody

# PUT
Invoke-RestMethod -Uri $url -Method Put -Headers $headers -Body $jsonBody

# DELETE
Invoke-RestMethod -Uri $url -Method Delete -Headers $headers
```

### 5. JSON 处理

```powershell
# 对象转 JSON
$body = @{
    name = "测试"
    parentId = 123
} | ConvertTo-Json -Depth 2

# JSON 输出（用于日志）
$result | ConvertTo-Json -Depth 3
```

### 6. 错误处理

```powershell
try {
    $result = Invoke-RestMethod -Uri $url -Method Get -Headers $headers
    Log "成功: $($result | ConvertTo-Json)" "Green"
} catch {
    Log "失败: $_" "Red"
}
```

## 命名规范

| 项目     | 格式                    | 示例                     |
| -------- | ----------------------- | ------------------------ |
| 脚本文件 | `test-{功能名}-api.ps1` | `test-file-tree-api.ps1` |
| 日志文件 | `{功能名}-{时间}.log`   | `file-tree-0930.log`     |
| 日志目录 | `接口测试/{日期}/`      | `接口测试/2026-02-01/`   |

## 注意事项

1. **开发模式**：本项目配置了 `dev-user` 默认用户，无需登录认证
2. **端口**：默认使用 `8081` 端口，根据实际情况修改
3. **编码**：PowerShell 默认 UTF-8，中文正常显示
4. **依赖**：需要先启动服务 `.\run-dev.cmd`
5. **⚠️ 不要混用 CMD 和 PowerShell 语法**：
   - ❌ `for /f` 是 CMD 语法，PowerShell 不支持
   - ✅ PowerShell 用 `Get-Date`、`foreach` 等原生命令

## 运行方式

```powershell
cd assistantWithVedio
.\test-file-tree-api.ps1
```
