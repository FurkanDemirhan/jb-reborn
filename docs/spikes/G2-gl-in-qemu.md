# G2 — OpenGL ES 2/3 in the QEMU harness (host GPU bridge)

Status: **prototype works** (2026-12-25, STUB-AUDIT M8). Patch: `artifacts/stage-sGVM/`. Not merged; not built with the AOSP build system yet.

## Choice

| Option | Effort | Speed | ES version | Risk |
|---|---|---|---|---|
| (a) Android 4.2 emulator GL bridge (guest encoders, host renderer) on Mesa llvmpipe | days (prototype: ~1.5 h) | host-native rendering; the limit is the TCP transport | ES 1.1 + 2.0 in the protocol; 3.0 from our G1 layer | low: all code is in the tree, both halves match |
| (b) same, Mesa Zink on VROOOM | (a) + Rust build | ~4-5x slower than (a), measured | same | medium: young driver, missing `VK_EXT_depth_clip_enable` |
| (c) virtio-gpu + virgl/Venus, QEMU inside a Linux container | weeks: kernel DRM driver, guest Mesa for 4.2, new gralloc/hwcomposer | good | 3.x with virgl | high; moves QEMU off macOS, all corpus scripts change |
| (d) software GL in the guest (SwiftShader / Mesa ARMv7) | weeks: port to 4.2 toolchain | very slow (its JIT runs under TCG) | 2.0 / 3.0 | high |

**Chosen: (a).** Only small changes to code that already exists; the guest does less work than with the software renderer because
composition runs on the host too.

## How it works

guest app / SurfaceFlinger -> libEGL -> `libEGL_emulation`, `libGLESv*_emulation` -> TCP 10.0.2.2:22468 ->
(macOS loopback -> container) `jbr-glhost` = the 4.2 `libOpenglRender` -> Mesa EGL surfaceless, GLES 1.1/2.0 (no desktop-GL translator needed).

- Off by default. On with `androidboot.jbr_gl=host`: `init.jbrgl.host.rc` sets `ro.kernel.qemu.gles=1`, `ro.board.platform=hostgl`
  (-> `gralloc.hostgl.so`) and bind-mounts a one-line `egl.cfg` over the software one. libEGL is not changed. Device images are not touched
  (the one shared change, TCP_NODELAY and a `/dev/qemu_pipe` check, is in emulator-only libraries).
- Posted frames are read back and written to `/dev/graphics/fb0` (QEMU `screendump`); `persist.jbr.gl.nofb=1` turns that off.
- The host reports ES 2.0 (`MESA_GLES_VERSION_OVERRIDE=2.0`) and only extensions without own entry points.

## Old-bridge bugs found and fixed (all needed)

1. `eglCreatePbufferSurface` looped `while (attrib_list[0])`; `EGL_NONE` is not 0.
2. EGLConfig is the config index, so the first config is NULL: Flutter says "Could not choose an EGL configuration".
3. `glGetString(GL_SHADING_LANGUAGE_VERSION)` returned NULL (Skia).
4. `rcReadColorBuffer` was an empty stub on the host; its encoder also sent the 3 MB output size as junk.
5. No `TCP_NODELAY` on the client socket: window test 0.6 fps before, 12.9 after (with fix 4).
6. emugen reads `GLsizeiptr`/`GLintptr` (32 bits on the wire) as 64 bits on a 64-bit host: every VBO call failed.
   This is why Flutter first drew only its background (fixed in `scripts/gvm/build.sh`).
7. Mesa: the EGLImage blit (window surface -> color buffer) leaves black frames; replaced by a read-back copy.
8. libglvnd hides OES entry points from `dlsym` (host crash); Mesa 10-bit/float configs have no Android pixel format.
9. Debian trixie (Mesa 25.0) fails to create ES 1 contexts; bookworm (22.3) works. SurfaceFlinger needs ES 1.

## VROOOM + Zink

Builds in 1 minute (rustup stable >= 1.96; trixie's 1.85 is too old). Zink accepts it only with `LIBGL_ALWAYS_SOFTWARE=1`.
Host-side ES 2 benchmark, 5 CPUs, same program (`bench.c`):

| Backend | 1024x768, 8 blended textured layers | small draws/s | centre pixel |
|---|---|---|---|
| llvmpipe | 27.5 fps | 34,500 | 20,22,130,124 |
| Zink on lavapipe | 28.1 fps | 31,900 | 20,22,130,124 |
| Zink on VROOOM | 5.7 fps | 8,700 | 20,21,133,124 |

Keep llvmpipe. Zink adds nothing while the host has no GPU.

## Measured through the bridge (llvmpipe)

| Test (guest, `scripts/gvm/gltest.cpp`) | Result |
|---|---|
| ES 2 pbuffer, client arrays + VBO/index buffer, `glReadPixels` | pass, 390-600 fps |
| Window through SurfaceFlinger, on host GL | pass, 10-14 fps (limit: read-back + TCP) |
| ES 3.0 layer (G1), `#version 300 es` shaders | pass, 317 fps |
| Option off (`androidboot.jbr_gl` absent/other) | boots with the software renderer as before |

| Corpus app | Result in host mode |
|---|---|
| com.vitabytes.meteoweathergr (Flutter) | draws its full UI |
| info.tangential.cone (Flutter) | draws (app bar; empty list) |
| fm.helio (JUCE) | draws the sequencer |
| org.mattvchandler.a2050 | draws, playable screen |
| org.xolatgames.dima.defense, io.github.necrashter.natural_revenge (libGDX) | get an ES 2.0 context, then die on `MediaPlayer.prepare` (no audio in QEMU); drawing not seen |
| cube.run (libGDX) | app's own "libGDX requires API level 19" gate, not GL |
| ch.abertschi.waterme.water_me (Flutter) | Dart "no camera" error, then SIGSEGV in the raster thread; cause not found |

## Open

- `screendump` of the QEMU window stays black in host mode although SurfaceFlinger's picture is right (`screencap` shows it);
  the framebuffer mirror needs debugging. `corpus-run.py` judges screenshots by `screendump`, so fix this or use `screencap` first.
- No full corpus run: apps that pass today on the software renderer may behave differently in host mode. Run both modes and compare.
- water_me crash; libGDX drawing unproven; rotation, video and multi-window not tried.
- Parallel shards: one renderer serves all VMs on one port, never tried with more than one VM; all shards share the display size 1024x768.
- Image sources built by hand (arm gcc 4.6, `srv/guest.sh` in artifacts/scratch/gvm), not yet by the AOSP build.

## Start (after the patch is merged and the qemu_arm image is built)

```sh
scripts/gvm-glhost                       # container, listens on 127.0.0.1:22468
QEMU_APPEND=androidboot.jbr_gl=host QEMU_IMAGES=$PWD/artifacts/qemu_art scripts/qemu-run headless
# guest, for ES 3 apps as on the phone:  setprop persist.sys.jbr.gles3 1; setprop persist.sys.jbr.gles3.apps0 <pkg,...>
scripts/gvm-glhost stop
```
