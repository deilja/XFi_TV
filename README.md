# XFi TV

Standalone Android TV application for Android 11+ devices, targeting ARM64.

## Development status

- [x] Kotlin Android application scaffold.
- [x] Android TV launcher entry and remote-friendly controls.
- [x] Multi-screen TV dashboard with DPAD focus states, diagnostics, profiles, settings, and project information.
- [x] Live diagnostics for Android version, device ABI, and existing VPN permission state.
- [x] ARM64 ABI filter.
- [x] Java/Kotlin JVM target aligned to 17.
- [x] Local build scripts for Windows and Linux.
- [x] Android TUN / zapret2 integration plan.
- [ ] VPNService permission and lifecycle.

## TV interface

The current interface includes a home dashboard, component status, diagnostics, planned profiles, settings, and project information. Diagnostics read the Android version, supported ABI and VPN permission state directly from the device; they do not start a VPN session or modify network traffic. Navigation is designed for a TV remote (DPAD/Back). Status labels intentionally distinguish implemented UI from network components that are not yet available. No start/bypass control is shown until a complete packet path exists.
- [ ] Userspace TUN packet transport.
- [ ] TUN-compatible DPI engine adapter.
- [ ] Protocol-specific strategy profiles and physical-device tests.

**Important:** this repository does not yet contain a working DPI bypass. The VPN service is intentionally a placeholder and does not create a TUN interface or alter traffic.

## Build locally

GitHub Actions is not used by this project.

Recommended: open the project in Android Studio, install Android SDK Platform 35 and build using **Build → Build APK(s)**.

Command-line build requirements:
- JDK 17
- Android SDK Platform 35 and Build Tools
- Gradle 8.9 (the Windows script downloads it locally when absent)

Set `ANDROID_SDK_ROOT`, then run:

Windows PowerShell:
```powershell
.\build-local.ps1
```

Linux:
```bash
chmod +x ./build-local.sh
./build-local.sh
```

Debug APK:
`app/build/outputs/apk/debug/app-debug.apk`

More details: [docs/LOCAL_BUILD.md](docs/LOCAL_BUILD.md).

## Architecture

See [docs/ANDROID_ENGINE_PLAN.md](docs/ANDROID_ENGINE_PLAN.md) for the non-root Android design and implementation milestones.

NFQUEUE cannot be assumed available to an ordinary Android application. A TUN-to-socket transport is not equivalent to NFQUEUE packet injection and does not by itself implement zapret2 desynchronization. See the feasibility analysis in `docs/ANDROID_ENGINE_PLAN.md`.
