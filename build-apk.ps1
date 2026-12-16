<#
.SYNOPSIS
    Builds the TALON native Android app (Kotlin + Jetpack Compose) and publishes a signed APK.

.DESCRIPTION
    - Uses the bundled JDK 17, Android SDK and Gradle 8.7 under F:\bm-build\tools.
    - Signs the release build with F:\bm-build\android\build\talon.jks (via keystore.properties).
    - Copies app/build/outputs/apk/release/app-release.apk to F:\bm-build\dist\setup.apk.
    - Verifies the signature with apksigner and prints the APK badging with aapt2.

.PARAMETER Task
    Gradle task to run. Default: assembleRelease. Use bundleRelease for a Play Store AAB.

.PARAMETER Bundle
    Shorthand for -Task bundleRelease. The AAB is copied to F:\bm-build\dist\setup.aab.

.PARAMETER NoCopy
    Skip copying the artifact to dist (useful for dry runs / extra Gradle tasks).

.EXAMPLE
    powershell -ExecutionPolicy Bypass -File F:\bm-build\android-compose\build-apk.ps1
    powershell -ExecutionPolicy Bypass -File F:\bm-build\android-compose\build-apk.ps1 -Bundle
#>
[CmdletBinding()]
param(
    [string]$Task = 'assembleRelease',
    [switch]$Bundle,
    [switch]$NoCopy
)

$ErrorActionPreference = 'Stop'
if ($Bundle) { $Task = 'bundleRelease' }

$ProjectDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$RootDir    = Split-Path -Parent $ProjectDir
$ToolsDir   = Join-Path $RootDir 'tools'

$JdkDir     = Join-Path $ToolsDir 'jdk\jdk-17.0.21.1+2'
$SdkDir     = Join-Path $ToolsDir 'android-sdk'
$GradleDir  = Join-Path $ToolsDir 'gradle-8.7'
$GradleHome = Join-Path $ToolsDir 'gradle-home'
$DistDir    = Join-Path $RootDir 'dist'
$LogDir     = Join-Path $RootDir 'logs'

foreach ($dir in @($JdkDir, $SdkDir, $GradleDir)) {
    if (-not (Test-Path $dir)) { throw "Required toolchain folder not found: $dir" }
}
New-Item -ItemType Directory -Force -Path $DistDir, $LogDir, $GradleHome | Out-Null

$env:JAVA_HOME         = $JdkDir
$env:ANDROID_HOME      = $SdkDir
$env:ANDROID_SDK_ROOT  = $SdkDir
$env:GRADLE_USER_HOME  = $GradleHome
$env:Path              = "$JdkDir\bin;$SdkDir\platform-tools;$env:Path"

$gradleBat = Join-Path $ProjectDir 'gradlew.bat'
if (-not (Test-Path $gradleBat)) { $gradleBat = Join-Path $GradleDir 'bin\gradle.bat' }

$logFile = Join-Path $LogDir ("build-{0}.log" -f ($Task -replace '[^A-Za-z0-9]', '-'))
Write-Host "Project : $ProjectDir"
Write-Host "Task    : $Task"
Write-Host "JDK     : $env:JAVA_HOME"
Write-Host "SDK     : $env:ANDROID_SDK_ROOT"
Write-Host "Log     : $logFile"

& $gradleBat -p $ProjectDir --no-daemon --console=plain $Task *> $logFile
$code = $LASTEXITCODE
if ($code -ne 0) {
    Write-Host "Gradle failed with exit code $code. Last lines of the log:" -ForegroundColor Red
    Get-Content $logFile -Tail 60
    exit $code
}
Write-Host "Gradle build succeeded." -ForegroundColor Green

$buildTools = Join-Path $SdkDir 'build-tools\34.0.0'
$apksigner  = Join-Path $buildTools 'apksigner.bat'
$aapt2      = Join-Path $buildTools 'aapt2.exe'

if ($Task -eq 'bundleRelease') {
    $aab = Join-Path $ProjectDir 'app\build\outputs\bundle\release\app-release.aab'
    if (-not (Test-Path $aab)) { throw "AAB not found: $aab" }
    $outAab = Join-Path $DistDir 'setup.aab'
    if (-not $NoCopy) {
        Copy-Item -Force $aab $outAab
        Write-Host "AAB copied to: $outAab" -ForegroundColor Green
    }
    $verifyAab = if (Test-Path $outAab) { $outAab } else { $aab }
    $jarsigner = Join-Path $JdkDir 'bin\jarsigner.exe'
    if (Test-Path $jarsigner) {
        # AABs are JAR-signed (v1) with the upload key; verify with jarsigner.
        # Collect the full output first: piping into Select-Object -First would cut jarsigner
        # short and produce a bogus non-zero exit code.
        $jsOut = & $jarsigner -verify -verbose -certs $verifyAab 2>&1
        $jsCode = $LASTEXITCODE
        $jsOut | Select-String -Pattern '^jar verified|CN=Talon' | Select-Object -First 5
        if ($jsCode -ne 0) {
            Write-Host "jarsigner verification failed with exit code $jsCode" -ForegroundColor Red
            exit $jsCode
        }
        Write-Host "AAB JAR signature verified (jarsigner)." -ForegroundColor Green
    }
} else {
    $apk = Join-Path $ProjectDir 'app\build\outputs\apk\release\app-release.apk'
    if (-not (Test-Path $apk)) {
        # Fallback for AGP versions that add a flavor/architecture suffix.
        $apk = Get-ChildItem (Join-Path $ProjectDir 'app\build\outputs\apk\release') -Filter '*.apk' |
            Sort-Object LastWriteTime -Descending | Select-Object -First 1 -ExpandProperty FullName
    }
    if (-not $apk -or -not (Test-Path $apk)) { throw "Release APK not found under app\build\outputs\apk\release" }

    $outApk = Join-Path $DistDir 'setup.apk'
    if (-not $NoCopy) {
        Copy-Item -Force $apk $outApk
        Write-Host "APK copied to : $outApk" -ForegroundColor Green
    }
    if (Test-Path $apksigner) {
        & $apksigner verify --verbose --print-certs $outApk
        if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    }
    if (Test-Path $aapt2) {
        & $aapt2 dump badging $outApk | Select-String -Pattern '^(package|sdkVersion|targetSdkVersion|uses-permission|launchable-activity|application-label)'
    }
}
