# Script build ban Release APK de upload len GitHub Releases
$ErrorActionPreference = "Stop"

if (-not $env:JAVA_HOME) {
    $jdk = Get-ChildItem "C:\Program Files\Microsoft" -Directory -Filter "jdk-17*" -ErrorAction SilentlyContinue | Select-Object -First 1
    if ($jdk) {
        $env:JAVA_HOME = $jdk.FullName
    }
}

Set-Location $PSScriptRoot
.\gradlew.bat testDebugUnitTest assembleRelease

$gradleFile = Get-Content (Join-Path $PSScriptRoot "app\build.gradle.kts") -Raw
$versionMatch = [regex]::Match($gradleFile, 'versionName\s*=\s*"([^"]+)"')
$ver = if ($versionMatch.Success) { $versionMatch.Groups[1].Value } else { "release" }

$srcApk = Join-Path $PSScriptRoot "app\build\outputs\apk\release\app-release.apk"
$dstApk = Join-Path $PSScriptRoot "ZetaVolumeBooster-v$ver.apk"
Copy-Item -Path $srcApk -Destination $dstApk -Force
Write-Host "Build thanh cong! File APK san sang upload len GitHub Releases:" -ForegroundColor Green
Write-Host $dstApk -ForegroundColor Cyan
