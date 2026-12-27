param(
    [string]$ApiBaseUrl = ''
)

$ErrorActionPreference = 'Stop'

$mobileDir = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
$repoRoot = (Resolve-Path (Join-Path $mobileDir '..\..')).Path
. (Join-Path $repoRoot 'scripts\env.ps1')

if (-not $ApiBaseUrl) {
    $route = Get-NetRoute -DestinationPrefix '0.0.0.0/0' -AddressFamily IPv4 -ErrorAction SilentlyContinue |
        Where-Object { $_.NextHop -ne '0.0.0.0' } |
        Sort-Object RouteMetric, InterfaceMetric |
        Select-Object -First 1
    $address = if ($route) {
        Get-NetIPAddress -InterfaceIndex $route.InterfaceIndex -AddressFamily IPv4 -ErrorAction SilentlyContinue |
            Where-Object { $_.IPAddress -notlike '169.254.*' } |
            Select-Object -First 1
    } else { $null }
    if (-not $address) {
        throw '无法自动识别局域网 IP，请用 -ApiBaseUrl http://你的电脑IP:8081 重新运行。'
    }
    $ApiBaseUrl = "http://$($address.IPAddress):8081"
}
$ApiBaseUrl = $ApiBaseUrl.Trim().TrimEnd('/')
if ($ApiBaseUrl -notmatch '^https?://') {
    throw 'ApiBaseUrl 需要以 http:// 或 https:// 开头。'
}

Write-Host "Android 安装包默认 API 地址：$ApiBaseUrl" -ForegroundColor Cyan
$webDir = Join-Path $repoRoot 'apps\web'
Push-Location $webDir
try {
    $env:VITE_API_BASE_URL = $ApiBaseUrl
    $env:VITE_ALLOW_SERVER_OVERRIDE = 'true'
    & npm.cmd run type-check
    if ($LASTEXITCODE -ne 0) { throw 'H5 type-check 失败' }
    & npm.cmd run build:h5
    if ($LASTEXITCODE -ne 0) { throw 'H5 build 失败' }
}
finally {
    Pop-Location
}

$dist = Join-Path $webDir 'dist\build\h5'
$www = Join-Path $mobileDir 'www'
if (Test-Path -LiteralPath $www) {
    Get-ChildItem -LiteralPath $www -Force | Remove-Item -Recurse -Force
}
Copy-Item -Path (Join-Path $dist '*') -Destination $www -Recurse -Force

Push-Location $mobileDir
try {
    & npm.cmd exec cap sync android
    if ($LASTEXITCODE -ne 0) { throw 'Capacitor sync 失败' }
    & node.exe 'scripts\apply-mirrors.mjs'
    if ($LASTEXITCODE -ne 0) { throw 'Gradle mirror 配置失败' }

    if (-not $env:ANDROID_HOME) {
        $sdkCandidates = @("$env:LOCALAPPDATA\Android\Sdk", $env:ANDROID_SDK_ROOT)
        foreach ($candidate in $sdkCandidates) {
            if ($candidate -and (Test-Path -LiteralPath (Join-Path $candidate 'platforms'))) {
                $env:ANDROID_HOME = $candidate
                $env:ANDROID_SDK_ROOT = $candidate
                break
            }
        }
    }
    if (-not $env:ANDROID_HOME) {
        throw '没有找到 Android SDK，请先设置 ANDROID_HOME。'
    }

    Push-Location (Join-Path $mobileDir 'android')
    try {
        & .\gradlew.bat --no-daemon assembleDebug
        if ($LASTEXITCODE -ne 0) { throw 'Android Gradle build 失败' }
    }
    finally {
        Pop-Location
    }
}
finally {
    Pop-Location
}

$apk = Join-Path $mobileDir 'android\app\build\outputs\apk\debug\app-debug.apk'
if (-not (Test-Path -LiteralPath $apk)) {
    throw '没有找到构建出的 APK。'
}
$deliverDir = Join-Path $repoRoot 'dist\mobile'
New-Item -ItemType Directory -Force -Path $deliverDir | Out-Null
$target = Join-Path $deliverDir 'ShikeYouPu-android-local.apk'
Copy-Item -LiteralPath $apk -Destination $target -Force
Write-Host "APK 已生成：$target" -ForegroundColor Green
Get-FileHash -LiteralPath $target -Algorithm SHA256 | Format-List
