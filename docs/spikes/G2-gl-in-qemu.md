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
6. Mesa: the EGLImage blit (window surface -> color buffer) leaves black frames; replaced by a read-back copy.
7. libglvnd hides OES entry points from `dlsym` (host crash); Mesa 10-bit/float configs have no Android pixel format.
8. Debian trixie (Mesa 25.0) fails to create ES 1 contexts; bookworm (22.3) works. SurfaceFlinger needs ES 1.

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

RESULTS

## Open

OPEN
