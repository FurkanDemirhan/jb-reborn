# A64 M3 / M4: ART and the converted framework on the arm64 image (2026-12-25)

Follows `A64-boot.md` (M1/M2). Test target only; `aosp-art`, `ref`, `overlay` unchanged; `jbr-out-art` read-only.

## Commands
```
scripts/a64/build-userspace.sh && scripts/a64/build-art.sh   # milestone A (needed first)
scripts/a64/scan.sh                                          # once: artifacts/scratch/a64fw (units, files, diags)
scripts/a64/rom/java.sh     # converter over boot class path + system server, then framework/services/legacy-net/compat jars
scripts/a64/rom/build.sh    # native modules + image; runs java.sh if artifacts/scratch/a64/m4/jars is missing
scripts/a64/rom/run-rom.sh  # exit 0 = WINTEST PASS; M3 and zygote output are in the printed log
```
The converted sources and jars are cached in `artifacts/scratch/a64/m4`: remove `jars/` after a change to `aosp-art`, the
converter or `hand-all.py`, and use a new `A=`/`OUT_DIR=` (the C++ diff is applied to a tree once).

## M3: works
The boot class path (12 jars, converted) is compiled in the guest by the arm64 `dex2oat` (4 s, boot.oat 71 MB), then
`dalvikvm` runs `Hello` started from init:
`M3 HELLO from Java, os.arch=aarch64` / `M3 PASS boot.oat mapped executable`.
ART links the ROM's 4.2.2 libcutils/liblog (`jbr_atrace.c` supplies the four 5.1 tracing symbols); ICU 53 is renamed to
`lib*-jbr.so` as on the phone, the framework has its own 4.2.2 ICU. `libssl`/`libcrypto` are the 5.1 ones.

## M4a: converter on everything
- Java: 1,680 places in 155 files, javac clean. C++: 89 files.
- Hand fixes, all in `scripts/a64/hand-all.py`: the 31 javac errors (RenderScript `(int)` casts, CursorWindow map, three
  `toHexString`, AssetManager cookies no longer converted, AudioGroup), `OpenSSLKey.hashCode`, `Binder.execTransact` (two Parcel
  pointers as arguments), handles read into a `jint` local, two constructors the converter cannot follow (KeyCharacterMap, Movie).
- Converter fixes: `class_of` (greedy capture, `FIND_CLASS`), field ids through `GET_FIELD_ID` or a name macro (187 -> 256 ids
  seen), asset cookies excluded (`spec.py`).
- Signature check, 140 entries left: 107 RenderScript (left out); natives with only `JNIEnv*` or unusual definitions that the
  checker cannot match (media `native_init`, VideoEditor, Debug counters, SystemServer.init1); `getFdNative` and
  `nativeGetPixels` are unchanged 4.2.2 code.

## M4b: native
All modules in `rom/modules.txt` build for arm64 (`make rc=0`), including libandroid_runtime, libandroid_servers,
libsystem_server, app_process, installd, libjbrnet. `libmedia_jni` (stagefright), webkit, RenderScript, hwui are not built;
`jars.py` drops their classes from `preloaded-classes`. Target-only source fixes: `rom/hand-native.py`.

`make-patches.sh` refuses a tree with the converted C++; the three new 64bit-clean hunks were appended to the patch directly.

**Open truncations.** The arm64 combo compiles C++ with `-fpermissive`, so pointer-to-int casts only warn:
`grep "loses precision" $OUT_DIR/build.log`. After conversion the built ones left are in AudioRecord/Track, JetPlayer, Camera,
SurfaceTexture, TextureView, MemoryFile, EGL14, MessageQueue-unrelated audio cookies, and AssetManager (small indices, harmless).
Each is a crash when that code runs; none has been looked at further.

**Known API break.** `EGL14.eglGetDisplay(int)` was widened to `(long)` (the converter follows the cast). Apps calling it get
`NoSuchMethodError`. Fix: exclude it in `spec.py` like the cookies. Not done.

## M4c: zygote
Zygote starts, ART runs, `ZygoteInit` is entered and JNI registration begins. State: see the last section.

## To the home screen (estimate)
1. Zygote registration and preload: more of the same small fixes (lookups the converter missed show up one per boot); hours.
2. system_server: input/window/surface handles, the truncation list above, missing services (media, sensors, vold, netd); 1-2 days.
3. Launcher drawing and apps installing (installd + dex2oat, SystemUI, providers, a /data disk instead of RAM): 1-2 days.
4. libmedia_jni/stagefright (or stubs) before apps that touch MediaPlayer; audio/media server.
Rough total 3-5 working days; unmeasured, the second item is the uncertain one.

## Not tested
32-bit: the new `64bit-clean.patch` hunks (GenerationCache, SensorManager, AudioTrack) and `convert.sh`/`jni.py` changes were not
run against a 32-bit build or `check32.sh`. `java.sh` itself was not run end to end (its steps were run one by one).
`run-vm.sh` (milestone A) after the ICU rename. No runtime test of any converted handle beyond what zygote startup touches.

## State at the end of the session (tree `/work/rom7`, converted sources and jars from `m4/`)
WINTEST PASS, M3 PASS; zygote: 89 of 125 JNI registrations pass, then
`Camera-JNI: Can't find android/view/Surface.mNativeSurface` / `a64: JNI registration 89 of 125 failed`.
Cause: `android_hardware_Camera.cpp` looks the field up through a table with `ANDROID_VIEW_SURFACE_JNI_ID, "I"`, which the
converter does not follow. Fix (not done): `hand-all.py`, `"J"` in that table and `GetLongField` where `fields.surface` is read
(the same macro is in MediaRecorder, part of the unbuilt libmedia_jni). Registration 54 of 125 (Movie) was the previous one.
The default tree names were cleared (`/work/rom*.old-m4` in volume jbr-a64 are stale leftovers, safe to delete).
