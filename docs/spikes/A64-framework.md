# A64 spike: what breaks in the framework at 64 bits, and how to convert it (2026-12-25)

Milestone B of the arm64 test userspace. Nothing in `aosp-art`, `ref` or `overlay` was changed; the conversion ran on a copy.
Data: `A64-framework.csv` (one row per site: module, category, file, line, whether 5.1 has it, whether the line is ours).
Tools: `scripts/a64/scan.sh` (rebuilds the CSV) and `scripts/a64/convert.sh` (converts the graphics slice of a copy and checks it).
Scope: the `jbr_qemu_arm` product (software rendering), from its `make -n showcommands` log: the sources really compiled.

## 1. Inventory

| what | count | note |
|---|---|---|
| JNI table entries that carry a pointer | 776 of 3,149 | 599 positions declare a C++ pointer directly (`SkPaint*` under `I`): **no compiler sees these**, they truncate silently; 434 cast |
| `int` field ids holding pointers | 57 of 185 | |
| pointer/int cast sites in C++ (clang arm64) | 1,100 in 208 units | 4,442 of 4,992 units pass `-fsyntax-only` for arm64 |
| Java `int` declarations to widen (boot class path + system server) | 1,616 in 144 files | type flow from the native positions, not names |
| Java places a type change cannot do | 24 `int[]`, 4 collections, 11 library calls, 5 overrides (`hashCode`), 5 arithmetic, 3 other | |
| handle tests `== 0` / `!= 0` | 98 | safe with `long`; **no `> 0` tests, no handle through Parcel or Message.arg1** in Java |
| ARM assembly files | 143 | 64 are libhevc, 32 libvpx/vp9 |
| our own lines among all sites | 42 | |

The earlier rough grep (81 files, 549 natives, 1,500 casts) is replaced by 144 files, 776 natives, 1,100 casts.

Can 5.1's converted code be used? For the 776 JNI entries: 418 exist in the same 5.1 file with `long` exactly where we need it, 102 have
another shape, 70 are not there, 186 are in files 5.1 does not have. So **5.1 is a reference, not a drop-in** for the framework (our
backports and the 4.2 Skia differ): convert ours mechanically. Take 5.1 wholesale only for bionic, linker, ART, pixelflinger, servicemanager.

| module (sites) | JNI entries / casts | 5.1 | size |
|---|---|---|---|
| framework + services Java | 1,616 declarations | reference | converter + ~30 hand fixes |
| libandroid_runtime | 661 / 287 | reference | converter does the graphics half already |
| librs_jni, libRS, libRSDriver | 80 / 152 | reference | leave out |
| libGLES_trace | 0 / 240 | - | leave out (debug tool) |
| libpixelflinger (+static) | 0 / 87 | **use 5.1** (arm64 JIT) | import |
| libmedia_jni, audioflinger, stagefright, effects | 5 + 13 field ids / ~80 | reference | ~3 days hand work |
| libandroid_servers | 28 / 6 | reference | small |
| bluetooth, DRM, TTS, video editor, others | / < 25 each | - | leave out or small |

## 2. Native modules

**4.2.2 has no arm64 at all** (`build/core/combo` has arm, mips, x86; bionic has no `arch-arm64`). Milestone A (`A64-runtime.md`, done in
parallel) already runs 5.1 bionic, linker64, patched ART and libjavacore on arm64 under HVF, built by a make shim, not by the 4.2.2 build.

| module | arm64 | needed for |
|---|---|---|
| bionic, linker | milestone A builds 5.1's; our 17 bionic patches not ported | boot |
| build of everything else | the 4.2.2 build system has no arm64 target | boot |
| ART, libjavacore, ICU | works in milestone A with all our patches; conscrypt, jbrnet, `libjbr_pdf` not built | boot |
| init | 1 cast | boot |
| servicemanager | 7 casts (`binder.c`): use 5.1 | boot |
| libbinder | 6 casts; 64-bit binder protocol already behind `TARGET_USES_64_BIT_BINDER` | boot |
| surfaceflinger, libui, libgui | clean (0 casts; `gralloc.default` 3: `private_handle_t` keeps an address in an int, and it crosses processes) | boot |
| libandroidfw / utils / cutils / input | 12 / 0 / 1 / 0 casts | boot |
| skia | 196 of 198 units clean; drop `memset.arm.S` | boot |
| software GL (libEGL, libagl, pixelflinger) | ARM JIT: use 5.1 | boot |
| hwui | not in this product | leave out |
| openssl | passes syntax, but the 4.2.2 `opensslconf.h` is 32-bit: use 5.1 (as milestone A did) | boot |
| sqlite, ICU | clean | boot |
| libandroid_runtime, android_servers | section 3 | boot |
| audio, media (mediaserver) | 17 casts + ARM inline asm in `AudioResamplerSinc`; codecs mostly have a C path (`ifeq arm`) | apps start |
| AAC (`FDK_archdef.h`), libvpx_vp9 (ARM-only config), webrtc (`typedefs.h`) | refuse arm64 | can wait: drop from the image |
| RenderScript | 32-bit bitcode, ids in `int[]` | can wait |
| V8 3.11 + webkit | **no arm64 backend** (arm, ia32, mips, x64 only) | leave out: apps that open a WebView fail |

## 3. Proof: the android.graphics slice

`scripts/a64/convert.sh` works on a copy:

1. `jni.py` reads every JNI table and function: which `I` is a pointer.
2. `A64.java` (javac tree API) spreads that through assignments, arguments and returns, and rewrites `int` to `long`.
3. `hand-graphics.py`: the one thing a type change cannot do (Typeface's cache is keyed by the pointer: `LongSparseArray`).
4. `cxx.py` makes tables, parameters, returns, field and method ids follow the compiled Java (`javap`).

Result: Java 575 places in 51 files, **0 javac 1.7 errors** (0 before); C++ 32 files, no hand edit.

Checks:
- `cxx.py check` (signature string = Java declaration = C++ parameter type, field and method ids; 412 entries, 766 positions):
  745 mismatches before the C++ step, **5 after**, all 5 also present in the unconverted tree (it cannot resolve the class of a method id).
  23 of 199 field ids have an unknown class and are not verified.
- clang arm64 on the converted files: pointer casts 190 -> 152, **0 left in android/graphics** (the rest: RenderScript 118, EGLImpl 17,
  neven 10, others 7); no new errors, no new 64->32 truncations (31 -> 31). arm32: identical before and after.
- The phone build's own arm gcc 4.6 compiles all 32 converted files with no error and no size-cast warning: one source serves both.

Converter on **everything** (`TABLES= FIELDS= convert.sh`, Java step only): 1,621 places in 144 files, then 31 javac errors in 13
files to fix by hand (24 in RenderScript, 3 CursorWindow, 2 SQLiteConnection, AssetManager, AudioGroup). javac may show more once these
are fixed. The C++ step was not run on everything (it needs compiled classes).

**But do not ship the converted form to the phone.** Hidden fields change type (`Bitmap.mNativeBitmap`, `Paint.mNativePaint`,
`Matrix.native_instance`, `Typeface.native_instance`, `AssetManager.getAssetInt`); apps and their libraries read them as `int` on API 17.
Run the converter when generating the arm64 tree and leave the phone source alone.

## 4. What the corpus can no longer show on arm64 (phone = 32-bit)

- 5 of 375 APKs are arm32-only and do not install (VLC, AnkiDroid, Element, Conversations, SimpleRT).
- 156 load their **arm64** libraries: a different binary from the phone's. Missing-symbol results, our bionic ABI shims and our 4.2.2
  linker patches (GNU hash, packed relocs, RELR, TLS, DT_NEEDED) are not exercised at all. A pass says nothing about armv7 native code.
- ART code generation: the arm64 compiler backend and trampolines, not Thumb2. AOT bugs in boot.oat and app code, and arm-only fixes
  (`upstream-fixes/05`), are invisible. Interpreter, verifier and class linker (our default-method patches) still count.
- JNI calling convention, memory use (heap, LMK, OOM) and all timings do not transfer.
- Unless the converter also builds the phone, framework JNI code differs from the phone's.

Still meaningful: the Java framework API, packages and resources, the 214 APKs without native code.

## 5. Plan

| step | content | size | stop if |
|---|---|---|---|
| M0 | **Before any porting:** time part of the corpus on any stock arm64 Android VM with hardware acceleration | 1 day | the gain is not large: stop here, nearly free |
| M1 | how the framework is built for arm64: a 4.2.2 arm64 target, or the milestone-A make shim grown to ~200 native modules (bionic, linker, ART done) | the largest and least known | not working after a set budget: only scripts are lost |
| M2 | init, servicemanager, binder, SurfaceFlinger, software GL, skia; surfaceflinger draws | ~40 casts + 5.1 imports | |
| M3 | ART + boot.oat for arm64 (`scripts/art` generators) | own rung | |
| M4 | converter on everything; hand list: the javac errors (mostly RenderScript `int[]`), `libandroid_runtime` rest, servers, media; drop webkit, RS, codecs; boot to home | 144 Java files mechanical | |
| M5 | corpus run; compare with a 32-bit run app by app | 1 run | keep only if the differences are explainable |

Risks:
1. M1 (building the native framework) is bigger than everything this spike measured.
2. What the converter cannot see: pointers kept in `int[]`, structs shared as raw bytes, C++ helpers that narrow `jlong` implicitly
   (watch `-Wshorten-64-to-32`), name-exported `Java_` functions (none with a handle-like `jint` name; not type-checked).
3. No WebView without a much newer V8/webkit (or Chromium): the corpus loses whatever needs it.
4. Every new JNI change in the 32-bit tree must still go through the converter.

## Not verified

- This spike built and ran no arm64 binary; all C++ results are syntax-only, with NDK r30 bionic/libc++ standing in for bionic arm64.
  550 units do not pass, many on header differences; errors there can hide further cast sites.
- V8/webkit (1,895 units), chromium_net, LLVM/bcc and developer tools were not compiled.
- Java flow covers the boot class path and system server; apps' JNI tables showed no pointer positions.
- How much faster the corpus gets (M0). Milestone A measured 25x on CPU loops, but `corpus-run.py` also waits fixed times per app
  (8 s settle and more), so the corpus will gain much less.
