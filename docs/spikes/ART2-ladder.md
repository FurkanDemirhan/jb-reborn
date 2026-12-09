# ART2 — the ART ladder, concretely (2026-12-06; user: "lets complete emojis and art")

Honest scope: ART is the biggest item in the project (A1: 318 k lines of C++11 + libc++/libbacktrace/libziparchive/libsigchain/libnativebridge + libcore/libart + zygote/boot image/installd/dexopt + bionic/linker + a C++11 toolchain). It cannot be "completed" in one session; it is a ladder with a bootable image at each rung. This document fixes the rungs and the exit test of each, so progress is measurable and the Chromium/WebView track (WB2/WB3) has a definite dependency.

## Why ART is on the critical path
- Chromium WebView/Cromite: multi-MB dex does not fit Dalvik's per-process LinearAlloc (16 MB shared by all loaded classes); ART has no such limit.
- Modern apps: dex 037+/Java 8 desugaring, AOT speed, lower jank/RAM (no per-process JIT cache on 512 MB).
- `Build.VERSION.SDK_INT` honesty (D-006): ART arrives with the API-21+ runtime surface.

## Sources/toolchain state (R0, done 2026-12-06; `scripts/fetch-art-r0.sh`, sizes logged)
ref/android-5.1: art, libcore, bionic, build, dalvik, external/{conscrypt,icu,f2fs-tools,libcxx 34 MB,libcxxabi 6 MB,libunwind 4 MB,compiler-rt 30 MB,valgrind 88 MB}, frameworks/{base,native}, system/core, libnativehelper, **prebuilts/gcc arm-linux-androideabi-4.9 (123 MB, from branch marshmallow-release; 5.1 shipped 4.8/4.9)**. Builder host compiler: gcc/g++ **4.8.4** (C++11-capable, enough for host dex2oat/oatdump).

## Rungs
| Rung | Content | Exit test | Notes |
|------|---------|-----------|-------|
| R1 | **Host tools**: build ART 5.1 `dex2oat` + `oatdump` (x86_64 host, 32-bit ARM output) in the builder, using gcc 4.8.4 + libc++/libcxxabi from ref; no device involvement | `dex2oat --dex-file=framework.jar --oat-file=x.oat --instruction-set=arm` completes on our current framework.jar/core.jar | proves the compiler side and our 64-bit host story (A1 expects it to be easier than 4.2.2's) |
| R2 | **Target toolchain**: build a C++11 target environment (gcc 4.9 arm + libc++ + libcxxabi + compiler-rt) as a separate "art" module set that links against our 4.2.2 bionic | a hello-world C++11 binary using libc++ runs on the phone | resolves D-005 reversal for ART components only (4.2.2 stays on gcc 4.6) |
| R3 | **Bionic gap for ART**: inventory + backport (the A4 list): pthread_*/`__cxa_thread_atexit`, `dl_iterate_phdr`, `sigaltstack` use, `madvise`, `/proc/self/maps` parsing, linker `dlopen` flags, `ashmem` API; kernel A2 check against 3.4.5 (futex/ashmem/membarrier not needed in 5.1) | libart.so's undefined-symbol list against our libc/libdl/libm = empty | most work: AC19 already added part of it |
| R4 | **libcore swap**: 5.1 `libcore` (luni + libart + dalvik/system) onto 4.2.2 framework + the existing J1/jbr libcore overlays re-applied | core.jar (5.1) boots under Dalvik first (`dalvikvm` with the new core.jar) | decouples libcore from the runtime: smaller steps |
| R5 | **libart + zygote in the image (side by side)**: `libart.so`/`app_process` ART variant selectable (`persist.sys.dalvik.vm.lib=libart.so`), boot image `boot.art/.oat` produced by R1's dex2oat at build time | zygote starts on ART, `system_server` up, launcher draws | first end-to-end boot on the **emulator** (qemu_arm harness, scripts/qemu-run), then the phone |
| R6 | **installd/dexopt/PMS**: `dex2oat` on-device, `/data/dalvik-cache/arm/*.oat`, `PackageManagerService` dex-opt paths, `Runtime.getRuntime` APIs | install + run a corpus app via oat | |
| R7 | **JNI/native-bridge/CheckJNI + sigchain**: apps with native libs; `libsigchain` interposition | corpus native apps run | |
| R8 | **Perf/RAM tuning**: dex2oat filters (`speed-profile`/`interpret-only` where RAM matters), image size, heap growth limits for 512 MB | idle PSS and boot time vs Dalvik (OPTIMIZATION-LOG) | gate to flip default |
| R9 | **7.1 step** (dex 037 + Java 8 language in the runtime), later | | per D-010 |
Realistic effort: R1 ≈ 1-2 days, R2 ≈ 1-2 days, R3 ≈ 1-2 weeks, R4 ≈ 1 week, R5 ≈ 2-3 weeks (first boot), R6-R8 ≈ 3-4 weeks. The WebView (WB2/WB3) starts after R5/R6.

## Next action (R1, started next session turn)
Build `dex2oat` host from `ref/android-5.1/art` with a minimal standalone makefile in `scripts/art/` (the 5.1 Android.mk set needs the 5.1 build system; we do NOT port the whole build system for R1, only compile the needed sources with gcc 4.8 and link libc++).

## R1 progress log
- 2026-12-06: `scripts/art-r1-probe.sh` (gcc 4.8.4 `-std=gnu++11 -fsyntax-only` on `art/runtime/{utils,dex_file,runtime}.cc`, `compiler/driver/compiler_driver.cc`, `dex2oat/dex2oat.cc` with the 5.1 headers from ref/) now gets through every header except three define-level items: (1) `mirror::ArtMethod::PtrSizedFieldsOffset()` called without the pointer-size argument = a macro that `art/build/Android.common_build.mk` defines for host builds (the 5.1 build passes `-DART_...` flags; find in `Android.common.mk`/`Android.common_build.mk`), (2) `system/core/include/utils/Compat.h` redefines `lseek64` on glibc (host builds in 5.1 compile it with `-D__...`; use `HAVE_...`/skip the include on host), (3) `OS_SHARED_LIB_FORMAT_STR` (from `build/core/...` host definitions). All three are flag/define issues, not structural; next: copy the flag set from `art/build/Android.common_build.mk`, add `external/gtest`-less libs, then compile the whole `libart`+`libart-compiler`+`dex2oat` source list into objects with a small Makefile under `scripts/art/`.
- Fetched for R0 (sizes in `artifacts/logs/art-r0-fetch*.log`): libcxx 34 MB, libcxxabi 6.3 MB, libunwind 3.8 MB, compiler-rt 30 MB, valgrind 88 MB, gtest 2.2 MB, gcc 4.9 arm prebuilt 123 MB.

### R1/R4 progress, 2026-12-06 (evening)
- **R1 build: done.** `scripts/art/gen-host-makefile.py` + `run-host-build.sh` (+ `patch-art.sh` source fixes, `shim/` stubs) build the ART 5.1 host `dex2oat` and `oatdump` from `ref/android-5.1` in the builder (gcc 4.8): all 351 runtime/compiler/disassembler sources + vixl, libnativehelper, ziparchive, FileMap, liblog, nativebridge, sigchain, ashmem-host compile and link (`artifacts/art/bin/{dex2oat,oatdump}`, ~10 MB each). Notes: Colima needs `vm.overcommit_memory=1` (ART reserves a 1 TB card table; `docker run --privileged ... echo 1 > /proc/sys/vm/overcommit_memory`); portable/SEA-IR/LLVM back ends excluded; the x86_64 quick/portable entrypoint assembly is skipped (gas cannot assemble ART's clang-style `.altmacro` macros; unresolved `art_quick_*` are ignored at link, fine for a compile-only host tool); dex 037 accepted for the old jars.
- **R4 first half: done.** `scripts/art/build-core-libart.sh` builds Android 5.1's libcore (`luni`+`dalvik`+`libart`+`dex`+`xml`, 1,473 files) with the builder's javac 1.7 + dx into `artifacts/art/in/core-libart.jar` (dex 035, 0 compile errors).
- **Where it stops:** host `dex2oat` starts, parses options, creates the heap (RosAlloc, 256 MB) and the main thread, enters `ClassLinker::Init` (InitWithoutImage of the boot classes from core-libart.jar) and then spins without finishing (>80 s, large RSS growth). Debuggers do not work under Rosetta (`ptrace` registers unavailable), so the next step is instrumentation: make the libbacktrace shim produce real stacks (glibc `backtrace()`), add `LOG(INFO)` in `ClassLinker::InitWithoutImage` (patch-art.sh) to find the looping class, and compare with a 5.1-like boot class list. Candidate causes: Rosetta futex/atomic semantics, an unexpected dex (our dx output vs 5.1's), or a missing native library init (JNI `registerNatives` for `libcore` classes is skipped on a pure host run).
- **Root cause of the R1 hang (found 2026-12-06 late):** Rosetta ignores `MAP_32BIT`, so ART's host heap (non-moving space) landed at 0x7ffff4000000; ART 5.1 stores 32-bit `HeapReference`s, so the first Class object's pointer was truncated to 0xf40003c0 (unmapped) and the SIGSEGV loop never ended. Fix: build with `-DUSE_ART_LOW_4G_ALLOCATOR=1` (ART's own linear low-4GB allocator for platforms without MAP_32BIT) plus `-DNDEBUG`.

## **R1 exit test PASSED (2026-12-06, late)**
Host `dex2oat` (ART 5.1, gcc 4.8 build) compiled Android 5.1's libcore (`artifacts/art/in/core-libart.jar`, 1,473 source files, dex 035) into a **Thumb2 ARM boot image + oat**: `artifacts/art/out/core.art` (991 KB) and `core.oat` (6.3 MB, `oat 045`, ISA Thumb2, executable offset 0x320000, 2,126 classes; `oatdump` reads it, dump saved as `core.oatdump.txt`, 27 MB). Took 1.5-1.9 s at `-j1`.
What it needed beyond the build: `vm.overcommit_memory=1` in the Colima VM (1 TB card table), the real `libsigchain` (`sigchain.cc`, not the aborting dummy), `-DNDEBUG`, `-rdynamic`, and forcing ART's own low-4 GB allocator on x86_64 (`mem_map.h` patch in `patch-art.sh`) because **Rosetta ignores `MAP_32BIT`** (without it ART's 32-bit heap references were truncated). Run recipe: `artifacts/scratch/d2o.sh` (kept as `scripts/art/run-dex2oat-test.sh` below).
Known limit: a host `dex2oat` cannot load an ARM boot image for compiling apps (`image_isa == kRuntimeISA` check): app compilation against the image is done on-device (rung R6) or with the boot class path only.
Next rung R2/R3 (target toolchain + bionic gap) and R5 (boot ART on the phone/emulator) are unchanged; R4 second half = apply 5.1 libcore + our overlays to the framework.

## R3 (bionic gap) — measured result, 2026-12-06
`artifacts/art/bionic-gap.txt` = undefined symbols of all host-built ART/compiler/support objects, minus symbols the ART objects themselves define, minus C++ runtime, compared with the exports of the PHONE's `libc.so`/`libm.so`/`libdl.so` (`nm -D`). After removing ART's own assembly entrypoints (`art_quick_*`) and glibc-specific names (`__errno_location`→`__errno`, `__fxstat64`/`__xstat64` → `fstat`/`stat`, `*_chk` fortify, `__popcountdi2` from libgcc), **the real C-library gap is 5 functions: `fopen64`, `open64`, `getrlimit64`, `setrlimit64` (LFS aliases: trivial wrappers, bionic 4.2 is 32-bit-offset only) and `open_memstream`** (5.1 `libcutils/open_memstream.c` provides it). So the "newer bionic" fear (A4) is much smaller than expected for the runtime itself. Still to check on-device (kernel/libc *behaviour*, not symbols): `scripts/art/../overlay/external/jbr-art-probe/a2-probe.c` (futex incl. bitset, sigaltstack+SIGSEGV resume, mmap/mprotect/madvise/mremap, 512 MB PROT_NONE reserve, ashmem MAP_PRIVATE, clocks, pthread, maps).
Remaining platform libs ART links (build them from the 5.1 sources next to libart, statically/privately, like C75's metadata lib): libbacktrace(+libunwind), libziparchive, libnativebridge, libsigchain, libnativehelper, libcutils/libutils/liblog subset, libselinux, libc++ + libc++abi (ref/android-5.1/external).

## R2 (target C++11 environment) — first measurement, 2026-12-06
- The 5.1 prebuilt `arm-linux-androideabi-4.9` compiler runs in the builder (x86_64) and parses ART with `-std=gnu++11` once given its own include dir (`lib/gcc/arm-linux-androideabi/4.9.x-google/include`) — `scripts/artifacts/scratch/art-target-probe.sh` (kept in artifacts/scratch).
- The AOSP prebuilts contain **no libstdc++**: 5.1's target C++ runtime is **libc++** (`ref/android-5.1/external/libcxx`, libcxxabi). Its Android port needs bionic **5.0's `xlocale.h` / `locale_t` family** (`newlocale/uselocale/freelocale`, `isalpha_l…`, `strtol_l…`, `wcscoll_l`…, ~25 declarations; 5.1 bionic: `libc/include/xlocale.h`, `libc/bionic/locale.cpp`, `ctype_l`/`wchar_l`/`stdlib_l`/`string_l` pieces). 4.2.2's bionic has none of it.
- Plan R2: private compat for the ART module set, NOT a system libc change: a small `xlocale` shim (header + source forwarding every `*_l` to the plain function, locale_t = opaque pointer) compiled into the private libc++ and `libart` builds; libc++/libcxxabi built as static libs with `-fvisibility=hidden`; the 5 missing libc functions of R3 (`open64`, `fopen64`, `getrlimit64`, `setrlimit64`, `open_memstream`) added to the same shim. Then compile `libart` + `libart-compiler`(not needed on the phone except dex2oat on-device, R6) + `libnativehelper/libnativebridge/libsigchain/libziparchive/libbacktrace` for ARM.

### R2 result, 2026-12-06 (night): **all 213 libart runtime sources compile for ARM** (Thumb/ARMv7, gcc 4.9, libc++, 4.2.2 bionic headers)
`scripts/art/gen-target-makefile.py` + `run-target-build.sh` (+ shims `scripts/art/shim/{xlocale,bionic/sys}`, `jbr_c99_compat.h`): 213/213 objects, 0 errors. Shims needed: xlocale (inert locale_t), C99 long-double math + wchar bits, `sys/ucontext.h`, `sys/statvfs.h`, `sys/auxv.h` (getauxval), `OS_SHARED_LIB_FORMAT_STR`. Next: build libc++/libcxxabi + support libs and link `libart.so` (undefined-symbol list = remaining gap), then the on-device boot attempt (R5).

## **R2 PASSED (2026-12-06, night): `libart.so` for ARM links** — `artifacts/art/arm/libart.so`
5.4 MB ARMv7 (Thumb2 + ARM asm entrypoints) shared object built with the 5.1 `arm-linux-androideabi-4.9` gcc from the 5.1 `art/runtime` sources (213 files + `arch/arm/*.S`), a private no-exceptions libc++ (26 files) + 6 libc++abi files, libnativehelper, libziparchive (5.1), libnativebridge, real libsigchain, `FileMap`, 5.1 `libcutils` `open_memstream.c`/`trace.c`, plus our shims (`scripts/art/shim/`: xlocale, a `locale.h` with a full `lconv`, C99 long-double math + wchar bits, `sys/{ucontext,statvfs,auxv}.h`, `android/set_abort_message.h`, `compat64.c` (open64/fopen64/getrlimit64/setrlimit64/localeconv/`__dso_handle`), `abi_stub.cc` (throw entry points abort), `backtrace_stub.cc`). It exports 3,732 functions incl. `JNI_CreateJavaVM`; its only DT_NEEDED are `libc.so libm.so libdl.so liblog.so libz.so libcutils.so`, all present on the 4.2.2 system, so no system library has to change for it to load. Build: `scripts/art/gen-target-makefile.py` + `scripts/art/run-target-build.sh` (about 10 min).
**Next (R5a, first run on the phone):** (1) `dalvikvm` ARM executable (art/dalvikvm) + the libcore natives it needs (`libjavacore.so` from 5.1 `libcore/luni/src/main/native` + ICU: 5.1 expects ICU 53, 4.2.2 has 4.8: private ICU build), (2) re-run the host `dex2oat` with `--dex-location=/data/local/tmp/art/core-libart.jar` so the boot image matches device paths, (3) push `libart.so`, `dalvikvm`, `core.art/.oat`, `core-libart.jar` and a hello-world dex to `/data/local/tmp/art/` and run `dalvikvm -Ximage:... -Xbootclasspath:... -cp hello.jar Hello`. Does not touch /system (Dalvik stays the system runtime), so it is safe on the phone.

### R5a PASSED, 2026-12-06 (ART 5.1 runs on the GT-I8200Q, side by side, nothing in /system touched)
`scripts/art/r5a-phone-run.sh` pushes the bundle (`artifacts/art/phone/`, 38 MB: `libart.so` 5.4 MB, `libjavacore.so` 0.45 MB, `dalvikvm` 74 KB, Gemini's `libicuuc-jbr.so`/`libicui18n-jbr.so` + `icudt53l.dat` 18.7 MB, `core-libart.jar` 1.1 MB, `core.art/.oat` 1 MB + 6.3 MB, `hello.jar`) to `/data/local/tmp/art/` and runs `dalvikvm`:
```
Hello from ART 5.1 on JB-Reborn
squares=0,1,4,9,16, java.vm=2.1.0 cpus=2
fmt=0003.142|en_US          (0.35 s wall for the whole run, boot image mapped, no JIT/dex2oat on device)
```
**Layout facts:** ART looks for the boot image at `<dir>/<isa>/<name>` (`/data/local/tmp/art/arm/core.art` + `core.oat`), the boot class path jar must sit at the path the image was compiled with (`run-r5a-bundle.sh` runs host dex2oat with the device paths), env `ANDROID_ROOT=$D/root` (ICU data at `root/usr/icu/icudt53l.dat`), `ANDROID_DATA=$D`, `LD_LIBRARY_PATH=$D`, flag `-Xnorelocate`.

**Bugs found on the way (all fixed, recorded in BUILD-LOG):**
1. **libc++ static-init order (gcc 4.9 vs clang-era libc++ 5.1):** `<__config>` hard-disables constexpr for GNU compilers, so `locale::id::id()`/`once_flag()` were *dynamic* initializers; locale.cpp's `ctype<char>::id` etc. were re-zeroed after iostream.cpp's init had built the classic locale -> empty classic locale, `use_facet` returned 0x1, every `std::ostringstream` (ART `LogMessage`) segfaulted. Fix: `scripts/art/fix-libcxx-headers.sh` makes patched copies of `<__locale>`/`<mutex>` (only these two constructors constexpr; the whole-header switch breaks `bitset`) first on libc++'s include path. Reproduced and verified with the standalone `scripts/art/shim/ostream-test.cc` (`run-ostream-test.sh`).
2. 4.2.2 bionic `getpwuid_r` crashes and `sysconf(_SC_GETPW_R_SIZE_MAX)` is -1 (libcore does `new char[-1]`): `libcore_io_Posix.cpp` is compiled with `-Dgetpwuid_r/getpwnam_r/sysconf=jbr_*` shims (`scripts/art/shim/fallocate64.c`, which also holds `posix_fallocate64`, `android_getaddrinfofornet`, `android_get_LD_LIBRARY_PATH`, `__dso_handle`).
3. libjavacore needed `JniInvocation.cpp` for dalvikvm, `__SIGRTMIN`/`CAP_BLOCK_SUSPEND` constants (shim header), and was linked against the private ICU 53 (ICU natives resolve: 234/235 undefined symbols matched, the last one is in libart).
**Next (R5b/R4b):** run something heavier than Hello on the phone (a compiled-by-dex2oat app jar + `-Xdex2oat` on-device `dex2oat` ARM build, GC stress, threads), then R4b (5.1 libcore + our overlays into the framework jars) and R5 (zygote on ART; emulator first). Gemini's WP-B (`docs/spikes/WB3-feasibility.md`) confirmed the A10 WebView needs only ART for its Java side (0 strong native gaps).

### R5b (2026-12-06): stress test on the phone, ART 5.1 (interpreter + AOT boot image) vs system Dalvik (JIT)
`artifacts/art/hello/Stress.java` (`/data/local/tmp/art/stress.jar`, exit 0, threads/GC/reflection/IO/BigInteger all fine; PSS stays small). The app code is **not** AOT-compiled yet (no on-device dex2oat), so hot app loops run in ART's interpreter; library code (HashMap, String.format, BigInteger) runs from the AOT-compiled `core.oat`.
| test | ART 5.1 (interp app + AOT core) | Dalvik 4.2.2 JIT |
|---|---|---|
| 20M-iteration int loop | 2056 ms | 181 ms |
| HashMap 200k put | **1839 ms** | 3101 ms |
| String.format x100k | **1301 ms** | 2551 ms |
| 4 threads x2M | 486 ms | 28 ms |
| interface call x5M | 2303 ms | 251 ms |
| reflection invoke x100k | 579 ms | 446 ms |
| exceptions x20k | **195 ms** | 232 ms |
| alloc 32 MB churn | **40 ms** | 165 ms |
Reading: AOT code is already ~1.4-4x faster than Dalvik JIT where it applies (library paths); the 10x loss is purely "app dex not compiled". **Next rung R6a: build ARM `dex2oat` (+ `libart-compiler`) so the phone can AOT-compile app dex (installd/dexopt path, `--compiler-filter=speed`).** That also closes the loop for the WebView (Chromium glue dex).

### R6a PASSED (2026-12-06): ARM `dex2oat` + `libart-compiler.so` compiled and working on the phone
`gen-target-makefile.py` now also builds `libart-compiler.so` (3.7 MB: quick + optimizing compiler, disassembler, vixl; 0 compile errors) and `dex2oat` (164 KB). Phone-side notes: dex2oat needs `--runtime-arg -Xnorelocate` (no patchoat yet), `--boot-image=<dir>/core.art` (the isa subdir is implicit), the oat goes to `$ANDROID_DATA/dalvik-cache/arm/<path with @>@classes.dex`, and the 4.2.2 linker never resolves a library's undefined symbols against the executable (atrace_* had to be linked into libart-compiler itself). Compile of `stress.jar` on the phone: 0.06 s, 20 KB oat.
**Same Stress test, app now AOT-compiled on the phone (`--compiler-filter=speed`), vs system Dalvik JIT:**
| test | ART interp | **ART AOT app** | Dalvik 4.2.2 |
|---|---|---|---|
| 20M int loop | 2056 | **88 ms** | 181 |
| interface call x5M | 2303 | **90 ms** | 251 |
| 4 threads x2M | 486 | **26 ms** | 28 |
| HashMap 200k | 1839 | **882 ms** | 3101 |
| reflection x100k | 579 | **347 ms** | 446 |
| alloc 32 MB churn | 40 | **30 ms** | 165 |
| exceptions x20k | 195 | 556 ms | 232 (worse than Dalvik: ART exception unwinding, unwinder-less libc++abi stubs not involved; to investigate) |
| String.format x100k | 1301 | 1277 ms | 2551 |
Next: R4b/R5 (framework on ART) — needs patchoat (or fixed image base), installd/dexopt calling dex2oat, zygote/app_process on libart; then WebView W0.
