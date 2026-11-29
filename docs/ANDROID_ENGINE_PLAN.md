# XFi TV — Android engine integration plan

Status: engineering investigation and safety-gate implementation; not an operational DPI bypass.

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
- License correction (verified 2026-11-29): the upstream repository contains `docs/LICENSE.txt`, which grants the MIT License (copyright bol-van, 2016–2026). Reuse is possible provided the copyright and permission notice are retained. The GitHub repository metadata field may still be null because the license file is not at the repository root; that metadata is not the license text.

References:
- Upstream repository: https://github.com/bol-van/zapret2
- Upstream nfq2 Makefile: https://github.com/bol-van/zapret2/blob/master/nfq2/Makefile
- Android compatibility sources: https://github.com/bol-van/zapret2/tree/master/nfq2/andr
- License text: https://github.com/bol-van/zapret2/blob/master/docs/LICENSE.txt
- Traffic processing description: https://github.com/bol-van/zapret2/blob/master/docs/manual.md

## TUN transport feasibility review (2026-11-29)

Reviewed candidate: `Wendor/teapod-stream/core/tun2socks` (MIT; its own `core/tun2socks/LICENSE`). Its Go engine uses gVisor netstack to terminate TCP/UDP flows from a TUN descriptor and forward them to a SOCKS5 endpoint. Its `EngineHook` is a per-flow allow/deny validator, not a raw packet modification hook. This is useful as a transport reference, but it is not a local DPI bypass and requires a SOCKS5 endpoint. A remote SOCKS5 endpoint would violate this project's no-remote-proxy requirement; a local SOCKS5 endpoint still needs a separately implemented direct-connect engine and does not restore NFQUEUE-style packet injection.

Relevant source references:
- https://github.com/Wendor/teapod-stream/tree/master/core/tun2socks
- https://github.com/Wendor/teapod-stream/blob/master/core/tun2socks/engine.go
- https://github.com/Wendor/teapod-stream/blob/master/core/tun2socks/engine_hook.go
- https://github.com/Wendor/teapod-stream/blob/master/core/tun2socks/LICENSE
- Android VPN architecture: https://developer.android.com/develop/connectivity/vpn

### Critical no-root limitation

Android `VpnService` gives an app a virtual TUN interface. A userspace TCP/IP stack can terminate flows from that interface and create ordinary outbound sockets, but those sockets are transmitted by Android's kernel TCP/IP stack. This does not provide the same ability as NFQUEUE to inject arbitrary crafted TCP/IP packets onto the physical network. Therefore a direct port of zapret2's TCP desynchronization/fake-packet techniques cannot be assumed to work in a no-root TUN-to-socket design.

A limited no-root product may still implement explicitly scoped socket-level features (for example, controlled QUIC blocking to trigger TCP fallback where supported), but that is not equivalent to zapret2 and cannot promise DPI bypass. A faithful NFQUEUE-style implementation requires a privileged/root-capable environment or a different architecture that provides packet injection. Do not silently switch to a remote proxy to work around this limitation.

### Decision

- Keep the user's current target: Android TV, ARM64, no root, no external VPN/proxy server.
- Do not integrate a SOCKS-only tun2socks library as if it were the requested DPI engine.
- Continue with a small, measurable feasibility prototype and protocol tests before implementing VPN routing.
- If the required service cannot be achieved under these constraints, present the exact trade-off and request an explicit architecture choice rather than shipping a misleading toggle.

## Implemented safety gate

Added a platform-independent readiness model and lifecycle state machine:
- The app can enter `RUNNING` only from `PREPARING`.
- All five checks must pass: VPN consent, established TUN, healthy direct transport, validated strategy and a tested rollback path.
- Missing checks return explicit Russian diagnostic messages.
- Invalid state transitions are rejected without changing state.
- JUnit tests cover incomplete readiness, full readiness, direct-start rejection, stop/reset and error recovery.
- This is a safety/control layer only. It does not create TUN, forward packets, or change network traffic.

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
   - Use the tested lifecycle guard: Idle, Preparing, Running, Stopping, Error.
   - Running is allowed only after TUN, transport and engine all report healthy.
   - Fail open safely: stop VPN and restore ordinary connectivity on unrecoverable engine failure.

## Milestones and acceptance criteria

### M0 — buildable TV shell
- [x] Kotlin Android application scaffold.
- [x] Leanback launcher entry and remote-friendly controls.
- [x] ARM64 ABI target.
- [x] Local build scripts for Windows and Linux.
- [x] Android 11+ minimum SDK enforced.
- [ ] Add Gradle Wrapper / verify reproducible local build.
- [ ] Install on a physical Android TV.

### M1 — no-root feasibility prototype
- [x] Implement platform-independent readiness/lifecycle guard and unit tests.
- [ ] Run JUnit tests and verify reproducible Gradle build on Windows.
- [ ] Build a standalone packet/flow test harness for IPv4, IPv6, TCP, UDP, DNS and QUIC.
- [ ] Prototype a TUN-to-direct-socket path only if its licensing, Android ABI build and no-proxy behavior are verified.
- [ ] Measure whether any selected socket-level strategy changes the on-wire traffic as intended; do not infer success from API return values.
- [ ] Keep VPN routes disabled until a complete forwarding and rollback test passes.
- [ ] Verify no routing loop, DNS leak, IPv6 blackhole or connectivity loss after Stop.

### M2 — engine compatibility spike
- [x] Verify upstream zapret2 MIT license text.
- [ ] Pin an exact upstream commit and retain required notices.
- [ ] Build ARM64 native components with Android NDK.
- [ ] Prove whether the required packet operations can be represented safely through Android's no-root networking APIs.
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
The present APK scaffold is only a TV UI shell plus a unit-testable readiness guard. It does not establish a TUN interface, forward packets, invoke nfqws2, or bypass DPI.


## Packet inspection prototype (2026-11-29)

Added `PacketInspector`, a read-only Kotlin parser intended for deterministic synthetic packet fixtures and later TUN integration tests.

Current coverage:
- IPv4 base header and source/destination addresses.
- IPv4 TCP/UDP source and destination ports.
- IPv4 non-initial fragment detection (transport ports are intentionally not inferred).
- IPv6 fixed header and TCP/UDP ports when the next-header field directly identifies TCP/UDP.
- Explicit rejection of IPv6 extension-header chains until a dedicated bounded parser is implemented.
- Truncated and invalid header detection.

This is not a forwarding engine, packet rewriter, checksum implementation, capture facility or DPI bypass. It does not open sockets or change network traffic. IPv4 options are accounted for through IHL; IPv6 extension headers, jumbograms, reassembly and transport checksum validation remain out of scope. Do not feed untrusted arbitrary traffic into a future forwarding path based only on this initial parser.

JUnit fixtures cover IPv4/UDP, IPv6/TCP, IPv6 extension-header rejection, truncated IPv4 and non-initial IPv4 fragments. Run `testDebugUnitTest` before attempting an APK build.


## Bounded IPv6 and transport inspection (2026-11-29)

The read-only parser now walks IPv6 Hop-by-Hop Options, Routing, Destination Options, Fragment and Authentication headers. Traversal is bounded to eight headers and 256 extension bytes. Invalid/truncated lengths are rejected; non-initial fragments never expose transport ports. ESP and No Next Header are treated as opaque/non-transport payloads. Mobility and selected experimental extension types remain unsupported.

TCP parsing reports sequence number, acknowledgment number and flag bits, and validates the data offset. UDP parsing validates and reports its length. This remains metadata-only: no fragment reassembly, checksum validation, TCP option interpretation, DNS/QUIC decoding, packet rewriting or traffic forwarding. IPv6 jumbograms are unsupported.

Synthetic JUnit fixtures now cover IPv6 Hop-by-Hop to TCP, non-initial IPv6 fragments, malformed extension lengths, TCP metadata and invalid TCP data offset. Tests are authored but have not been executed in a real Android/Gradle environment.
