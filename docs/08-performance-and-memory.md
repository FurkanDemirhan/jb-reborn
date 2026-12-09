# 08 — Performance and memory engineering (1 GB RAM, dual Cortex-A9)

User direction (2026-12-02): **do heavy optimisation while writing code, but compatibility is the invariant.**
Footprint ranks below compatibility (D-012), yet RAM on a 1 GB device decides whether the ART/API-29 work is usable at all,
so optimisation is a first-class workstream, not a polish phase.

## Principles

1. **Compat is the invariant.** An optimisation may not change anything an app can observe (API semantics, ordering/timing
   apps rely on, dex/oat semantics). Each one lands with a corpus run showing no regression.
2. **Measure first.** No optimisation without a before/after number from the harness. Entry in `OPTIMIZATION-LOG.md`.
3. **Lazy beats cache.** Prefer not loading/starting/allocating over adding caches.
4. **Relative numbers in emulation, absolute numbers on the device.** QEMU timings are only valid for A/B comparisons.

## Metrics and tools

| Metric | Tool |
|--------|------|
| Idle RAM per process (PSS/USS) | `dumpsys meminfo`, `procrank`/`showmap` (system/extras), `/proc/<pid>/smaps` |
| System-wide | `/proc/meminfo`, `vmstat`, kernel `lowmemorykiller` kill counts |
| Boot time | `bootchart` (init), `logcat -b events` `boot_progress_*` |
| CPU hot spots | `systrace`/`atrace`, `perf` (if the kernel allows), `simpleperf` (port from the A10 reference) |
| Size | `du` of `/system`, boot image / oat sizes |

## Optimisation levers (candidates — each needs a spike + measurement; none is assumed to help)

**Toolchain / native code**
- Cortex-A9 flags (`-mcpu=cortex-a9 -mtune=cortex-a9`). **FPU/NEON must be verified on the device** — some A9 SoCs have no NEON.
- `-Os` for cold code, `-O2` for hot libs (skia, zlib, libjpeg, libc string/mem routines);
  `-ffunction-sections -fdata-sections -Wl,--gc-sections`, `-fvisibility=hidden`, GNU hash style (smaller/faster dynamic linking).
- Library refreshes that are also speedups: libjpeg-turbo (NEON decode), newer zlib, sqlite defaults (WAL, `PRAGMA`), freetype/skia fixes.
- LTO/PGO with GCC 4.6/4.7 are fragile → low priority; revisit after the toolchain choice (H5).

**Kernel (device phase, as patch series `patches/kernel/`, D-015)**
- zram/zswap-style compressed swap, KSM, `lowmemorykiller` tuning, `vm.*` knobs, interactive-type CPU governor, I/O scheduler,
  cgroups for background apps; plus whatever the newer runtime needs (seccomp, binder/ashmem updates — spike A2).

**Runtime / framework**
- **Low-RAM mode**: backport the `ro.config.low_ram` family of behaviours (smaller caches, tighter process limits, trimmed services).
- **Zygote diet**: shrink `preloaded-classes`/`preloaded-drawables` to what is really used (frameworks/base tools/preload), maximising shared pages.
- **ART**: compiler filter policy (`quicken`/`interpret-only`/`speed-profile`), compile only when idle+charging, `dex2oat` with 1 thread and a memory cap,
  smaller boot image, prefer the mark-sweep GC family over the heavier concurrent-copying collector on 1 GB (hypothesis; ladder rung 7.1 vs 8.1+).
- **Heap policy**: `dalvik.vm.heapgrowthlimit/heapsize/heapminfree` tuned per measured app set.
- **malloc**: keep the small-footprint allocator (dlmalloc-class) rather than jemalloc.
- **Services diet**: disable services whose absence apps cannot detect (stub rather than remove APIs). No new always-on services.
- **Data diet**: ICU/locale data and fonts trimmed only via configurable `PRODUCT_LOCALES` (never silently drop languages).
- **Graphics**: HWUI/Skia cache sizes, gralloc buffer counts (device-specific; Vivante GC1000).
- **Startup**: parallelise/trim `init.rc`, lazy-start non-essential daemons.

## Coding rules for our own patches ("optimise while writing")

- No allocation in hot paths; reuse buffers/objects; no boxing; `StringBuilder`; no `String.format` in per-frame code.
- Use compact collections (`SparseArray`, backported `ArrayMap/ArraySet`), size collections up front.
- Lazy initialisation; release caches on `onTrimMemory`-class signals.
- Native: no per-call heap use in hot loops; NEON intrinsics **with runtime fallback**; no exceptions/RTTI where the surrounding module has none.
- Every backported class from A10 is trimmed to what 4.2.2/ART actually needs (drop unused features, keep API-compatible surface).
- Prefer data-parallel/batched work over threads (2 cores); never add threads without a measured gain.

## Process

`docs/OPTIMIZATION-LOG.md`: id `OPT-nn`, hypothesis, expected gain, measured gain (RAM/CPU/boot/size), compat check (corpus run id), rollback.
Baseline frozen at the end of Phase 3; every later patch is judged against it (see budgets in [00](00-vision-and-scope.md)).
