#!/usr/bin/env bash
set -euo pipefail

echo "=== XFi TV local Android build ==="
command -v java >/dev/null || { echo "JDK 17 required"; exit 1; }
java -version

SDK="${ANDROID_SDK_ROOT:-${ANDROID_HOME:-}}"
[[ -n "$SDK" && -d "$SDK" ]] || { echo "Set ANDROID_SDK_ROOT to Android SDK"; exit 1; }

if [[ -x ./gradlew ]]; then
  ./gradlew --no-daemon assembleDebug
elif command -v gradle >/dev/null; then
  gradle --no-daemon assembleDebug
else
  echo "Gradle not found. Open project in Android Studio or install Gradle."
  exit 1
fi

APK="app/build/outputs/apk/debug/app-debug.apk"
[[ -f "$APK" ]] || { echo "APK not found: $APK"; exit 1; }
echo "BUILD SUCCESS: $APK"
