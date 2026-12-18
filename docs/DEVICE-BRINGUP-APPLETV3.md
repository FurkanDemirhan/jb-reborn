# Device bring-up: Apple TV 3rd generation Rev A (A1469 / AppleTV3,2 / J33iAP)

Started 2026-12-17 by the device-porting orchestrator (`gemini`, user decision D-020).
Read together with `docs/DEVICE-RESEARCH-APPLETV3.md` (initial web research), `docs/PORTING.md`, `docs/DEVICE-RISK-AUDIT.md`, `docs/HANDOFF.md`, and `docs/SHARED-NOTES.md`.

> **Status (2026-12-17 14:01 — ON HIATUS per owner request):**
> - **M0 done:** Project Cascadia (`rzxvx/Project-Cascadia`, GPL-2.0, commit `c277add`) cloned into `artifacts/cascadia/` (git-ignored). `pyusb` 1.3.1 installed into `artifacts/cascadia/build/pylib` (`libusb` 1.0.30 present via Homebrew; `appleusb.py mode` exits 0). `AppleTV3,2_8.4.2_12H606_Restore.ipsw` (876 MB) and `AppleTV3,2_8.4.3_12H1006_Restore.ipsw` (876 MB, signed) downloaded into `artifacts/appletv3/ipsw/`. `12H606` `iBSS`, `iBEC`, and `DeviceTree.j33iap.img3` decrypted and parsed cleanly (`0` leftover bytes).
> - **M1 hardware verified, BLOCKED at pwned DFU:** Built custom 9.3 KB Android IR blaster APK (`artifacts/appletv3/tools/atv3-ir-dfu/Atv3IrDfu.apk`, Apple `NECext` `0xEE 0x87`, Set A `0x61 66` Menu+Down + `0x19 66` Menu+Play) for the owner's Redmi Note 8. Verified on real hardware via `appleusb.py query`: **`CPID: 0x8947`, `BDID: 0x00`, `SRTG: iBoot-1458.2`, `MODE: DFU`** (confirms AppleTV3,2 / J33iAP / S5L8947). However, all `0x8947` pwned-DFU attempts failed on the host (looped/reset to Recovery or stayed unpwned DFU), and the box is currently unable to exit DFU mode without a stock restore. **Nothing was ever written to NAND/NOR/NVRAM.**
> - **M2 built & offline-verified (not yet booted on hardware):**
>   - Added `j33i` board profile to `artifacts/cascadia/` (`dts/j33iap.dts`, `config/j33iap.config`, single-core `S5L8947` patches in `apple.c` + `irq-apple-aic1.c`, `BOARD_J33I` in `linux_boot.c`).
>   - Built & disassembly-verified `12H606` tethered bootchain (`tools/j33i-build-bootchain.py` → `build/j33i/firmware/{iBSS.patched,iBEC.patched.autogo.dfu,iBEC.patched.autogo.plain.dfu}`): EP4 hook `0x213a8` → `.text` cave `0x9ff40920`, `CACHE_FLUSH 0x9ff1eeac`, `DONE_FLAG 0x9ff45a30`, `USB_CONTINUE 0x9ff1e368`.
>   - Cross-compiled Linux `v6.12.0` + Alpine armhf initramfs in `cascadia-build` Docker (`./cascadia j33i build`, exit `0`, 13m36s): `zImage` = `28,475,904` B, `dtb/j33iap.dtb` = `0xf7a` B, `output/staging-bundle.bin` = `28,519,936` B (`DTB_PHYS 0x81b30200`, `irq_rearm pre_spawn umt_go aic1q34 irq_try` stamps verified; `# CONFIG_SMP is not set`; NAND drivers disabled; `CONFIG_ANDROID_BINDER_IPC=y`, `CONFIG_CGROUPS=y`, `CONFIG_FUSE_FS=y`, `CONFIG_ZRAM=y`, `CONFIG_USB_CONFIGFS_F_FS=y`).
> - **When resuming:** First recover normal tvOS (Finder/iTunes Option+Restore with signed `artifacts/appletv3/ipsw/AppleTV3,2_8.4.3_12H1006_Restore.ipsw` if still stuck in DFU), then use a Linux x86_64 host or `--kdfu` (Blackb0x) for M1, and run `./cascadia j33i flash` for M2.

---

## 1. Hardware facts (verified from `12H606` `DeviceTree.j33iap.img3` vs assumed)

| Item | Value | Status / Verification |
|---|---|---|
| Model / Board / Identifier | **A1469**, `J33iAP`, `AppleTV3,2` | **Verified** in `DeviceTree.j33iap.img3` (`compatible = J33iAP,AppleTV3,2,AppleARM`); confirm on physical box in M1 |
| SoC | **Apple A5 S5L8947** (`CPID: 0x8947`, `SRTG:[iBoot-1458.2]`), **single Cortex-A9 core** (`cpus/cpu0`, `reg=<0x0>`, `irq=<0xc0 0x87 0xc1>`, no `cpu1`) | **Verified** in `DeviceTree.j33iap.img3`, `ipsw.me` API (`cpid=35143`), and `gaster.c` L549–555 |
| RAM | 512 MB LPDDR2 at `0x80000000` (static ADT `/memory` is zeroed, filled by iBoot at runtime) | Assumed (high confidence; verify on live boot in M2) |
| SoC I/O bus (`arm-io`) | `ranges = <0x0 0x30000000 0x10000000>` (`compat = arm-io,s5l8940x`) | **Verified** in ADT — identical to `p105ap` (`S5L8942X`) |
| Interrupt controller (AIC) | `aic@f200000` (`0x3f200000`, `0x10000`), `compat = aic,1` | **Verified** in ADT — identical to `p105ap` |
| Timer / Watchdog | `wdt@f103020` (`0x3f103020`, `0x10`), IRQ `4` (`wdt,s5l8940x`) | **Verified** in ADT — identical to `p105ap` |
| L2 Cache (PL310) | `pl310@e000000` (`0x3e000000`) + CIF `0x3fd00000` (`0x2000`) | **Verified** in ADT — identical to `p105ap` |
| PMGR | `pmgr@f100000` (`0x3f100000`, `0x7000`); `USB-OTG0`=`0x3f101084`, `USB-USB20_0`=`0x3f101088`, `USB-OHCI0_0`=`0x3f101090`, `USB-REG0`=`0x3f101098`, `ETHERNET`=`0x3f101144`, `HDMI`=`0x3f101148` | **Verified** via `adt-pmgr-map.py` on `DeviceTree.j33iap.img3.dec` — USB gates match `phy-apple-s5l-usb.c` |
| USB Complex | `otgphyctrl0` `0x36000000`, `usb0-complex` `0x3f108000`, `usb0-device` (DWC2) `0x36100000` IRQ 11, `usb0-ehci` `0x36400000` IRQ 12, `usb0-ohci0` `0x36500000` IRQ 13 | **Verified** in ADT — identical to `p105ap` |
| **Ethernet (CORRECTION vs web research)** | **Integrated SoC MAC** `arm-io/ethernet` (`compat = ethernet,s5l8947x,ethernet,s5l8920x`, `reg = 0x3b000000 0x10000`, IRQ `0x1b`=27, clk `0x6d` / PMGR `0x3f101144`) + **SMSC LAN8742 PHY** (`ethphy0`, `compat = ethphy,smsc8742`, IRQ `0x6b`) | **Verified** in ADT! *(Web research assumed LAN9730 over USB, which was AppleTV3,1 A1427; A1469 has an on-SoC MAC + LAN8742 PHY)* |
| Wi-Fi | `usb0-complex/usb0-ehci/wlan` (HSIC over EHCI, IRQ `0x80`), BCM4334 combo | **Verified** HSIC bus in ADT (same path as `p105ap`); verify exact chip/NVRAM from rootfs DMG |
| Bluetooth | `uart2/bluetooth` (`0x32700000`, IRQ `0x17`=23, `compat = bluetooth,n88`) | **Verified** in ADT (`uart2`, vs `uart1` on `p105ap`) |
| Serial / IR MCU | `uart3/console` (`0x32800000`, IRQ 24); `uart0/mcu-bsl0` (`0x32500000`), `uart1/mcu-comm0` (`0x32600000`), `mcu0` (`mcu-nmi`, IRQ 2) | **Verified** in ADT — IR/front-panel LED is handled by an external MCU on UART0/1 |
| Display / HDMI | `rgbout` (`0x3a200000`/`0x39600000`), `hdmi` (`0x39700000`..`0x39780000`, `compat = hdmi,s5l8947x`), DDC/EDID on `i2c2` (`0x33400000`, addr `0x50`) | **Verified** in ADT; iBoot framebuffer physical address/geometry to be confirmed at runtime (`simplefb` for M2) |
| GPU | `sgx` (`0x35100000` + `0x3f10b000`, IRQ `0x31`, `compat = gpu,s5l8940x`) | **Verified** in ADT — same register block as `p105ap` (M6 stretch) |
| PMU | `i2c0/pmu` (`0x33200000`, addr `0x74`, `compat = pmu,d1815`, IRQ `0x6d`) | **Verified** in ADT (Dialog D1815) |
| Storage | `flash-controller0` (`0x31200000`..`0x31380000`, `disk` = `nand`) | **Verified** in ADT — **NEVER WRITE** (tethered RAM/NFS only) |

---

## 2. Pwned DFU Route Evaluation (M1)

| Route | Extra Hardware | Apple Silicon macOS | Verdict |
|---|---|---|---|
| **(a) `gaster` checkm8 (`0x7ff/gaster`)** | **None** (micro-USB cable only) | **Native `arm64` binary built** (`artifacts/appletv3/tools/gaster/gaster`, macOS IOKit, zero deps); `gaster.c` L549–555 explicitly supports `CPID: 0x8947` (`SRTG:[iBoot-1458.2]`) + `aes_crypto_cmd = 0x7061` | **PRIMARY ROUTE — cheapest & cleanest.** Note: use a USB-A-to-micro-USB cable via a USB-C-to-A adapter/hub if direct USB-C causes DFU enumeration quirks. |
| **(b) kDFU (`kloader` via Blackb0x jailbreak)** | None | Needs tvOS jailbroken first | **Fallback** if `gaster` USB timing ever flakes on Apple Silicon. |
| **(c) Pico / Arduino (`checkm8-a5`)** | Pi Pico or Arduino + USB Host Shield | Only needed for `S5L8940`/`S5L8942` (A1427 / iPad mini 1) | **Not needed** for A1469 (`S5L8947`). |

### DFU Entry Procedure (Apple TV 3 A1469)
1. Plug the **power cord** into the Apple TV 3 and connect the **micro-USB** port to the Mac (use a USB-A adapter/hub if needed).
2. With the Apple Remote pointed at the box: hold **Menu + Down** (~6 s) until the white LED flashes rapidly, release, then immediately hold **Menu + Play/Pause** (~6–7 s) until the Mac detects Apple DFU (`VID 0x05ac`, `PID 0x1227`). *(Alternative if LED doesn't enter DFU: hold **Menu + Play/Pause** directly for ~7 s.)*
3. Verify on Mac: `python3 artifacts/cascadia/lib/appleusb.py query` (expect `MODE: DFU`, `CPID: 0x8947`, `SRTG: [iBoot-1458.2]`).
4. Run pwned DFU: `./artifacts/appletv3/tools/gaster/gaster pwn` (writes nothing to NAND; unplugging power restores normal tvOS).

---

## 3. Boot Chain Analysis (M2 Prep)

- **IPSW pinned for tethered bootchain:** `AppleTV3,2_8.4.2_12H606_Restore.ipsw` (876 MB, Apple CDN `secure-appldnld.apple.com`, still signed; full public keys in `Legacy-iOS-Kit-Keys`). Also downloaded `12H1006` (8.4.7 / 7.9, 876 MB, latest signed).
- **Verified `12H606` bootloader layout:**
  - `iBSS.j33i.RELEASE.dfu.dec`: `73,728` B (`0x12000`), magic `0e0000ea`, base `0x34000000`, version `iBoot-2261.30.37`.
  - `iBEC.j33i.RELEASE.dfu.dec`: `270,336` B (`0x42000`), magic `0e0000ea`, base `0x9ff00000`, version `iBoot-2261.30.37` (exact same `iBoot-2261` family as Cascadia's `p105ap`/`k93ap`!).
  - `iBEC` section table (`0x314`): `image_end=0x9ff41740`, `text_end=0x9ff40910`, `data_start=0x9ff41000`, `bss_start=0x9ff41740`, `bss_end=0x9ff503a8` -> **1,776-byte `.text` alignment code cave (`0x40910..0x41000`)** preserved across startup relocation & BSS clear!
  - Recovery EP4 bulk completion hook signature (`1a480121017005f10800bde8b040`) located at **`HOOK_OFF = 0x213a8`**.
- **Required Cascadia A5 platform adjustments for `j33iap` (S5L8947 single-core):**
  1. `arch/arm/mach-apple/apple.c`: add `"apple,s5l8947x"` to `apple_s5l_dt_compat[]`; guard `cpu < 2` AIC loops for 1-core; parameterize `P105_FB_PHYS`/`P105_FB_STRIDE` for HDMI framebuffer.
  2. `drivers/irqchip/irq-apple-aic1.c`: guard `AIC1_NR_CPUS` loops when `apple,main-cpus = <1>`.
  3. `dts/j33iap.dts` + `config/j33iap.config`: single-core (`# CONFIG_SMP is not set` or `CONFIG_NR_CPUS=1`), `uart3` console, `uart2` BT, `usb0-ehci` HSIC Wi-Fi, `arm-io/ethernet` + LAN8742 PHY, HDMI `simplefb`.

---

## 4. Android 4.2.2 + ART 5.1 on Linux 6.12 Audit (M4 Prep — Source-Verified)

Audited directly against `aosp-4.2.2/` and `aosp-art/` (2026-12-17):

| Subsystem | JB-Reborn Requirement (Verified) | Linux 6.12 Status | Cheapest Fix & Owner |
|---|---|---|---|
| **Binder** | `BINDER_CURRENT_PROTOCOL_VERSION = 7`, 32-bit structs (`ProcessState.cpp:319` fatally aborts if `!= 7`; `servicemanager/binder.{h,c}`) | **ABI mismatch (Boot blocker):** `CONFIG_ANDROID_BINDER_IPC_32BIT` removed in 4.18; 6.12 only speaks **protocol v8** (64-bit `binder_uintptr_t`/`binder_size_t`) | **Userspace (request to Claude):** upgrade `binder.h`, `libbinder`, and `servicemanager` to protocol v8 (AOSP 5.0 32-bit ARM v8 layout). Keeps 6.12 binder 100% stock. |
| **Ashmem** | `system/core/libcutils/ashmem-dev.c` only caller of `/dev/ashmem` (`SET_NAME/SIZE`, `GET_SIZE`, `SET_PROT_MASK`, `PIN/UNPIN`) | **Removed in 5.18** | **Userspace (request to Claude, ~80 LOC):** reimplement `ashmem-dev.c` on `memfd_create` + `F_SEAL_FUTURE_WRITE` (or fallback: port 5.17 `ashmem.c` ~850 LOC in kernel). |
| **Logger** | `liblog/logd_write.c`, `logcat`, `adbd` use `/dev/log/{main,radio,events,system}` | **Removed in 3.19** | **Kernel (us, ~650 LOC):** port self-contained `logger.c` misc driver to 6.12 (`write_iter` + `ktime_get_real_ts64`). |
| **Alarm** | `com_android_server_AlarmManagerService.cpp` uses `/dev/alarm` ioctls | **Removed in 4.4** | **Userspace (request to Claude, ~150 LOC):** switch JNI to `timerfd_create(CLOCK_*_ALARM)` + `epoll` (or fallback: ~200 LOC `/dev/alarm` kernel misc driver). |
| **Wakelocks / Cgroups / init / FUSE / zram / KSM / FunctionFS / fbdev** | `/sys/power/wake_lock`, cgroup v1 `cpu`+`cpuacct`, `init` mounts `tmpfs` on `/dev` (`DEVTMPFS_MOUNT=n`), `/dev/fuse`, `zram0`, `ksm`, FunctionFS `/dev/usb-ffs/adb/ep0`, `/dev/graphics/fb0` | **All in mainline 6.12** (`lowmemorykiller` removed in 4.12, non-fatal; OOM killer respects `oom_adj`) | **Kernel config only (us):** `CONFIG_ANDROID_BINDER_IPC=y`, `CONFIG_PM_WAKELOCKS=y`, `CONFIG_PM_AUTOSLEEP=y`, `CONFIG_CGROUPS=y`, `CONFIG_CGROUP_CPUACCT=y`, `CONFIG_CGROUP_SCHED=y`, `CONFIG_RT_GROUP_SCHED=y`, `CONFIG_DEVTMPFS_MOUNT=n`, `CONFIG_FUSE_FS=y`, `CONFIG_ZRAM=y`, `CONFIG_KSM=y`, `CONFIG_USB_CONFIGFS_F_FS=y`, `CONFIG_FB=y`. |

---

## 5. Sources & Downloaded Local Artifacts (all git-ignored under `artifacts/`)
- `artifacts/cascadia/`: `https://github.com/rzxvx/Project-Cascadia` (GPL-2.0, commit `c277add`, shallow clone)
- `artifacts/appletv3/tools/gaster/`: `https://github.com/0x7ff/gaster` (native `arm64` build)
- `artifacts/appletv3/tools/Legacy-iOS-Kit-Keys/`: `https://github.com/LukeZGD/Legacy-iOS-Kit-Keys` (public firmware keys)
- `artifacts/appletv3/ipsw/AppleTV3,2_8.4.2_12H606_Restore.ipsw`: Apple CDN (`876 MB`, signed)
- `artifacts/appletv3/ipsw/AppleTV3,2_8.4.3_12H1006_Restore.ipsw`: Apple CDN (`876 MB`, signed)
- `artifacts/appletv3/fw-12H606/`: decrypted `iBSS`, `iBEC`, `DeviceTree.j33iap.img3` + `adt-dump.txt` + `pmgr-map.txt` (local only, never committed/published)
