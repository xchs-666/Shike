# 食刻本地开发公共函数。由 scripts\start-dev.ps1 / scripts\stop-dev.ps1 点引入。
# 所有路径都从仓库位置推导，不依赖固定的盘符或目录。

Set-StrictMode -Version Latest
$ErrorActionPreference = 'Stop'

$script:RepoRoot = [System.IO.Path]::GetFullPath((Join-Path $PSScriptRoot '..'))
$script:DevDir = Join-Path $script:RepoRoot 'dev-env'
$script:BackendDir = Join-Path $script:RepoRoot 'apps\server'
$script:FrontendDir = Join-Path $script:RepoRoot 'apps\web'
$script:AsciiDevDir = $null

$script:BackendPort = 8081
$script:FrontendPort = 5173
$script:MySqlPort = 3307
$script:RedisPort = 6379

$script:MySqlAppUser = 'shike'
$script:MySqlAppPassword = 'ShikeApp#2026'
$script:MySqlRootPassword = 'ShikeRoot#2026'

$script:DownloadUrls = @{
    Jdk = 'https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.13.1%2B2/OpenJDK21U-jdk_x64_windows_hotspot_21.0.13.1_2.zip'
    Node = 'https://nodejs.org/dist/v22.24.0/node-v22.24.0-win-x64.zip'
    MySql = 'https://cdn.mysql.com/Downloads/MySQL-8.0/mysql-8.0.46-winx64.zip'
    Redis = 'https://github.com/redis-windows/redis-windows/releases/download/8.12.2/Redis-8.12.2-Windows-x64-msys2.zip'
}

$script:DownloadFiles = @{
    Jdk = 'OpenJDK21U-jdk_x64_windows_hotspot_21.0.13.1_2.zip'
    Node = 'node-v22.24.0-win-x64.zip'
    MySql = 'mysql-8.0.46-winx64.zip'
    Redis = 'Redis-8.12.2-Windows-x64-msys2.zip'
}

function Write-Step {
    param([string]$Message)
    Write-Host ''
    Write-Host "== $Message ==" -ForegroundColor Cyan
}

function Write-Ok {
    param([string]$Message)
    Write-Host "[ok] $Message" -ForegroundColor Green
}

function Write-Pending {
    param([string]$Message)
    Write-Host "[..] $Message" -ForegroundColor DarkGray
}

function Test-Port {
    param([int]$Port)

    $client = $null
    try {
        $client = New-Object System.Net.Sockets.TcpClient
        $result = $client.BeginConnect('127.0.0.1', $Port, $null, $null)
        if (-not $result.AsyncWaitHandle.WaitOne(300)) {
            return $false
        }
        $client.EndConnect($result)
        return $true
    }
    catch {
        return $false
    }
    finally {
        if ($null -ne $client) {
            $client.Close()
        }
    }
}

function Wait-ForPort {
    param(
        [int]$Port,
        [int]$TimeoutSeconds = 60,
        [string]$Label = "端口 $Port"
    )

    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        if (Test-Port -Port $Port) {
            return $true
        }
        Start-Sleep -Milliseconds 500
    }
    return $false
}

function Wait-ForPortToClose {
    param(
        [int]$Port,
        [int]$TimeoutSeconds = 10
    )

    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        if (-not (Test-Port -Port $Port)) {
            return $true
        }
        Start-Sleep -Milliseconds 300
    }
    return $false
}

function Wait-ForProcessExit {
    param(
        [int]$ProcessId,
        [int]$TimeoutSeconds = 20
    )

    $deadline = (Get-Date).AddSeconds($TimeoutSeconds)
    while ((Get-Date) -lt $deadline) {
        $process = Get-Process -Id $ProcessId -ErrorAction SilentlyContinue
        if ($null -eq $process) {
            return $true
        }
        Start-Sleep -Milliseconds 300
    }
    return $false
}

function Test-AsciiPath {
    param([string]$Path)
    return ($Path -match '^[\x21-\x7E]+$')
}

function Get-AsciiDevDir {
    # MySQL / Redis 对中文或带空格的路径比较敏感。仓库路径不安全时，
    # 在 C:\Users\Public 下建一个指向 dev-env 的 ASCII 联接，路径由仓库位置计算得出。
    if (-not (Test-Path -LiteralPath $script:DevDir)) {
        throw "开发环境目录不存在：$script:DevDir"
    }
    if (Test-AsciiPath -Path $script:DevDir) {
        return $script:DevDir
    }

    if (-not $env:PUBLIC) {
        throw '无法取得 C:\Users\Public，不能创建 ASCII 开发环境联接。'
    }

    $sha = [System.Security.Cryptography.SHA256]::Create()
    try {
        $bytes = [System.Text.Encoding]::UTF8.GetBytes($script:RepoRoot.ToLowerInvariant())
        $hex = ([System.BitConverter]::ToString($sha.ComputeHash($bytes))).Replace('-', '').ToLowerInvariant()
    }
    finally {
        $sha.Dispose()
    }

    $linkRoot = Join-Path $env:PUBLIC 'shike-dev'
    $link = Join-Path $linkRoot ('dev-' + $hex.Substring(0, 10))
    if (-not (Test-Path -LiteralPath $linkRoot)) {
        New-Item -ItemType Directory -Path $linkRoot -Force | Out-Null
    }
    if (-not (Test-Path -LiteralPath $link)) {
        New-Item -ItemType Junction -Path $link -Target $script:DevDir | Out-Null
    }
    return $link
}

function Ensure-DevDirectories {
    if (-not (Test-Path -LiteralPath $script:DevDir)) {
        New-Item -ItemType Directory -Path $script:DevDir -Force | Out-Null
    }
    $script:AsciiDevDir = Get-AsciiDevDir

    $directories = @(
        'downloads',
        'runtime',
        'runtime\config',
        'runtime\logs',
        'runtime\pids',
        'redis-data'
    )
    foreach ($relative in $directories) {
        $directory = Join-Path $script:AsciiDevDir $relative
        if (-not (Test-Path -LiteralPath $directory)) {
            New-Item -ItemType Directory -Path $directory -Force | Out-Null
        }
    }
}

function Get-TextTail {
    param(
        [string]$Path,
        [int]$Lines = 20
    )

    if (-not (Test-Path -LiteralPath $Path)) {
        return "(日志不存在：$Path)"
    }
    $content = Get-Content -LiteralPath $Path -Tail $Lines -ErrorAction SilentlyContinue
    if ($null -eq $content) {
        return "(日志为空：$Path)"
    }
    return ($content -join [Environment]::NewLine)
}

function Invoke-DownloadFile {
    param(
        [string]$Url,
        [string]$Destination,
        [string]$Label
    )

    if (Test-Path -LiteralPath $Destination) {
        return
    }

    $directory = Split-Path -Parent $Destination
    if (-not (Test-Path -LiteralPath $directory)) {
        New-Item -ItemType Directory -Path $directory -Force | Out-Null
    }

    $fileName = Split-Path -Leaf $Destination
    $partialName = $fileName + '.part'
    $partialPath = Join-Path $directory $partialName
    if (Test-Path -LiteralPath $partialPath) {
        Remove-Item -LiteralPath $partialPath -Force
    }

    Write-Pending "下载 $Label（首次运行需要，之后复用 dev-env 缓存）..."
    $downloaded = $false
    $curl = Get-Command curl.exe -ErrorAction SilentlyContinue
    if ($null -ne $curl) {
        # Windows 自带的 curl 在某些网络下会因无法检查证书吊销而失败；只关闭吊销检查，仍保留证书校验。
        $arguments = "-L --fail --show-error --progress-bar --ssl-no-revoke --retry 3 --retry-delay 2 --connect-timeout 30 --max-time 900 -o `"$partialName`" `"$Url`""
        $process = Start-Process -FilePath $curl.Source -ArgumentList $arguments -WorkingDirectory $directory -NoNewWindow -Wait -PassThru
        if ($process.ExitCode -eq 0 -and (Test-Path -LiteralPath $partialPath)) {
            $downloaded = ((Get-Item -LiteralPath $partialPath).Length -gt 0)
        }
        if (-not $downloaded) {
            if (Test-Path -LiteralPath $partialPath) {
                Remove-Item -LiteralPath $partialPath -Force -ErrorAction SilentlyContinue
            }
            Write-Host '  curl 下载未完成，正在用 PowerShell 重试...' -ForegroundColor Yellow
        }
    }

    if (-not $downloaded) {
        $oldProgress = $ProgressPreference
        $ProgressPreference = 'SilentlyContinue'
        try {
            Invoke-WebRequest -Uri $Url -OutFile $partialPath -UseBasicParsing
        }
        catch {
            if (Test-Path -LiteralPath $partialPath) {
                Remove-Item -LiteralPath $partialPath -Force -ErrorAction SilentlyContinue
            }
            throw "下载失败（$Label）。请检查网络后重试：$Url"
        }
        finally {
            $ProgressPreference = $oldProgress
        }
    }

    if (-not (Test-Path -LiteralPath $partialPath) -or (Get-Item -LiteralPath $partialPath).Length -le 0) {
        throw "下载结果为空（$Label）。请检查网络后重试：$Url"
    }
    Move-Item -LiteralPath $partialPath -Destination $Destination -Force
}

function Expand-DownloadedZip {
    param(
        [string]$ZipPath,
        [string]$Destination,
        [string]$MarkerRelativePath,
        [string]$Label
    )

    if (Test-Path -LiteralPath (Join-Path $Destination $MarkerRelativePath)) {
        return
    }
    if (Test-Path -LiteralPath $Destination) {
        throw "$Label 目录不完整：$Destination。请删除该目录后重新运行启动脚本。"
    }

    $staging = "$Destination.__staging"
    if (Test-Path -LiteralPath $staging) {
        Remove-Item -LiteralPath $staging -Recurse -Force
    }
    Write-Pending "解压 $Label..."
    try {
        Expand-Archive -LiteralPath $ZipPath -DestinationPath $staging -Force
    }
    catch {
        $firstError = $_.Exception.Message
        # Windows PowerShell 首次解压时偶发目录创建失败，清理暂存目录后重试一次。
        if (Test-Path -LiteralPath $staging) {
            Remove-Item -LiteralPath $staging -Recurse -Force -ErrorAction SilentlyContinue
        }
        Start-Sleep -Seconds 1
        try {
            Expand-Archive -LiteralPath $ZipPath -DestinationPath $staging -Force
        }
        catch {
            throw "解压 $Label 失败：$($_.Exception.Message)（首次错误：$firstError）"
        }
    }

    $children = @(Get-ChildItem -LiteralPath $staging -Force)
    $childDirectories = @($children | Where-Object { $_.PSIsContainer })
    $childFiles = @($children | Where-Object { -not $_.PSIsContainer })
    if ($childDirectories.Count -eq 1 -and $childFiles.Count -eq 0) {
        $sourceRoot = $childDirectories[0].FullName
    }
    else {
        $sourceRoot = $staging
    }

    try {
        Move-Item -LiteralPath $sourceRoot -Destination $Destination
    }
    finally {
        if (Test-Path -LiteralPath $staging) {
            Remove-Item -LiteralPath $staging -Recurse -Force -ErrorAction SilentlyContinue
        }
    }

    if (-not (Test-Path -LiteralPath (Join-Path $Destination $MarkerRelativePath))) {
        throw "$Label 解压后缺少预期文件：$MarkerRelativePath。请删除 $Destination 后重试。"
    }
}

function Get-JavaMajorVersion {
    param([string]$JavaHome)

    if (-not $JavaHome) {
        return 0
    }
    $java = Join-Path $JavaHome 'bin\java.exe'
    if (-not (Test-Path -LiteralPath $java)) {
        return 0
    }

    $oldPreference = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        $text = (& $java -version 2>&1 | Out-String)
    }
    catch {
        return 0
    }
    finally {
        $ErrorActionPreference = $oldPreference
    }

    if ($text -match 'version "(\d+)') {
        return [int]$matches[1]
    }
    return 0
}

function Find-JavaHome {
    $candidatePaths = @()

    if ($script:AsciiDevDir) {
        $repoJdk = Join-Path $script:AsciiDevDir 'jdk-21'
        if (Test-Path -LiteralPath (Join-Path $repoJdk 'bin\java.exe')) {
            if ((Get-JavaMajorVersion -JavaHome $repoJdk) -eq 21) {
                return $repoJdk
            }
            throw 'dev-env\jdk-21 已存在，但不是预期的 JDK 21。请删除该目录后重新运行启动脚本。'
        }
        $candidatePaths += $repoJdk
    }

    if ($env:JAVA_HOME) {
        $candidatePaths += $env:JAVA_HOME
    }
    $javaCommand = Get-Command java.exe -ErrorAction SilentlyContinue
    if ($null -ne $javaCommand -and $javaCommand.Source -like '*\bin\java.exe') {
        $candidatePaths += (Split-Path -Parent (Split-Path -Parent $javaCommand.Source))
    }

    foreach ($candidate in $candidatePaths) {
        if ($candidate -and (Test-Path -LiteralPath (Join-Path $candidate 'bin\java.exe'))) {
            if ((Get-JavaMajorVersion -JavaHome $candidate) -eq 21) {
                return [System.IO.Path]::GetFullPath($candidate)
            }
        }
    }
    return $null
}

function Get-NodeMajorVersion {
    param([string]$NodeExe)

    if (-not $NodeExe -or -not (Test-Path -LiteralPath $NodeExe)) {
        return 0
    }

    $oldPreference = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        $text = (& $NodeExe --version 2>&1 | Out-String)
    }
    catch {
        return 0
    }
    finally {
        $ErrorActionPreference = $oldPreference
    }

    if ($text -match 'v(\d+)') {
        return [int]$matches[1]
    }
    return 0
}

function Find-NodeInfo {
    if ($script:AsciiDevDir) {
        $repoNodeDir = Join-Path $script:AsciiDevDir 'node'
        $repoNode = Join-Path $repoNodeDir 'node.exe'
        $repoNpm = Join-Path $repoNodeDir 'npm.cmd'
        if (Test-Path -LiteralPath $repoNode) {
            if ((Get-NodeMajorVersion -NodeExe $repoNode) -lt 20 -or -not (Test-Path -LiteralPath $repoNpm)) {
                throw 'dev-env\node 已存在，但不是预期的 Node 20+ 环境。请删除该目录后重新运行启动脚本。'
            }
            return [pscustomobject]@{
                NodeDir = $repoNodeDir
                NodeExe = $repoNode
                NpmCmd = $repoNpm
                Version = (& $repoNode --version 2>&1 | Out-String).Trim()
            }
        }
        $repoNodeDir = $null
    }

    $nodeCommand = Get-Command node.exe -ErrorAction SilentlyContinue
    $npmCommand = Get-Command npm.cmd -ErrorAction SilentlyContinue
    if ($null -ne $nodeCommand -and $null -ne $npmCommand) {
        if ((Get-NodeMajorVersion -NodeExe $nodeCommand.Source) -ge 20) {
            return [pscustomobject]@{
                NodeDir = Split-Path -Parent $nodeCommand.Source
                NodeExe = $nodeCommand.Source
                NpmCmd = $npmCommand.Source
                Version = (& $nodeCommand.Source --version 2>&1 | Out-String).Trim()
            }
        }
    }
    return $null
}

function Set-ProjectToolchain {
    $javaHome = Find-JavaHome
    if (-not $javaHome) {
        throw '找不到 Java 21。'
    }
    $nodeInfo = Find-NodeInfo
    if (-not $nodeInfo) {
        throw '找不到 Node.js 20+ / npm。'
    }

    $env:JAVA_HOME = $javaHome
    $env:SHIKE_DEV_ENV = $script:AsciiDevDir
    $env:Path = "$javaHome\bin;$($nodeInfo.NodeDir);$env:Path"
    $npmDir = Split-Path -Parent $nodeInfo.NpmCmd
    if ($npmDir -ne $nodeInfo.NodeDir) {
        $env:Path = "$npmDir;$env:Path"
    }
    Import-SecretsEnvironment

    return [pscustomobject]@{
        JavaHome = $javaHome
        NodeDir = $nodeInfo.NodeDir
        NodeVersion = $nodeInfo.Version
        NpmCmd = $nodeInfo.NpmCmd
    }
}

function Import-SecretsEnvironment {
    # 读取仓库本地 .secrets\baidu.env 和 .secrets\llm.env，供后端进程使用；
    # 已存在的环境变量优先，不会被文件覆盖。
    $secretsDir = Join-Path $script:RepoRoot '.secrets'
    if (-not (Test-Path -LiteralPath $secretsDir)) {
        return
    }
    foreach ($fileName in @('baidu.env', 'llm.env')) {
        $path = Join-Path $secretsDir $fileName
        if (-not (Test-Path -LiteralPath $path)) {
            continue
        }
        foreach ($rawLine in Get-Content -LiteralPath $path -Encoding UTF8) {
            $line = $rawLine.Trim()
            if ($line.Length -eq 0 -or $line.StartsWith('#')) {
                continue
            }
            if ($line.StartsWith('export ')) {
                $line = $line.Substring(7).Trim()
            }
            $separator = $line.IndexOf('=')
            if ($separator -le 0) {
                continue
            }
            $key = $line.Substring(0, $separator).Trim()
            $value = $line.Substring($separator + 1).Trim().Trim('"').Trim("'")
            if (-not $key -or $key -notmatch '^[A-Za-z_][A-Za-z0-9_]*$') {
                continue
            }
            if ([string]::IsNullOrEmpty([Environment]::GetEnvironmentVariable($key, 'Process'))) {
                [Environment]::SetEnvironmentVariable($key, $value, 'Process')
            }
        }
    }
}

function Ensure-ZipDependency {
    param(
        [string]$Label,
        [string]$TargetDir,
        [string]$MarkerRelativePath,
        [string]$Url,
        [string]$FileName
    )

    $markerPath = Join-Path $TargetDir $MarkerRelativePath
    if (Test-Path -LiteralPath $markerPath) {
        return
    }

    Write-Step "准备 $Label"
    $downloadDir = Join-Path $script:AsciiDevDir 'downloads'
    $zipPath = Join-Path $downloadDir $FileName
    Invoke-DownloadFile -Url $Url -Destination $zipPath -Label $Label
    Expand-DownloadedZip -ZipPath $zipPath -Destination $TargetDir -MarkerRelativePath $MarkerRelativePath -Label $Label
    Write-Ok "$Label 已准备到 dev-env"
}

function Ensure-DevEnvironment {
    Ensure-DevDirectories

    if (-not (Find-JavaHome)) {
        Ensure-ZipDependency -Label 'JDK 21（Temurin）' -TargetDir (Join-Path $script:AsciiDevDir 'jdk-21') -MarkerRelativePath 'bin\java.exe' -Url $script:DownloadUrls.Jdk -FileName $script:DownloadFiles.Jdk
    }
    if (-not (Find-NodeInfo)) {
        Ensure-ZipDependency -Label 'Node.js 22（含 npm）' -TargetDir (Join-Path $script:AsciiDevDir 'node') -MarkerRelativePath 'node.exe' -Url $script:DownloadUrls.Node -FileName $script:DownloadFiles.Node
    }
    Ensure-ZipDependency -Label 'MySQL 8.0.46' -TargetDir (Join-Path $script:AsciiDevDir 'mysql') -MarkerRelativePath 'bin\mysqld.exe' -Url $script:DownloadUrls.MySql -FileName $script:DownloadFiles.MySql
    Ensure-ZipDependency -Label 'Redis 8.12.2（Windows 构建）' -TargetDir (Join-Path $script:AsciiDevDir 'redis') -MarkerRelativePath 'redis-server.exe' -Url $script:DownloadUrls.Redis -FileName $script:DownloadFiles.Redis

    Write-MySqlConfig
    Write-RedisConfig
    Initialize-MySqlDataIfNeeded
}

function Write-MySqlConfig {
    $base = $script:AsciiDevDir.TrimEnd('\').Replace('\', '/')
    $configDir = Join-Path $script:AsciiDevDir 'runtime\config'
    $logDir = Join-Path $script:AsciiDevDir 'runtime\logs'
    $pidDir = Join-Path $script:AsciiDevDir 'runtime\pids'
    foreach ($directory in @($configDir, $logDir, $pidDir)) {
        if (-not (Test-Path -LiteralPath $directory)) {
            New-Item -ItemType Directory -Path $directory -Force | Out-Null
        }
    }

    $content = @"
[mysqld]
basedir=$base/mysql
datadir=$base/mysql-data
port=$($script:MySqlPort)
bind-address=127.0.0.1
character-set-server=utf8mb4
collation-server=utf8mb4_0900_ai_ci
default-time-zone='+00:00'
default-storage-engine=INNODB
max_connections=100
log-error=$base/runtime/logs/mysql-error.log
pid-file=$base/runtime/pids/mysql.pid
skip-log-bin
mysqlx=0
"@
    [System.IO.File]::WriteAllText((Join-Path $configDir 'my.ini'), $content, (New-Object System.Text.UTF8Encoding($false)))
}

function ConvertTo-CygwinPath {
    param([string]$Path)

    $normalized = $Path.Replace('\', '/')
    if ($normalized -match '^([A-Za-z]):(.*)$') {
        return "/cygdrive/$($matches[1].ToLowerInvariant())$($matches[2])"
    }
    return $normalized
}

function Write-RedisConfig {
    $base = $script:AsciiDevDir.TrimEnd('\')
    $configDir = Join-Path $base 'runtime\config'
    $logDir = Join-Path $base 'runtime\logs'
    foreach ($directory in @($configDir, $logDir)) {
        if (-not (Test-Path -LiteralPath $directory)) {
            New-Item -ItemType Directory -Path $directory -Force | Out-Null
        }
    }

    $redisData = ConvertTo-CygwinPath (Join-Path $base 'redis-data')
    $redisLog = ConvertTo-CygwinPath (Join-Path $logDir 'redis.log')
    $content = @"
bind 127.0.0.1
protected-mode yes
port $($script:RedisPort)
timeout 0
tcp-keepalive 300
save ""
appendonly no
dir $redisData
logfile $redisLog
maxmemory 128mb
maxmemory-policy allkeys-lru
"@
    [System.IO.File]::WriteAllText((Join-Path $configDir 'redis.conf'), $content, (New-Object System.Text.UTF8Encoding($false)))
}

function Initialize-MySqlDataIfNeeded {
    $dataDir = Join-Path $script:AsciiDevDir 'mysql-data'
    $systemDir = Join-Path $dataDir 'mysql'
    if (Test-Path -LiteralPath $systemDir) {
        return
    }

    if (-not (Test-Path -LiteralPath $dataDir)) {
        New-Item -ItemType Directory -Path $dataDir -Force | Out-Null
    }
    else {
        $existing = @(Get-ChildItem -LiteralPath $dataDir -Force -ErrorAction SilentlyContinue)
        if ($existing.Count -gt 0) {
            throw "MySQL 数据目录非空但没有初始化信息，无法安全启动：$dataDir"
        }
    }

    Write-Step '首次初始化 MySQL 数据目录'
    $mysqld = Join-Path $script:AsciiDevDir 'mysql\bin\mysqld.exe'
    $config = Join-Path $script:AsciiDevDir 'runtime\config\my.ini'
    $stdout = Join-Path $script:AsciiDevDir 'runtime\logs\mysql-init.out.log'
    $stderr = Join-Path $script:AsciiDevDir 'runtime\logs\mysql-init.err.log'
    $process = Start-Process -FilePath $mysqld -ArgumentList "--defaults-file=$config --initialize-insecure --console" -WindowStyle Hidden -RedirectStandardOutput $stdout -RedirectStandardError $stderr -Wait -PassThru
    if ($process.ExitCode -ne 0 -or -not (Test-Path -LiteralPath $systemDir)) {
        $detail = (Get-TextTail -Path $stderr -Lines 30) + [Environment]::NewLine + (Get-TextTail -Path $stdout -Lines 30)
        throw "MySQL 数据目录初始化失败。$([Environment]::NewLine)$detail"
    }
    Write-Ok 'MySQL 数据目录已初始化'
}

function Invoke-MySqlRootCommand {
    param(
        [string]$Password,
        [string]$Sql,
        [int]$TimeoutSeconds = 5
    )

    $mysql = Join-Path $script:AsciiDevDir 'mysql\bin\mysql.exe'
    if (-not (Test-Path -LiteralPath $mysql)) {
        throw "找不到 MySQL 客户端：$mysql"
    }

    $oldPreference = $ErrorActionPreference
    $oldPassword = $env:MYSQL_PWD
    $ErrorActionPreference = 'Continue'
    $env:MYSQL_PWD = $Password
    try {
        $output = (& $mysql --no-defaults --protocol=TCP --host=127.0.0.1 --port=$($script:MySqlPort) --user=root --connect-timeout=$TimeoutSeconds --batch --skip-column-names "--execute=$Sql" 2>&1 | Out-String)
        return [pscustomobject]@{
            ExitCode = $LASTEXITCODE
            Output = $output
        }
    }
    finally {
        $env:MYSQL_PWD = $oldPassword
        $ErrorActionPreference = $oldPreference
    }
}

function Invoke-MySqlAppProbe {
    $mysql = Join-Path $script:AsciiDevDir 'mysql\bin\mysql.exe'
    $oldPreference = $ErrorActionPreference
    $oldPassword = $env:MYSQL_PWD
    $ErrorActionPreference = 'Continue'
    $env:MYSQL_PWD = $script:MySqlAppPassword
    try {
        $output = (& $mysql --no-defaults --protocol=TCP --host=127.0.0.1 --port=$($script:MySqlPort) --user=$($script:MySqlAppUser) --connect-timeout=3 --batch --skip-column-names --database=shike --execute='SELECT 1' 2>&1 | Out-String)
        return [pscustomobject]@{
            ExitCode = $LASTEXITCODE
            Output = $output
        }
    }
    finally {
        $env:MYSQL_PWD = $oldPassword
        $ErrorActionPreference = $oldPreference
    }
}

function Ensure-MySqlDatabase {
    $rootPassword = ''
    $probe = Invoke-MySqlRootCommand -Password '' -Sql 'SELECT 1'
    if ($probe.ExitCode -ne 0) {
        $rootPassword = $script:MySqlRootPassword
        $probe = Invoke-MySqlRootCommand -Password $rootPassword -Sql 'SELECT 1'
        if ($probe.ExitCode -ne 0) {
            throw "无法登录 MySQL（127.0.0.1:$($script:MySqlPort)）。请确认 3307 端口没有被其他 MySQL 占用，并确认 root 密码仍是本地开发默认值。"
        }
    }

    $user = $script:MySqlAppUser
    $password = $script:MySqlAppPassword
    $sql = "CREATE DATABASE IF NOT EXISTS shike CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci; " +
        "CREATE USER IF NOT EXISTS '$user'@'%' IDENTIFIED BY '$password'; " +
        "ALTER USER '$user'@'%' IDENTIFIED BY '$password'; " +
        "GRANT ALL PRIVILEGES ON shike.* TO '$user'@'%'; " +
        "CREATE USER IF NOT EXISTS '$user'@'localhost' IDENTIFIED BY '$password'; " +
        "ALTER USER '$user'@'localhost' IDENTIFIED BY '$password'; " +
        "GRANT ALL PRIVILEGES ON shike.* TO '$user'@'localhost'; " +
        "ALTER USER 'root'@'localhost' IDENTIFIED BY '$($script:MySqlRootPassword)'; " +
        "FLUSH PRIVILEGES;"
    $result = Invoke-MySqlRootCommand -Password $rootPassword -Sql $sql -TimeoutSeconds 10
    if ($result.ExitCode -ne 0) {
        throw "MySQL 本地开发账号初始化失败。$([Environment]::NewLine)$($result.Output)"
    }

    $appProbe = Invoke-MySqlAppProbe
    if ($appProbe.ExitCode -ne 0) {
        throw "MySQL 应用账号无法连接 shike 库。$([Environment]::NewLine)$($appProbe.Output)"
    }
    Write-Ok "MySQL 已就绪：127.0.0.1:$($script:MySqlPort) / shike"
}

function Start-MySqlServer {
    if (Test-Port -Port $script:MySqlPort) {
        Write-Ok "MySQL 已在运行（127.0.0.1:$($script:MySqlPort)）"
        return
    }

    Write-Step '启动 MySQL'
    $mysqld = Join-Path $script:AsciiDevDir 'mysql\bin\mysqld.exe'
    $config = Join-Path $script:AsciiDevDir 'runtime\config\my.ini'
    $stdout = Join-Path $script:AsciiDevDir 'runtime\logs\mysql.out.log'
    $stderr = Join-Path $script:AsciiDevDir 'runtime\logs\mysql.err.log'
    $process = Start-Process -FilePath $mysqld -ArgumentList "--defaults-file=$config" -WindowStyle Hidden -RedirectStandardOutput $stdout -RedirectStandardError $stderr -PassThru
    if (-not (Wait-ForPort -Port $script:MySqlPort -TimeoutSeconds 60)) {
        $detail = (Get-TextTail -Path (Join-Path $script:AsciiDevDir 'runtime\logs\mysql-error.log') -Lines 30) + [Environment]::NewLine + (Get-TextTail -Path $stderr -Lines 20)
        throw "MySQL 启动失败。$([Environment]::NewLine)$detail"
    }
    Save-PidFile -Name 'mysql' -ProcessId $process.Id
    Write-Ok "MySQL 已启动（127.0.0.1:$($script:MySqlPort)）"
}

function Start-RedisServer {
    if (Test-Port -Port $script:RedisPort) {
        Write-Ok "Redis 已在运行（127.0.0.1:$($script:RedisPort)）"
        return
    }

    Write-Step '启动 Redis'
    $redisDir = Join-Path $script:AsciiDevDir 'redis'
    $redisServer = Join-Path $redisDir 'redis-server.exe'
    $config = Join-Path $script:AsciiDevDir 'runtime\config\redis.conf'
    $cygwinConfig = ConvertTo-CygwinPath $config
    $stdout = Join-Path $script:AsciiDevDir 'runtime\logs\redis.out.log'
    $stderr = Join-Path $script:AsciiDevDir 'runtime\logs\redis.err.log'
    $process = Start-Process -FilePath $redisServer -ArgumentList $cygwinConfig -WorkingDirectory $redisDir -WindowStyle Hidden -RedirectStandardOutput $stdout -RedirectStandardError $stderr -PassThru
    if (-not (Wait-ForPort -Port $script:RedisPort -TimeoutSeconds 30)) {
        $detail = (Get-TextTail -Path (Join-Path $script:AsciiDevDir 'runtime\logs\redis.log') -Lines 30) + [Environment]::NewLine + (Get-TextTail -Path $stderr -Lines 20)
        throw "Redis 启动失败。$([Environment]::NewLine)$detail"
    }
    Save-PidFile -Name 'redis' -ProcessId $process.Id
    Write-Ok "Redis 已启动（127.0.0.1:$($script:RedisPort)）"
}

function Test-BackendHealth {
    try {
        $response = Invoke-RestMethod -Uri "http://127.0.0.1:$($script:BackendPort)/api/health" -TimeoutSec 3
        return ($null -ne $response.data -and $response.data.status -eq 'UP')
    }
    catch {
        return $false
    }
}

function Test-FrontendServing {
    try {
        $response = Invoke-WebRequest -Uri "http://127.0.0.1:$($script:FrontendPort)/" -TimeoutSec 3 -UseBasicParsing
        return ($response.StatusCode -eq 200 -and $response.Content -match '/src/main.ts')
    }
    catch {
        return $false
    }
}

function Set-DevLanEnvironment {
    # 让后端返回的头像等公网地址在手机端也可访问；显式设置的环境变量优先。
    if (-not [string]::IsNullOrWhiteSpace($env:PUBLIC_BASE_URL)) {
        return
    }
    try {
        $route = Get-NetRoute -DestinationPrefix '0.0.0.0/0' -AddressFamily IPv4 -ErrorAction SilentlyContinue |
            Where-Object { $_.NextHop -ne '0.0.0.0' } |
            Sort-Object RouteMetric, InterfaceMetric |
            Select-Object -First 1
        if (-not $route) {
            return
        }
        $address = Get-NetIPAddress -InterfaceIndex $route.InterfaceIndex -AddressFamily IPv4 -ErrorAction SilentlyContinue |
            Where-Object { $_.IPAddress -notlike '169.254.*' } |
            Select-Object -First 1
        if ($address) {
            $env:PUBLIC_BASE_URL = "http://$($address.IPAddress):$($script:BackendPort)"
        }
    }
    catch {
        # 没有可用局域网地址时继续使用 application.yml 的 127.0.0.1 默认值。
    }
}

function Start-BackendServer {
    if (Test-BackendHealth) {
        Write-Ok "后端已在运行（http://127.0.0.1:$($script:BackendPort)）"
        return
    }
    if (Test-Port -Port $script:BackendPort) {
        for ($i = 0; $i -lt 20; $i++) {
            Start-Sleep -Milliseconds 500
            if (Test-BackendHealth) {
                Write-Ok "后端已在运行（http://127.0.0.1:$($script:BackendPort)）"
                return
            }
        }
        throw "端口 $($script:BackendPort) 已被其他程序占用，且不是食刻后端。请先关闭占用该端口的程序。"
    }

    Write-Step '启动后端（首次会下载 Maven 依赖）'
    $stdout = Join-Path $script:AsciiDevDir 'runtime\logs\backend.out.log'
    $stderr = Join-Path $script:AsciiDevDir 'runtime\logs\backend.err.log'
    $process = Start-Process -FilePath $env:ComSpec -ArgumentList @('/d', '/c', 'mvnw.cmd spring-boot:run') -WorkingDirectory $script:BackendDir -WindowStyle Hidden -RedirectStandardOutput $stdout -RedirectStandardError $stderr -PassThru
    Save-PidFile -Name 'backend' -ProcessId $process.Id

    $deadline = (Get-Date).AddSeconds(300)
    while ((Get-Date) -lt $deadline) {
        if (Test-BackendHealth) {
            Write-Ok "后端已启动（http://127.0.0.1:$($script:BackendPort)）"
            return
        }
        if ($process.HasExited) {
            break
        }
        Start-Sleep -Seconds 1
    }

    Remove-PidFile -Name 'backend'
    $detail = (Get-TextTail -Path $stderr -Lines 30) + [Environment]::NewLine + (Get-TextTail -Path $stdout -Lines 30)
    throw "后端启动失败。日志：$stderr$([Environment]::NewLine)$detail"
}

function Ensure-FrontendDependencies {
    param([object]$NodeInfo)

    $nodeModules = Join-Path $script:FrontendDir 'node_modules'
    $installedLock = Join-Path $nodeModules '.package-lock.json'
    $needsInstall = -not (Test-Path -LiteralPath $nodeModules) -or -not (Test-Path -LiteralPath $installedLock)
    if (-not $needsInstall) {
        $installedTime = (Get-Item -LiteralPath $installedLock).LastWriteTimeUtc
        foreach ($fileName in @('package.json', 'package-lock.json')) {
            $file = Join-Path $script:FrontendDir $fileName
            if ((Test-Path -LiteralPath $file) -and (Get-Item -LiteralPath $file).LastWriteTimeUtc -gt $installedTime) {
                $needsInstall = $true
            }
        }
    }
    if (-not $needsInstall) {
        return
    }

    Write-Step '安装前端依赖（npm ci，首次可能稍久）'
    $oldLocation = Get-Location
    $oldPreference = $ErrorActionPreference
    try {
        Set-Location -LiteralPath $script:FrontendDir
        # PowerShell 5.1 会把 npm 的 stderr 警告当成终止错误，这里按退出码判断结果。
        $ErrorActionPreference = 'Continue'
        & $NodeInfo.NpmCmd ci --no-audit --no-fund
        $npmExitCode = $LASTEXITCODE
        if ($npmExitCode -ne 0) {
            throw "前端依赖安装失败（npm ci 退出码 $npmExitCode）。"
        }
    }
    finally {
        $ErrorActionPreference = $oldPreference
        Set-Location -LiteralPath $oldLocation
    }
    Write-Ok '前端依赖已安装'
}

function Start-FrontendServer {
    if (Test-FrontendServing) {
        Write-Ok "前端已在运行（http://127.0.0.1:$($script:FrontendPort)）"
        return
    }
    if (Test-Port -Port $script:FrontendPort) {
        throw "端口 $($script:FrontendPort) 已被其他网页服务占用，且不是食刻前端。请先关闭占用该端口的程序。"
    }

    Write-Step '启动前端（Vite / uni-app H5）'
    $stdout = Join-Path $script:AsciiDevDir 'runtime\logs\frontend.out.log'
    $stderr = Join-Path $script:AsciiDevDir 'runtime\logs\frontend.err.log'
    $process = Start-Process -FilePath $env:ComSpec -ArgumentList @('/d', '/c', 'npm.cmd run dev:h5') -WorkingDirectory $script:FrontendDir -WindowStyle Hidden -RedirectStandardOutput $stdout -RedirectStandardError $stderr -PassThru
    Save-PidFile -Name 'frontend' -ProcessId $process.Id

    $deadline = (Get-Date).AddSeconds(180)
    while ((Get-Date) -lt $deadline) {
        if (Test-FrontendServing) {
            Write-Ok "前端已启动（http://127.0.0.1:$($script:FrontendPort)）"
            return
        }
        if ($process.HasExited) {
            break
        }
        Start-Sleep -Seconds 1
    }

    Remove-PidFile -Name 'frontend'
    $detail = (Get-TextTail -Path $stderr -Lines 30) + [Environment]::NewLine + (Get-TextTail -Path $stdout -Lines 30)
    throw "前端启动失败。日志：$stderr$([Environment]::NewLine)$detail"
}

function Save-PidFile {
    param(
        [string]$Name,
        [int]$ProcessId
    )
    $directory = Join-Path $script:AsciiDevDir 'runtime\pids'
    if (-not (Test-Path -LiteralPath $directory)) {
        New-Item -ItemType Directory -Path $directory -Force | Out-Null
    }
    Set-Content -LiteralPath (Join-Path $directory "$Name.pid") -Value $ProcessId -Encoding ASCII
}

function Get-PidFile {
    param([string]$Name)
    $path = Join-Path $script:AsciiDevDir "runtime\pids\$Name.pid"
    if (-not (Test-Path -LiteralPath $path)) {
        return 0
    }
    try {
        return [int]((Get-Content -LiteralPath $path -Raw).Trim())
    }
    catch {
        return 0
    }
}

function Remove-PidFile {
    param([string]$Name)
    $path = Join-Path $script:AsciiDevDir "runtime\pids\$Name.pid"
    if (Test-Path -LiteralPath $path) {
        Remove-Item -LiteralPath $path -Force -ErrorAction SilentlyContinue
    }
}

function Stop-ProcessTree {
    param(
        [int]$ProcessId,
        [string]$Label
    )

    if ($ProcessId -le 0) {
        return $false
    }
    $process = Get-Process -Id $ProcessId -ErrorAction SilentlyContinue
    if ($null -eq $process) {
        return $false
    }

    $oldPreference = $ErrorActionPreference
    $ErrorActionPreference = 'Continue'
    try {
        & taskkill.exe /PID $ProcessId /T /F 2>&1 | Out-Null
    }
    finally {
        $ErrorActionPreference = $oldPreference
    }
    Write-Host "[stop] $Label (PID $ProcessId)" -ForegroundColor DarkGray
    return $true
}

function Open-Browser {
    param([string]$Url)
    try {
        Start-Process $Url | Out-Null
    }
    catch {
        Write-Host "浏览器未能自动打开，请手动访问：$Url" -ForegroundColor Yellow
    }
}
