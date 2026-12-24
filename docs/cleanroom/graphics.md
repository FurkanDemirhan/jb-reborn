# Clean room: graphics stack of the GT-I8200 (analysis side, 2026-12-23)

Facts in our own words, from static analysis and public source. No decompiled code.
**PROVED** = read in source, a log, a symbol table or the binary (how is stated). **ASSUMED** = not tested.
Nothing here was run on the phone. `K/` = `aosp-4.2.2/kernel/samsung/goldenve3g/` (3.4.113),
`G/` = `K/drivers/marvell/graphics/galcore_src/`. Not legal advice.

## 1. Recommendation

1. **Now, to publish images: keep the Vivante binaries and ship none of them.** An extraction step takes them from
   the user's own stock firmware (option 4). About 100 other closed files (modem, camera, codecs) need the same step
   anyway ([DRIVERS-I8200](../DRIVERS-I8200.md)), so a free GPU stack alone would not make the image blob-free.
2. **Later, optional research: Mesa etnaviv (MIT) in user space on top of our GPL galcore** (a replacement for
   `libdrm_etnaviv` that talks to `/dev/galcore`). No kernel change. Start with a cheap probe (milestone G1) and stop if it fails.
3. Do not backport the etnaviv DRM kernel driver. Do not use software rendering except as a bring-up fallback.

## 2. The GPU

| Fact | Value | Status |
|---|---|---|
| Model / revision | GC1000 (`0x1000`) / `0x5037` | PROVED: galcore boot log (`artifacts/device/fdroid-c53-dropbox.txt:68747`) |
| features / minor 0..4 | `E0286EED` / `E1799EFF BE13B2D9 CA114080 0E0100A1 00000000` | PROVED: same log |
| Pipes | one core with 3D and 2D pipe | PROVED: feature bits decoded with mainline `common.xml.h` |
| Shader | 2 cores, 256 instructions, 576 constants, 8 varyings, 1 pixel pipe | PROVED: same log |
| Present | MMUv2, supertiling, MSAA, ETC1, DXT, 8192 texture and render target | PROVED: bits |
| Absent | HALTI0/1 (so no native ES 3), **linear texture sampling**, full NPOT | PROVED: bits |
| GPU firmware | none; galcore never calls `request_firmware` | PROVED: grep in `G/` |
| Kernel / user version | 4.6.9 build 4651 (GLESv1 library says 4.6.6:4651) | PROVED: `G/hal/inc/gc_hal_version.h`, `strings` |

## 3. Comparison

| | 1a. Mesa + etnaviv DRM backport | 1b/2. Mesa + galcore winsys | 3. Software | 4. Extract blobs |
|---|---|---|---|---|
| GLES 1.1 / 2.0 | yes / yes | yes / yes | 1.1 only (libagl) | yes / yes (as today) |
| Kernel work | large (list below) | none | none | none |
| Camera blob keeps working | **no**: needs galcore (`libcameraengine` uses `libgcu`, `libGAL`) | yes | no GAL-using camera without the blobs | yes |
| Effort (sessions, ASSUMED) | 40-80 | 25-50 | 1-2 | 2-3 |
| Main risk | DRM core backport; camera lost | speed and shader limits | unusable for apps | firmware variants |

### 3.1 Mainline etnaviv DRM on 3.4 (option 1a)
- This exact revision is known to mainline: `etnaviv_gpu.c:423` has a special case for GC1000 `0x5037`, chip date
  `0x20120617` (PROVED). Our chip date is not known.
- Kernel 3.4 has no `dma_fence`, `reservation` or `ww_mutex` headers, and our config has `CONFIG_DRM` off
  (PROVED: missing files, config). Current etnaviv also needs `drm_sched`, `dma_resv`, the component framework and
  device tree (PROVED: identifiers in its source); our board uses board files.
- Work list: enable DRM and PRIME; backport fence, reservation, ww_mutex, component, render nodes and newer GEM helpers
  (or a whole newer DRM core); platform data instead of device tree; GPU clocks, power domain and IRQ from galcore's
  platform code; import of ION dma-bufs; remove galcore.
- A kernel "etnaviv UAPI" module on top of galcore internals is also possible (needs DRM on 3.4), but has no advantage
  over doing it in user space (ASSUMED).

### 3.2 Mesa over galcore in user space (option 1b, the successor of option 2)
- Mesa's etnaviv driver uses about 30 `etna_*` functions of `libdrm_etnaviv` (PROVED: grep of Mesa 17.3). Replace that
  library; keep Mesa's driver.
- `etna_viv` (laanwj, MIT, last commit 2017-11-21) holds in `attic/` an old user-space library for galcore with
  variants per ABI version, including 4.6.9 as used on i.MX6 and OLPC (PROVED: `attic/etnaviv/viv.c` compile switches).
  GC1000 was not checked (ASSUMED). It is a reference for the submit and signal flow, not something to ship.
  **Do not use the `etnaviv/galcore_headers` submodule: many of its files are marked Vivante confidential** (PROVED:
  grep; the clone was deleted). Our ABI source is the GPL kernel.
- Licence: the headers in `G/hal/inc` are GPL-2.0-or-later. A library that lands in every app process should be MIT:
  write own declarations of the ABI (numbers and layouts), do not copy the header files.
- Chip support: etnaviv drives pre-HALTI cores from their feature bits (PROVED: `etnaviv_screen.c`); GC1000 r5037 with
  Mesa 17.x is untested (ASSUMED).
- **Performance risk:** no linear texture support. Mesa renders tiled and, for a linear window buffer, copies it into a
  tiled shadow before sampling (PROVED: Mesa 17.3 `etnaviv_texture.c`). SurfaceFlinger composes such buffers, so each
  updated layer costs one extra copy (about 1.5 MB for a full screen).
- **Shader risk:** 256 instructions. Mesa's TGSI compiler is likely weaker than Vivante's; some app shaders may fail
  (ASSUMED).

### 3.3 Which Mesa builds with Android 4.2.2
| Version | `Android.mk` on Android 4.x | Source |
|---|---|---|
| 17.0.x | has an explicit pre-5.0 path (first etnaviv series) | PROVED: `mesa-17.0.7/Android.mk:37` |
| 17.2+ | stops with "Android 4.4 and earlier not supported" | PROVED: `Android.mk:35-36` |

- In tree: gcc 4.6, C99 plus some C++ standard headers in the state tracker (`<algorithm>`, `<iostream>`, `<limits>`),
  so STLport may need fixes; gcc 4.6 sufficiency is ASSUMED. Our `external/mesa3d` is a pruned 2012 tree, not usable.
- Outside the tree: static NDK build of one `libGLES_mesa.so` (libc++ static, API 17), linking `libcutils`, `liblog`,
  `libhardware`, `libsync` from our build. This also allows newer Mesa with the NIR compiler. NDK r23c reaches API 16+
  (ASSUMED from NDK release notes, not checked today). Build system then is meson plus a cross file.
- EGL: Mesa's `platform_android.c` takes the dma-buf from `handle->data[0]` (PROVED: 17.3), expects `drm_gralloc` helper
  calls and a DRM device node. With galcore there is no DRM node: patch the loader, the winsys and these two calls.
  It waits on acquire fences with `sync_wait`; `-1` fences are fine.
- Cost (ASSUMED): library 4-8 MB against 3.4 MiB for the Vivante files (PROVED: file sizes); more RAM per process for
  the GLSL compiler; kernel reserves stay the same (32 MB GPU, 80 MB ION).

### 3.4 ES 3 translation layer (must keep working)
`libGLESv3` forwards to the ES 2.0 driver and checks for extensions such as `OES_vertex_array_object`,
`OES_texture_3D`, `OES_mapbuffer`, `EXT_instanced_arrays` (PROVED: `gles3_emu.cpp`). It is driver neutral by design, but
the set of extensions and the shader limits change with Mesa. Gate: `tests/gles3-host/gles3check` on the phone with
0 failures, as with Vivante (r111).

### 3.5 Software rendering (option 3)
- SurfaceFlinger 4.2 draws with GLES 1 (PROVED: `SurfaceFlinger.cpp:2820` uses `glOrthof`), so `libGLES_android`
  (Apache-2.0) is enough to composite; the QEMU harness already boots that way (PROVED: spike G1 notes).
- HWUI must be off; ES 2 apps, games, maps and WebGL do not work.
- Frame rate on 2x Cortex-A9 at 480x800: **estimate 15-35 fps** in scrolling, lower with several blended full-screen
  layers (ASSUMED, no measurement). Fallback only. It also breaks the project priority "app compatibility first".

### 3.6 Extraction (option 4)
- All Vivante files and `gralloc`/`hwcomposer` in our vendor tree are **byte-identical to stock I8200QJVUAOI1**
  (PROVED: `debugfs` dump of `stock-fw/system.raw.img` and `cmp`).
- The same compare over all 227 vendor files: 198 same, 19 not in stock `system` (GPL modules, one NFC HAL), **10
  differ**: `diag`, `atcmdsrv`, `nvm`, `eeh`, `libmarvell-ril.so`, three start scripts, `Boerne_DIAG.mdb.txt`,
  `reg_alpha2`. Where those versions come from is not known. Extraction from stock gives stock versions: test them.
- Design: the release image has no vendor blobs; a host script reads the user's `CODE_*.tar.md5`, dumps the listed
  files, checks SHA-256 against a manifest in the repo and writes them into the image before flashing. Refuse an unknown
  hash. An on-device variant only works while stock `system` is still installed.
- Publishing hygiene: `scripts/staged/apply_c65.py` (Marvell OMX path) was written while reading the stock binary's
  disassembly (SHARED-NOTES 2026-12-06). That is not clean-room. Decide before publishing whether to rewrite it from a
  specification.

## 4. Files

Verdict: **a** not needed, **b** open equivalent, **c** new code from a specification, **d** not realistic.
"Free stack" = after option 1b works. In the recommended path today every closed file is simply extracted.

| File | Role | Free stack | Note |
|---|---|---|---|
| `modules/galcore.ko` | GPU kernel driver | b | already GPL source (ours) |
| `egl/libEGL_MRVL.so` | EGL | b | Mesa EGL, MIT; patches in 3.3 |
| `egl/libGLESv1_CM_MRVL.so` | GLES 1.1 | b | Mesa |
| `egl/libGLESv2_MRVL.so` | GLES 2.0 | b | Mesa |
| `libGLESv2SC.so` | shader compiler | b | Mesa GLSL; speed and size risk |
| `libGAL.so` | Vivante user HAL | a for GL, but **d while the camera blob stays** | NEEDED by `libcameraengine`, `libgcu` |
| `libgputex.so` | texture upload helper of GAL | a for GL; follows `libGAL` | NEEDED by `libGAL` |
| `libgcu.so` | 2D/GCU API | a for GL; d for camera | used by gralloc and camera |
| `libgpucsc.so` | colour conversion | d | only `libcameraengine` |
| `libHWComposerGC.so` | GPU/overlay composer | a | SurfaceFlinger composes with GL |
| `hw/hwcomposer.mrvl.so` | HWC HAL | **c** | section 6; can be done now, independent of the GPU |
| `hw/gralloc.mrvl.so` | buffers, framebuffer | **c** with Mesa or software; **d** with Vivante EGL | section 5; the Vivante handle carries per-process Vivante surface objects |
| `libionhelper.so`, `libphycontmem.so` | contiguous memory helpers | c possible, no gain | used by codec and camera blobs |
| `hw/camera.mrvl.so`, `libcameraengine.so` | camera (link the GPU libraries) | d | stay extracted |
| `libGLES_android` (ours) | software GLES 1 | b | AOSP, Apache-2.0, bring-up only |

`libstagefrighthw`, `libcodec*`, `libippimgp`, `libcontrolcsc` do not link the Vivante libraries (PROVED: `readelf -d`)
and are outside this document.

## 5. gralloc specification

### 5.1 Kernel interfaces (PROVED from source)
- `/dev/ion`: heaps are carveout (id 2) and system (id 0), `K/arch/arm/mach-mmp/pxa988.c:610`. Carveout place and size
  come from `ioncarv=` (`:661`); the phone boots with `80M@0x09000000` (boot log). `heap_mask` selects by heap id
  (`K/drivers/gpu/ion/ion.c:440`).
- `ION_IOC_SHARE` gives a dma-buf fd; `ION_IOC_IMPORT` takes it in another process. Mappings without the CACHED flag are
  write-combined (`ion.c:934`).
- `ION_IOC_CUSTOM` + `ION_PXA_PHYS` (1) returns physical address and length for a handle
  (`K/drivers/gpu/ion/pxa/pxa_ion.c:29`, `K/include/linux/pxa_ion.h`).
- `ION_PXA_SYNC` (2) cleans and invalidates a range. The argument is `{int fd; ion_handle*; offset; len; dir}`, the code
  uses **the handle**, and it needs a mapping of the buffer in the calling process (`pxa_ion.c:47`, `ion.c:837`); such
  mappings are recorded only for flags CACHED plus CACHED_NEEDS_SYNC.
- No sync fences: `CONFIG_SYNC` is off. Return `-1` for every fence.

### 5.2 Framebuffer (`/dev/graphics/fb0`, pxa168fb)
- 480x800, 60 Hz, one graphics layer; `board-golden-display.c:60`. 3 buffers normally, 2 in recovery (`:499`).
- Alignment used by the driver: width 16, height 4 (`:506`); 480x800 needs no padding. `line_length` =
  `xres_virtual * bpp / 8` (`pxa168fb.c:910`) = 1920 at 32 bpp.
- Format is chosen from the `fb_var_screeninfo` colour offsets (`pxa168fb_common.c:476`). Default is RGBA with a
  hardware red/blue swap; stock gralloc offers `persist.sys.display.format`, and we set `1` = BGRA (BUILD-LOG). New code:
  program BGRA8888 and report `HAL_PIXEL_FORMAT_BGRA_8888`.
- Post with `FBIOPAN_DISPLAY` (`pxa168fb.c:1016`). The driver waits for vsync itself (`wait_vsync` is on at probe,
  `:2552`; with 3 buffers it waits when the second flip arrives inside one frame).
- Blank/unblank: `FBIOBLANK` (`pxa168fb.c:975`).
- AOSP `hardware/libhardware/modules/gralloc/framebuffer.cpp` (Apache-2.0) does all of this; change the buffer count to 3.

### 5.3 Allocation rules
Observed in the stock HAL (PROVED: static analysis). Width and height are first aligned to 16 and 4, then per format.
Returned stride (pixels) = aligned width.

| Format (value) | width / height alignment | bytes |
|---|---|---|
| RGBA_8888 1, RGBX_8888 2, BGRA_8888 5 | 16 / 4 | w*h*4 |
| RGB_888 3 | 16 / 4 | w*h*3 |
| RGB_565 4, RGBA_5551 6, RGBA_4444 7 | 16 / 4 | w*h*2 |
| YCrCb_420_SP 0x11, BLOB 0x21 | 16 / 4 (then width 2) | w*h*2 (more than 4:2:0 needs) |
| YV12, and 0x13 (vendor 4:2:0) | 64 / 64 | w*h*3/2 |
| YCbCr_422_I 0x14, 0x16 | 16 / 32 | w*h*2 |
| YCbCr_422_SP 0x10 | 16 / 4 | about w*h*2 (exact rounding not needed) |
| other | | `-EINVAL` |

- ION request: length rounded to 4096, alignment 4096, carveout heap only, flags CACHED plus NEEDS_SYNC.
- Stock splits by usage: framebuffer (`HW_FB`) goes to fb memory; `HW_RENDER` buffers (without usage bit 31) become
  Vivante video-memory surfaces from the 32 MB GPU reserve; everything else comes from ION.
- New code: put **everything** except the framebuffer in ION (physically contiguous, so GPU, display and video engine can
  all take it). Size for supertiled GPU targets is Mesa's business; window buffers stay linear.
- Other consumers: overlay start address 64-byte and pitch 8-byte aligned (kernel warning, `pxa168fb_common.c:735`);
  CODA video engine needs contiguous memory and, going by the stock rules, 64x64 for YV12 (ASSUMED that this is why).
- Lock/unlock: with a cached mapping, call `ION_PXA_SYNC` after CPU writes and before CPU reads. How stock keeps caches
  coherent here was not determined.
- ION carveout is 80 MB and also feeds camera and codecs; 32-bit 480x800 buffers are 1.5 MB each. Watch for `ENOMEM`
  when surfaces move from GPU memory to ION (ASSUMED risk).

### 5.4 Handle layout (only what others read)
`native_handle`: 2 fds, 32 ints. Our `OMXNodeInstance.cpp:574` checks exactly that, `data[2] == 0x03141592`, and reads
`data[4]` = size and `data[8]` = physical address. Keep these, plus `data[0]` = ION dma-buf fd (Mesa reads it).
Everything else is private. Stock also stores flags, offset, mapped base, owner pid, format, aligned width and height,
then Vivante objects. **Unproven:** whether `camera.mrvl` or a codec blob reads handle fields directly (camera imports
only `GraphicBufferMapper` lock/unlock; test camera and hardware video).

### 5.5 HAL surface
Module id `gralloc`, file `gralloc.mrvl.so` (`ro.board.platform=mrvl`); `alloc`, `free`, `register/unregister`, `lock`,
`unlock`, and the `fb0` device (`post`, `setSwapInterval`). `perform` is empty in stock. Base: AOSP default gralloc
(Apache-2.0), replacing ashmem with ION.

## 6. hwcomposer specification (small, no GPU dependency)

- HWC API 1.0. `prepare`: every layer `HWC_FRAMEBUFFER`. `set`: `eglSwapBuffers` on the given display and surface; all
  fence fds `-1`. `blank`: `FBIOBLANK` on fb0. Only the primary display.
- Vsync (PROVED: `pxa168fb.c`): write `u1` / `u0` to `/sys/class/graphics/fb0/device/vsync` to enable/disable
  (`:2010`); `poll()` for `POLLPRI` on `.../device/vsync_ts` (`sysfs_notify`, `:1973`), seek to 0 and read one hex number:
  nanoseconds of `CLOCK_MONOTONIC` (`pxa168fb_common.c:1981`, `pxa168fb.c:2034`). That is Android's vsync time base.
- Our `hwcomposer.h` has an extra Marvell `alpha` field under `MRVL_HARDWARE`. New code built against our header is
  consistent either way; drop the field once the stock HWC is gone.
- No HWC module at all also works (the phone ran like that early in bring-up), with software vsync.
- Video overlay: **not in the first version.** It is a second fb device with `FB_IOCTL_FLIP_VSYNC` taking
  `struct _sOvlySurface` (format, source and zoom size, pitches, screen offset, physical address);
  `K/arch/arm/plat-pxa/include/plat/fb_ioctl.h`, `pxa168fb_ovly.c:283`, `pxa168fb_common.c:888`. Device number: phone
  question 4.

## 7. Milestones

### E1 (recommended, first): image without blobs, 2-3 sessions
Work: manifest (path, SHA-256, firmware id), extraction and injection script in `scripts/`, build option that leaves
the vendor files out.
**Go:** the public image contains no file listed in the manifest; the script rebuilds an image from
`CODE_I8200QJVUAOI1*.tar.md5` on a clean checkout; all hashes match; that image boots on the phone and passes the
hardware checklist items that pass today (GPU, camera, video, Wi-Fi, modem scan).
**No-go:** any stock version of the 10 differing files breaks telephony and has no open or redistributable source.

### H1 (optional): free hwcomposer, 1-2 sessions
Go: `dumpsys SurfaceFlinger` shows the module, vsync interval 16.7 ms +/- 0.5 (software-visible in Choreographer), screen
off/on 20 times, no new dmesg errors.

### G1 (research gate for a free GPU stack), 2-4 sessions
A stand-alone command-line program with own MIT declarations of the galcore ABI: open `/dev/galcore`, query identity,
attach, allocate ION memory, map it by physical address (`gcvHAL_MAP_USER_MEMORY`, `gc_hal_kernel.c:1447`,
`gc_hal_kernel_os.c:6893`), build a command buffer that fills a 64x64 surface (2D or resolve engine, registers from
etnaviv's MIT `rnndb` headers), `gcvHAL_COMMIT`, event signal, read back.
ABI entry points: ioctl `30000` (`gc_hal_driver.h:44`); commands QUERY_CHIP_IDENTITY, ATTACH, COMMIT, EVENT_COMMIT,
USER_SIGNAL, ALLOCATE/LOCK video memory (`gc_hal_kernel.c:1090-2017`).
**Go:** right pixels and a signalled fence 1000 times in a row, also with the launcher drawing at the same time, no GPU
reset or galcore error in dmesg.
**No-go:** no correct result after 4 sessions, or GPU hangs that need a reboot. Then stay with option 4.

### G2-G4 (only after G1)
G2: Mesa winsys plus surfaceless triangle and textured quad (5-12 sessions). G3: free gralloc plus Android EGL,
SurfaceFlinger and launcher on screen (6-12). G4: HWUI, corpus apps, `gles3check`, frame times against Vivante (10-25).
**G4 go:** same corpus result as with Vivante and median frame time no worse than 1.5 times.

## 8. Questions for the phone (read-only; run and paste the output)

```sh
adb shell getprop ro.build.version.incremental                       # 1 firmware id
adb shell cat /proc/driver/gc                                        # 2 chip and GPU memory (gc_hal_kernel_driver.c:342)
adb shell cat /proc/cmdline | tr ' ' '\n' | grep -E '^(ioncarv|reserve_gpu|disp_start_addr|cma)='   # 3 (filtered: no serial)
adb shell 'for f in /sys/class/graphics/fb*; do echo $f; cat $f/name $f/virtual_size $f/bits_per_pixel $f/stride; done'   # 4
adb shell ls -l /dev/galcore /dev/graphics /dev/ion                  # 5
adb shell dumpsys SurfaceFlinger                                     # 6 extensions, buffer formats, strides
adb shell dumpsys meminfo surfaceflinger; adb shell cat /proc/meminfo   # 7
adb shell su -c 'cat /sys/kernel/debug/ion/carveout_heap'            # 8 carveout use with camera open (needs root)
adb pull /proc/config.gz /tmp/i8200-config.gz && gzcat /tmp/i8200-config.gz | grep -E 'CONFIG_(SYNC|DRM|ION|DMA_SHARED_BUFFER)\b'   # 9
adb shell 'md5 /system/lib/libGAL.so /system/lib/egl/libGLESv2_MRVL.so /system/lib/hw/gralloc.mrvl.so'   # 10
adb shell dmesg | grep -iE 'galcore|pxa168fb'                        # 11 (chip date is not printed; see 2)
```
Expected for 10: `cc92dd3ad553622dd54cdcf5f20afa5c`, `0948408aea664af3e9a0ffc85c04e94e`,
`f5e00064184129286e6987b2989d742b` (PROVED local copies).

Not read-only, only if a software-rendering number is wanted: build `libGLES_android`, put a backup `egl.cfg` aside,
and measure with `dumpsys SurfaceFlinger --latency`. Ask for a written step list first; a mistake gives a black screen.

## 9. Sources and hygiene

| Folder in `artifacts/device-ref/gpu/` | URL | Commit | Licence | Size |
|---|---|---|---|---|
| `etna_viv` | github.com/laanwj/etna_viv | `d4c87f6` (2017-11-21) | MIT (parts: envytools MIT) | 16 MB |
| `mesa-17.3` (tag 17.3.9) | gitlab.freedesktop.org/mesa/mesa | `6d88ea9` | MIT | 107 MB |
| `linux-etnaviv` (sparse: etnaviv, uapi/drm) | github.com/torvalds/linux | `204d9a6` (2026-12-22) | GPL-2.0 (uapi MIT) | 21 MB |

Also read online, not saved: Mesa `Android.mk` of 17.0.7, 17.1.0, 17.2.0, 17.3.0 and `platform_android.c` of 17.0.7.

- `github.com/etnaviv/galcore_headers` was cloned, found to hold Vivante confidential notices, and deleted. Only a grep
  and one notice line were read.
- **Open item:** `artifacts/device-ref/marvell_hals/Nemirtingas_android_hardware_marvell_display` still holds
  `libHWComposerGC` sources marked "Vivante confidential". The analyst saw the first 20 lines (notice and include names)
  of a few of its files by accident; nothing from them is used. Implementers must not open it. Owner should delete it.
- Table B of DRIVERS-I8200 rests on repositories that were deleted as suspected leaks; nothing from it is used here.
