# 在当前 PowerShell 窗口中加载本仓库的 JDK / Node 环境。
# 用法：在仓库根目录执行  . .\scripts\env.ps1
# 如果还没有下载本地依赖，这一步会自动把 JDK 21 / Node / MySQL / Redis 准备到 dev-env。

$scriptDirectory = $PSScriptRoot

# 用子作用域加载公共函数，避免把 StrictMode、ErrorActionPreference 等设置带进当前终端。
& {
    $ErrorActionPreference = 'Stop'
    . (Join-Path $scriptDirectory 'dev-common.ps1')

    Ensure-DevEnvironment
    $toolchain = Set-ProjectToolchain

    Write-Ok '已加载项目工具链'
    Write-Host "JDK   : $($toolchain.JavaHome)"
    Write-Host "Node  : $($toolchain.NodeDir) ($($toolchain.NodeVersion))"
}
