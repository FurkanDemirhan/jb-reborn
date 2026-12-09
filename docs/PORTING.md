# Porting JB-Reborn to another device (first target after the S3 mini VE: Turkey MEB/FATIH teacher tablets, model unknown, 2026-12-07)

## What is device-independent (already)
- AOSP 4.2.2 base + our framework/libcore/dalvik/bionic patches (`patches/`): compat APIs (API 18-29 stubs, SAF, camera2 Java layer, Java 8 library, TLS 1.2, ...), `overlay/` apps and fonts.
- The ART track (`scripts/art/`, docs/spikes/ART3): userspace only; needs a kernel that runs Android 4.x userspace (3.0-3.4 era is fine).
- QEMU product `jbr_qemu_arm` (`device/jbr/qemu_arm`) = a second, hardware-free target; every generic change is checked there (`scripts/smoke.py`, `scripts/corpus-run.py`, `QEMU_IMAGES=artifacts/qemu_art` for ART).
- Device-specific code in shared projects is gated: SurfaceFlinger plane alpha behind `MRVL_HARDWARE`, Marvell OMX path only for `OMX.MARVELL.*` components, sysfs tweaks only when the node exists. Known leftover: PowerManagerService probes `/sys/class/input/input7` (should scan `input*/name`).

## What a new device needs (the actual work)
1. **Fact sheet** - `scripts/port/collect-device-info.sh` (adb, read-only): SoC, Android build, partitions, bootloader/lock state, kernel version, installed management apps. Decide the path from it.
2. **Path A (preferred, what we did on the S3 mini VE): keep the stock kernel + boot.img + vendor HAL blobs, replace only `/system`.** Works when the stock kernel is >= 3.0 and the stock Android is 4.x (the FATIH tablets are Android 2.3-4.4 era: check). Needs: device tree (`device/<vendor>/<name>`: BoardConfig with partition sizes, `PRODUCT_COPY_FILES` for stock rc files, `proprietary-files.txt` + an extract script that pulls blobs from the user's own tablet), `lunch` product, a recovery/flash route.
3. **Path B: own kernel** only if the stock kernel is too old/locked: needs vendor kernel source (GPL: request it from the manufacturer), defconfig, and the 3.x backport set we keep in `kernel-patches/` / docs/KERNEL-3x-BACKPORTS.md.
4. **Hardware shims** (the part that takes time): lights, sensors, camera HAL formats, audio policy, GPU gralloc/hwcomposer, Wi-Fi/BT firmware loading. Each is a small `hardware/` or `frameworks/av` shim like the Marvell ones in `patches/hardware`, `patches/frameworks/av` (look at those as templates).
5. **Flash tooling by SoC family** (general knowledge, verify per device): Rockchip (rkdeveloptool/upgrade_tool, rkflashtool), Allwinner (sunxi-fel, PhoenixSuit), MediaTek (SP Flash Tool / mtkclient), Samsung (Heimdall/Odin), Intel (fastboot). Always back up every partition first (NVRAM/EFS-like ones especially; see docs/DEVICE-BRINGUP-S3MINIVE.md safety rules).
6. **Ownership/management check**: MEB tablets are state property and may run management/lock software or a locked bootloader; confirm permission with the school/MEB before reflashing, and check the `mdm-candidates` output of the fact sheet.

## Order of work for the tablet (when it arrives, ~mid Dec 2026)
fact sheet -> read the stock partition layout and make a full backup -> boot-test our `system.img` on the stock kernel (Path A) -> fix hardware shims one by one (display, touch, Wi-Fi first) -> optimise for the tablet's RAM (see docs/08, `PRODUCT_PROPERTY_OVERRIDES` for low-RAM) -> ART only after Dalvik is stable.
