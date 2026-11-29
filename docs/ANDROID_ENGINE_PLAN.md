# XFi TV — Android engine integration plan

Status: engineering investigation, not an operational DPI bypass.

## Target
- Android TV 11+, non-root, ARM64.
- Standalone application; no XFi VPN server dependency.
- Local processing only. No user traffic is sent to an external proxy by this design.
- TV remote navigation and an explicit, user-controlled start/stop lifecycle.

## Upstream investigation (2026-11-29)

Primary upstream: https://github.com/bol-van/zapret2

Findings from the upstream tree:
- The upstream project contains an nfq2/Makefile with an android build target and Android-specific compatibility sources under nfq2/andr/.
- That Android target is not evidence of no-root Android support. The same target still links Linux netfilter queue libraries (-lnetfilter_queue -lnfnetlink -lmnl). NFQUEUE interception requires kernel/netfilter integration and privileges that a regular third-party Android app cannot assume.
- The upstream architecture is packet-oriented: packet dissection, flow/connection tracking, payload recognition, profile matching, Lua processing and a final pass/modify/drop verdict. A VPNService TUN descriptor is a different packet ingress/egress contract.
- The repository metadata currently reports no detected GitHub license (license: null). Do not copy or redistribute upstream source/binaries into this repository until the exact license and redistribution terms are verified with the upstream project.

References:
- Upstream repository: https://github.com/bol-van/zapret2
- Upstream nfq2 Makefile: https://github.com/bol-van/zapret2/blob/master/nfq2/Makefile
- Android compatibility sources: https://github.com/bol-van/zapret2/tree/master/nfq2/andr
- Traffic processing description: https://github.com/bol-van/zapret2/blob/master/docs/manual.md

## Architecture decision

Do not try to run the Linux NFQUEUE backend from an ordinary Android app.

Use a staged adapter architecture:

1. VPNService/TUN lifecycle
   - Ask Android for VPN consent.
   - Establish a TUN interface only after the user presses Start.
   - Configure routes and DNS deliberately; preserve a reliable Stop/rollback path.
   - Exclude the app's own transport sockets with VpnService.protect() to avoid routing loops.
2. Packet transport
   - TUN packets must be forwarded through a tested userspace transport implementation.
   - A TUN descriptor alone is not a TCP/IP stack, proxy, or DPI engine.
   - Verify IPv4, IPv6, TCP, UDP, DNS, MTU, fragmentation and QUIC behavior.
3. DPI engine adapter
   - Define a narrow native interface for packet input, flow lifecycle, output packets and diagnostics.
   - Adapt the engine's packet ingress/egress rather than pretending TUN is NFQUEUE.
   - Preserve checksums, TCP sequence semantics and connection state. Do not enable packet modification until deterministic tests pass.
4. Strategy runtime
   - Keep strategy/profile data separate from executable code.
   - Validate every profile before activation; retain a known-good built-in profile and rollback.
5. Application state
   - UI reports only verified states: Idle, PermissionRequired, Starting, Running, Stopping, Error.
   - Running is allowed only after TUN, transport and engine all report healthy.
   - Fail open safely: stop VPN and restore ordinary connectivity on unrecoverable engine failure.

## Milestones and acceptance criteria

### M0 — buildable TV shell
- [x] Kotlin Android application scaffold.
- [x] Leanback launcher entry and remote-friendly controls.
- [x] ARM64 ABI target.
- [x] CI workflow to produce a debug APK.
- [ ] Verify CI result and install on a physical Android TV.

### M1 — safe VPN transport prototype
- [ ] Add VPN permission flow and explicit start/stop.
- [ ] Integrate a maintained userspace TUN-to-socket transport after license and compatibility review.
- [ ] Verify normal browsing with no packet modification.
- [ ] Verify no routing loop, DNS leak, IPv6 blackhole or connectivity loss after Stop.

### M2 — engine compatibility spike
- [ ] Confirm upstream license with maintainer.
- [ ] Pin an exact upstream commit.
- [ ] Build ARM64 native components with Android NDK.
- [ ] Identify and replace the NFQUEUE-specific backend with a TUN packet adapter.
- [ ] Run parser/flow unit tests against captured synthetic packet fixtures.

### M3 — controlled DPI strategy support
- [ ] Implement a narrowly scoped, opt-in strategy for supported TCP/TLS traffic.
- [ ] Add protocol-specific tests and packet-capture comparison.
- [ ] Treat QUIC/UDP as a separate milestone; do not silently claim coverage.
- [ ] Test YouTube, Discord and Telegram independently on real networks.

## Explicit non-goals for the first prototype
- No root requirement.
- No remote VPN/proxy server.
- No claim that all providers or DPI systems can be bypassed.
- No Protection enabled status before the full data path is proven.
- No disabling TLS verification or weakening Android network security.

## Current limitation
The present APK scaffold is only a TV UI shell. It does not establish a TUN interface, forward packets, invoke nfqws2, or bypass DPI.