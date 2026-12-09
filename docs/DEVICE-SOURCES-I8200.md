# GT-I8200 device sources — the most complete set (2026-12-04, rom-agent)

User priority: **completeness over security** (old device). Everything below was shallow-cloned into `artifacts/device-ref/`
(git-ignored) and compared with read-only scripts: `scripts/staged/devicetree-check.sh <dir>` and `scripts/staged/kernel-check.sh <dir>`.
Kernel survey details: `docs/KERNEL-SOURCES-I8200.md`.

## Recommendation (the most complete combination)
| part | use | why |
|---|---|---|
| **Device tree** | **zvihell/android_device_goldenve3g** (`master`, 2020-03-11) | only I8200 tree that configures everything: kernel from source (`TARGET_KERNEL_SOURCE`, `cyanogenmod_goldenve3g_defconfig`), EGL (`BOARD_EGL_CFG`), Marvell Wi-Fi (`BOARD_WLAN_DEVICE := mrvl`), Bluetooth, GPS (`gps.conf`, `mrvl_agps_default.conf`, `mrvl_gps_platform.conf`), `audio_policy.conf`, `media_codecs.xml`, `media_profiles.xml`, `wpa_supplicant.conf`, keylayouts, 7 overlay files, HWComposer + OpenGL renderer; no camera/audio stubs |
| **Kernel** | **zvihell/android_kernel_samsung_goldenve3g** (`master`, 2020-03-11) — *plus* `fs/exfat` and `fs/f2fs` restored from **Koloses/kernel_i8200** | zvihell = Koloses (the widest Samsung-like I8200 drop: golden rev00/rev02, goldennf, lt023g, cs023g, harrison defconfigs) + a ready `cyanogenmod_goldenve3g_defconfig` + cpufreq/scheduler/LZO(zram) work; it dropped exFAT/F2FS which Koloses has (exFAT matters for SD cards). GPU driver galcore 4.6.9 **b4651** (same in all I8200 kernels) |
| **Vendor blobs** | **zvihell/android_vendor_goldenve3g** (168 files) **+ the phone's stock 4.2.2 firmware** | zvihell has the core HALs: `libGAL`, `libEGL/GLESv1_CM/GLESv2_MRVL`, `libGLESv2SC`, `gralloc.mrvl`, `hwcomposer.mrvl`, `libHWComposerGC`, `audio.primary.mrvl` + `audio_path.*`, `audio_policy.mrvl`, `camera.mrvl` + `libcameraengine`, `sensors.mrvl`, `power.mrvl`, `nfc.PXA986`, RIL (`libmarvell-ril`, `libril`, `libsecril-client`), OMX (`libstagefrighthw`), GPS (`libagps_hal`), ALSA (`libasound`). Anything missing (≈310 entries in the MasterPlexus list) → extract from stock |
| **4.2 build-system reference** | **TeamRegular/android_device_samsung_lt02wifi-common** (`cm-10.1` = Android 4.2, 2013-12-07; 320 files) | same SoC (Tab 3 7.0 Wi-Fi): shows how the PXA986 HALs were wired on **4.2** (BoardConfigCommon.mk, bundled `alsa-lib` source, 136 blobs, 9 overlay files, touchscreen idc/kl). Use it whenever the CM-11 tree does something KitKat-specific |
| **Stock ramdisk rc reference** | **dflow81/device_goldenve3g** (2016-09-23) | the fullest set of stock init files: `init_bsp.pxa988.rc`, `init_bsp.pxa988.tel.rc`, `init.pxa988.sensor.rc`, `init_charging.rc`, `lpm.rc` (off-mode charging), `init.trace.rc` — but take the real ones from the phone's boot.img |

Not recommended: MasterPlexus/dflow81 `android_device_samsung_goldenve3g` (`jb4.2`/`kk4.4`/`master` all = the same 2015 commit 93fb689: 23 files, camera + audio stubs, no Wi-Fi/BT — an early forked lt023g skeleton); TeamRegular `lt02wifiue` (13-file wrapper over lt02wifi-common); gr8nole `lt023g` ("incomplete, recovery only"); ProjectT110 `goyawifi` (Tab 3 Lite T110, same platform family — only a second reference, 2021); kernels MasterPlexus (3.4.5, few drivers beyond golden rev02), astrit1 (NFC variant only, clock tweaks).

## Important finding: zvihell targets CM-11 (Android 4.4) with **4.2-era blobs**
Its BoardConfig carries `BOARD_HAVE_PRE_KITKAT_AUDIO_BLOB := true`, `-DMR0_AUDIO_BLOB -DMR1_AUDIO_BLOB`, `-DMRVL_HARDWARE`,
`-DNO_RGBX_8888` and SELinux policy — shims that make 4.2 blobs run on KitKat. **On our 4.2.2 base the blobs are native**: drop the
KitKat shims and SELinux bits instead of porting them (check each `COMMON_GLOBAL_CFLAGS` against what our 4.2 frameworks/av,
native and hardware/libhardware actually ifdef). `cm.mk` inherits `vendor/cm/...` — replace with our product makefile
(`jbr_goldenve3g.mk`, see DEVICE-BRINGUP §4.1). `phone-xhdpi-1024-dalvik-heap.mk` is inherited there; keep our 1 GB heap values.

## How to assemble (device agent)
1. `aosp-4.2.2/device/samsung/goldenve3g` ← zvihell device tree (git history kept: add it as a git project, branch `jbr-dev`).
2. `aosp-4.2.2/kernel/samsung/goldenve3g` ← zvihell kernel; cherry-pick/copy `fs/exfat` (+ Kconfig/Makefile hooks) from Koloses;
   build with `cyanogenmod_goldenve3g_defconfig`; compare with the phone's `/proc/config.gz`.
3. `aosp-4.2.2/vendor/samsung/goldenve3g` ← zvihell vendor, then `extract-files.sh` against the phone/stock firmware for the rest;
   verify `libGAL.so` build = kernel galcore b4651.
4. Rework makefiles for 4.2 (lt02wifi-common cm-10.1 as the model), product `jbr_goldenve3g`.
Licenses: kernel GPL-2.0; device trees mostly Apache-2.0 (check each repo's LICENSE/headers); blobs are proprietary → never commit
them to a public remote.
