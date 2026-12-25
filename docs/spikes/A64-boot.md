# A64 boot: our native layer on arm64, up to a window through SurfaceFlinger (2026-12-25)

Milestones M1 and M2 of `A64-framework.md`. Test target only; `aosp-art`, `ref`, `overlay` unchanged (read-only lower layer).

## Commands
```
scripts/a64/build-userspace.sh     # milestone A: bionic 5.1, linker64 (needed first)
scripts/a64/rom/build.sh           # native modules + initramfs      (new tree: A=/work/a4x OUT_DIR=/work/a4outx)
scripts/a64/rom/run-rom.sh         # boot under HVF; exit 0 = "WINTEST PASS"   (OUT_DIR=... for another build)
scripts/a64/rom/check32.sh         # inside the builder container: the clean patch still builds for 32-bit ARM
scripts/a64/rom/make-patches.sh    # inside the container: regenerate both patches from the overlay
```
Proof line: `WINTEST PASS fb 640x480 16 bpp: inside 32,192,96 (drawn 32,192,96) outside raw 0x0`.

## M1 decision: an arm64 target in the 4.2.2 build system, on an overlay of aosp-art (not the make shim)
1. M3/M4 need Java libraries, aapt, aidl, jni and image rules: the 4.2.2 build has them; the shim would have to copy them all.
2. An arch is one combo file + a board config; the framework's `Android.mk` files work unchanged (`ONE_SHOT_MAKEFILE` picks directories).
3. Arch-specific `ifeq ($(TARGET_ARCH),arm)` blocks fall back to C by themselves.
4. bionic/linker64 (and later ART) come as prebuilts from milestone A: their 5.1 makefiles need 5.1 build features.
5. overlayfs gives a full writable "copy" without copying the tree; only changed files are stored.

## What the tree copy is (scripts/a64/rom/setup.sh)
- `tree/`: combo `TARGET_linux-arm64.mk`, product `jbr_qemu_arm64` (inherits `jbr_qemu_arm`), bionic prebuilts, `wintest`.
- Mounted over the tree: 5.1 bionic (headers) and 5.1 pixelflinger (arm64 JIT, own `Android.mk`).
- `jbr-a64/kheaders` (4.2.2 kernel headers, searched last) for headers 5.1 dropped (`android_pmem.h`).
- `/system/lib64` is a symlink to `lib` in the image, so no install path or HAL path had to change.
- `modules.txt` (directories), `goals.txt` (installed files; module-name targets would also build host variants).

## Patches
- `scripts/a64/patches/64bit-clean.patch` (16 files): right for both word sizes, 32-bit behaviour unchanged. servicemanager
  `(unsigned)` pointer casts (without it binder returns EFAULT), libEGL no-context hook table filled with pointers instead of
  memset32, libagl TLS slot / vertex size / casts, `private_handle_t::base` pointer-sized (6 ints on 32-bit as before, 8 on
  64-bit), BBinder extras cmpxchg on a pointer, arm64 atomics header, no ARM TLS assembly on aarch64, `syscall()` for
  reboot/ioprio on LP64, fs_mgr `getline` renamed, `asm/page.h` guarded.
- `scripts/a64/rom/arm64.patch` (6 files): init on bionic 5.1's property area, no GLES tracing, no compiler-rt, libpng
  without clang, libcorkscrew stub without `-Werror`.
- 5.1's servicemanager was **not** imported: ours already speaks protocol 8, only casts were wrong (smaller than section 1 said).

## Result
38 native modules built from source (+6 bionic prebuilts): liblog, libcutils, libutils, libbinder, libui, libgui, gralloc,
libhardware, libsync, libz, pixelflinger (5.1), libagl, libEGL, GLESv1/v2, surfaceflinger, servicemanager, init, skia and its
codec libraries. In the VM: our init (properties, ueventd, kernel logger), servicemanager, SurfaceFlinger with PixelFlinger 1.4
on the vfb, a window drawn by `wintest`. A clean native build takes about 2 minutes at 4 jobs.

Remaining cast warnings were read: all are small integers (error codes, config indices, handles) stored in pointer types.

## Not tested
- GLES2, hardware composer, rotation, more than one window, screencap; `logcat`, `toolbox`, `vold`, `netd`, `installd`.
- skia only compiles and links; nothing has called it on arm64. The pixelflinger arm64 JIT: SurfaceFlinger composed one layer.
- The clean patch on 32-bit was compiled (26 module outputs), not run. In that check tree pixelflinger was built without
  libhardware_legacy and compiler-rt was left out; the patch touches neither.
- init uses its own `init.rc` (scripts/a64/rom/image/), not the ROM's `rootdir/init.rc`.

## Notes
- Once, `mapper.o` was not rebuilt after `gralloc_priv.h` changed (cause not investigated): use a new `OUT_DIR` after header edits.
- Host `acp` is copied from `jbr-out-art` (read-only) instead of being built.
