# A64 system: zygote and system_server on the arm64 image (2026-12-26)

Follows `A64-zygote.md`. Test target only; `aosp-art`, `ref`, `overlay` unchanged; `jbr-out-art` read-only.

## Commands (default trees `/work/rom`, `/work/rom-out`)
```
scripts/a64/rom/java.sh     # converted jars, ~9 min; stops if a public API signature changed
scripts/a64/rom/build.sh    # native modules + initramfs; stops on an unlisted pointer truncation
scripts/a64/rom/run-rom.sh  # exit 0 = WINTEST PASS; M3, zygote and system_server output in the log
  # /data = fresh 2 GB ext4 disk (KEEP_DATA=1), qemu user network, adbd on 127.0.0.1:6555, SECONDS_Z = zygote run time
scripts/a64/rom/shot.py OUT.png   # framebuffer of the running VM, over adb
```
`CHECKJNI=1 scripts/a64/rom/build.sh` builds an image with CheckJNI on.

## Guards
- `scripts/a64/apicheck.py` (in `convert.sh`): a public/protected signature listed in `docs/api-tracker/members.csv` must survive.
  It found 7; all kept (`hand-all.py`): SurfaceTexture(int), EGL14.eglGetDisplay(int) and eglCreatePbufferFromClientBuffer(..int..),
  Parcel.obtain(int), FieldPacker.addI32(int), ScriptC(int, RenderScript).
- `scripts/a64/rom/truncation.py` (in `inner-build.sh`): every int/pointer size warning must be listed there with a reason.
  shortcut: an incremental build only sees recompiled files.

## Result
- M2 `WINTEST PASS`, M3 `M3 PASS boot.oat mapped executable`.
- Zygote: all 125 JNI registrations; `...preloaded 2529 classes`; dies in `Preloading resources...`.
- adbd answers over qemu user networking; installd runs; `/data` is the ext4 disk.

## First blocker: 9-patch chunks
SIGSEGV in `android::Res_png_9patch::fileToDevice()` (libandroidfw), from `NinePatchPeeker::peek`. 4.2.2's `Res_png_9patch`
holds three pointers inside the serialized PNG chunk (aapt wrote 32-bit ones). Android 5.0 turned them into `uint32_t`
offsets (same 32-bit layout). Port that from `ref/android-5.1` (`androidfw/ResourceTypes.{h,cpp}`, `NinePatch.cpp`,
`NinePatchPeeker`, skia's users of `xDivs`); it belongs in `64bit-clean.patch` and needs a 32-bit check.

## Fixed this round, by kind
| kind | what |
|---|---|
| handle field behind a name macro or table | SurfaceTexture, Camera, TextureView GET_INT/SET_INT |
| int wrapper of a handle | EGL14/EGL15 wrappers, NativeActivity (two natives), MemoryFile mmap |
| direct buffer address cut to 32 bits `(jint) pointer` | nio_utils, util.cpp, GLES*, GLImpl (`64bit-clean.patch`) |
| pointer through a helper taking int (nothing warns) | NativeCrypto `to_SSL_CTX/to_SSL/to_SSL_SESSION`; returns via `.release()` |
| file outside the converted list | bouncycastle `OpenSSLDigest` (written already jarjar-renamed) |
| chain | setup.sh applies hand-only C++ edits too; java.sh walks whole source roots |
| image | installd arm64 cache, env vars, `/data` mounted in `on init`, no battery shutdown, no netd wait, no audio service, legacy TLS (`persist.sys.jbr.tls=legacy`), DRM/MTP/srec not preloaded |

## Harmless truncations
Listed with reasons in `scripts/a64/rom/truncation.py`.

## Left until the home screen
1. 9-patch (above), then the rest of the resource preload and the zygote socket (not reached).
2. system_server: not started at all. Expect more of the same silent kinds (implicit `jlong` -> `int` in C++ helpers: add
   `-Wshorten-64-to-32`-like check, gcc's `-Wconversion` filtered to jlong), missing audio/camera/media paths.
3. SystemUI, launcher, dex2oat through installd (never exercised), a picture (`shot.py` never run).

## Debugging notes
`dmesg` shows PC/LR of a native crash (`print-fatal-signals=1`). Library bases: add to `image/zygote.sh`, before `exec`, a
background loop copying `/proc/$$/maps` to `/data/maps` whenever it grows (no sleep: preload dies in under a second), then
`addr2line -e $OUT_DIR/target/product/qemu_arm64/symbols/system/lib/X.so`. CheckJNI build not tried.

## Limits
- `java.sh` takes sources from the current `aosp-art` but type lists and classes from the scan and `jbr-out-art`: build the
  phone build first after a merge that adds classes. Native files added after the scan are not converted.
- No conscrypt on arm64 (BoringSSL not built): TLS is the legacy 4.2 stack.
