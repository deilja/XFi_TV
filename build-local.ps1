$ErrorActionPreference = "Stop"

Write-Host "=== XFi TV local Android build ===" -ForegroundColor Cyan

if (-not (Get-Command java -ErrorAction SilentlyContinue)) {
    throw "Java not found. Install JDK 17 and set JAVA_HOME/PATH."
}
java -version

$sdk = $env:ANDROID_SDK_ROOT
if (-not $sdk) { $sdk = $env:ANDROID_HOME }
if (-not $sdk -or -not (Test-Path $sdk)) {
    throw "Android SDK not found. Install Android Studio / Android SDK and set ANDROID_SDK_ROOT."
}

if (Test-Path ".\gradlew.bat") {
    & ".\gradlew.bat" --no-daemon assembleDebug
} elseif (Get-Command gradle -ErrorAction SilentlyContinue) {
    gradle --no-daemon assembleDebug
} else {
    throw "Gradle not found. Open project in Android Studio once to generate/use Gradle Wrapper, or install Gradle."
}

$apk = ".\app\build\outputs\apk\debug\app-debug.apk"
if (Test-Path $apk) {
    Write-Host "BUILD SUCCESS: $((Resolve-Path $apk).Path)" -ForegroundColor Green
} else {
    throw "Build command finished but APK was not found at $apk"
}
