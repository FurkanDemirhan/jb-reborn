# Optimisation methods for a large Rust web engine on 32-bit ARMv7 Cortex-A9 Android (API 17), late 2026

Scope notes for the writer:
- Device per project docs: Marvell PXA986, dual Cortex-A9 1.2 GHz (the brief said 1 GHz), ARMv7 + NEON — [DEVICE-BRINGUP-S3MINIVE.md](/Volumes/Android-Source/docs/DEVICE-BRINGUP-S3MINIVE.md)
- Project rules that bind every recommendation: compatibility is the invariant; no optimisation without a before/after number (`OPT-nn` in `docs/OPTIMIZATION-LOG.md`); lazy beats cache; QEMU timings valid only for A/B; keep a dlmalloc-class allocator; NEON intrinsics with runtime fallback; prefer batched work over threads; release caches on `onTrimMemory` — [docs/08](/Volumes/Android-Source/docs/08-performance-and-memory.md)
- "Background" below = model knowledge not re-verified in this research. Do not quote it as sourced fact.

## Which build settings matter (size, speed, startup)?

### Takeaway
The stable-Rust set (fat LTO, `codegen-units=1`, `panic`, `strip`, per-crate `opt-level`) gives most of the win; `build-std` and location/fmt stripping need nightly. The bigger issue is that current Rust requires Android API 21, so API 17 works only because this ROM already backports libc/linker symbols (unproven for Rust std until tested).

### Cited Findings
Platform floor (read this first):
- Rust's minimum supported Android API is 21; hacks for older APIs were removed from libstd (merged August 2024, Rust 1.82) — [rust#128416](https://github.com/rust-lang/rust/pull/128416)
- Unofficial workaround for older API levels reported on the forum: `-Z build-std` against an old NDK (r23c) plus C stubs for missing symbols (nightly, unsupported) — [users.rust-lang.org](https://users.rust-lang.org/t/target-older-android-ndk-with-armv7-linux-androideabi/134791)
- This ROM's bionic has a compat layer for "NDK libraries built for newer API levels (libc++_shared, JUCE, Rust/Go runtimes ...)", API 18-23: e.g. `getauxval`, `__register_atfork`, `android_set_abort_message`, `epoll_create1`, `mmap64`, `*stat64`, `sig*set` — [jbr_compat_api21.c](/Volumes/Android-Source/aosp-4.2.2/bionic/libc/bionic/jbr_compat_api21.c) (and `jbr_compat_api21b.c`)
- This ROM's linker was patched for `DT_GNU_HASH` and `DT_ANDROID_REL` packed relocations; `DT_RELA` / `DT_ANDROID_RELA` are rejected and there is no RELR case — [linker.cpp](/Volumes/Android-Source/aosp-4.2.2/bionic/linker/linker.cpp)
- A grep of the ROM's libc found no `accept4`, `dup3`, `signalfd`, `getrandom` — [bionic/libc](/Volumes/Android-Source/aosp-4.2.2/bionic/libc)
- `--pack-dyn-relocs=android` is normally used from API 23, RELR from API 28 — [clang PR 117624 thread](https://lists.llvm.org/pipermail/cfe-commits/Week-of-Mon-20241125/647797.html)

Profile settings (stable unless marked):
- LTO "can improve runtime speed by 10-20% or more"; PGO "by 10% or more"; `panic="abort"` gives slightly more speed; `codegen-units=1` helps speed and size (no figure) — [Rust Performance Book](https://nnethercote.github.io/perf-book/build-configuration.html)
- `lto="thin"` achieves gains similar to fat and is faster to run; if any crate in the graph uses `panic=abort` the final binary must too — [rustc codegen options](https://doc.rust-lang.org/rustc/codegen-options/index.html)
- `opt-level="s"` can come out smaller than `"z"`; measure — [min-sized-rust](https://github.com/johnthagen/min-sized-rust)
- One mobile Rust SDK (baselines unstated, so treat as rough): `codegen-units=1` + `opt-level=s` 26%; strip debug 25%; `panic=abort` 19%; custom-built std 15%; z vs s no significant difference. Its "LTO + dead-code stripping 90%" figure depends on a retain-symbols list and is not comparable to a plain cdylib — [bitdrift](https://blog.bitdrift.io/post/optimizing-rust-mobile-sdk-binary-size)
- Nightly only: `-Z build-std` with `-Z build-std-features=optimize_for_size`, `-Zlocation-detail=none`, `-Zfmt-debug=none`, `-Cpanic=immediate-abort`. Hello-world example on macOS: 51 KB with build-std, 30 KB with immediate-abort (not transferable to a large library) — [min-sized-rust](https://github.com/johnthagen/min-sized-rust)
- `build-std` in stable Cargo is still a 2026 project goal, not shipped — [Rust project goals: binary size](https://rust-lang.github.io/rust-project-goals/2026/roadmap-binary-size-reduction.html)

PGO / post-link:
- PGO steps (stable): build with `-Cprofile-generate=<abs dir>` and `--target`, run workloads, `llvm-profdata merge`, rebuild with `-Cprofile-use`, all other flags identical; `llvm-profdata` ships in `llvm-tools-preview` — [rustc PGO](https://doc.rust-lang.org/rustc/profile-guided-optimization.html)
- Sampling PGO needs nightly `-Zdebuginfo-for-profiling` and is mainly tested on x86-64 — [rustc PGO](https://doc.rust-lang.org/rustc/profile-guided-optimization.html)
- BOLT: a 2023 bug reports no 32-bit ELF support — [llvm-bugs 70328](https://lists.llvm.org/pipermail/llvm-bugs/2023-October/111207.html); later commits add some ELF32 handling for another architecture — [llvm commit](https://llvm.googlesource.com/llvm-project/+/98ced6cfd0eb2c4b266161b6f13ace5da9c3e436)

CPU targets:
- `thumbv7neon-linux-androideabi` = Thumb-2 with NEON unconditionally on; `armv7-linux-androideabi` is the baseline and leaves NEON off — [thumbv7neon spec](https://doc.rust-lang.org/stable/nightly-rustc/src/rustc_target/spec/targets/thumbv7neon_linux_androideabi.rs.html), [armv7 spec](https://doc.rust-lang.org/stable/nightly-rustc/src/rustc_target/spec/targets/armv7_linux_androideabi.rs.html)
- Both are Tier 2 Android targets built with the latest LTS NDK — [platform support](https://doc.rust-lang.org/rustc/platform-support/android.html)

### Inferences
Ranked catalogue (size/speed/startup). Effects without a citation above are unmeasured hypotheses.

| # | Method | Expected effect | Risk | Nightly? |
|---|--------|-----------------|------|----------|
| 0 | Spike: hello-world `std` cdylib, run the ROM's `scripts/native-gap.py`, load on device | Go/no-go for Rust on API 17 | Missing symbols; needs ROM libc additions or build-std | No (hope) |
| 1 | `lto="fat"`, `codegen-units=1` | 10-20% speed (generic), smaller | Long link, host RAM | No |
| 2 | Single cdylib, narrow export list (version script), `--gc-sections` | Fewer relocations/exports: size + load time | Breaking the FFI surface | No |
| 3 | `strip="symbols"` on device, keep unstripped copy | Large on-disk saving | None if symbols archived | No |
| 4 | Per-crate `opt-level`: default `s` (try `z`), `3` for parse/style/layout/raster/decode via `[profile.release.package.<name>]` (per-crate override syntax is background) | Size with little speed loss; matches docs/08 "-Os cold, -O2 hot" | Generic code is compiled in the instantiating crate, so overrides are leaky (background) | No |
| 5 | `thumbv7neon` target + `-C target-cpu=cortex-a9` (background) | Thumb-2 density; integer auto-vectorisation; A9 scheduling | SIGILL on non-NEON CPUs (fine for this device) | No |
| 6 | `--pack-dyn-relocs=android` | Smaller .so, fewer pages read at load | Only on the patched ROM; must be REL not RELA; no RELR | No |
| 7 | `--icf=safe` (lld) | Small size win, folds monomorphisations; unmeasured | Confusing backtraces | No |
| 8 | Instrumented PGO | 10%+ speed (generic) | Profile must be collected on ARM (device, or QEMU user-mode since counts, not timing, matter); stale profiles | No |
| 9 | build-std + `optimize_for_size`; `-Zlocation-detail=none`, `-Zfmt-debug=none` | ~15% in one SDK report; less for an already large engine | Pinned nightly; worse panic messages | Yes |

- Panic strategy: `catch_unwind` at the FFI edge needs `panic=unwind`. With `panic=abort` a parser bug kills the host app, which a WebView replacement cannot accept under "compat is the invariant". Recommend `unwind` + `catch_unwind` on every FFI entry and worker thread, and measure what `abort` would save. Exception: if the engine runs in its own process, `abort` plus process restart is the cheaper design. (Background: since Rust 1.81 a panic escaping `extern "C"` aborts.)
- Order files / function reordering with lld (`--symbol-ordering-file`, background) is the practical BOLT substitute for cold-start page faults; unmeasured.
- Startup: fewer static initialisers, lazy init of fonts/UA stylesheet, preloading the .so in zygote for shared pages (project-specific option, unmeasured).

### Gaps
- No published measurement of any of these on a large Rust library on ARMv7 Android.
- Not verified whether current std loads on this ROM; symbol list required by std not obtained.
- BOLT ARM32: no authoritative current statement found (only the 2023 report).
- Propeller, AutoFDO on ARM32, `--hash-style` effect: nothing found.
- `--icf` effect on Rust: no measurement found.

## How to keep memory low (allocator, data layout, caches)?

### Takeaway
Keep bionic's dlmalloc (project rule, and no 32-bit evidence favours another); the large wins are in engine data structures and caches: share fonts, budget decoded images, compact nodes, free caches on trim.

### Cited Findings
- The ROM ships dlmalloc as bionic's allocator — [bionic/libc/bionic/dlmalloc.c](/Volumes/Android-Source/aosp-4.2.2/bionic/libc/bionic/dlmalloc.c); docs/08 says keep a dlmalloc-class allocator rather than jemalloc — [docs/08](/Volumes/Android-Source/docs/08-performance-and-memory.md)
- One developer's arm64/amd64 benchmark: mimalloc v3 working set 343.8 MiB (2.1x) vs about 60 MiB for a jemalloc default in one row, plus about 6.5 MiB flat peak-RSS overhead from reserved arenas (single blog-style test, rows partly cut off) — [SVilgelm discussion 19](https://github.com/SVilgelm/SVilgelm/discussions/19)
- A 2024 rust-analyzer test: jemalloc faster and smaller than mimalloc (1752 vs 1868 MB max RSS) — [rust-analyzer#1441](https://github.com/rust-lang/rust-analyzer/issues/1441)
- mimalloc's authors report it usually uses less memory, up to 25% more worst case (own suite) — [mimalloc TR](https://www.microsoft.com/en-us/research/uploads/prod/2019/06/mimalloc-tr-v1.pdf)
- Alternative allocators can give large speed improvements (no memory claim) — [Rust Performance Book](https://nnethercote.github.io/perf-book/build-configuration.html)
- Servo: making the font context shared saved about 40 MB loading servo.org — [servo#32205](https://github.com/servo/servo/pull/32205)
- Servo (2026): shared LRU cache for system fonts and parsed font objects across documents, fixing a long-standing memory issue; +11% on Speedometer Editor-TipTap — [servo#50162](https://github.com/servo/servo/pull/50162)
- Servo moved some shared font storage to memory-mapped files to cut RAM — [servo#48105](https://github.com/servo/servo/pull/48105)

### Inferences
Ranked (all engine-design items are background practice, unmeasured here):
1. Byte-budgeted decoded-image cache; decode at display size; RGB565 for opaque images where no visible difference; drop off-screen decodes. Images are usually the largest consumer. Risk: re-decode jank; 565 can change appearance (compat). Stable.
2. Share fonts: one process-wide cache, `mmap` font files, load fallback faces lazily. Evidence: Servo above. Stable.
3. Bounded tile/layer backing store (visible + small margin), since full-screen RGBA surfaces are MBs each. Stable.
4. Compact nodes: arena/slab storage with `u32` indices instead of `Rc`/`Box` graphs (pointers are already 4 bytes on ARMv7, so gains are smaller than on 64-bit); box rare fields; bitflags; `ThinVec`/`SmallVec` where measured; `static_assertions` on node size. Stable.
5. Interning for tag/attribute/class names (e.g. Servo's `string_cache`) and style-struct sharing between siblings. Stable.
6. Trim hooks: JNI entry called from `onTrimMemory`/`onLowMemory` (available since API 14) that drops image, glyph, style-sharing and JS caches. Matches docs/08. Stable.
7. Allocator: stay on system dlmalloc via default `GlobalAlloc`; use per-frame/per-document bump arenas (`bumpalo`) for short-lived layout data. A different global allocator adds size and a second heap beside the Java/bionic ones. Only trial mimalloc if profiling shows allocator lock contention. Stable.
8. 32-bit address space (about 3 GB user) makes allocators with large up-front reservations riskier; small worker-thread stacks save virtual space.
9. Lazy loading of rarely used subsystems (media, WebGL, inspector) via Cargo features or lazy init, per "lazy beats cache".

### Gaps
- No allocator benchmark on 32-bit ARM or a 1 GB device found.
- No published per-node byte counts for Servo/Ladybird retrieved; Ladybird and Firefox (MemShrink) posts were not searched.
- No figures for image-cache budgets on 1 GB devices.

## How to get speed (NEON, SIMD, threads, incremental work)?

### Takeaway
32-bit ARM NEON intrinsics in `std::arch` are still nightly-only and have an open soundness bug; use thumbv7neon auto-vectorisation (integer), existing C/asm libraries, or hand asm. On 2 cores, parallel style is often not worth it; incremental work and damage tracking matter more.

### Cited Findings
- 32-bit ARM NEON intrinsics remain unstable (`stdarch_arm_neon_intrinsics`); blockers are subnormal-flushing unsoundness and unstabilised AArch32 target features; integer-only stabilisation was floated in Sep 2025 — [rust#111800](https://github.com/rust-lang/rust/issues/111800)
- A 2026 crate PR confirms its 32-bit ARM NEON path needs nightly — [argminmax#91](https://github.com/jvdd/argminmax/pull/91)
- Stylo (Firefox, 2017-era, desktop): 5,903-node tree 19.6 ms sequential, ~30 ms thread pool forced to one thread, ~22.6 ms two threads; parallel traversal weakened style sharing — [bug 1365692](https://bugzilla.mozilla.org/show_bug.cgi?id=1365692)
- Stylo vs sequential on some real pages: -5% to +5% — [bug 1331578](https://bugzilla.mozilla.org/show_bug.cgi?id=1331578); heuristic proposed to go parallel only with enough work to keep two cores busy — [bug 1835280](https://bugzilla.mozilla.org/show_bug.cgi?id=1835280)

### Inferences
Ranked:
1. Do less work: incremental style/layout with dirty bits, display-list damage and tile reuse, scroll/zoom by compositing on the GPU without re-layout. Largest effect on interaction latency (background; stable).
2. Put pixel-heavy work in mature NEON code: Android's Skia/GPU path for raster, libjpeg-turbo, zlib-ng, libpng NEON, called over FFI, or Rust crates whose NEON path works on stable arm (verify each crate: many enable NEON only on aarch64). Stable.
3. `thumbv7neon` so LLVM can auto-vectorise integer loops; float loops are not reliably vectorised on ARM32 NEON because of flush-to-zero semantics (background, consistent with rust#111800 discussion). Stable.
4. Remaining hot kernels: `core::arch::asm!` (stable on ARM, background) or C NEON intrinsics built with NDK clang via the `cc` crate. Nightly `std::arch`/`std::simd` only if a measured kernel needs it. docs/08 asks for a runtime fallback: keep a scalar path, or record that the target guarantees NEON.
5. Threads: one dedicated raster/decode thread beside the main/style/layout thread; no rayon work-stealing for style/layout by default. If tried, pool size 2, sequential below a node-count threshold, measured against sequential.
6. Cortex-A9 specifics: small caches (32 KB L1, shared L2) favour compact data and `opt-level=s` outside kernels; 64-bit integer division and atomics are comparatively expensive (background).

### Gaps
- No current two-core Stylo or rayon measurement; the Bugzilla data is old and desktop.
- No published effect sizes for incremental layout or damage tracking retrieved.
- `portable_simd` status and per-crate ARM32 NEON support not checked. A June 2026 release-notes issue lists NEON dot-product intrinsics ([rust#157393](https://github.com/rust-lang/rust/issues/157393)); whether it shipped for 32-bit ARM is unverified, and A9 has no dot-product instructions anyway (background).

## How to measure on Android 4.2.2?

### Takeaway
Use `dumpsys meminfo`/`smaps` and on-device flat profiles; official simpleperf tooling assumes Android 5+ (executable) and 7+ (scripts), and DWARF call graphs need a newer kernel than 3.4. QEMU is for A/B only.

### Cited Findings
- simpleperf executable runs on Android L+; Python scripts need N+; below N the kernel may be too old for DWARF call graphs; stack-frame unwinding does not work well on ARM because ARM/Thumb use different frame registers — [simpleperf README](https://android.googlesource.com/platform/system/extras/+/main/simpleperf/doc/README.md)
- Project tool list: `dumpsys meminfo`, `procrank`/`showmap`, `/proc/<pid>/smaps`, `vmstat`, `atrace`/`systrace`, `perf` if the kernel allows, simpleperf ported from the A10 reference; QEMU timings valid only for A/B; absolute numbers on device — [docs/08](/Volumes/Android-Source/docs/08-performance-and-memory.md)
- Bionic 4.2.2 has a malloc leak-debug facility in the tree — [malloc_debug_leak.cpp](/Volumes/Android-Source/aosp-4.2.2/bionic/libc/bionic/malloc_debug_leak.cpp)

### Inferences
- Size: `cargo bloat --crates` / `cargo llvm-lines` (background) on the host; `llvm-size -A`, `llvm-nm --size-sort`, relocation counts via `llvm-readelf` on the .so. Track .so size in CI. Stable.
- Memory: PSS/private-dirty per fixed page corpus from `smaps`, plus internal per-subsystem counters (DOM, style, images, fonts, tiles) exposed in a debug dump. This is more dependable on this device than external heap profilers; `libc.debug.malloc=1` (background) for native leaks. `dhat`-style heap profiling is easier in a host or QEMU build.
- CPU: since the platform is the project's own ROM, a static simpleperf or `perf` can be tried directly; expect flat (symbol-level) profiles. `-C force-frame-pointers=yes` on an all-Thumb Rust build may give partial call chains; unverified. Add `atrace` sections around parse/style/layout/paint.
- Benchmarks: host (criterion, background) for algorithmic regressions; instruction counts under QEMU for A/B; NEON, cache, thread and startup effects only on the device (QEMU does not model A9 caches or timing, background).
- Startup: time `System.loadLibrary` and first paint separately; drop caches or reboot for cold numbers; count page faults.
- Every accepted change: `OPT-nn` entry with before/after and a corpus run — [docs/08](/Volumes/Android-Source/docs/08-performance-and-memory.md)

### Gaps
- No source confirms that any simpleperf build works on Android 4.2.2 / kernel 3.4; needs a device spike.
- Heap profiler options for API 17 and cargo-bloat behaviour with thumbv7neon cdylibs not checked.
- Kernel perf-events configuration on this device not checked.
