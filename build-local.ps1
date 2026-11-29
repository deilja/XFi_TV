$ErrorActionPreference = "Stop"

$GradleVersion = "8.9"
$BootstrapRoot = Join-Path $PSScriptRoot ".gradle-bootstrap"
$GradleHome = Join-Path $BootstrapRoot "gradle-$GradleVersion"
$GradleZip = Join-Path $BootstrapRoot "gradle-$GradleVersion-bin.zip"

Write-Host "=== XFi TV: локальная сборка APK ===" -ForegroundColor Cyan

$java = Get-Command java -ErrorAction SilentlyContinue
if (-not $java) {
    throw "Java не найдена. Установите JDK 17 и добавьте JAVA_HOME/bin в PATH."
}
$javaVersion = (& java -version 2>&1 | Out-String)
Write-Host $javaVersion
if ($javaVersion -notmatch 'version "?(17|18|19|20|21|22|23|24|25)') {
    throw "Для Android Gradle Plugin 8.7.3 требуется JDK 17 или новее."
}

$sdk = $env:ANDROID_SDK_ROOT
if (-not $sdk) { $sdk = $env:ANDROID_HOME }
if (-not $sdk -or -not (Test-Path $sdk)) {
    throw "Android SDK не найден. Установите Android Studio и Android SDK Platform 35, затем задайте ANDROID_SDK_ROOT."
}

$env:ANDROID_SDK_ROOT = $sdk
$env:ANDROID_HOME = $sdk

if (Test-Path (Join-Path $PSScriptRoot "gradlew.bat")) {
    $GradleCommand = Join-Path $PSScriptRoot "gradlew.bat"
    & $GradleCommand --no-daemon testDebugUnitTest assembleDebug
} else {
    $systemGradle = Get-Command gradle -ErrorAction SilentlyContinue
    if ($systemGradle) {
        & $systemGradle.Source --no-daemon testDebugUnitTest assembleDebug
    } else {
        $gradleBat = Join-Path $GradleHome "bin/gradle.bat"
        if (-not (Test-Path $gradleBat)) {
            New-Item -ItemType Directory -Force -Path $BootstrapRoot | Out-Null
            if (-not (Test-Path $GradleZip)) {
                Write-Host "Загружаю Gradle $GradleVersion..." -ForegroundColor Yellow
                [Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12
                Invoke-WebRequest -Uri "https://services.gradle.org/distributions/gradle-$GradleVersion-bin.zip" -OutFile $GradleZip
            }
            Write-Host "Распаковываю Gradle..." -ForegroundColor Yellow
            Expand-Archive -LiteralPath $GradleZip -DestinationPath $BootstrapRoot -Force
        }
        if (-not (Test-Path $gradleBat)) {
            throw "Не удалось подготовить Gradle $GradleVersion."
        }
        & $gradleBat --no-daemon testDebugUnitTest assembleDebug
    }
}

if ($LASTEXITCODE -ne 0) {
    throw "Сборка Gradle завершилась с ошибкой (код $LASTEXITCODE)."
}

$apk = Join-Path $PSScriptRoot "app/build/outputs/apk/debug/app-debug.apk"
if (Test-Path $apk) {
    Write-Host "СБОРКА УСПЕШНА: $apk" -ForegroundColor Green
    Get-Item $apk | Select-Object FullName, Length, LastWriteTime
} else {
    throw "Команда завершилась, но APK не найден: $apk"
}
