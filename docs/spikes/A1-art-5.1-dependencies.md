# Spike A1 — what ART 5.1 needs from the platform (2026-12-02, from `ref/android-5.1`, tag android-5.1.1_r38)

## Measured
- `art/`: **891** source files (`.cc/.h/.S`), **~318 k lines**.
- Built as **C++11** (`-std=gnu++11`, `art/build/Android.common_build.mk`).
- Runtime links: `liblog libnativehelper libnativebridge libcutils libdl libselinux libutils libsigchain`,
  **libc++** (`external/libcxx`), **libbacktrace** (`libbacktrace_libc++`), static `libziparchive libz`.
- `libcore` in 5.1 still has `luni/`, `dalvik/`, `libart/` (no `ojluni/`): the Java core library of 5.1 is a smaller step from 4.2.2 than 7.x (OpenJDK).

## Missing in AOSP 4.2.2 (must be ported *with* ART)
| Needed by ART 5.1 | In 4.2.2? | Note |
|---|---|---|
| `libc++` (C++11 runtime) | no (STLport/gabi++) | whole C++ runtime swap for the ART components at least; mixing STLs needs care |
| `libbacktrace` | no (`libcorkscrew` only) | |
| `libziparchive` | no (`libzipfile`) | |
| `libsigchain`, `libnativebridge` | no | small |
| newer `bionic` / linker features | partial | to be inventoried in A4 |
| C++11 compiler (GCC ≥ 4.8) | in-tree GCC is **4.6** | **reverses the "keep GCC 4.6" part of D-005 for the ART rung**: need a 64-bit-host GCC 4.8/4.9 ARM cross toolchain (the 5.1 tree ships `prebuilts/gcc/linux-x86/arm/arm-linux-androideabi-4.8/4.9`; not synced yet) |
| `dex2oat` host build | – | 5.x builds `dex2oat` for 64-bit hosts producing 32-bit ARM oat: the host-side 64-bit story is *better* in 5.x than in 4.2.2 |

## Consequences for the plan
1. **Toolchain** becomes two-generation: GCC 4.6 for the legacy 4.2.2 tree, GCC 4.8/4.9 for ART/libc++ components (decide: one new compiler for everything after the host port is stable, vs. per-module `TARGET_GCC_VERSION`).
2. ART is **~318 k lines + libc++ + libbacktrace + ziparchive + libcore/libart + framework changes** — confirms D-006's "XL" and the ladder approach.
3. Next: A4 (bionic/linker ABI), A2 (kernel features: futex, `ashmem`, `sigaltstack`/SIGSEGV handling, `madvise`, `/proc/self/maps`), then try *building* ART 5.1 host-side tools (`dex2oat`, `oatdump`) inside the 4.2.2 builder as the first feasibility probe.

## Not verified
Line counts are source only (no tests excluded). Dependency list comes from `Android.mk` files, not from a link attempt.
