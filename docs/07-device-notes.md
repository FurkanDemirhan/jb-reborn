# 07 — Target device notes: Samsung Galaxy S III mini Value Edition (GT-I8200)

> **Deferred to Phase 7.** Nothing here affects the ROM tree until ROM v1 is done.
> Facts below come from public spec sites (GSMArena, Wikipedia, Geekbench entries) and **disagree in places**;
> they must be re-verified on the physical device (`/proc/cpuinfo`, `getprop`, `dmesg`, stock firmware dump).

## Known / reported

| Item | Value | Confidence |
|------|-------|-----------|
| Model | GT-I8200 (S3 mini VE) | high |
| CPU | dual-core ARM Cortex-A9, ~1.2 GHz (ARMv7-A, 32-bit) | high |
| SoC | **Marvell** (user-confirmed 2026-12-02); exact part PXA986 vs PXA988 per Wikipedia/Geekbench; the one Broadcom BCM21664 claim is an outlier | high (family) / medium (exact part) |
| GPU | Vivante GC1000 | medium |
| RAM / storage | 1 GB / 8 GB + microSD | high |
| Stock OS | Android 4.2.2 | high |
| Community state | a 4.4.4 port exists but is broken (per user) | user-reported |

The ARMv7 Cortex-A9 target is consistent with this project: 32-bit ARM, 4.2.2-era kernel (likely 3.4.x), so a 4.2.2 userspace is a natural fit.

## Why it is hard

Marvell SoCs are among the least documented: closed GPU driver (Vivante), closed RIL/telephony and multimedia
(Marvell/Samsung blobs), Samsung kernel tree with vendor modules. Anything newer than the stock userspace
must keep the **vendor blobs ABI-compatible** with the framework (the usual reason these devices stop at one Android version).
That is another reason **4.2.2 + backports** is the right base: the vendor blobs were built for it.

**Tension with the ART/API-29 direction (D-006):** newer runtimes assume newer kernel features and a newer
bionic/libstdc++ than these blobs were built against. Spike A2 inventories the kernel's features (from Samsung's source)
and spike A4 designs ABI-compat shims so the blobs keep working (risk R11).

## Phase-7 preflight checklist (do later, in this order)

1. Identify exact hardware (read `/proc/cpuinfo`, `getprop ro.board.platform ro.product.board`, `dmesg`).
2. Collect: stock firmware (Odin/ODIN tar), `proprietary-files` extraction (adb pull `/system/lib`, `/system/vendor`, `/system/etc`).
3. Kernel source from Samsung Open Source Release Center for GT-I8200; check that it builds with a matching GCC.
4. Partition layout (`/proc/partitions`, PIT), bootloader/unlock situation (Samsung download mode; Knox flag state is irrelevant on this generation but verify).
5. Existing community trees (XDA, GitHub: device/vendor/kernel for the `PXA986` family) → read, don't copy blindly.
6. Define the minimal `device/samsung/<codename>` skeleton: BoardConfig, init rc, fstab, HAL shims (GPS/camera/RIL/audio/sensors/lights).
7. Recovery (CWM/TWRP-era) for flashing and backups.
8. **Safety**: always keep a full stock backup; know how to re-flash stock via Odin before any experiment.

## Interface with the ROM tree

- ROM tree uses generic `aosp_arm`/`generic` product until Phase 7.
- Kernel: the stock Samsung kernel stays the base; what newer userland needs is added as an ordered patch series in `patches/kernel/` (D-015).
- Device work lives only in `device/<vendor>/<codename>`, `vendor/<vendor>/<codename>`, `kernel/…` — never mixed into framework patches.
- Footprint budgets (system partition size!) must be re-checked against the real partition sizes in Phase 7.
