# Device bring-up: Samsung Galaxy S III mini Value Edition (GT-I8200) — instructions for the next agent

Written 2026-12-04 by the agent that built the QEMU side (Claude, session "JB-Reborn morning"). Read together with **`docs/DEVICE-RISK-AUDIT.md`** (what may break on hardware), **`docs/KERNEL-3x-BACKPORTS.md`**,
`docs/HANDOFF.md` (project state), `docs/07-device-notes.md` (earlier device notes) and **`docs/SHARED-NOTES.md`** (the shared
notebook between agents — write your findings there).

> **Status (2026-12-04 14:42, device-orchestrator):** Phase A & Phase B complete. Target hardware verified as **GT-I8200Q** (`goldenvess3g`, non-NFC, `I8200QJVUAOI1` / `I8200QTURAOI1`). `jbr_goldenve3g-eng` `system.img` (`239,393,004` B sparse) and `boot.img` (`4,233,216` B) built in `JBR_OUT=jbr-out-device` and copied to `artifacts/device/out/`. Ready for Phase C (backup incl. EFS → flash `system` only on stock kernel, awaiting user go-ahead).

The user asked (2026-12-04) to move to a real device now: this is **Phase 7 started early, by user decision** (logged as D-019
in `docs/06-risks-and-decisions.md`). The ROM itself (framework, libcore, Dalvik, bionic) is device-agnostic and has only ever
been tested in QEMU (`vexpress-a9`, software GL). Everything below about the device is research + plan, **not verified**.

---

## 1. The device (research, verify on the phone)

| item | value | confidence |
|---|---|---|
| Model | GT-I8200 (variants I8200N with NFC, I8200L LatAm), "Galaxy S III mini VE" | high |
| Codename | `goldenve3g` (community trees); postmarketOS calls it `samsung-i8200` | high |
| SoC | **Marvell PXA986** (dual Cortex-A9 1.2 GHz, ARMv7 + NEON), same platform family as Galaxy Tab 3 7.0 (SM-T210/T211) | high |
| GPU | Vivante GC1000 (Marvell "MRVL" EGL/GLES blobs) | medium |
| RAM / storage | 1 GB / 8 GB eMMC (+ microSD) | high |
| Screen | 4.0" Super AMOLED 480×800 (≈233 dpi → `ro.sf.lcd_density=240` like stock hdpi; verify `getprop`) | high |
| Stock Android | 4.2.2 TouchWiz (Samsung kernel 3.4.x, Marvell blobs built for 4.2) | high |
| Not the same as | GT-I8190 "S3 mini" (`golden`, NovaThor U8420) — **I8190 recoveries/kernels/trees do NOT work on the I8200** | high |

**Which repos to use: `docs/DEVICE-SOURCES-I8200.md`** (compared 2026-12-04; zvihell device+kernel+vendor set). Older notes:
Community starting points (read, don't copy blindly; check licenses and commit history):
- Device tree (CM-11/KitKat era): https://github.com/MasterPlexus/android_device_samsung_goldenve3g (forked from `gr8nole/android_device_samsung_lt023g` = Tab 3 7.0 3G, same PXA986 platform).
- Kernel: **see `docs/KERNEL-SOURCES-I8200.md`** (5 community kernels compared; recommended base Koloses/kernel_i8200). Also `MasterPlexus/kernel_i8200` (branch `kk4.4`, Linux 3.4.5) — linked from the postmarketOS wiki; also Samsung's official GPL source for GT-I8200 at https://opensource.samsung.com (search "GT-I8200").
- Recovery: CWM for I8200N https://github.com/MasterPlexus/cwm_Samsung_gt-i8200n ; there is **no official TWRP** for the I8200.
- postmarketOS wiki page (hardware facts, notes that mainline is not supported): https://wiki.postmarketos.org/wiki/Samsung_Galaxy_SIII_mini_Value_Edition_(samsung-i8200)
- Tab 3 7.0 (lt023g / lt02wifi) CM trees are the best reference for Marvell PXA986 HALs (gralloc, hwcomposer, audio, camera, RIL).


### 1b. Read from the community tree `MasterPlexus/android_device_samsung_goldenve3g` (shallow clone 2026-12-04, last commit 93fb689, 2015-09-24 — "initial, 4.2 branch"; **not yet verified on the user's phone**)
- `TARGET_BOARD_PLATFORM := mrvl`, `TARGET_BOOTLOADER_BOARD_NAME := PXA986`, `armv7-a-neon`, `cortex-a9`; kernel built from the **lt02** (Tab 3 7.0) source in their notes; `BOARD_KERNEL_BASE := 0x10000000`, `PAGESIZE := 2048`, empty cmdline.
- Partitions (fstab.pxa988, `/dev/block/platform/sdhci-pxav3.2/by-name/`): **SYSTEM** (ext4, `BOARD_SYSTEMIMAGE_PARTITION_SIZE := 0x5F100000` ≈ 1.49 GiB → our ≈ 189 MB system fits), **USER** (= /data, ext4, `encryptable=footer`, 0x148600000 ≈ 5.1 GiB), **CACHE**, **KERNEL** (/boot, 16 MiB), **RECOVERY** (16 MiB), **EFS**, **NVM**, **MODEM**. ⚠ Never write **EFS, NVM, MODEM** (IMEI/calibration/baseband). External SD: `sdhci-pxav3.0/mmc_host/mmc1`.
- Ramdisk rc files: `init.pxa988.rc`, `init.pxa988.tel.rc`, `init.pxa988.usb.rc`, `ueventd.pxa988.rc` (+ recovery/twrp fstabs) — use the **stock** ones from the phone as the base, theirs only as reference.
- Blobs (`proprietary-files.txt`, 310 entries): GPU `lib/egl/libEGL_MRVL.so`, `libGLESv1_CM_MRVL.so`, `libGLESv2_MRVL.so` + `egl.cfg`; audio `audio.primary.mrvl.so` + `audio_path.*.mrvl.so`, `audio_policy.mrvl.so` (ALSA); camera `camera.mrvl.so`; sensors `sensors.mrvl.so`; codecs `libMrvlOmx.so`; **RIL `libmarvell-ril.so`** (Marvell, not Samsung's libsec-ril); Wi-Fi **Marvell SD8787** (`sd8787.ko`, firmware `mrvl/sd8787_uapsta.bin`, module args in their BoardConfig, commented out — they never got Wi-Fi working there).
- Their BoardConfig still has `USE_CAMERA_STUB := true` and `BOARD_USES_GENERIC_AUDIO := true` → that tree is an early, incomplete port; the Tab 3 7.0 (lt02/lt023g) CM trees are the more complete PXA986 reference for HAL configs.

## 2. Safety first (do this before anything is flashed)

1. Get the **stock firmware** for the exact model/CSC (`*#1234#` in the dialer shows PDA/CSC; firmware from Samsung-firmware mirrors) and
   keep it outside the repo. Know how to re-flash it: Odin (Windows) or **Heimdall** (macOS/Linux: `brew install heimdall`; Apple Silicon
   may need a Linux VM/PC — test `heimdall detect` early).
2. Download mode: power off → Vol-Down + Home + Power → Vol-Up. Recovery: Vol-Up + Home + Power.
3. `heimdall print-pit --no-reboot > pit.txt` → partition names/sizes (expect names like `KERNEL`, `SYSTEM`, `USERDATA`, `CACHE`,
   `RECOVERY`). Record them in `docs/SHARED-NOTES.md`. **Never flash a partition whose name you have not seen in the PIT.**
4. Full backup through a custom recovery (CWM above) or `dd` from a root shell: at least `boot`, `system`, `efs`/modem/NV partitions
   (IMEI lives there — losing `efs` is the one unrecoverable mistake).
5. Battery > 60 %, original cable. If the device boot-loops: download mode → re-flash stock.

## 3. What to collect from the phone (stock, rooted or via firmware image)

```
adb shell getprop > artifacts/device/getprop.txt
adb shell cat /proc/cpuinfo /proc/meminfo /proc/partitions /proc/mounts > artifacts/device/proc.txt
adb shell ls -lR /system/lib/hw /system/vendor /system/etc/firmware > artifacts/device/blobs-list.txt
adb shell cat /proc/config.gz | gunzip > artifacts/device/kernel.config   # if CONFIG_IKCONFIG_PROC
adb pull /system/build.prop artifacts/device/
adb pull /init.rc /init.pxa988.rc /ueventd.pxa988.rc /fstab.pxa988 artifacts/device/   # names vary: ls / first
```
`artifacts/` is git-ignored; summarise findings in SHARED-NOTES. From the stock firmware tar: `boot.img` → `unpackbootimg`
(base, pagesize, cmdline, ramdisk offset) → `zImage` + ramdisk (keep the stock init*.rc as the template).

## 4. Plan: lowest-risk path = "our /system on the stock kernel"

Keep the **stock Samsung kernel and boot partition** at first; only `/system` (and the ramdisk later) are ours. Reason: the
Marvell blobs and the kernel were built for 4.2.2 — exactly our userspace base (that is why the project is on 4.2.2).

### 4.1 Device + vendor trees (new, in the source tree, committed on `jbr-dev`)
- `aosp-4.2.2/device/samsung/goldenve3g/` — start from the goldenve3g/lt023g trees, **downgrade** them from CM-11 (4.4) to
  the 4.2 build system (no `PRODUCT_COPY_FILES` with `$(call find-copy-subdir-files)` surprises; check each makefile).
  - `BoardConfig.mk`: `TARGET_ARCH_VARIANT := armv7-a-neon`, `TARGET_CPU_VARIANT := cortex-a9`, `TARGET_BOARD_PLATFORM := mrvl`
    (verify `ro.board.platform`), `TARGET_PREBUILT_KERNEL := device/samsung/goldenve3g/prebuilt/zImage` (stock),
    `BOARD_KERNEL_BASE/PAGESIZE/CMDLINE` from unpackbootimg, **partition sizes from the PIT** (the QEMU board uses 512 MiB —
    the real `SYSTEM` is likely smaller: `make systemimage` fails loudly if it does not fit → see footprint notes in docs/08),
    `BOARD_EGL_CFG` for the MRVL EGL blobs, `USE_CAMERA_STUB := false` only once the camera HAL loads.
  - Product makefile `jbr_goldenve3g.mk`: inherit `full_base_telephony.mk` (it is a phone), copy the stock ramdisk rc files,
    set `ro.sf.lcd_density`, Dalvik heap props for 1 GB (copy from `overlay/device/jbr/qemu_arm/jbr_qemu_arm.mk`),
    and `ro.jbr.compat.maxminsdk=29` (**required**: lets apps with minSdk up to 29 install; the ceiling is Android 10 by user decision, never raise it). Do **not** copy the harness-only
    properties (`ro.jbr.fakesd`) or the QEMU network service (`jbrnet`).
  - Add the product to an `AndroidProducts.mk`; lunch name `jbr_goldenve3g-eng`.
- `aosp-4.2.2/vendor/samsung/goldenve3g/` — `proprietary-files.txt` + `extract-files.sh` (pull from device or stock system.img
  via `simg2img` + loop mount inside the container). Expected blob groups: EGL/GLES (Vivante/MRVL), gralloc + hwcomposer,
  audio (audio.primary + Marvell audio libs), RIL (`libsec-ril.so`, rild), Wi-Fi/BT firmware + `wpa_supplicant` config (chip: verify,
  Marvell SD8777/8787 or Broadcom), sensors, camera, OMX codecs (`libMrvlOmx*`, `media_codecs.xml`), GPS.
- RIL: Samsung RILs usually need a Java RIL subclass (`SamsungRIL`-style, `BOARD_RIL_CLASS`) — look at the Tab 3 3G tree. Start
  without telephony working; Wi-Fi first.

### 4.2 Build (same rules as the rest of the project: inside the container, never on the macOS host)
```
scripts/apply-overlay
scripts/dsh env JBR_LUNCH=jbr_goldenve3g-eng /work/scripts/jbr-make systemimage bootimage
```
(`scripts/jbr-make` / `scripts/jbr-env` set up the 64-bit host build; see docs/02 + HANDOFF pitfalls. First build of a new
product is long: everything is rebuilt for armv7-a-neon.) Outputs are in the `jbr-out` docker volume under
`target/product/goldenve3g/` — copy them out like `scripts/build-qemu-images` does (`docker run -v jbr-out:/o …`).

### 4.3 Flash (start with system only)
- Heimdall: `heimdall flash --SYSTEM system.img --no-reboot` (sparse images may need `simg2img` first depending on the
  bootloader — test with stock first: re-flash the *stock* system.img with the same command and confirm it boots).
- Odin: `tar -H ustar -c system.img > jbr.tar; md5sum -t jbr.tar >> jbr.tar; mv jbr.tar jbr.tar.md5`.
- Recovery zip (CWM) is the most forgiving: wipe data/cache + flash a zip with `system.img`.
- Wipe data on the first flash (TouchWiz data is incompatible with AOSP framework).

### 4.4 Debug loop
`adb logcat -b all`, `adb shell dmesg`, `/proc/last_kmsg` after a reboot, `adb shell dumpsys SurfaceFlinger` (does gralloc/HWC load?),
`logcat -s EGL` (blob load errors = missing symbols → that is what `scripts/native-gap.py` and the bionic compat shims are for).
Boot stuck at the Samsung logo with adb available = userspace problem (good: debuggable). No adb = ramdisk/kernel/fstab problem.

### 4.5 Testing apps on the device
- The corpus tooling (`scripts/corpus-run.py`) drives QEMU through `scripts/qemu_lib.py`. For the device add an adb backend
  (same steps: `pm install`, `monkey -p <pkg> 1`, `logcat -d *:E`, `dumpsys window windows | grep Focus`, `screencap -p`).
  The APKs are in `corpus/apks/` (112) + `corpus/staging/` (40 more, see `corpus/extra2.json`).
- Guest test (Java 8/compat probes): `artifacts/scratch/jv3/T.jar` (source `scripts/staged/guest-test-T.java`) —
  `adb push T.jar /data/local/tmp/t/ && adb shell ANDROID_DATA=/data/local/tmp/t dalvikvm -cp /data/local/tmp/t/T.jar T`.

## 5. Known risks for the device (from the QEMU work)
- **GPU**: QEMU uses Android's software GL; the device uses Vivante blobs. Our `libGLESv3` (GLES3→GLES2 forwarding,
  `frameworks/native`, G1 doc) must forward to the *vendor* GLES2 — check `egl.cfg` and that `libGLESv3.so` resolves.
- **bionic changes** (fortify, API 21 libc symbols, monotonic condvars, `dl_iterate_phdr`) are additive, but vendor blobs were linked
  against stock 4.2 bionic: watch for symbol clashes in `logcat`/linker errors.
- **System partition size**: the image has grown with the compat work (java8 library in core, promoted classes); compare with the PIT.
- **Kernel features** newer userland assumes (spike A2 in docs/05): binder/ashmem are 4.2-era — fine for Dalvik; nothing in the
  ROM so far needs a newer kernel.
- Samsung-specific framework hooks (TouchWiz) are gone: some blobs (e.g. camera, RIL) may expect Samsung framework extras.

## 6. Ground rules (from CLAUDE.md — still apply)
Builds only in the container; changes are patches committed on `jbr-dev` + `scripts/export-patches`; every build failure → `docs/BUILD-LOG.md`;
decisions → `docs/06-risks-and-decisions.md`; keep `docs/HANDOFF.md` current; **write what you learn about the device into
`docs/SHARED-NOTES.md`** so the other agent sees it. No passwords/keys in files.
