# Porting JB-Reborn to another device

JB-Reborn = AOSP 4.2.2 + the ART 5.1 runtime + an Android 5-10 app-compatibility layer + a device-agnostic memory tuner. Everything
except a small **device layer** is shared. This guide takes you from "I have an old Android device" to "it boots and runs apps",
including devices that have **no published sources at all** (you then build the sources from the device itself).

* In a hurry / using an AI agent? Paste the prompt from **[PORTING-QUICKSTART-PROMPT.md](PORTING-QUICKSTART-PROMPT.md)**.
* Worked example (everything below was done once for the Galaxy S III mini VE): `device/samsung/goldenve3g`, [DEVICE-BRINGUP-S3MINIVE.md](DEVICE-BRINGUP-S3MINIVE.md), [KERNEL-SOURCES-I8200.md](KERNEL-SOURCES-I8200.md), [CUSTOM-RECOVERY.md](CUSTOM-RECOVERY.md).
* Device tree + kernel repos that serve as the template: <https://github.com/FurkanDemirhan/android_device_samsung_goldenve3g>, <https://github.com/FurkanDemirhan/android_kernel_samsung_goldenve3g>.

## 0. Is the device a good candidate?

| Check | Good | Hard / not supported |
|---|---|---|
| CPU | 32-bit **ARMv7** (Cortex-A5/A7/A8/A9/A15, Krait, Scorpion) | ARMv6 (too old for ART), x86, MIPS: **not supported**; arm64-only SoCs: only with a 32-bit userspace and a kernel with `CONFIG_COMPAT` (untested) |
| Stock Android | 4.0 - 4.4 (HAL blobs ABI-compatible with 4.2) | 2.3 and older (HAL differences, more shims); 5.0+ (blobs are linked against a newer bionic: usually *better to use that Android*, JB-Reborn is for devices stuck on old versions) |
| Kernel | >= 3.0 (3.4 is ideal), Android drivers (binder, ashmem, logger, lowmemorykiller) | < 3.0 or no binder |
| RAM | >= 512 MB (1 GB comfortable; see `docs/08-performance-and-memory.md`) | < 512 MB |
| Bootloader | unlockable, or flashable via vendor tools (Odin/Heimdall, fastboot, rkdeveloptool, SP Flash Tool, sunxi-fel ...) | locked + signed boot chain (then only a rooted `/system` swap or kexec tricks) |
| Ownership | yours | school/government/company-managed devices: **get written permission first** (they may run MDM / lock software or be property of the state) |

## 1. Prepare the workstation (10 minutes, friendly)

```bash
git clone https://github.com/FurkanDemirhan/jb-reborn.git && cd jb-reborn
sh scripts/port/setup.sh            # checks docker, adb, python, disk (~200 GB), RAM, case-sensitive filesystem; tells you what to fix
```

Builds always run **inside the x86_64 container** (`scripts/dsh`), never on the host. On Apple Silicon use Colima with Rosetta
(`docs/01-build-environment.md`). Fetch the AOSP 4.2.2 tree + our patches as described in [BUILD-ART-IMAGE.md](BUILD-ART-IMAGE.md).
You can do phases 2-4 (fact sheet, backup, sources) **before** the big download.

## 2. Safety first

* **Back up before you flash anything** (phase 3). Keep a copy of the stock firmware package for your exact model.
* **Never publish** the EFS/NVM/modem/persist partitions, IMEI, serial numbers, MAC addresses, Wi-Fi passwords, account data or Google-signed blobs. The scripts here redact the usual identifiers; check anyway.
* Know your way back: the bootloader's download/fastboot mode and a stock firmware file. Test **system-only** flashes first (the boot partition is what bricks).
* A phone that stays on the vendor logo is almost never dead: recovery/download mode is separate from `/system`.

## 3. Phase 1-2: fact sheet and backup

```bash
sh scripts/port/collect-device-info.sh         # read-only, over adb (USB debugging on): SoC, Android, partitions, kernel, sensors, wifi/bt chip, MDM apps, root state
sh scripts/port/dump-partitions.sh             # needs root / custom recovery: boot, recovery, system ... (NOT efs/modem unless --all; keep those private)
python3 scripts/port/bootimg.py artifacts/port/dump-*/boot.img      # kernel version + load addresses + cmdline -> BoardConfig lines; unpacks the ramdisk
```

No root? Then: (a) the vendor firmware package (`.tar.md5`, `.zip`, `.img`, `update.app`; extract with the vendor tool, `simg2img`,
`unpackbootimg`, `7z`), (b) a custom recovery/ADB-enabled recovery built for the device, (c) a download-mode dump tool of the SoC family
(Rockchip `rkdeveloptool`, MediaTek `mtkclient`, Allwinner `sunxi-fel`, Qualcomm EDL, Samsung Heimdall `download-pit`/`print-pit`).
`/proc/config.gz` (in the fact sheet) is the exact kernel configuration; `/proc/version` names the compiler and kernel version.

## 4. Phase 3: find or create the sources

Work down this ladder; **stop at the first rung that gives you something that boots**.

**Rung 1 - published sources (best).** Search by codename (`ro.product.device`) and SoC platform:
GitHub `android_device_<vendor>_<codename>`, `android_kernel_<vendor>_<codename>`, LineageOS/CyanogenMod wiki and
`github.com/LineageOS`, XDA forum "development" section of your model, TheMuppets (blob lists), postmarketOS device pages (they track
mainline-ish kernels), the manufacturer's open-source portal (Samsung `opensource.samsung.com`, others by model number). Kernel sources are GPL:
the manufacturer *must* give them on request - email with your model, build number and `/proc/version`. Compare candidates with
`scripts/staged/devicetree-check.sh` and `scripts/staged/kernel-check.sh` (how we chose for the S3 mini VE: `docs/DEVICE-SOURCES-I8200.md`).

**Rung 2 - a sibling device with the same SoC.** Same chip vendor = same GPU driver, input, audio, power, camera ISP. Take its tree and change board name, partition sizes, panel, sensors.

**Rung 3 - no sources at all (obscure devices): build them from the device.** This is the normal case for tablets from small vendors and for school tablets.
1. **Kernel: do not rebuild it.** *Path A* = keep the stock kernel: take `kernel` + the stock boot header from the dumped `boot.img` (`bootimg.py` shows the addresses). Your own system image then runs on the vendor kernel. This works whenever stock Android is 4.x and the kernel has the Android drivers. You only need kernel source if you must change the kernel (zram/KSM, USB gadget fixes, security): then use `/proc/config.gz` as the `.config`, the vendor GPL drop, and `docs/KERNEL-3x-BACKPORTS.md`. Important: if the kernel loads **prebuilt modules** (GPU `galcore.ko`, Wi-Fi), a rebuilt kernel must have the *identical version string* (`CONFIG_LOCALVERSION`, no `-dirty`) or `insmod` refuses them (this cost us a failed flash).
2. **Device tree: generate a draft.**
   ```bash
   python3 scripts/port/gen-device-tree.py artifacts/port/device-info-* --boot artifacts/port/dump-*/boot.img --out artifacts/port/draft
   ```
   It writes `device/<vendor>/<codename>/` (BoardConfig.mk with CPU/boot/partition values, product makefiles, fstab and recovery.fstab drafts, a TODO.md). Copy it to `aosp-4.2.2/device/`, then finish by hand with the stock **ramdisk** as your documentation: `gzip -dc ramdisk.gz | cpio -id` gives you `init.<hw>.rc`, `ueventd.<hw>.rc`, `fstab.<hw>` - the services, device nodes and permissions the hardware needs. Adapt, do not invent.
3. **Vendor blobs: pull them from the stock system.** The proprietary HAL libraries (`system/lib/hw/*.so`: gralloc, hwcomposer, lights, sensors, camera, audio, GPS; GPU `libEGL_*.so`, `libGLES*_*.so`; firmware under `system/etc/firmware`, `/vendor`) are copied from the **stock** /system with `publish/extract-blobs.sh adb` (list in `proprietary-files.txt`; start from the candidate list `gen-device-tree.py` wrote). Find missing dependencies with `readelf -d lib.so | grep NEEDED` and `adb shell logcat` ("cannot locate symbol"). Never publish them; publish the list and the extraction script.
4. **HAL ABI check.** Our base is Android 4.2.2 (HAL/gralloc API of 4.2). Blobs from stock 4.0-4.3 generally link. From 4.4 (KitKat, newer bionic/linker, `libhardware` v1.x modules) they may need shims in `hardware/` or `frameworks/native` - that is where most of the work goes (see `patches/hardware`, `patches/frameworks`, and the Marvell shims behind `MRVL_HARDWARE`).
5. **Name every guess** `# TODO verify` and keep a log in `docs/port/<device>/LOG.md` (what you tried, what the logcat/dmesg said, what fixed it).

**Rung 4 - nothing boots.** Use a *minimal first target*: boot to adb only (kernel + init + `ro.debuggable=1`, no graphics), then bring up display (vendor gralloc/hwcomposer blobs, or a plain `fbdev` framebuffer path while debugging), then touch, then everything else. `adb logcat`, `dmesg`, and `/proc/last_kmsg` (or pstore/ramoops) after a crash are your instruments. QEMU (`device/jbr/qemu_arm`) proves that the generic part works before you blame the port.

## 5. Phase 4: build (device layer + shared layer)

```bash
# one-time: AOSP 4.2.2 + our patches + the ART 5.1 tree (BUILD-ART-IMAGE.md), then your device tree under aosp-4.2.2/device/<vendor>/<codename>
JBR_SRC=$PWD/aosp-art JBR_OUT=jbr-out-art scripts/dsh env JBR_LUNCH=jbr_<codename>-eng JBR_JOBS=8 /work/scripts/jbr-make systemimage
```
Then the ART image chain (host ART build -> target ART build -> `scripts/art/build-device-image.sh` -> `inject-libart.sh` -> `inject-busybox-links.sh`); the exact commands are in `docs/BUILD-ART-IMAGE.md` and `docs/HANDOFF.md` ("Image chain"). The first build of a new board usually fails on `BoardConfig` details: record each failure and fix in `docs/BUILD-LOG.md` style.

## 6. Phase 5: flash (system first, boot last)

> **Correction (2026-12-22):** "system first, boot last" holds only for the Dalvik build. The ART images need our ramdisk, so flash boot and system together, with a tested way back. Starting from another Android version: see [PORTING-FROM-OTHER-VERSIONS.md](PORTING-FROM-OTHER-VERSIONS.md).

| SoC family | Tool | Notes |
|---|---|---|
| Samsung (Exynos/Marvell/older) | Heimdall / Odin | `heimdall print-pit`, `flash --SYSTEM system.img`, `--KERNEL boot.img` |
| Qualcomm | fastboot / EDL | `fastboot flash system system.img`, boot via `fastboot boot` first |
| MediaTek | SP Flash Tool / mtkclient | scatter file; dump preloader/boot first |
| Rockchip | rkdeveloptool / upgrade_tool / rkflashtool | parameter file decides the partitions |
| Allwinner | sunxi-fel / PhoenixSuit | NAND vs SD boot differs |
| Anything with a custom recovery | `adb push` + our `jbr-flash-system` helper (docs/CUSTOM-RECOVERY.md) | the safest loop: no bootloader touch |

Order: (1) `system.img` only, stock kernel and boot untouched; (2) only if needed, boot with your ramdisk/kernel (`scripts/recovery/compose-boot.py`: stock kernel + our ramdisk); (3) never flash bootloader/modem/EFS.

## 7. Phase 6: the bring-up loop

1. Boots to adb? -> `adb logcat -b all -d`, `adb shell dmesg`. 2. Boots to the logo only? -> look at `init` messages (`dmesg | grep init`), `ueventd` permissions, missing `/system/bin/*`. 3. SurfaceFlinger crash (`eglCreateContext`, gralloc) -> GPU blobs/module mismatch. 4. Black screen but alive -> hwcomposer/framebuffer format. 5. Touch/keys -> `idc`/`kl` files in `/system/usr`. 6. No Wi-Fi/BT -> firmware paths and `wpa_supplicant` driver glue.
Rules that cost us hours: init **service names <= 16 characters**; set properties in `on early-boot` (the property service starts after `post-fs-data`); `ro.*` can only be set once; keep `ro.adb.secure=0` + `service.adb.root` for debugging until the port is stable; the ART track needs the ramdisk `LD_PRELOAD` shim `libjbrdlext.so` for zygote (see the goldenve3g `init.rc`).

## 8. Phase 7: make it fast and small (device agnostic, mostly automatic)

* Memory: `external/jbr-memtune` sets Dalvik heap properties from the RAM size at `early-boot`, zram = 3/8 RAM, KSM, and the Samsung RTCC trigger if present. **A new device = two init services + one package line**; copy them from `device/samsung/goldenve3g/rootdir/init.pxa988.rc` (`jbr_heaptune`, `jbr_memtune`). Needs `CONFIG_ZRAM`, `CONFIG_SWAP` (and `CONFIG_KSM` for merging) in the kernel.
* CPU: set `TARGET_CPU_VARIANT` and `-mcpu/-mfpu` in BoardConfig (the generator does); AOT policy knobs `persist.jbr.aot.maxkb` (default 128 MB of oat per app), `persist.jbr.redexopt` (see `docs/08-performance-and-memory.md`, `docs/OPTIMIZATION-LOG.md`).
* Every optimisation needs a before/after number in `docs/OPTIMIZATION-LOG.md`.

## 9. Phase 8: verify

```bash
python3 scripts/compat-selftest.py --phone          # ~10,000 on-device checks over adb
python3 scripts/corpus-run-device.py ...            # app corpus on the device (usage: docs/HANDOFF.md); QEMU runs: scripts/corpus-parallel.sh
```
Compare with the QEMU results: failures that appear **only** on the device are port problems (GPU, audio, camera, memory); failures in both are ROM bugs (open an issue with the trace).

## 10. Contribute back

* Keep the device layer in `device/<vendor>/<codename>` + `vendor/<vendor>/<codename>` (blob list only) + a kernel repo; do not touch shared projects for device quirks - gate them (`ifeq`, sysfs-node-exists checks, properties).
* Document: `docs/port/<device>/README.md` (status table: display, touch, Wi-Fi, BT, audio, camera, GPS, sensors, charging, USB), the flash recipe, the rollback recipe, and known bugs.
* Run `python3 publish/audit-secrets.py` and `sh publish/scrub-check.sh` before publishing anything.

## Appendix A - what is device independent already

AOSP 4.2.2 base + our framework/libcore/Dalvik/bionic patches (`patches/`); the ART track (`scripts/art/`) is userspace only (any kernel that runs Android 4.x userspace, 3.0+); the QEMU product `jbr_qemu_arm` is a hardware-free target on which every generic change is checked; device-specific code in shared projects is gated (SurfaceFlinger plane alpha behind `MRVL_HARDWARE`, Marvell OMX only for `OMX.MARVELL.*`, sysfs tweaks only when the node exists). Known leftover: PowerManagerService probes a Marvell-specific `/sys/class/input` path (harmless on other hardware).

## Appendix B - specific note for school tablets (Turkey MEB / FATIH)

Several tender rounds shipped different models (General Mobile E-Tab, Samsung Galaxy Tab variants, Vestel/Arcelik; Android 2.3-4.4, 512 MB-1 GB). Do **not** assume a model: run the fact sheet and read `mdm-candidates.txt` (management/lock apps) and `root-state.txt`. These tablets are state property: **get the school's/ministry's written permission before reflashing**, and expect a locked bootloader on some rounds.
