# 02 — Making AOSP 4.2.2 build on an x86_64-only host

This is the **core technical risk** of the project and Phase 2 of the roadmap.

## Problem statement

Rosetta for Linux executes x86_64 only (spike S0.2 confirms). Android 4.2.2 was designed for
hosts that build **32-bit host tools** (`-m32`) on 64-bit Linux and ships **32-bit host prebuilts**.
Everything executed during the build must therefore be either 64-bit native x86_64 or be explicitly
handled by the fallback in section 8. Android only gained official 64-bit host multilib support much later
(around 5.0), so 4.2.2 needs our own patch set.

> Items below are **hypotheses to inspect and verify against the actual tree**, not facts.
> Each one becomes a patch in `patches/build/…` plus an entry in BUILD-LOG.md.

## Work items

### H1 — Build-system host arch (`build/`)
- Inspect: `build/core/envsetup.mk`, `build/core/combo/HOST_linux-x86.mk`, `build/core/combo/select.mk`,
  `build/core/config.mk`, `build/core/main.mk` (JDK/make/OS checks).
- **Found (2026-12-02):** `build/core/combo/HOST_linux-x86.mk` already has `BUILD_HOST_64bit=1` → `-m64` (default is `-m32`).
  `HOST_ARCH` stays `x86` in `envsetup.mk`, so output dirs are unchanged. First attempt: `export BUILD_HOST_64bit=1` before `lunch`.
  Also present: a 64-bit prebuilt host gcc `prebuilts/gcc/linux-x86/host/x86_64-linux-glibc2.7-4.6`.
- Goal: a 64-bit host mode (e.g. `HOST_ARCH := x86_64`, drop `-m32`/`-m64` mismatches, `HOST_IS_64_BIT`,
  `HOST_OUT_*` dirs) so host modules link against native 64-bit libs.
- Reference: Lollipop (5.x) `build/` already has 64-bit host multilib support — compare against `ref/android-5.1/build`
  (shallow, pending user OK, see 03) instead of inventing it. The ART track (Phase 5) needs this anyway.
- Acceptance: `make -n` for a host module (e.g. `acp`, `aapt`) emits `-m64`, no `-m32` anywhere.

### H2 — Host modules with 32-bit assumptions
Iteratively build host modules and fix `size_t`/pointer/`long`/`printf` format/alignment issues.
Likely trouble areas (verify, don't assume): `libcutils`, `libutils` host variants, `aapt`, `zipalign`,
`dalvik/` host tools (`dexopt`, `dexdump`, `libdex`), `external/v8` (`mksnapshot`), `external/llvm` +
`frameworks/compile/slang` (RenderScript compiler), `external/webkit` host-side generators,
`external/e2fsprogs`, `external/qemu` (exclude from build), `bionic` host-only pieces.
- Rule: a host tool that **serialises target data** (V8 snapshot, dexopt/odex output) must produce **32-bit ARM
  target layout**; a 64-bit build of such a tool is *wrong*, not just risky — disable the feature instead
  (V8 `--no-snapshot`, `WITH_DEXPREOPT := false`) rather than fake it.

### H3 — Dex pre-optimisation off
`WITH_DEXPREOPT := false` initially. First boot dexopts apps on device (slower first boot, smaller system image
rebuild cost). Re-evaluate later; can be revisited with a correct 32-bit-layout dexopt if ever needed.

### H4 — Audit & replace 32-bit prebuilts
- Script `scripts/audit-prebuilts` (to write): walk `prebuilts/`, `prebuilt/`, `out/` host dirs and run
  `file` → list every **ELF 32-bit** executable/shared object, and every script with an i386 interpreter.
- **First audit result (2026-12-02, `scripts/audit-prebuilts`):** 1525 ELF files, 1093 are "32-bit" but almost all are *target* files
  (NDK platforms, qemu kernels, gdbserver) and irrelevant. Host-relevant 32-bit items: `prebuilts/gcc/linux-x86/host/i686-*` (unused when
  the 64-bit host gcc / container gcc is used), `prebuilts/sdk/tools/linux/{aapt,acp,aidl,llvm-rs-cc,zipalign}` (SDK-packaging prebuilts —
  platform builds make their own; check no rule runs them), `prebuilts/misc/linux-x86/{flex,ccache}` (use the container's), `prebuilts/clang/linux-x86/{3.1,3.2}` (check use).
- For each hit: replace with 64-bit equivalent, rebuild from source as 64-bit, or prove it is unused.

### H5 — ARM cross compiler  ✅ largely solved (audit 2026-12-02)
- `prebuilts/gcc/linux-x86/arm/arm-eabi-4.6` and `arm-linux-androideabi-4.6` are **already 64-bit x86-64 hosts** (`file` on `arm-eabi-gcc`).
  No replacement toolchain needed; the NDK r8e/r9d idea (D-005) is dropped unless codegen problems appear.
- Still to verify: that every tool in those `bin/` dirs (ld, as, objcopy, gcc plugins/`cc1`, `libexec`) is 64-bit — the audit shows no 32-bit hits there.
- Acceptance (unchanged): build `libc` + `libcutils` for ARM; `readelf -A` shows ARMv7-A, EABI5.

### H6 — Java side
- JDK selection per spike S0.5; patch the `main.mk` Java gate if needed.
- `dx`, `aapt`-produced dex, `jarjar`, `signapk` are Java/64-bit-safe; check any prebuilt `.so` they load.

### H7 — Misc host quirks
make 3.81 (container), Python 2.7, `-Werror` flags vs. gcc 4.6/4.7/4.8 (use `HOST_CC`/`HOST_CXX` pinned
to gcc 4.6 if possible), missing-header fixes for modern libc, `ccache` wrapper placement.

### H8 — Straggler fallback (only if H4/H5 leave irreplaceable 32-bit binaries)
Install `qemu-user` i386 binfmt in the VM (spike S0.7) so that only those binaries run emulated.
Document each straggler in the BUILD-LOG with the reason it could not be replaced; goal is zero.

## Build ladder (each rung is a milestone)

| Rung | Command (inside container) | Meaning |
|------|---------------------------|---------|
| R1 | `source build/envsetup.sh; lunch aosp_arm-eng` | env sane |
| R2 | `make -j9 acp aapt zipalign dx` | host core tools are 64-bit and work |
| R3 | `make -j9 libc libcutils libdvm` (ARM target) | cross toolchain OK |
| R4 | `make -j9 framework services` | Java side OK |
| R5 | `make -j9 systemimage` | full system image builds |
| R6 | `make -j9 otapackage` / `bootimage` equivalents | flashable artefacts (device-agnostic for now) |

Use `lunch` target that minimises hardware coupling for the first image (generic ARM / goldfish). The
RenderScript/Skia/WebKit pieces are the most likely time sinks; budget accordingly.

## Process

1. Always build with `-j9`, `make … 2>&1 | tee out-logs/<rung>-<date>.log`.
2. Fix → commit in the project on branch `jbr-dev` → `scripts/export-patches`.
3. Log in `docs/BUILD-LOG.md`: command, first error, root cause, fix, patch name.
4. Never "fix" by re-adding i386 packages to the image (defeats the point); use H8 only deliberately.
