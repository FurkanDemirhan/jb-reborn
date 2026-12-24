# Porting JB-Reborn to a device whose Android is not 4.2.2

Companion to [PORTING.md](PORTING.md) (tools, build, flashing) and [OTHER-DEVICES.md](OTHER-DEVICES.md) (extra hardware).
This file only covers what changes when the device runs 2.x, 4.0-4.1, 4.3-4.4 or 5.x+.
Where this file and PORTING.md differ (boot partition, kernel floor, version table), follow this file.

**Tags:** **[V]** checked in this tree, AOSP headers or kernel docs. **[I]** inferred from code, never run. **[U]** unverified.
Only one real device has ever run JB-Reborn: GT-I8200 (stock 4.2.2, kernel 3.4.5). QEMU runs kernel 3.18.140.
**No 2.x, 4.0, 4.1, 4.3, 4.4 or 5.x device has been ported.** All effort and likelihood figures are estimates.

## 1. Go / no-go checklist

Run on the device with stock Android (`adb shell ...`). Android 2.x has no `grep`/`head`/`zcat` on device: pipe on the host.
`scripts/port/collect-device-info.sh` uses some of those on the device, so check its output files for errors on 2.x.

| Item | Minimum | Read it with | If not met |
|---|---|---|---|
| CPU | ARMv7-A [V] | `cat /proc/cpuinfo` -> `CPU architecture: 7` (8 is fine with a 32-bit kernel [I]) | ARMv6, x86, MIPS: **no-go** |
| FPU | VFPv3-D16 (ART and the `armv7-a` build use `-mfpu=vfpv3-d16`) [V] | `Features:` line: `vfpv3` or `vfpv3d16` | no-go |
| NEON | optional. With `neon`: `TARGET_ARCH_VARIANT := armv7-a-neon`. Without (e.g. Tegra 2): `armv7-a` [V]. Never tested on a CPU without NEON | `Features:` -> `neon` | - |
| Kernel bitness | 32-bit, or 64-bit with `CONFIG_COMPAT=y`. A 64-bit kernel speaks only binder protocol 8 ([kernel patch](https://lore.kernel.org/lkml/20180504195728.72932-1-maco@android.com/)) [V]: build with `TARGET_USES_64_BIT_BINDER := true` in BoardConfig (off by default). Booted and app-tested on arm64 QEMU only ([QEMU-ARM64](QEMU-ARM64.md)), never on a 64-bit device [U] | `uname -m`: `armv7l`/`armv8l` = 32-bit kernel, `aarch64` = 64-bit | no `CONFIG_COMPAT`: **no-go** |
| RAM | 512 MB floor [U: never run below 851 MB usable]; 1 GB tested | `cat /proc/meminfo` | < 512 MB: no-go |
| /system | about **500 MB**: the current device image holds 449 MB of data, bundled apps included [V] | `df /system`, `cat /proc/partitions` | repartition (risky) or strip the image [U] |
| /data | 2 GB+ advised (oat files are 3-5x the dex, D-026) | `df /data` | small app set only |
| GPU | GLES 1.x for SurfaceFlinger, 2.0 for hardware UI [V]; or software GL (QEMU runs that way [V]), very slow [I] | `getprop ro.opengles.version` (131072 = 2.0); `dumpsys SurfaceFlinger` -> `GLES:` | `USE_OPENGL_RENDERER := false` + `libGLES_android` |
| Kernel version | 3.4 and 3.18 are tested. 3.0 is the advised floor. 2.6.29-2.6.39 might work: our bionic additions need no syscall newer than 2.6.27 [V], ART itself untested there [U] | `cat /proc/version` | see section 2 |
| Address split | 3G user / 1G kernel: the boot image sits at 0x70000000 [I] | config `CONFIG_VMSPLIT_3G=y` | rebuild the kernel |
| Bootloader | unlocked, or a vendor download mode that accepts unsigned boot/system | `fastboot oem device-info` / `fastboot getvar unlocked`; Samsung: `heimdall detect`; `getprop ro.boot.flash.locked` (new devices) | **no-go** |
| Recovery path | stock firmware file for the **exact** model + a tool that flashes it | download it and test it (section 3, step 2) | **no-go** |
| Kernel source | needed only if a config option below is missing | vendor GPL portal | stock kernel or nothing |

### Kernel config

`adb pull /proc/config.gz && gunzip -c config.gz > kernel.config`. If there is no config.gz: `ls /dev/binder /dev/ashmem /dev/log /dev/alarm`,
`cat /proc/filesystems`, `ls /sys/power/wake_lock /sys/class/android_usb`.

| Option | Needed by | Without it |
|---|---|---|
| `ANDROID_BINDER_IPC=y` (on a 32-bit 3.18-4.x kernel also `ANDROID_BINDER_IPC_32BIT=y`; leave it unset on a 64-bit kernel) | all IPC | no boot |
| `ASHMEM=y` | ART memory maps, gralloc, cursors [V] | no boot |
| `FUTEX`, `EPOLL`, `SIGNALFD`, `TIMERFD`, `EVENTFD`, `INOTIFY_USER` | bionic, ART | no boot |
| `VFP`, `VFPv3`, (`NEON`), `KUSER_HELPERS` (kernels that have the option) | userspace and old blobs | crashes |
| `SWP_EMULATE` | old ARMv5/v6 blobs that use `SWP` on ARMv7 SMP ([kernel doc](https://docs.kernel.org/5.15/arm/swp_emulation.html)) | SIGILL in blobs |
| `ANDROID_LOGGER` | 4.2 liblog writes `/dev/log/*` [V] | boots [I], logcat empty: blind debugging |
| Android USB gadget with `/sys/class/android_usb` | 4.2 `init.usb.rc` [V] | no adb until the rc is rewritten for configfs |
| `ANDROID_WAKELOCK` or `PM_WAKELOCKS` | power management | suspend broken |
| `RTC_INTF_ALARM` (`/dev/alarm`) | AlarmManager; 4.2 falls back to a handler [V] | alarms probably do not wake the device [I] |
| `EXT4_FS` (or `YAFFS2`), `FUSE_FS`, `TUN` | partitions, sdcard, VPN apps | feature missing |
| optional: `ANDROID_LOW_MEMORY_KILLER`, `ZRAM`+`SWAP`, `KSM`, `ANDROID_PARANOID_NETWORK`, `NETFILTER_XT_MATCH_QTAGUID` | memory, permissions, data usage | degraded |

SELinux is not needed: 4.2 `init` carries on if no policy loads [V]. See also [KERNEL-3x-BACKPORTS.md](KERNEL-3x-BACKPORTS.md) and `kernel-patches/tools/ks check <tree>`.

## 2. By starting point

### What 4.2.2 accepts from a vendor HAL

| HAL | 4.2.2 framework accepts | 2.x | 4.0-4.1 | 4.3-4.4 | 5.x+ |
|---|---|---|---|---|---|
| gralloc | 0.x module [V header] | likely loads [U] | loads [I] | 4.3 adds 0.2; likely ok [I] | 0.3; test [U] |
| hwcomposer | device >= 1.0; older is **rejected**, GL composes instead (needs a working fb HAL) [V] | rejected | 0.x rejected, 1.0 ok | 4.4 offers up to 1.3: may load and misdraw [U] | up to 1.4: disable it |
| audio | primary device version **exactly 2.0** (`AudioFlinger.cpp`) [V] | no module; legacy C++ wrapper in `libhardware_legacy` [V], ABI of 2.x `libaudio.so` probably differs [U] | rejected if it reports 0.0/1.0: wrap or relax the check [I] | 2.0, accepted | 3.0: **rejected**; wrap |
| camera | module with device 1.0 or 2.0 [V] | no module, only C++ `libcamera.so`: write a wrapper | usually loads [I] | device 1.0 ok, 3.x not | HAL3-only: **no camera** |
| sensors | HAL module [V] | 2.2 and older use an older API: shim [U] | loads [I] | loads; batch calls unused [U] | [U] |
| RIL (our `libril`) | RIL version 6-7 [V] | older: rejected | usually ok [U] | 4.4 = 9: rejected | 5.1 = 11: rejected |

Sources: versions from AOSP tags [`android-4.4_r1` and `android-5.1.0_r1`](https://android.googlesource.com/platform/hardware/libhardware/) (`hardware/libhardware`, `hardware/ril` headers).

Even a same-version device needed work: the GT-I8200 (stock 4.2.2) took an HWC struct patch, extra `CameraParameters` symbols,
an ION path in libbinder, a GPS struct change, a new `libbt-vendor` and a ramdisk preload shim (see SHARED-NOTES, D-023 to D-025).

### Stopped at 2.x (2.1-2.3)

- **Reuse:** kernel (only if 2.6.29+ with the options above), firmware files, modem, GPU blobs sometimes.
- **Breaks:** C++ blobs built against 2.x `libui`/`libutils`/`libbinder`/`libsurfaceflinger_client` (the last was [merged into libgui](https://gerrit.omnirom.org/plugins/gitiles/android_frameworks_native/+/d87f162026454f5a3e6437ed0c9ef51651a6b939%5E%21/libs/gui) and survives only as a stub);
  camera and audio have no usable HAL; old RIL; often MTD + YAFFS2 instead of eMMC (4.2 `init` can mount `mtd@` [V]; `gen-device-tree.py` output needs hand work [U]); small /system.
- **Options, best first:** (a) a community 4.x port of this model exists: start from **its** kernel and blobs, then treat as 4.x. (b) Take 4.x blobs and HALs from a sibling on the same SoC.
  (c) Forward-port the kernel to 3.0/3.4 (vendor source required). (d) Blob shims (export the missing C++ symbols). (e) Open drivers: framebuffer + software GL, tinyalsa. (f) Mainline kernel: only if the SoC is already supported there, plus Android drivers (see the Apple TV 3 notes).
- **Effort / likelihood:** with (a): weeks, fair. Without: months, low for camera/GPU/modem; "boots with software GL, Wi-Fi, no camera" is the realistic goal.

### Stopped at 4.0-4.1

- **Reuse:** kernel (usually 3.0/3.1 or 2.6.35), most blobs, firmware, partition layout. The best non-4.2 case.
- **Breaks:** audio HAL version (above), HWC 0.x, some C++ symbols in camera/GPU blobs, GPU blobs without 4.2 sync support.
- **Options:** keep the vendor kernel; our `system` + our ramdisk; disable HWC; audio wrapper; patch symbols behind a `BOARD`/`#ifdef` gate as for `MRVL_HARDWARE`.
- **Effort / likelihood:** days to a few weeks; good.

### Shipped 4.3-4.4

- **Reuse:** kernel (3.0-3.10 typical [U]), gralloc, GPU, sensors, lights, audio (2.0), firmware.
- **Breaks:** blobs may import symbols that only newer bionic/libc++ export; 4.4 RIL v9; HWC 1.2/1.3; SELinux-enforcing boot setup.
- **Options:** keep the vendor kernel. Prefer 4.2-era blobs from a sibling where they exist. Shim missing symbols. RIL: keep vendor `rild` + `libril` and adapt `RIL.java`, or raise our limit and handle the newer parcels [I].
- Is this worth it? The device may run a newer community ROM already. JB-Reborn helps if RAM or speed rules that out.
- **Effort / likelihood:** 4.3: days to weeks, good. 4.4: weeks, fair.

### Shipped 5.x or later

- **First:** `uname -m`. `aarch64` = build with `TARGET_USES_64_BIT_BINDER := true`; a self-built mainline 3.18 kernel also needs the compat syscall table fix in `scripts/build-kernel64` (without it 32-bit `getrandom()` runs `memfd_create`). Prebuilt blobs that do binder IPC themselves may assume the 32-bit protocol [U]. 64-bit-only vendor libraries (`/system/vendor/lib64` with no `lib`) = no-go.
- **Reuse:** 32-bit kernel, firmware, modem firmware. Treat userspace blobs as unusable until proven.
- **Breaks:** bionic symbols added after 4.2, HAL3 camera, audio 3.0, HWC 1.4, RIL v10+, sensors, ION/ADF display paths, possibly no logger and configfs-only USB, dm-verity / forced encryption.
- **8.0+:** Treble vendor partitions use HIDL over `hwbinder`, which 4.2 has no client for [I]. Treat as **no-go**.
- **Options:** find the same device's or SoC's 4.x release and use its blobs (by far the best; the kernel must match the blobs' ioctls, so take that release's kernel too). Otherwise open drivers/mainline.
- **Boot side:** our ramdisk has no verity; format /data (old encryption will not mount); add `androidboot.selinux=permissive` or `selinux=0` to the cmdline [U on 5.x+ kernels].
- **Effort / likelihood:** with 4.x blobs: weeks, fair. Without: months, very low. Usually **keep the newer Android** instead.

## 3. Bring-up with a test and a rollback at each step

**Rules that prevent bricks:** only ever write `boot`, `system`, `recovery`, `cache`, `userdata`. **Never** write bootloader/preloader, PIT or partition table,
EFS, NVM, modem, persist. Never downgrade a bootloader (anti-rollback can brick). No flash method is risk-free; these rules keep download mode alive.

| # | Step | Test (pass before going on) | Rollback |
|---|---|---|---|
| 1 | Fill in the worksheet, run the checklist | every no-go row passes | nothing written |
| 2 | Get stock firmware; **flash stock system (or boot) back onto the device with your tool** | stock boots | stock file + download mode. If this step fails, **stop** |
| 3 | Back up: `sh scripts/port/dump-partitions.sh` (needs root/recovery); EFS privately | `SHA256SUMS` verify | nothing written |
| 4 | Unlock; if `fastboot boot` works, use it for every boot-image trial | stock kernel boots from RAM | power cycle |
| 5 | Custom recovery, recovery partition only | recovery adb shell works; stock still boots | flash stock recovery from download mode |
| 6 | QEMU build of the same branch boots (tells ROM bugs from port bugs) | home screen | - |
| 7 | Read the stock ramdisk (`python3 scripts/port/bootimg.py boot.img`); write `device/<vendor>/<codename>` | `make systemimage bootimage` ok, image fits | nothing written |
| 8 | Boot image = **stock kernel + our ramdisk** (`scripts/recovery/compose-boot.py KERNEL_BOOT RAMDISK_BOOT OUT`; header v0, page 2048, no dt/second only) | adb or serial answers (RAM boot first if possible) | stock `boot.img` |
| 9 | Flash `system` **and** `boot` as a pair from the same build; wipe data | `adb shell`, `logcat`, `dmesg`; zygote and system_server stay up | stock boot + system |
| 10 | Display: software GL and HWC off first, then vendor GPU, then HWC | launcher visible; `dumpsys SurfaceFlinger` | previous image pair |
| 11 | Touch, keys, Wi-Fi, audio, sensors, BT, camera, GPS, RIL: **one per build** | per item: `getevent`, `ip link`, record/play, `dumpsys sensorservice`, ... | previous image pair |
| 12 | Own or changed kernel, only if required (same version string if prebuilt modules load) | boots; modules `insmod` | stock kernel boot image |
| 13 | `python3 scripts/compat-selftest.py --phone` + corpus sample | failures also seen in QEMU are ROM bugs | - |

Why step 9 is a pair: the 2.x/5.x stock ramdisk cannot start a 4.2 system, and our ART images need our ramdisk (`libjbrdlext.so` preload).
Never mix boot and system from different tracks.

Missing blob symbols, before flashing (inside the build container, from `aosp-4.2.2/`):

```bash
NM=prebuilts/gcc/linux-x86/arm/arm-linux-androideabi-4.6/bin/arm-linux-androideabi-nm
OUT=<our system/lib directory>  BLOBS=<directory with the vendor .so files>
$NM -D --defined-only $OUT/*.so $BLOBS/*.so 2>/dev/null | awk 'NF==3{print $3}' | sort -u > /tmp/have
for f in $BLOBS/*.so; do $NM -D --undefined-only $f | awk '$1=="U"{print $2}' | sort | comm -23 - /tmp/have | sed "s|^|$(basename $f): |"; done
```

This finds missing symbols only, not changed struct or class layouts (those crash at run time).

## 4. Worksheet (copy to `docs/port/<device>/README.md`)

```text
Model / codename / SoC:
Stock Android (highest):            Community builds (version, kernel):
uname -m:            CPU features (vfpv3 / neon):          TARGET_ARCH_VARIANT:
MemTotal:            /system size:           /data size:          storage type (eMMC / MTD):
GPU, ro.opengles.version:           screen, density:
Kernel version:      config.gz (y/n):        source URL:          prebuilt .ko files:
Missing config options (section 1):
Binder OK (32-bit, protocol 7):     logger:        USB gadget: android_usb / configfs
HAL versions  gralloc:    hwc:    audio:    camera:    sensors:    RIL:
Blob source: stock / sibling <which> / community <which> / open driver
Bootloader: locked? how unlocked:   RAM boot works (y/n):
Download mode keys:                 flash tool:
Stock firmware file + SHA256:       restore tested on (date):
Backups taken (partitions, where):
Verdict: GO / NO-GO, path (section 2), biggest risk:
Status: display / touch / Wi-Fi / BT / audio / camera / GPS / sensors / RIL / charging / USB
```

Never put IMEI, serial numbers, MAC addresses or blobs in the repo.
