param(
    [switch]$NoBrowser
)

$ErrorActionPreference = 'Stop'

. (Join-Path $PSScriptRoot 'dev-common.ps1')

try {
    Ensure-DevEnvironment
    $toolchain = Set-ProjectToolchain

    Write-Step '本地开发环境'
    Write-Host "仓库目录: $script:RepoRoot"
    Write-Host "JDK     : $($toolchain.JavaHome)"
    Write-Host "Node    : $($toolchain.NodeDir) ($($toolchain.NodeVersion))"

    Start-MySqlServer
    Ensure-MySqlDatabase
    Start-RedisServer
    Set-DevLanEnvironment
    Start-BackendServer

    if (-not (Test-FrontendServing)) {
        Ensure-FrontendDependencies -NodeInfo $toolchain
    }
    Start-FrontendServer

    $frontendUrl = "http://127.0.0.1:$($script:FrontendPort)"
    Write-Host ''
    Write-Host '============================================================' -ForegroundColor Green
    Write-Host ' 食刻本地开发环境已就绪' -ForegroundColor Green
    Write-Host " 前端       : $frontendUrl"
    Write-Host " 后端       : http://127.0.0.1:$($script:BackendPort)"
    if ($env:PUBLIC_BASE_URL) {
        Write-Host " 局域网地址 : $env:PUBLIC_BASE_URL"
    }
    Write-Host " Swagger    : http://127.0.0.1:$($script:BackendPort)/swagger-ui/index.html"
    Write-Host ' 演示账号   : demo / ShikeDemo#2026'
    Write-Host ' 停止服务   : 双击 stop-dev.cmd，或在仓库根目录运行 .\stop-dev.cmd'
    Write-Host ' 后端日志   : dev-env\runtime\logs\backend.out.log'
    Write-Host ' 前端日志   : dev-env\runtime\logs\frontend.out.log'
    Write-Host '============================================================' -ForegroundColor Green

    if (-not $NoBrowser) {
        Open-Browser -Url $frontendUrl
    }
}
catch {
    Write-Host ''
    Write-Host "启动失败：$($_.Exception.Message)" -ForegroundColor Red
    Write-Host '如果日志里有更详细的信息，见 dev-env\runtime\logs。' -ForegroundColor Yellow
    exit 1
}
