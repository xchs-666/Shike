# 启动独立管理端 apps/admin（端口 5174）。
# 需要后端已经运行（先执行 .\start-dev.cmd）；本脚本只负责管理端前端。

$ErrorActionPreference = 'Stop'

. (Join-Path $PSScriptRoot 'env.ps1')

$adminDir = Join-Path (Split-Path -Parent $PSScriptRoot) 'apps\admin'
Set-Location -LiteralPath $adminDir

if (-not (Test-Path -LiteralPath (Join-Path $adminDir 'node_modules'))) {
    Write-Host '首次运行，安装管理端依赖...' -ForegroundColor Cyan
    & npm.cmd install --no-audit --no-fund
    if ($LASTEXITCODE -ne 0) {
        throw '管理端依赖安装失败'
    }
}

$backendReady = $false
try {
    $health = Invoke-RestMethod -Uri 'http://127.0.0.1:8081/api/health' -TimeoutSec 2
    $backendReady = ($health.data.status -eq 'UP')
}
catch {
    $backendReady = $false
}
if (-not $backendReady) {
    Write-Host '提示：后端尚未启动，请先在仓库根目录运行 .\start-dev.cmd。' -ForegroundColor Yellow
}

Start-Process 'http://127.0.0.1:5174' | Out-Null
& npm.cmd run dev
