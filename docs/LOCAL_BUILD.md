# Local build — no GitHub Actions

GitHub Actions is not part of the build process for this project.

## Recommended: Android Studio (Windows / Linux)

1. Install Android Studio.
2. Install JDK 17 (Android Studio's bundled JBR is also suitable for IDE builds).
3. In SDK Manager install Android SDK Platform 35 and Android SDK Build-Tools.
4. Open the repository folder in Android Studio.
5. Wait for Gradle Sync.
6. Select **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

The debug APK is written to:

`app/build/outputs/apk/debug/app-debug.apk`

## Command-line build

Required:
- JDK 17
- Android SDK with platform 35 and build tools
- Gradle 8.9, or a Gradle Wrapper generated for Gradle 8.9 (the Windows script downloads Gradle 8.9 automatically if no wrapper or system Gradle is found)

Set `ANDROID_SDK_ROOT` to the SDK directory.

Windows PowerShell:

```powershell
.\build-local.ps1
```

Linux:

```bash
chmod +x ./build-local.sh
./build-local.sh
```

The Windows script checks for a project wrapper, then a system Gradle installation. If neither exists, it downloads and extracts Gradle 8.9 into `.gradle-bootstrap` inside the project. This cache is ignored by Git. Android SDK Platform 35 and JDK 17+ must already be installed.

## Current limitation

This only builds the current Android TV shell. It does not mean the TUN transport or DPI engine is implemented. Do not install it as a working DPI bypass.
