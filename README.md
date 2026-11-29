# XFi TV

Android TV application scaffold for Android 11+ / ARM64.

## Current state
- TV launcher entry point and remote-friendly UI.
- ARM64 ABI filter.
- Android VPN service integration point.
- GitHub Actions debug APK workflow.

**Not yet implemented:** packet forwarding, nfqws2/zapret2 integration, DPI strategies, service-specific routing and automatic strategy selection. The VPN service intentionally does not create a TUN interface until a tested packet processor is available. This prevents silently breaking the TV's network connection.

## Build
Requires JDK 17 and Gradle 8.9:
```bash
gradle assembleDebug
```
APK: `app/build/outputs/apk/debug/app-debug.apk`

## Next engineering tasks
1. Select and pin the exact zapret2/zapret-next upstream revision and verify its license.
2. Port/build a compatible Android ARM64 packet engine (NFQUEUE cannot be assumed available without root).
3. Implement TUN packet forwarding, DNS handling, IPv4/IPv6 and UDP/QUIC.
4. Add per-app routing and tested DPI profiles.
5. Test on physical Android TV hardware before enabling service controls.
