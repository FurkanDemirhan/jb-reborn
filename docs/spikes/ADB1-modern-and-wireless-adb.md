# Spike ADB1 — "modern ADB / scrcpy" and wireless ADB for 4.2.2 (2026-12-06)

User ask (via device agent, confirmed in chat 2026-12-06): modern ADB so `scrcpy` works; wireless ADB.

## What already works (no backport needed)
- A **modern host `adb`** talks to 4.2.2's adbd (protocol v1; secure-ADB RSA auth exists since 4.2.2). `push/pull/install/logcat/forward/shell` work; shell is the legacy (v1) protocol, which host adb falls back to.
- **adb over TCP** is in 4.2.2's adbd (`service.adb.tcp.port`, `adb tcpip`). What is missing is only a way to turn it on without a USB-side `adb tcpip`, and safety (see below).

## Tiers
| Tier | What | Size | Status |
|------|------|------|--------|
| 1 | Settings > JB-Reborn > Developer > "ADB over network": app sets `persist.sys.jbr_adb_tcp`; device init.rc maps it to `service.adb.tcp.port` + `restart jbr_adbd` (only AID_SHELL may set the service.* property, so the app cannot do it directly). | ~40 lines + 6 lines init.rc | **C78 staged** |
| 2 | **Secure ADB must be on first.** Eng builds have `ro.adb.secure=0` ⇒ a TCP adbd is an unauthenticated **root** shell for the whole Wi-Fi network (jbr_adbd runs as root). C78 therefore refuses to enable unless `ro.adb.secure=1`. Device task: ship `ro.adb.secure=1` (host key approval dialog on first connect). | build prop | device agent |
| 3 | **scrcpy.** Its on-device server needs API 21+ (SurfaceControl/DisplayManager hidden APIs, MediaCodec input surface = API 18, `adb reverse`). 4.2.2 has none of that; the upstream server cannot run. Options: (a) a small own mirror server: `SurfaceControl.screenshot` + MJPEG/raw over `adb forward`, viewed by a tiny host client (works today, 2-5 fps, no encoder needed); (b) backport MediaCodec surface input (libstagefright + OMX Marvell encoder: large, risky); (c) `adb reverse` in adbd (5.0 feature, ~400 lines of adb.c/services.c/sockets.c) only helps once (b) exists. | (a) ~1 day, (b)+(c) a week+ | needs user choice |
| 4 | "Wireless Debugging" with pairing codes / mDNS (Android 11): TLS + pairing server + mDNS service in adbd. Not worth it on 4.2.2: tier 1+2 gives the same "adb connect <ip>:5555" result with RSA approval. | very large | not planned |

## Decision requested
Tier 3: go with (a) (own mirror server, no encoder) now and leave (b)/(c) for later? Recommended: yes.
