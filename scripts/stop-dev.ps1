param(
    [switch]$KeepInfra
)

$ErrorActionPreference = 'Stop'

. (Join-Path $PSScriptRoot 'dev-common.ps1')

function Stop-ManagedApp {
    param(
        [string]$Name,
        [string]$Label
    )

    $processId = Get-PidFile -Name $Name
    if ($processId -le 0) {
        Write-Host "[skip] $Label 不是由启动脚本拉起的，未找到 PID" -ForegroundColor DarkGray
        return
    }

    if ($null -eq (Get-Process -Id $processId -ErrorAction SilentlyContinue)) {
        Remove-PidFile -Name $Name
        Write-Host "[skip] $Label 未运行" -ForegroundColor DarkGray
        return
    }

    Stop-ProcessTree -ProcessId $processId -Label $Label | Out-Null
    Remove-PidFile -Name $Name
}

function Stop-RedisServer {
    $processId = Get-PidFile -Name 'redis'
    if ($processId -le 0) {
        Write-Host '[skip] Redis 不是由启动脚本拉起的，未找到 PID' -ForegroundColor DarkGray
        return
    }

    if ($null -eq (Get-Process -Id $processId -ErrorAction SilentlyContinue)) {
        Remove-PidFile -Name 'redis'
        Write-Host '[skip] Redis 未运行' -ForegroundColor DarkGray
        return
    }

    $redisCli = Join-Path $script:AsciiDevDir 'redis\redis-cli.exe'
    $graceful = $false
    if (Test-Path -LiteralPath $redisCli) {
        $oldPreference = $ErrorActionPreference
        $ErrorActionPreference = 'Continue'
        try {
            & $redisCli --no-auth-warning -h 127.0.0.1 -p $script:RedisPort shutdown nosave 2>&1 | Out-Null
            $graceful = ($LASTEXITCODE -eq 0)
        }
        catch {
            $graceful = $false
        }
        finally {
            $ErrorActionPreference = $oldPreference
        }
    }
    if ($graceful) {
        [void](Wait-ForProcessExit -ProcessId $processId -TimeoutSeconds 15)
    }
    if ($null -ne (Get-Process -Id $processId -ErrorAction SilentlyContinue)) {
        Stop-ProcessTree -ProcessId $processId -Label 'Redis' | Out-Null
    }
    else {
        Write-Host '[stop] Redis' -ForegroundColor DarkGray
    }
    Remove-PidFile -Name 'redis'
    [void](Wait-ForPortToClose -Port $script:RedisPort -TimeoutSeconds 5)
    if (Test-Port -Port $script:RedisPort) {
        Write-Host "[warn] Redis 端口 $($script:RedisPort) 仍被占用。" -ForegroundColor Yellow
    }
}

function Stop-MySqlServer {
    $processId = Get-PidFile -Name 'mysql'
    if ($processId -le 0) {
        Write-Host '[skip] MySQL 不是由启动脚本拉起的，未找到 PID' -ForegroundColor DarkGray
        return
    }

    if ($null -eq (Get-Process -Id $processId -ErrorAction SilentlyContinue)) {
        Remove-PidFile -Name 'mysql'
        Write-Host '[skip] MySQL 未运行' -ForegroundColor DarkGray
        return
    }

    $mysqlAdmin = Join-Path $script:AsciiDevDir 'mysql\bin\mysqladmin.exe'
    $graceful = $false
    if (Test-Path -LiteralPath $mysqlAdmin) {
        $oldPreference = $ErrorActionPreference
        $oldPassword = $env:MYSQL_PWD
        $ErrorActionPreference = 'Continue'
        $env:MYSQL_PWD = $script:MySqlRootPassword
        try {
            & $mysqlAdmin --no-defaults --protocol=TCP --host=127.0.0.1 --port=$($script:MySqlPort) --user=root --connect-timeout=5 shutdown 2>&1 | Out-Null
            $graceful = ($LASTEXITCODE -eq 0)
        }
        catch {
            $graceful = $false
        }
        finally {
            $env:MYSQL_PWD = $oldPassword
            $ErrorActionPreference = $oldPreference
        }
    }
    if ($graceful) {
        [void](Wait-ForProcessExit -ProcessId $processId -TimeoutSeconds 30)
    }
    if ($null -ne (Get-Process -Id $processId -ErrorAction SilentlyContinue)) {
        Stop-ProcessTree -ProcessId $processId -Label 'MySQL' | Out-Null
    }
    else {
        Write-Host '[stop] MySQL' -ForegroundColor DarkGray
    }
    Remove-PidFile -Name 'mysql'
    [void](Wait-ForPortToClose -Port $script:MySqlPort -TimeoutSeconds 5)
    if (Test-Port -Port $script:MySqlPort) {
        Write-Host "[warn] MySQL 端口 $($script:MySqlPort) 仍被占用。" -ForegroundColor Yellow
    }
}

if (-not (Test-Path -LiteralPath $script:DevDir)) {
    Write-Host '尚未创建 dev-env，没有需要停止的服务。' -ForegroundColor DarkGray
    exit 0
}

$script:AsciiDevDir = Get-AsciiDevDir

try {
    Write-Step '停止食刻本地开发服务'
    Stop-ManagedApp -Name 'frontend' -Label '前端'
    Stop-ManagedApp -Name 'backend' -Label '后端'

    if ($KeepInfra) {
        Write-Host '[skip] 保留 MySQL / Redis（-KeepInfra）' -ForegroundColor DarkGray
    }
    else {
        Stop-RedisServer
        Stop-MySqlServer
    }

    Write-Ok '停止完成'
}
catch {
    Write-Host "停止过程中出现问题：$($_.Exception.Message)" -ForegroundColor Red
    exit 1
}
