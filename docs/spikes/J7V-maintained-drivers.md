# J7V: maintained drivers (Exynos7870-Revived-Beta) or the Android 7 files (Valera1978)? (read-only study, 2026-12-25)

Nothing built, run or flashed. **[M]** measured on a file (readelf/nm/strings/objdump), **[S]** read in source or config, **[G]** guess.
Sources: shallow clones in `artifacts/scratch/j7v/src` (git-ignored). Revived = `lineage-19.1`, kernel `lineage-24.0`; Valera = `cm-14.1`.
Symbol checks: each file's `DT_NEEDED` closure against its sibling files, the r145 image `/system/lib`, and `artifacts/stage-j7load` `libc++` (scripts `elfx.py`, `an.py`, `run1.py`).
A resolved symbol means "can load", not "works".

## Verdict on the idea

**Partly right, and it changes the plan in useful places. Mix the sources part by part; no HIDL runtime.**

- Right [M]: most hardware files are classic libhardware modules (`HMI`) or plain libraries, loadable without HIDL: Mali r28p0, sensors, camera HAL, BT vendor lib, thermal.
  `camera.vendor` names HIDL libraries in `DT_NEEDED` but imports **no** symbol from them (empty stub libraries would do).
- Better than the present plan [M/S]: (1) j7xelte there uses an **open-source TinyALSA audio HAL, device API 2.0**, which is what AudioFlinger 4.2 asks for;
  (2) gralloc is **open source** (module 0.2) and its 39-int handle is the one r28p0 expects (J7G), so no gralloc blob and no blob/driver layout guessing;
  (3) their camera wrapper shows the camera module gives **HAL1** through `open_legacy`; the Valera module has the same entry, so "HAL3 only (?)" in the plan is wrong;
  (4) their kernel is maintained and needs no Mali change for r28p0 (they ship r28p0 on a `R29P0` defconfig; that the pair works there is [G]).
- Not better [M]: that ROM is **arm64**. `rild`, `gpsd`, `cbd`, NFC service and NFC HAL exist only as **64-bit** files, useless in our 32-bit ROM.
  Their `libsec-ril.so` (32-bit) wants HIDL and protobuf symbols. Their camera libraries need more shims than the Android 7 ones.
- "Maintained" is the source code, **not the Samsung binaries** [M, `.note.android.ident`/`.comment`/strings]: Mali new = API 28 (clang 6.0.2), sensors and `libexynoscamera` = API 27,
  camera module, RIL, `gpsd` (dated Feb 2020), NFC = API 29. Valera = API 24 (`gpsd` May 2017). So 2018-2020 builds against 2016-2017 builds; nobody patches either.

## 1. Per part

All HAL files below are 32-bit ARM unless marked. "Miss" = undefined symbols not found (our libs as above). Entry point is `HMI` unless stated.

| Part | File (source) | HAL id, module API (device API) | Miss | HIDL |
|---|---|---|---|---|
| GPU | `libGLES_mali.so` r28p0 (Rev) | EGL lib (its `HMI` is `vulkan`) | 8 C: `__fread_chk __fwrite_chk __ppoll_chk ppoll posix_fallocate isinf feclearexcept fetestexcept`; 5 `AHardwareBuffer_*` resolve only to **stubs** in our `libnativewindow` | no |
| GPU | `libGLES_mali.so` r15p0 (Val) | same | 3 C: `__fread_chk __fwrite_chk ppoll` | no |
| gralloc | linaro `gralloc.exynos7870` (source) | `gralloc` 0.2 [S] | to compile | no (a separate `libGrallocWrapper` is, not needed) |
| gralloc | `gralloc.exynos5.so` (Val) | `gralloc` 0.2 | 5 `ion_*` (from `libion`) | no |
| display | no blob either side; hwc is source | hwc1/hwc2 era [S] | - | composer service only |
| audio | `audio_hw.c` + 4 files, about 5.7k lines (Rev source) | `audio` 0.1 (**2.0**) [S] | to compile; needs `audio_route`, `tinycompress` (not in our tree) | no |
| audio | `audio.primary.universal7870.so` (Val) | `audio` 0.1 (not read) | 3: `__fread_chk __fwrite_chk property_get_int32`, plus about 20 Samsung libraries | no |
| audio | Rev prebuilts `A6LTE/M10LTE_AUDIO` | `audio` 0.1 | 74-76; not used by j7xelte [S] | no |
| sensors | `sensors.universal7870.so` (Rev) | `sensors` 0.1 (1.3: one `movt #0x103`, [G]) | **0** | no |
| sensors | same name (Val) | `sensors` 0.1 (device not read) | **0** | no |
| camera | `camera.vendor.exynos7870.so` + `libexynoscamera{,3}.so` (Rev) | `camera` 2.4 (`HAL_open_legacy` = 1.0) | module 5 (4 `CameraMetadata`, `__fwrite_chk`); libs need exynos libs from source, `CameraMetadata`, a new `GraphicBuffer` constructor, `Fence::wait` | NEEDED only for the module |
| camera | `camera.universal7870.so` + same libs (Val) | `camera` 2.4, same HAL1 entry | module 4 (`CameraMetadata`); libs 26-30 (`CameraMetadata`, `CameraParameters` keys, `ion_*`); exynos helper libs shipped | no |
| Wi-Fi | no `.so`: firmware + nvram both sides; `wpa_supplicant_8` and `hardware/broadcom/wlan/bcmdhd` are in our tree | - | - | no |
| Bluetooth | `libbt-vendor.so` (both), entry `BLUETOOTH_VENDOR_LIB_INTERFACE` | - | 6 termios functions | no (Rev `bluetooth@1.0-impl`: yes, ignore) |
| GPS | `gpsd` (Rev) | daemon, **64-bit** | - | gnss 2.0 |
| GPS | `gpsd` + `gps.default.so` (Val) | `gps` 0.1 | `gpsd` 9 (termios, 4 OpenSSL), HAL 5 (termios) | no |
| RIL | `libsec-ril.so` (Rev), `RIL_Init` | RIL version not read (Android 10 era [G]) | 80: 51 protobuf, 11 HIDL, 10 SAP fields, 8 other | **yes** (OEM radio channel); `libril-samsung` is a pure HIDL server |
| RIL | `libsec-ril.so` (Val), `RIL_Init` | RIL 11/12 [G] | protobuf (49) + `__fread_chk __fwrite_chk in6addr_any signal` | no |
| rild | ours from source | - | Rev one is 64-bit | no |
| modem boot | `cbd` (Rev 64-bit) / Val `ramdisk/cbd` 32-bit **static** | - | 0 | no |
| NFC | Rev 64-bit only / Val `nfc_nci.universal7870.so` | `nfc_nci` 1.0 | 6 | Rev yes |
| video | Rev: linaro OpenMAX source / Val `libOMX.Exynos.*` | OMX | Val AVC decoder 9 (`ion_*`, resource manager, 2 C++ `ColorUtils`, `GraphicBufferMapper::lock`) | no |
| lights | source only (`hardware/samsung`) / none | - | - | yes, rewrite |
| vibrator | none needed: kernel `timed_output`, which our `libhardware_legacy` already writes [S] | - | - | no |
| power, thermal | power: source (`hidl/power`); thermal: `thermal.universal7870.so` (Rev) | thermal `thermal` 0.1 | 0 | power service yes, not needed |

### DT_NEEDED, nodes, properties, kernel

| File | DT_NEEDED (beyond libc, libm, libdl, liblog, libcutils) [M] | Nodes / properties seen in strings [M] |
|---|---|---|
| Mali r28p0 | libc++, libnativewindow, libz | `/dev/mali*`, `ro.vendor.wfdsupport` |
| Mali r15p0 | libc++, libutils, libui, libbinder, libhardware, libion, libz, libstdc++ | `/dev/mali*` |
| gralloc blob | libion, libutils, libc++ | `/dev/graphics/fb0`, `/dev/ion`, `ddk.set.afbc` |
| audio OSS | libtinyalsa, libtinycompress, libaudioutils, libaudioroute, libhardware, libvndsecril-client (source) [S] | ALSA `/dev/snd`, mixer_paths XML, `audio_hal.*` |
| sensors (both) | libutils, libc++ | `/dev/input`, `/sys/class/sensors`, `/sys/class/input` |
| camera (Rev) | libutils, libbinder, libui, libhardware, libion, libcamera_metadata, exynos libs, hwjpeg, c++, (Rev) graphics HIDL + libgui_vendor | `/dev/video*`, `/sys/class/camera/*`, `decon_fb/vsync`; shim preloads `libexynoscamera_shim` [S] |
| libbt-vendor | libc++ | `/dev/ttySAC0` |
| gpsd / gps HAL (Val) | libssl, libcrypto / libandroid | `/dev/gnss_ipc`, `/dev/umts_boot0` |
| libsec-ril | libril(-samsung), netutils, sqlite, hardware_legacy, crypto, librilutils, xml2, secnativefeature, floatingfeature, protobuf, c++ (+ HIDL libs, Rev) | `/dev/umts_ipc0`, `/dev/umts_boot0`, `/dev/umts_rfs0`, `/dev/mbin0`, `persist.ril.*`; rild sockets `rild`, `rild-debug` [S] |
| cbd | static (Val) | `/dev/umts_boot0`, `/dev/mbin0`, `mmcblk0p*` RADIO; `cbd -d -tss310 -bm -mm` in init [S] |

Kernel `exynos7870-j7xelte_defconfig` [S]: `MALI_R29P0` (r15p0 and r28p0 trees present), `ION_EXYNOS`, `BCM4343`/bcmdhd, `BT_BCM43XX`, `SEC_MODEM_SS310AP` + shmem link, `GNSS_SHMEM_IF`, `SEC_NFC`,
`FIMC_IS2`, `EXYNOS_MFC_V10`, `SENSORS_K2HH`, `SENSORS_STK3013`, COD3026X audio, binder devices `binder,hwbinder,vndbinder`, `ASHMEM`, `SECURITY_SELINUX_NEVER_ENFORCE=y`. No `ANDROID_LOGGER`.
32-bit `libsec-ril` against this kernel is **not** exercised by the Revived ROM (their RIL is 64-bit) [G]; stock J7 userspace is 32-bit, so the ioctls should have compat paths [G].

## 2. What the platform would need (sorted by value)

| # | Item | Size / risk | Also helps |
|---|---|---|---|
| 1 | `libc++.so` in the image (already built in `stage-j7load`; 5.1 version satisfied every C++ import of Mali, sensors, camera [M]) | S / low | every Android 7+ blob, any phone |
| 2 | bionic exports: the 8 already written in `jbr_j7.c`, plus `cfmakeraw cfsetispeed cfsetospeed tcflush tcgetattr tcsetattr getifaddrs freeifaddrs in6addr_any signal timespec_get`, `property_get_int32` | S / low | apps with NDK code for API 21+; other Exynos phones |
| 3 | Source HALs ported to 4.2 headers: linaro gralloc + libion_exynos; audio HAL + `audio_route` (drop compress offload); `libbt` from AOSP 4.2.2 `hardware/broadcom/libbt` with their `libbt_vndcfg.txt`; lights (about 100 lines) | M / medium | same SoC family (7870, partly 7580) |
| 4 | Camera wrapper: module 1.0/2.0 for our cameraserver that calls `open_legacy(1.0)`. Use its own `camera_info` copy: a 2.4 module writes past the 4.2 struct | S-M / medium | every Samsung HAL3-module phone with HAL1 |
| 5 | `BufferQueue::query` 12, fb HAL posting with `S3CFB_WIN_CONFIG` (J7G items 4, 6) | S + M / medium | - |
| 6 | RIL 11/12 support: Samsung-aware `libril`/`rild` from Valera era + Java `SamsungRIL` | **L / high** | needed with either blob |
| 7 | protobuf 3.x built against libc++ (and `libsecnativefeature`, shipped by both) | M / low | needed with either blob |
| 8 | Real `AHardwareBuffer` in `libnativewindow` (today stubs), only if r28p0 calls it while drawing [G] | M-L / medium | app compat (NDK API 26) |
| 9 | Sensors 1.x under `SensorDevice` 4.2 (same `activate/setDelay/poll`; `batch` may be required) | S / low-medium [G] | newer sensor HALs |
| - | Only for the Rev camera/RIL blobs: preload shims; HIDL stub libraries for `libsec-ril` | S; M / medium | - |
| - | **Not needed:** hwbinder/HIDL runtime, linker namespaces, SELinux work, audio 3.x in AudioFlinger, camera HAL3 framework, a newer linker | | |

## 3. Recommendation per part

| Part | Take | Why |
|---|---|---|
| Kernel | Revived `lineage-24.0` | maintained; only known change: `ANDROID_LOGGER` |
| GPU | **r28p0 (Rev), try first**; r15p0 as fallback | matches the open gralloc and the maintained kernel. Costs 5 more C functions and the `AHardwareBuffer` risk, which r15p0 does not have. Keep both until R3 |
| gralloc | open source (linaro 7870) with r28p0; Val blob + wrapper with r15p0 | source can be fixed |
| display | own fb HAL, no hwcomposer | unchanged (J7G) |
| audio | **Rev open-source HAL** | device 2.0, matches kernel mixer paths, fixable; blobs need about 20 Samsung libs |
| sensors | Rev file; Val as fallback | both resolve fully; Rev ships with the maintained kernel |
| camera | **Val module + libs** + our wrapper; Rev wrapper as the model | fewer shims; blob age hardly differs in quality [G] |
| Wi-Fi | our `wpa_supplicant`/wlan lib + Rev firmware | both sides carry the same firmware feature string; nothing to port |
| Bluetooth | source `libbt` + Rev `.hcd` (the 43438A1 file is identical on both sides [M]) | ABI is our own |
| GPS | Val | only 32-bit choice |
| RIL, rild, cbd | **Val** `libsec-ril` + static `cbd`, libril/rild from source | 32-bit, no HIDL, older RIL version |
| NFC | skip (FQ likely has no chip [G]); Val if it has | |
| video codecs | software codecs first; then OpenMAX **source** of the 7.x era (`slsi-cm_openmax`) | linaro 19.1 targets Android 12 APIs [G] |
| lights, power | write small libhardware modules | no blob exists |
| vibrator | nothing | already works with `timed_output` |

## 4. SM-J710FQ

Not handled by name anywhere looked: cloned vendor and device trees of both projects (models F, FN, FX, GN, K, MN) and kernel file names [M: grep].
Kernel has `j7xelte` device trees `eur_open_00..04` and `kor_03/04`; `eur_open_04` takes any later board revision (J7G) [S]. Kernel file contents were not searched.
Before flashing: `ro.boot.hardware.revision`, codename, stock `/proc/version` from the phone.

## 5. Revised order

| Step | Where | Pass | Stop / fallback |
|---|---|---|---|
| R0 | phone, read-only | model, revision, `/proc/version`, partitions; EFS + boot + RADIO backup on the Mac | no backup, no flash |
| R1a | **arm64 QEMU** | image with libc++ and the new exports; `dlopen`/`hw_get_module` of Mali (both), sensors, camera, gps, libbt, `libsec-ril` | a file that will not load: take the other source |
| R1b | **Mac build only** | gralloc, audio HAL, `libbt`, lights compile against 4.2 headers | gralloc does not trim cleanly: r15p0 + blob |
| R1c | **arm64 QEMU** | camera wrapper against a fake vendor module (HAL1 open, `camera_info` bounds) | - |
| R2 | phone | maintained kernel + our ramdisk, `adb` | restore boot |
| R3 | phone, **go/no-go** | pbuffer triangle with r28p0, then boot animation | r15p0 + blob gralloc (J7G plan); then stop |
| R4 | phone | touch, Wi-Fi, audio, lights, sensors, Bluetooth | |
| R5 | phone | RIL (Java side can be rehearsed on the emulator with `reference-ril` [G]), camera, GPS, codecs | each can ship missing |

## Biggest unknown

Whether a 2018-2020 Mali r28p0 **draws** through a 4.2.2 `ANativeWindow`: which window queries it makes beyond 12, and whether it needs a working `AHardwareBuffer`. Only the phone answers this (R3).
Second: RIL (version, struct layouts, 32-bit ioctls on this kernel).

## Not checked
RIL version numbers; audio/sensor device versions of the Valera blobs; disassembly of Mali r28p0 window calls; struct layouts anywhere; kernel sources beyond the defconfig and file list; whether any source HAL compiles.
