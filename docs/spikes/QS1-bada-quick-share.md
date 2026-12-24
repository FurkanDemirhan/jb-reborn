# QS1 — Bada (Quick Share / Nearby Share client) as a project source (2026-12-06, from the Discord tip)

**Source:** https://github.com/kyujin-cho/Bada (GPL-3.0, Kotlin, 487 `.kt` files, 19 MB). Cloned (depth 1, commit `f03ad91`, 2026-12-01) to `ref/bada/src` (`ref/` is not in git; re-clone with `git clone --depth 1 https://github.com/kyujin-cho/Bada.git ref/bada/src`).
Android app that speaks the Quick Share protocol **without Play Services** (send/receive files and folders to stock Quick Share, NearDrop, Quick Share for Windows; same-LAN Wi-Fi and Wi-Fi Direct; 4-digit PIN). Modules: `core-protocol`, `discovery-android`, `radio-helper`, `service-android`, `app`.

**Fit for JB-Reborn (assessment, nothing built yet):**
- `minSdk 24` / `targetSdk 36`, Kotlin + coroutines: needs ART (ladder R4b/R5) for Dalvik's LinearAlloc/method limits, plus our API spoofing (C86, default 27) and the C85/C92 compat classes. Realistic only after ART boots the framework; as a *bundled optional APK* (like F-Droid/Aurora in `vendor/jbr/apps`) it is the natural form, not a ROM source component.
- **Hardware limit:** the GT-I8200 exposes only `android.hardware.bluetooth` (no `bluetooth_le`; Marvell SD8787 is classic BT). Bada's discovery uses BLE advertising/scanning (`discovery-android/.../ble/BleAdvertiser.kt`) plus mDNS (`NsdManager`) and Wi-Fi Direct (`WifiP2pManager`). Without BLE the phone cannot be *found* by stock senders through BLE; LAN mDNS discovery and sending to peers that advertise over mDNS may still work. Needs a real test before promising anything.
- GPLv3: fine as a separately distributed app; if it ever becomes a ROM component the ROM image mixes it as an independent APK only (no linking into the framework).

**Plan:** (1) keep as reference + optional bundled app candidate (docs/04 backlog, not yet an AC row); (2) after ART R5: try the F-Droid/GitHub release APK on the phone (API spoof on) and see what works over LAN; (3) if useful, add to `vendor/jbr/apps` (opt-in package) with its licence and checksum in `apps.lock`.

## 2026-12-23: tried on the phone (r112)
- Release `v20261123.01` (`dev.bluehouse.bada-20261123.01.apk`, 11 MB, sha256 `3a924fb21a6aada4b1e9af2806e51380723902f090fe8e811a02ba1578617ac3`) installs, opens, shows its main screen and starts its receiver (64 MB RAM while open).
- "Always visible" could not publish the phone on Wi-Fi: `NsdServiceInfo.setAttribute(String, byte[])` was missing, and our service discovery dropped TXT records. Fixed in AC144 (r114), **not yet retested**.
- "Visible on scan" waits for a Bluetooth LE signal, which this chip cannot receive. Use "Always visible" and the same Wi-Fi.
- Still to test with a second device: receive, send, and whether a stock Quick Share sender finds the phone without BLE.
