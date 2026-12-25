# Galaxy J7 2016 (SM-J710F family, `j7xelte`): port research

Status 2026-12-23: **research and an emulator load test (R1 passes).** Nothing flashed. The owner's phone is the Turkish single-SIM version (probably SM-J710FQ, not yet
confirmed), 2 GB RAM, with a custom ROM already installed, so the bootloader is unlocked.
Checked = read from the source or measured on the file. Everything else is marked (?).

## Hardware
Exynos 7870, 8x Cortex-A53, Mali-T830, 1280x720, launched with 6.0.1, last stock 8.1, 64-bit kernel with 32-bit userspace.

## Sources
| What | Where | Notes |
|---|---|---|
| Kernel | `Exynos7870-Revived-Beta/android_kernel_samsung_exynos7870`, branch `lineage-24.0` | 3.18.140, `exynos7870-j7xelte_defconfig`, `j7xelte_eur_open_00..04` device trees |
| Device trees | same organisation, `android_device_samsung_j7xelte` + `universal7870-common`, `lineage-19.1` | partition sizes, init, audio, power, open-source graphics HALs (`slsi-linaro_*`) |
| Drivers, new | same organisation, `android_vendor_samsung_j7xelte` + `universal7870-common` | Mali r28p0, 32-bit and 64-bit |
| Drivers, old (preferred) | `Valera1978/android_vendor_samsung_j7xelte`, `cm-14.1` | Android 7 files: Mali r15p0, gralloc, sensors, camera, RIL, all 32-bit |

Model list in `init_j7xelte.cpp` names J710F/FN/K/GN and others; **FQ is not named**: compare its device tree revision before using the kernel.
Samsung's driver files are proprietary: never publish them, extract or fetch at build time.

## What already fits
- 64-bit 3.18 kernel + binder 8 + 32-bit userspace: works on arm64 QEMU with 3.18.140 (`docs/QEMU-ARM64.md`). Set `TARGET_USES_64_BIT_BINDER := true`.
- j7xelte defconfig, checked: `COMPAT`, `ASHMEM`, `ANDROID_LOW_MEMORY_KILLER`, `PM_WAKELOCKS`, `XT_MATCH_QTAGUID`, `USB_G_ANDROID`, `ION` on; TIMA/RKP, KNOX, dm-verity off.
- Both Mali drivers have only `DT_GNU_HASH` and packed relocations. Stock 4.2.2 cannot load that; **our linker already can**.

## Mali driver against our libraries (symbol check, 2026-12-23)
| Driver | Undefined | Missing here | Missing without libc++/C++ runtime |
|---|---|---|---|
| r15p0 (cm-14.1) | 299 | 30 | `__fread_chk`, `__fwrite_chk`, `ppoll` (`hw_get_module` is in our `libhardware`, not sampled) |
| r28p0 (lineage-19.1) | 414 | 132 | 5 `AHardwareBuffer_*`, `__fread_chk`, `__fwrite_chk`, `__ppoll_chk`, `ppoll`, `feclearexcept`, `fetestexcept`, `isinf`, `posix_fallocate` |

Both need a `libc++.so` with the `std::__1` namespace, which the ROM does not ship. A symbol match says it can load, **not** that it draws: struct layouts
(`ANativeWindow`, gralloc handle, `libui`/`libbinder` classes used by r15p0) are unchecked. ART's TLS slots are unchecked too.

## Changes needed
1. `libc++.so` for the platform, three to eight small bionic functions.
2. Kernel: `CONFIG_MALI_R15P0` instead of `R29P0` for the old driver; enable `ANDROID_LOGGER` (`logger.c` is in the source, off in the defconfig); SELinux permissive or off.
3. Display, from the audit in `docs/spikes/J7G-graphics-audit.md` (no stop problem found, nothing run): Samsung's Android 7 `gralloc.exynos5.so`, a wrapper gralloc
   (about 200 lines) that posts through `S3CFB_WIN_CONFIG`, `BufferQueue::query` must answer code 12 (dataspace), no hwcomposer.
4. Then touch, Wi-Fi (bcmdhd), sound (TinyALSA), RIL, sensors, camera (HAL3 only (?), our camera2 layer expects HAL1).

## Order and stop points
| Step | Pass | If it fails |
|---|---|---|
| R0 Read-only facts: model, `/proc/version`, partitions, driver version, full backup of EFS and boot | all saved on the Mac | do not flash |
| R1 Load test on the current ROM or arm64 QEMU: our linker + libc++ + Mali `dlopen` | `eglGetDisplay` resolves | try the other driver |
| R2 Kernel boots with our ramdisk, `adb` works | shell | restore boot image |
| R3 **Go/no-go:** Mali draws a triangle, then SurfaceFlinger starts | boot animation | stop the port |
| R4 Touch, home screen, Wi-Fi, sound | usable | |
| R5 RIL, sensors, camera | phone | |

EFS holds the IMEI: back it up first and never write to it.

## R1 result (2026-12-23, arm64 QEMU with our userspace): pass
- Both Mali drivers load and `eglGetDisplay` works once the linker uses the load bias (AC145). `eglInitialize` fails cleanly, as expected without the GPU.
- Use **r15p0**: it needs three extra C functions (`ppoll` and friends) and our own `libc++.so` (419 KB, built from `ref/android-5.1`). r28p0 also needs a real `AHardwareBuffer`.
- Build `libc++` with GCC 4.6; clang 3.1 dropped `try`/`catch` at `-O2`. No clash over TLS slots was found.
- Scripts: `artifacts/stage-j7load/` (local only; the Samsung files are not ours to publish).
- Not tested: drawing, gralloc, real hardware, loading through our `libEGL` wrapper.
- Next: R0, which needs the exact model from the label under the battery.

## Exynos7870-Revived-Beta, checked again 2026-12-25 (file lists only, nothing downloaded or run)
- Active: kernel `lineage-24.0` pushed 2026-12-24 (also `twrp-12.1`); j7xelte device tree has `lineage-19.1`, `lineage-24.0`, `twrp-12.1`, `fox_12.1`, `pbrp_12.1`.
- `vendor_samsung_j7xelte`: Wi-Fi and Bluetooth firmware (BCM43438 / BCM4343A0), `libexynoscamera.so`, `sensors.universal7870.so`, NFC firmware and HAL (Samsung S3NRN81; only useful on models with the chip).
- `vendor_samsung_universal7870-common`: `libGLES_mali.so`, `audio.primary.exynos7870.so`, `camera.vendor.exynos7870.so`, `gpsd`, RIL with single SIM (`libsec-ril.so`) and dual SIM (`libsec-ril-dsds.so`).
- So every hardware part has a driver there, but the branches are for Android 12 and newer (HIDL services). For our 4.2.2 HALs the Android 7 files (Valera1978, `cm-14.1`) remain first choice;
  this organisation is the source for the kernel, recovery, firmware, partition facts and open-source HALs. SM-J710FQ is still not named (not searched again).

## Revised source plan (2026-12-25, user idea; study `docs/spikes/J7V-maintained-drivers.md`, file types checked again by hand)
Default is now the maintained organisation, the Android 7 files only where it does not fit. This replaces "Drivers, old (preferred)" above.
| Part | Source |
|---|---|
| Kernel, recovery, Wi-Fi and Bluetooth firmware, sensors file | Exynos7870-Revived-Beta |
| Sound, gralloc | its open-source HALs, ported |
| Graphics driver | Mali r28p0 from there (kernel matches); fallback r15p0 with Samsung's old gralloc |
| Camera | Android 7 module with a HAL1 wrapper |
| RIL, GPS, modem start (`cbd`) | Android 7: the maintained daemons are 64-bit only and its `libsec-ril.so` refers to HIDL |
No HIDL, linker namespaces or SELinux work is needed for this mix. The "maintained" binaries themselves are Samsung builds for Android 8.1 to 10.
Biggest unknown: whether r28p0 draws into a 4.2 window (`AHardwareBuffer` is only a stub here). First step without the phone: `libc++` and the missing bionic
functions in the image, then `dlopen` of every chosen file on arm64 QEMU.
