# J7G: J7 2016 (j7xelte) graphics and display against JB-Reborn (read-only study, 2026-12-23)

Nothing built or run. Tags: **[S]** read in source, **[M]** measured on a file (symbols, bytes, disassembly), **[G]** guess.
Loading the driver (libc++, bionic symbols, TLS) is another task and is not judged here.

## Verdict

**No stop-the-port problem found in graphics.** Use **Mali r15p0 + Samsung's Android 7 gralloc blob, no hwcomposer**.

| # | Question | Verdict |
|---|---|---|
| 1 | gralloc | go with work: blob allocator fits; its framebuffer device is dead |
| 2 | ANativeWindow | go with work: one missing query (fatal without it) |
| 3 | libui / libutils / libbinder C++ | go: r15p0 imports none of it |
| 4 | hwcomposer | go with work: skip HWC, post to DECON from our own fb HAL |
| 5 | kernel Mali / ION | go with work: defconfig switch; not build-tested |
| 6 | sync fences | go |
| 7 | init / nodes | go (small) |
| 8 | models | open: SM-J710FQ is not named anywhere |

## Smallest work items

**A. "Mali draws a triangle"** (pbuffer + `glReadPixels`; needs no gralloc, window or display)

| # | Item | Size |
|---|---|---|
| 1 | Kernel: `CONFIG_MALI_R15P0=y` instead of `R29P0`; boot; `/dev/mali0` and `/dev/ion` mode 0666 | small (medium if r15p0 no longer builds in lineage-24.0; fallback: Valera1978 cm-14.1 kernel) |
| 2 | Ship `vendor/lib/egl/libGLES_mali.so` + `lib/egl/egl.cfg` + `libion.so`; loader work (other task) | small here |
| 3 | Test binary: pbuffer triangle, read back one pixel | small |

**B. "SurfaceFlinger shows the boot animation"**

| # | Item | Size |
|---|---|---|
| 4 | `BufferQueue::query`: case 12 (`NATIVE_WINDOW_DEFAULT_DATASPACE`) returns 0 | small |
| 5 | Ship blob `gralloc.exynos5.so` (+ `libion_exynos.so` only if something needs it) | small |
| 6 | Wrapper `gralloc.universal7870.so`: forwards the gralloc module to the blob, adds a working `fb0` whose `post` uses `S3CFB_WIN_CONFIG` | medium (about 200 lines) |
| 7 | `HWComposer::release/acquire`: with no HWC call `mFbDev->enableScreen` (wrapper does `FBIOBLANK`) | small |
| 8 | No `hwcomposer.*.so` in the image (also not `hwcomposer.default`) | small |

Later: real HWC (large), lights HAL for brightness (small), video/camera buffer formats (unchecked).

## 1. gralloc

| Fact | Where | Tag |
|---|---|---|
| r15p0 accepts a handle only if `version==12`, `numFds+numInts==37`, int at 0x18 == `0x3141592` | `mali-cm14.so` 0x670210-0x67029c | M |
| It reads fd 0x0c/0x10/0x14, offset 0x24, width 0x2c, height 0x30, stride 0x34, 64-bit `internal_format` 0x90 | same file 0x670458-0x670d00 | M |
| The cm-14.1 blob gralloc writes exactly that layout (object 0xa0 bytes) | `gralloc.exynos5.so`, alloc stores around 0x1986-0x1a38 | M |
| Open source with the same layout: the `USES_EXYNOS7580` branch of linaro `private_handle_t` (offsets computed by hand) | `android_hardware_samsung_slsi-linaro_exynos/include/gralloc_priv.h:98-220` | S + G |
| r28p0 wants 39 ints (linaro lineage-19.1 non-7580 layout), so it cannot share the r15p0 gralloc | `libGLES_mali.so` 0x141e3a-0x141eaa; same header :221-264 | M + S |
| Valera1978 `cm7870` gralloc **source** does not match the driver (no `internal_format`, struct 0x68) although it declares 37 ints. Do not build it | `cm7870/include/gralloc_priv.h` | S |
| Blob is module API **0.2** (0.x), `alloc_device_t` style. 4.2.2 `gralloc_module_t`/`alloc_device_t` match it; the 4.3 `lock_ycbcr` sits in a reserved slot 4.2.2 ignores | blob `HMI` bytes; `aosp-4.2.2/hardware/libhardware/include/hardware/gralloc.h` | M + S |
| Blob needs `ion_open/alloc_fd/import/free/sync_fd` from `libion.so` (all in 4.2.2 libion, same 32-bit sizes), `property_get`, `operator new/delete`; no `std::__1` | blob imports; `system/core/libion/ion.c` | M + S |
| **Blob framebuffer device is unusable:** `post` locks `module->framebuffer` (module+0xb0) and memcpys, but no write to that field was found; `init_fb` only reads screen info and closes fb0 | blob 0x1d80, 0x1f58, 0x209c-0x2122 | M |
| Linaro source has the same hole (`USE_BLIT_FRAMEBUFFER 0`); setting it to 1 gives a CPU copy of every frame | `slsi-linaro_exynos/gralloc/framebuffer.cpp:50-51,105-115,190-201` | S |
| AFBC: blob compresses only if property `ddk.set.afbc` != 0, default "0". Leave it unset: then buffers are linear and DECON can scan them out | blob `check_for_compression` 0x129c | M (DECON cannot read AFBC: G) |

Wrapper (item 6): file name `gralloc.universal7870.so` wins over `gralloc.exynos5.so` (`hardware.c` tries `ro.product.board` before `ro.board.platform`) [S].
Pass the blob's own module pointer to the blob's `open` (it casts it to its `private_module_t`) [M].
Alternative: compile our own gralloc from the linaro source with the 7580 layout (medium; needs trimming of `ycbcr`, newer usage bits, `libion_exynos`) [G].

## 2. ANativeWindow / ANativeWindowBuffer

| Item | 4.2.2 | Android 7 | Android 10 |
|---|---|---|---|
| `ANativeWindow` hooks, order and offsets (`query` 0x54, `perform` 0x58, `dequeue/queue/cancel` with fences 0x60/64/68) | has them | same | same |
| `ANativeWindowBuffer` (`handle` at 0x3c, 32-bit) | same as 7 | same | `reserved[0]`->`layerCount`, adds `uint64 usage`; not needed for r15p0 |
| query codes | 0-9 | 0-15 (`DEFAULT_DATASPACE`=12, `BUFFER_AGE`=13) | 0-21 (13 still `BUFFER_AGE`, defined through `ANATIVEWINDOW_QUERY_*`) |
| perform codes | 0-16 | 0-23 | 0-34 |

[S]: `aosp-4.2.2/system/core/include/system/window.h:82,335`; AOSP tags `android-7.1.2_r1`, `android-10.0.0_r1` (`ref/android-10` has no `window.h`).

What r15p0 calls [M, `mali-cm14.so` 0x66d000-0x675000; the range holds its window functions, other call sites were not searched for]:

| Call | In 4.2.2 | If missing |
|---|---|---|
| query 1, 2, 3, 6, 7, 8 | yes | - |
| **query 12** at surface creation (0x67284c) and after dequeue (0x672014) | **no**: `BufferQueue.cpp:225` returns `BAD_VALUE` | **fatal**: `EGL_BAD_NATIVE_WINDOW`, so SurfaceFlinger gets no surface |
| perform 0 usage, 6 transform, 8 dimensions, 9 format, 14 disconnect | yes | - |
| perform 21 `SET_SHARED_BUFFER_MODE` (0x671558) | no | logged and ignored (only mutable render buffer [G]) |
| `dequeueBuffer`/`queueBuffer`/`cancelBuffer` with fence fd, `setSwapInterval`, `incRef`/`decRef` | yes | - |

Buffer age is computed inside the driver; no timestamp or dataspace *perform* seen. Window/buffer magics are the 4.2.2 ones.
EGL side: the driver lists `EGL_ANDROID_framebuffer_target`, `recordable`, `native_fence_sync`, `image_native_buffer`, `EGL_KHR_fence_sync`, `wait_sync` [M], which covers what 4.2.2 SurfaceFlinger asks for (`SurfaceFlinger.cpp:347-390`) [S].

## 3. libui / libutils / libbinder

`mali-cm14.so` has **no undefined `_ZN7android...` symbol** [M, all 299 undefined symbols listed]. Its mangled imports are only `std::__1` / `operator new` (libc++).
`libui`, `libutils`, `libbinder` are in `DT_NEEDED` only, so class layout, refcount, `Fence`, mapper and vtable compatibility do not matter; the files just have to exist.
The vendor `libGLES_android.so` does import `android::Fence`: do not ship it, ours is built from source [M].

## 4. Display: hwcomposer and framebuffer

HWC source that exists for this SoC [S]:

| Stack | Reports | Verdict |
|---|---|---|
| Valera1978 `slsi-cm_exynos` (lineage-15.1) + `exynos5` + `exynos7870` (cm-14.1) | 1.4 (`libhwc/ExynosHWC.cpp:995-1009`) | exists, needs a back-port to 1.1: `setPowerMode`->`blank`, float `sourceCropf`, 1.4 config calls, several helper libs (about 4.5k lines in the display parts alone). Large |
| `slsi-linaro_graphics` lineage-19.1 `base/libhwc1` + `exynos7870` | 1.4-era hwc1 | larger still (about 8k lines), written for the 39-int gralloc |

No HWC 1.0/1.1 build for 7870 found. Without HWC 4.2.2 still works [S]: `HWComposer.cpp:116-130` requires an fb HAL, `:728-735` waits the acquire fence and calls `fb->post`, VSync is faked by a thread.
`:678-694` does nothing on blank/unblank without HWC, and 3.18 has no early suspend, hence item 7.
The Android 7 ROM itself sets `debug.hwc.force_gpu=1` (`system.prop:28`) [S].

DECON kernel driver (`drivers/video/fbdev/exynos/decon_7870/`, lineage-24.0) [S]:

| Fact | Where |
|---|---|
| `fb_ops` has `fb_pan_display`, `fb_mmap`, `fb_blank`, `fb_ioctl`, `fb_compat_ioctl` | `decon_core.c:3227-3246` |
| `FBIOPAN_DISPLAY` works and waits for vsync; fb memory is 2 screens high (`virtual_y = yres*2`) | `decon-int_drv.c:552-628`; `decon_core.c:3618` |
| `pan` programs `decon->win_regs`, filled by `set_par`: do one `FBIOPUT_VSCREENINFO` first [G] | `decon-int_drv.c:354`, `:597` |
| The fb memory has no exported dma-buf fd, so Mali cannot render into it: pan alone means a CPU copy | `decon_core.c:3065-3209` (no such ioctl) |
| `S3CFB_WIN_CONFIG` takes any ION dma-buf fd (zero copy) and returns a fence fd in `.fence`: close it | `decon_core.c:2600-`, `:3140-3162` |
| Panel is MIPI **video mode** (`psr_mode = <0>`), so no per-frame trigger | `exynos7870-j7xelte_common.dtsi:1391` |
| fbdev colour order is BGRA (`red.offset 16`); with `WIN_CONFIG` the format is stated per buffer | `decon-int_drv.c:456-473` |

Trap: kernel `dma_addr_t` is 64-bit, and `vpp_params` sits inside `decon_win_config`, which changes the ioctl number. The userspace header must use `__u64` as `cm7870/libhwcmodule/decon.h:7` does [S].
Recommended `post`: one `WIN_CONFIG` window (`IDMA_G0`, handle fd, stride*4, `fence_fd=-1`, format from handle int 0x28), then `FBIO_WAITFORVSYNC`. R/B order and IDMA choice to be checked on the phone [G].
Quick throw-away alternative for first light: `mmap` fb0, `memcpy` the locked buffer, swap R/B if needed, pan.

## 5. Kernel: Mali and ION

| Fact | Where | Tag |
|---|---|---|
| `CONFIG_MALI_R15P0` selects `t83x/r15p0/`, release `r15p0-00rel0`, the string inside the blob | `drivers/gpu/arm/Kbuild`; `r15p0/Kbuild:18` | S + M |
| UK version 10.6; a userspace with another major gets 10.6 back and must give up | `mali_kbase_uku.h:69-70`, `mali_kbase_core_linux.c:168-215` | S |
| Valera1978 cm-14.1 j7xelte kernel also used `R15P0` with this blob | its `lineage_j7xelte_defconfig` | S |
| So the pair matches; the exact userspace number was not extracted from the blob | - | G |
| 32-bit processes: Mali `.compat_ioctl`, ION `compat_ion_ioctl`, DECON `decon_compat_ioctl` | `mali_kbase_core_linux.c:1667`, `ion.c:2088-2089`, `decon_core.c:3211-3217` | S |
| Heaps used by gralloc: system `1<<0`, contig `1<<4` (protected only); kernel ids 0 and 4 | `include/linux/exynos_ion.h`; linaro `gralloc.cpp:131-159` | S |
| ION ioctls `'I'` 0,1,4,5,7 with the same struct sizes in 4.2.2 headers (`heap_mask` = `heap_id_mask`, handle pointer = int) | `external/kernel-headers/original/linux/ion.h:246-356`; kernel `uapi/ion.h` | S |
| Not verified: r15p0 still compiles in lineage-24.0 (defconfig builds r29p0) | `j7.config` | G |

r28p0 alternative: `CONFIG_MALI_R28P0`, 39-int linaro gralloc, 5 `AHardwareBuffer_*` imports and many more symbols. No reason to take it.

## 6. Sync fences

Kernel `drivers/staging/android/sync.c` + `uapi/sync.h` and 4.2.2 `system/core/libsync/sync.c` with `bionic/libc/kernel/common/linux/sync.h`: same magic `>`, ioctls 0/1/2, same structs [S].
`.compat_ioctl` present for sync (`sync.c:796-797`) and sw_sync (`sw_sync.c:244-245`). `CONFIG_SYNC`, `SW_SYNC`, `SW_SYNC_USER` on [S].

## 7. Needed before graphics

| Item | Note | Tag |
|---|---|---|
| `/dev/mali0`, `/dev/ion` `0666 system system` | neither is in 4.2.2 `ueventd.rc`; vendor lines in `ueventd.samsungexynos7870.rc:1-2`. Apps import buffers, so 0666 | S |
| `/dev/graphics/fb0` | 4.2.2 default `0660 root graphics` is enough | S |
| `/system/lib/egl/egl.cfg`, `libion.so`, `libsync.so` | | S |
| Firmware, mobicore, power hints | none needed for unprotected drawing | G |
| Backlight | chown `/sys/class/backlight/panel/brightness`; panel lights without it [G] | S |

## 8. Models

| Source | Supports | Tag |
|---|---|---|
| Kernel DTs `j7xelte_eur_open_00..04`, `kor_03/04` | hardware revisions 0..4; `eur_open_04` has `hw_rev_end = 255`, so it takes any later board | S |
| Device tree `lineage-19.1` `init_j7xelte.cpp:87-121` | J710F, FN, K, GN, MN; OTA assert j7xeltexx/j7xelte/j7xeltekk/j7xeltedx/j7xelteub | S |
| SM-J710FQ | **no trace** in the files read (DTs, init, device tree); kernel C sources were not searched | - |

Before flashing: read `ro.boot.hardware.revision`, codename and stock `/proc/version` on the phone. A Turkish FQ board being covered by the `eur_open` trees is likely but unproven [G].

## Sources

Fetched 2026-12-23 as untrusted data, nothing executed: Exynos7870-Revived-Beta `slsi-linaro_{graphics,exynos,exynos5,config}`, `universal7870-common`, `j7xelte` (lineage-19.1), single kernel files (lineage-24.0);
Valera1978 `android_{device,vendor}_samsung_j7xelte` (cm-14.1), `slsi-cm_{exynos,exynos5}` (lineage-15.1), `slsi-cm_exynos7870` (cm-14.1).
Scratch copies: `/private/tmp/claude-501/s/565739991146/scratchpad/ex7870/src/`.
