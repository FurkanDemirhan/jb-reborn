# JB-Reborn — project progress report (state 2026-12-13)

One page for a presentation. All numbers were measured from the repository / the phone on 2026-12-13.

## What the project is
A modern-app-compatible ROM for the **Samsung Galaxy S3 Mini Value Edition (GT-I8200Q, Marvell PXA988 dual Cortex-A9, 1 GB RAM)** built from **AOSP 4.2.2 (2012)**. It keeps the original Holo look but runs the **ART 5.1 runtime** and an **Android 5–10 compatibility layer**, so apps made for Android 5–10 (minSdk 17–29) start on a 2012 base. Built on an Apple-Silicon Mac inside an x86_64 container; tested in QEMU and on the real phone.

## Timeline (13 days, 378 commits)
| Date | Milestone |
|---|---|
| 12-02/03 | AOSP 4.2.2 builds a full `system.img` on an Apple-Silicon Mac (32-bit-era host tools ported to x86_64); boots to the Holo home screen in QEMU; patch workflow (`patches/` = source of truth) |
| 12-04 | device bring-up for the real phone started (device tree, kernel, vendor blobs kept out of git) |
| 12-06 | **ART 5.1 runs on the phone** side by side with Dalvik; Android 10 API backports (generated surface + hand-written real parts) |
| 12-07/08 | ART becomes the system runtime; default-method support (dex 037), Java 8 library (java.time, streams, java.nio.file), native-library shims for modern NDK apps, packed linker features; **WhatsApp starts** |
| 12-09 | self-test suite on the ROM itself (~80K lines, ~7,700 checks); ~15 real runtime/library bugs found and fixed (SIGSEGV in compiled java.time, TimeZone was GMT for every region, Matrix.mapPoints in place, CA store of 2012 replaced with the 2026 Mozilla bundle); project published on GitHub (public, Apache-2.0/CC BY 4.0) |
| 12-10 | memory work for the 1 GB device: zram 320 MB + Samsung RTCC2 swap trigger, **self-built kernel with KSM** (~50 MB of identical pages shared), process limit 12; ChatGPT fixes |
| 12-13 | Android 10 **packed-relocation support in the bionic linker** (modern NDK libraries); **ChatGPT starts and shows its UI on the 2012 base** (image r301) |

## Size of the work
* **35 AOSP projects modified**, 285 patch files (patches/), plus an ART tree diff of **2,985 files** against the patched 4.2.2 tree (`publish/art/aosp-art.diff.xz`).
* **111 documented backports/fixes** with their cost (`docs/04`), 25 design/log documents, 68 helper scripts, **50 idempotent ART-port scripts** and 12 big patch blocks in `scripts/art/patch-art.sh`.
* **Test corpus: 375 open-source apps**; ~315 launch cleanly in QEMU (the rest need a real GPU/BLE/API 30+). On-ROM self-tests ~81K lines.
* Image: 445 MB system, ART boot image **52.9 MB**; phone runs with 851 MB usable RAM (150 MB are carved out for modem/GPU/ION), zram + KSM active.

## "The ART branch is only ART memory management, backported" — checked, this is NOT correct
`aosp-art/` is the **whole Android 5.1 runtime and its ahead-of-time compiler, ported onto the 4.2.2 system**. Memory management (garbage collector, heap) is only a small part of it:

| ART 5.1 source (ref/android-5.1/art) | Lines |
|---|---|
| runtime (class linker, interpreter, JNI, threads, verifier, **gc/ = memory management**, mirror objects, ARM entry points) | 168,512 |
| of which `runtime/gc` (heap, collectors, spaces) | **22,053 (about 7 % of ART)** |
| compiler (Quick compiler: dex → ARM machine code) | 138,401 |
| dex2oat + oatdump + patchoat | ~5,000 |
| **Total** | **~312,000** |

What was actually ported or built for this ROM (not just memory management):
1. **The runtime itself** — libart.so (5.4 MB) + libart-compiler.so (3.7 MB) + target dex2oat, compiled for ARM against the **4.2.2 bionic libc** with shims; plus a **host dex2oat (x86_64)** that compiles the 52.9 MB boot image at build time.
2. **libcore replaced by Android 5.1's** (2,587 files changed in luni/libart) with our legacy-net, ICU 53 and conscrypt compatibility, so the 4.2.2 framework runs on ART.
3. **Java 8 and default interface methods**: ART 5.1 has no default-method support; we patched the class linker, vtable/IMT dispatch, `invoke-super`, the verifier and the compiler (patches A32–A64) — needed because Android 10 libraries use them.
4. **Framework glue**: zygote/app_process, system_server on ART, installd/dex2oat policy, boot animation + boot log, JNI of the 4.2.2 framework against ART's JNI (e.g. the in-place `Matrix.mapPoints` bug was an ART-vs-Dalvik JNI behaviour difference).
5. **Debugging tooling**: ptrace crash tracer, self-test harness, QEMU harness.
So ART is a complete second runtime, not a memory-manager backport. Where memory *was* worked on (zram, KSM, heap limits, process limit) it is separate from the ART port and described in `docs/PERF-2026-12-10-modern-apps.md`.

## Demo script (phone, ~5 min)
1. Boot: Holo look, `adb shell getprop ro.build.version.sdk` = 17, `ls /system/lib/libart.so` (ART present), `cat /proc/swaps` (zram), KSM counters.
2. Open **ChatGPT** (2024-era app, needs Android 7+ APIs) — shows its UI on Android 4.2.2; **WhatsApp**, F-Droid/Aurora Store (bundled).
3. Show the self-test run: `python3 scripts/compat-selftest.py --phone --classes TimeZoneTests,GeometryTests` (all pass) and a corpus summary.
4. Show `docs/PROJECT-PROGRESS.md`, the GitHub repo and `docs/04` (111 documented backports with costs).

## Honest limitations
Experimental; single device; modern apps are slow on 1 GB / 2 × A9 (ChatGPT start ≈ 35 s cold); open bugs: StrictMath natives return wrong values, a native crash in `LocalDateTime.toInstant`, no Bluetooth LE, partial android.icu; no GPU beyond GLES 1.1 (Vivante GC1000). `SDK_INT` deliberately stays 17.
