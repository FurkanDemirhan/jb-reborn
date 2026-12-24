# GT-I8200Q binary-only drivers (2026-12-23)

## Short answer

- **No kernel module is closed.** All 20 `.ko` files have complete GPL source in our own kernel tree
  (`artifacts/kwork/mod`, base: github.com/zvihell/android_kernel_samsung_goldenve3g, `a74bf172`, GPL-2.0).
- We rebuilt them. **The code is identical to the shipped files.**
- What is closed is **user space** (HALs, daemons, codecs, GPU libraries) and **firmware**.

## Proof for the modules (measured)

Build: `artifacts/kwork/mod-out/build.sh` in `jbr-builder`, config `artifacts/ksm/config-ksm`, toolchain `arm-eabi-4.6`,
`make -j3 zImage modules`. Output: `artifacts/kwork/mod-out/ko/`. No source change was needed.

Compared shipped and built files, all 20 modules:

| Check | Result |
|---|---|
| Functions (machine code, relocated words ignored) | 2036 of 2036 identical |
| Relocations (place, type, target name) in loaded sections | 25,862 of 25,862 identical |
| Data sections | identical; the only different text is the build folder path inside `__FILE__` strings |
| `modinfo` (license, version, parameters, alias, depends, vermagic), imported and exported symbols | identical |

So ioctl numbers, struct sizes and device node names are the same. The shipped vendor modules are also byte-identical
to the stock ramdisk `/lib/modules`. All have `license=GPL`, `vermagic=3.4.5-2848715 SMP preempt mod_unload ARMv7`.

Built-in drivers: the stock `zImage` contains 722 source file paths. All 722 exist in our tree.
This covers only files that put their path into the binary. It does not prove the other files are the same code.

## Kernel modules

"Loaded" is from reading the init scripts, not from `lsmod` on the phone. Source paths are under `drivers/`.

| Module | Function | Loaded | User space partner | Source | Imports / exports |
|---|---|---|---|---|---|
| galcore | Vivante GC1000 GPU, 4.6.9 b4651 | yes, `init.pxa988.rc` | libGAL (4.6.9:4651) | `marvell/graphics/galcore_src` | 198 / 0 |
| mlan | SD8787 Wi-Fi core, v453 | yes, MarvellWirelessDaemon | wpa_supplicant, mlanutl | `marvell/sd8787/wlan_src/mlan` | 8 / 12 |
| sd8xxx | SD8787 Wi-Fi Linux part, v453 | yes, same | same | `marvell/sd8787/wlan_src/mlinux` | 197 / 0 |
| mbt8xxx | SD8787 Bluetooth and FM, M2614110 | yes, same | libbt-vendor (already open) | `marvell/sd8787/mbtc_src` | 105 / 0 |
| geu | crypto engine (`/dev/geu`) | yes, `init.pxa988.rc` | libwtpsp | `marvell/security/wtpsp/drv/src` | 44 / 0 |
| cploaddev | loads and releases the modem CPU | yes, `run_composite.sh` | cploader | `marvell/marvell-telephony/drivers/cp_load` | 24 / 5 |
| seh | modem crash handler | yes | eeh, telmon | `.../errorhandler` | 53 / 0 |
| msocketk | shared memory link to the modem | yes | atcmdsrv, diag, nvm, vcm | `.../shmem/msocket` | 91 / 17 |
| citty | AT command TTYs | yes | libmarvell-ril, atcmdsrv | `.../citty` | 48 / 0 |
| cci_datastub | data channel | yes | RIL | `.../cidatastub` | 47 / 7 |
| ccinetdev | mobile data network interfaces | yes | RIL | `.../ccinetdev` | 23 / 0 |
| cidatattydev | data TTY | yes | RIL | `.../cidatatty` | 49 / 0 |
| diag | modem diagnostics | yes | diag | `.../diag` | 38 / 9 |
| gs_diag | diagnostics over USB | yes | diag | `.../diag` | 14 / 0 |
| usimeventk | SIM card insert/remove events | no script loads it | unknown | `.../usim_event` | 34 / 0 |
| hwmap | raw access to hardware memory | only `hw.sh`, no caller found | nvm, diag open `/dev/hwmap` | `.../hwmap` | 14 / 0 |
| physrw | raw access to physical memory | no | none found | `marvell/physrw` | 12 / 0 |
| cmmb_mxd | CMMB mobile TV (not on this phone) | no | none | `char/maxscend` | 47 / 0 |
| smsmdtv | Siano mobile TV (not on this phone) | no | none | `media/dvb/siano` | 88 / 9 |
| scsi_wait_scan | waits for SCSI scan | no | none | `scsi` | 4 / 0 |

`hwmap` and `physrw` give raw memory access. Do not load them and consider removing them from the image.

Small finding: `init.pxa988.rc` runs `insmod exfat_core.ko` and `exfat_fs.ko`, and `run_composite.sh` runs
`insmod gs_modem.ko`. None of these files exist in the vendor folder or in the stock ramdisk.

## User space (118 ELF files in the vendor folder; 113 go into the image)

`rild`, `libril`, `nfc.PXA986`, `libcups`, `libcupssocket` are in the folder but are not copied.

### A. Open upstream or AOSP source exists (9)

| File | Source | License | How close |
|---|---|---|---|
| rild, libril (not copied), libreference-ril | AOSP `hardware/ril` | Apache-2.0 | stock 4.2; vendor changes not checked |
| libsecril-client (used by lights) | CyanogenMod `hardware/samsung` (from knowledge, not downloaded) | Apache-2.0 | not checked |
| libasound 1.0.23 | alsa-lib upstream; an Android build of 1.0.19 is in `artifacts/device-ref/dt_lt02common_cm101/alsa-lib` | LGPL-2.1 | Marvell changes unknown |
| libxml2 | `aosp-4.2.2/external/libxml2` | MIT | version not compared |
| libcups, libcupssocket (not copied) | CUPS | GPL/LGPL | not checked |

### B. Marvell source from other PXA devices, Apache-2.0 (read only, not built) (7)

| File | Source folder (in `artifacts/device-ref/marvell_hals/`) | Fit |
|---|---|---|
| gralloc.mrvl | `MaxiCM-Private_.../marvell-gralloc` | same Vivante calls as the shipped file; buffer handle layout not verified; still needs libGAL |
| hwcomposer.mrvl | `MaxiCM-Private_.../hwcomposer` | newer generation; needs closed libHWComposerGC |
| libstagefrighthw | `AOSP-Galaxy-Tab-4_.../libstagefrighthw` | small plugin; codecs stay closed |
| lights.mrvl | `AOSP-Galaxy-Tab-4_.../peripheral/lights` | backlight path must change from `lcd-bl` to `panel` |
| sensors.mrvl | `AOSP-Galaxy-Tab-4_.../peripheral/sensor` | light and proximity only in `sensors/`; accel, gyro, compass need work |
| audio.primary.mrvl | `AOSP-Galaxy-Tab-4_.../peripheral/audio/driver` | newer audio design (VRTL); not a drop-in |
| libionhelper | `.../phycontmem-lib/ionhelper` | header is Apache-2.0 |

**Do not commit:** `MarvellWirelessDaemon` and `libMarvellWireless` sources are marked "MARVELL CONFIDENTIAL";
`libHWComposerGC` (`gc_hwc*.cpp`) sources are marked "Vivante confidential". These repos look like leaks.
`libphycontmem` source has a Marvell copyright and no license grant.

### C. No usable source found (about 102)

| Group | Files | Needed for |
|---|---|---|
| GPU | libGAL, libEGL/GLESv1/GLESv2_MRVL, libGLESv2SC, libgcu, libgpucsc, libgputex, libHWComposerGC | all drawing |
| Camera | camera.mrvl, libcameraengine | both cameras |
| Video and audio codecs | libMrvlOmx, libcodec*, libcoda7542*, libipp*, libmiscgen | hardware video |
| Audio | audio_path.*, audio_policy.mrvl, libacm, libacoustic, libmrvlpreprocessing, 3 alsa plugins, Samsung effect libs | speaker, calls |
| Sensors, power | sensors.mrvl (until replaced), power.mrvl, libacdapi_clb, libcpufreq* | sensors |
| GPS | gps.default, libagps_hal | GPS |
| Modem | libmarvell-ril, atcmdsrv, cploader, eeh, nvm, diag, vcm, simal, smdexe, ddexe, connfwexe, telmon, serial_*, hwacc, libMILV, libsimal, libmtelif, libwtpsp* | calls, SMS, data |
| Wi-Fi/BT helpers | MarvellWirelessDaemon, libMarvellWireless, mfgloader, macloader, rfkill, wlandutservice, libphycontmem | radio on/off, MAC |

"No source found" means: not in our trees, not in `device-ref`, and not seen in a short web search. It is not a full search of the internet.

## Firmware

| File | Version | Note |
|---|---|---|
| `mrvl/sd8787_uapsta.bin` (the driver default) | 14.66.35.p37 | **linux-firmware has 14.68.35.p66**, redistributable (LICENCE.NXP), updated 2019-02-28, commit `78d2b16a`. Saved in `artifacts/device-ref/linux-firmware-sd8787/` |
| `mrvl/w8787_wlan_SDIO_bt_SDIO.bin` | 14.0.34.p3 MFG | factory test firmware |
| modem firmware (MODEM partition) | stock | closed, do not touch |
| `etc/rom.bin` | unknown | no user found |

CVE-2019-6496 (remote code execution over the air, CVSS 8.8) names the 88W8787. It was published in January 2019.
The p66 update came one month later. **That it contains the fix is our guess from the date, not proven.**

## What closed code blocks

| Goal | Blocked? |
|---|---|
| Kernel config changes, 3.4.y updates, kernel security fixes | **No.** All modules build from source. |
| Newer GPU driver (galcore) | Yes. It must match libGAL b4651. |
| Newer Android, ART or framework changes | Yes, partly. camera, hwcomposer and RIL blobs expect Marvell's 4.2 ABI. |
| Fixes inside closed daemons, libraries, modem, firmware | Yes, except the Wi-Fi/BT firmware update above. |

Closed for good: GPU libraries, modem firmware and its daemons, Vivante and Marvell codec code, camera engine,
GPS engine, boot loader and TrustZone. Open replacements for GPU or modem are not realistic for Android 4.2.
Sensors, lights and power HALs can be rewritten from the GPL kernel drivers (days, not weeks).

## Newer kernel

### 3.4.113: yes, worth doing

Measured: three-way merge of upstream 3.4.5 → 3.4.113 (kernel.org tarballs) onto our tree, on copies only:

| Files changed upstream | 3152 |
|---|---|
| We did not touch them | 2933 |
| Already the same in our tree | 10 |
| Merged without conflict | 166 |
| **Conflict** | **43 files, 66 hunks** (arch/arm 6, ecryptfs 5, ext4 3, mm, mmc, others) |

Not measured: compile and boot. An automatic merge can still be wrong. The same SoC already has a 3.4.113 tree
(`device-ref/lt02_yahia`), which is a good guide for conflicts. Estimate: a few days with testing. Keep our galcore.
3.4 ended in 2016, so newer security fixes must still be picked by hand.

### 3.10: possible, not worth it (read only)

github.com/AnClark/android_kernel_marvell_pxa1088 is a 3.10 Marvell tree with `CPU_PXA988` and `drivers/clk/mmp/clk-pxa988.c`.
Missing: all `golden` board files, Samsung drivers, and ports of galcore, SD8787 and telephony modules.
Weeks to months of work, and 3.10 is also dead.

### Mainline: no, for this ROM (read only)

- Mainline has no PXA986/988: `arch/arm/mach-mmp` has only MMP2/MMP3, `drivers/clk/mmp` has no PXA988 clock driver.
- PXA1908 (Cortex-A53, related family) is upstream with clocks, pinctrl, MMC, I2C, UART, USB. Its dtsi has no display or GPU node.
- github.com/jakaco/linux-samsung-goyawifi (`87b4e7ec`, 2026-10-30, saved in `device-ref/jakaco_goyawifi_mainline`) runs
  Linux 7.3-rc on a PXA986 tablet (SM-T110) with out-of-tree patches. It uses fixed clocks set by the boot loader, has
  no modem, and its author reports unreliable suspend and Wi-Fi stalls.
- postmarketOS lists the i8200 as not supported (search result text only; the wiki page blocked our fetch).
- Android 4.2 cannot use mainline's open GPU driver (etnaviv) without new Mesa and gralloc work, and the phone would lose calls.

## Next tests on the phone (nothing done yet)

| # | Test | Risk | How to check |
|---|---|---|---|
| 1 | Put the 20 built modules in place of the blobs (copy old ones first) | very low (same code) | reboot; `lsmod` shows the 14 that load today; `dmesg` has no "version magic" or "Unknown symbol"; Wi-Fi scan, BT on, launcher draws, SIM search |
| 2 | Replace `sd8787_uapsta.bin` with p66 (keep the old file) | low to medium: Wi-Fi/BT may not start; calibration may behave differently | cold boot; `dmesg` shows 14.68.35.p66; 2.4 and 5 GHz connect, speed, BT discovery and pairing, coexistence cycles, screen-off `mmc2` wakeups (compare with C108) |
| 3 | Build the open `lights.mrvl` (change backlight path to `panel`) | low: backlight may stay dark, adb still works | brightness slider, screen off/on, button backlight timeout, charging screen |

## Downloads

| Folder under `artifacts/device-ref/` | Source and commit | Size |
|---|---|---|
| `marvell_hals/suyouxin_...` | github.com/suyouxin/android_hardware_marvell `0387f1ea` | 0.3 MB |
| `marvell_hals/adt1-dev_...` | github.com/adt1-dev/android_hardware_marvell `58b6305e` | 0.2 MB |
| `marvell_hals/Nemirtingas_..._display` | github.com/Nemirtingas/android_hardware_marvell_display `2661d270` | 0.8 MB |
| `jakaco_goyawifi_mainline/repo` | github.com/jakaco/linux-samsung-goyawifi `87b4e7ec` | 1.6 MB |
| `linux-firmware-sd8787/` | gitlab.com/kernel-firmware/linux-firmware `main` (`b50f6f2c`): `sd8787_uapsta.bin` (466,592 B, sha256 `bcb10505…0b88`), `LICENCE.NXP` | 0.5 MB |
| `kernel_org/dl/` | cdn.kernel.org linux-3.4.5.tar.xz (sha256 `43c63e7e…a59e`), linux-3.4.113.tar.xz (`c474a1d6…0b4f`) | 128 MB |


Five downloaded repositories (the display one too) held files marked "MARVELL CONFIDENTIAL" or similar. They were deleted on 2026-12-23 and nothing from them is used. Do not download or use them.

Free replacements written from docs/cleanroom/wireless-small.md on 2026-12-23 (staged in artifacts/stage-sFREE, not yet run). `mlanutl` is Marvell's own GPL-2.0 source from nest-open-source.googlesource.com/manifest_repos/drivers, commit `a9df533bba35`, unmodified.
