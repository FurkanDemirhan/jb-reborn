# A64: patched ART 5.1 as a native arm64 process under Apple's hypervisor

Milestone A of a pure arm64 userspace used as a **test target** (the app corpus runs 32-bit code under TCG because Apple CPUs have no AArch32).
State 2026-12-25: kernel, toolchain, bionic, ART + libjavacore, Hello World and a CPU benchmark work. No framework, no zygote.

## Commands
```
scripts/a64/build-kernel.sh      # -> artifacts/scratch/a64/out/Image            (docker volume jbr-a64)
scripts/a64/build-userspace.sh   # linker64, libc, libm, libdl, libstdc++, libc++, liblog, hello, trace
scripts/a64/build-art.sh         # libart, libart-compiler, dex2oat, oatdump, dalvikvm64, libjavacore, ICU, crypto, zlib, expat
scripts/a64/make-sysroot.sh      # ROM boot jars (volume jbr-out-art, read-only), ICU data, tzdata, bench.jar
scripts/a64/run-vm.sh scripts/a64/hello/selftest.guest.sh      # devices + static/dynamic hello
scripts/a64/run-vm.sh scripts/a64/hello-art.guest.sh 500       # boot image (arm64) + Bench under dalvikvm64
scripts/a64/bench32.py           # same bench.jar on scripts/qemu-run (clones of artifacts/qemu_art)
```
`run-vm.sh` boots `qemu-system-aarch64 -M virt,gic-version=3 -accel hvf -cpu host -smp 4 -m 2048` with everything in an initramfs
(`/system`, `/data` are RAM). The boot image is compiled inside the guest by the arm64 `dex2oat` (2 s).

## Sources (all downloads in artifacts/scratch/a64/dl/)
| What | From | Size | sha256 |
|---|---|---|---|
| aarch64-linux-android GCC 4.9 (x86_64 host) | https://android.googlesource.com/platform/prebuilts/gcc/linux-x86/aarch64/aarch64-linux-android-4.9/+archive/refs/tags/android-5.1.1_r38.tar.gz | 28,464,108 B | d09176c01f7ebba4a9ed76c96ba3a0c7410dad292b9feb2e47841212b874bb54 |
| external/openssl 5.1 (the 4.2.2 one has no 64-bit config) | https://android.googlesource.com/platform/external/openssl/+archive/refs/tags/android-5.1.1_r38.tar.gz | 3,338,500 B | 4b9fbcbf0e63b4a629991d5d90c0bf46e5e7a08b78f77ba8d14110e2f7d46ed6 |
| BusyBox 1.38.0 arm64 static-pie | copied from artifacts/scratch/hvf/rd2.gz | 1,116,400 B | 729c916bb144f309668cb89f361c0f9e09e095efbfd2cf132bb6f4322f34a574 |

gitiles `+archive` tarballs are generated on request, so their hash may differ on a new download.
Everything else: `ref/android-5.1` (bionic, libcxx, libcxxabi, ICU, vixl, ART, libcore, system/core), `aosp-4.2.2` (zlib, expat, fdlibm), kernel/linux-3.18.140.tar.xz.
Kernel compiler: Ubuntu 16.04 arm64 gcc-5, as in scripts/build-kernel64.

## Kernel: 3.18.140 with two fixes (no newer kernel needed)
Chosen over a 4.14/4.19/5.4 Android common kernel because 3.18 already has binder protocol 8, ashmem, logger, lowmemorykiller and sync, and the failures were small:
1. **Silent under HVF, hang under TCG with GICv3**: without firmware every interrupt resets to Group 0 and 3.18 only enables Group 1, so no timer tick arrived.
   Fix: write GICD_IGROUPR / GICR_IGROUPR0 = ~0 (mainline does this since 4.x).
2. **"Floating-point is not implemented"** on M1: 3.18 treats ID_AA64PFR0.FP = 1 (FP16) as absent. Fix: only 0xf means absent.

Plus the older scripts/build-kernel64 fixes and `CONFIG_DEVTMPFS`, `CONFIG_VIRTIO_CONSOLE`. **No virtio-gpu** (mainline 4.2+); the framebuffer is vfb, as in the current arm64 harness.
`/dev/log/*` are symlinks made by the init script (devtmpfs names them `/dev/log_main` ...).

## Build system
`scripts/a64/mk/` is a ~150 line make shim that evaluates the real 5.1 `Android.mk` files (bionic, libc++, liblog, ICU, OpenSSL, zlib, expat, fdlibm) for arm64.
The linker and crt rules are copied by hand from `bionic/linker` and `libc/crt.mk`. `scripts/a64/art.mk` describes ART with source lists read from `art/*/Android.mk`.

## Failures and fixes
| Failure | Fix |
|---|---|
| ifeq tests in Android.mk ignored MALLOC_IMPL=dlmalloc | no trailing comments on make variables |
| `private/bionic_tls.h` not found; asm headers parse C | -I LOCAL_PATH, global headers as -isystem, -D__ASSEMBLY__ |
| compiler-rt: `-integrated-as` | clang only; dropped (libgcc has it), same for libunwind |
| libc++ 5.1 with GCC: cxxabi errors, `__sync_swap` | like scripts/art: no exceptions, 6 cxxabi files + shim/abi_stub.cc, fix-libcxx-headers.sh |
| ios.cpp, locale.cpp: "inlining failed ... basic_string(): function body not available" | -D_LIBCPP_INLINE_VISIBILITY= for these two files |
| dynamic hello segfaults in linker64 | my linker rule let -fstack-protector win; the linker cannot read its GOT before relocating itself |
| `CHECK` abort in LinkClass (String vtable) with core-libart.jar | patch A36 needs the ROM's Java 8 core.jar; use the ROM's boot jars |
| app silently interpreted (empty dalvik-cache file) | dalvikvm may not relocate boot.art: -Xnorelocate |
| SIGSEGV in the first compiled boot method that allocates (`FinalizerReference.add`) | ART bug, see below |

### ART arm64 bug (scripts/a64/patch-art-a64.sh)
The quick compiler's literals for code, method, class and string addresses are 8 bytes on 64-bit targets and start as a host pointer (de-duplication tag).
The patchers overwrite only the low 32 bits; arm64 loads all 64. The upper half keeps `0x0000007f`, so the pointer is garbage. Fix: emit 0 as the upper half.
Present in unpatched ref/android-5.1 (`PushPointer`, codegen_util.cc); why shipping 5.1 devices did not hit it was not investigated.

## Our ART patches on arm64
All of scripts/art/patch-art.sh applied unchanged. None of them edits assembly, so **none needs an arm64 counterpart**:
- C++ only, architecture independent: A23, A29, A32, A35, A36, A37, A43, A46, A56, A60, A61, A64, A66a-c, A67, A69, A72, A77, A78, A83, A89, A91, A92, A93, AC198, the dex 037-039 version check.
- A36 (hard-coded vtable entry counts of String/Class) counts entries, so it is the same on 64-bit; it ties the build to the ROM's core.jar.
- A81 (upstream fixes): 05-arm-mul-long-temp only touches quick/arm (32-bit register pressure; no counterpart). The others are generic quick-compiler code.
- A29 was written for the 4.2.2 bionic stack report and is not needed with 5.1 bionic (harmless). A23: libbacktrace is still the stub.
- The MAP_32BIT sed only changes x86_64 hosts.

"Unchanged and builds" is not "tested": only Hello World and Bench ran. tests/selftest has not been run on arm64.

## Measurements
See the table below; `bench.jar` is scripts/a64/bench/Bench.java (identical dex, identical checksums on both sides).

ms per test, round 3; both sides compiled AOT by their own `dex2oat` (app oat file non-empty), framework stopped on the 32-bit side.

| Test | arm64 + HVF (dalvikvm64) | 32-bit ARM + TCG (app_process) | factor |
|---|---|---|---|
| int loop (50 M) | 73 | 4747 | 65x |
| array sieve (10 x 1 M) | 38 | 378 | 10x |
| interface calls (50 M) | 165 | 2031 | 12x |
| StringBuilder allocs (200 k) | 31 | 434 | 14x |
| **total** | **307** | **7590** | **25x** |

All rounds: arm64 308/307/307 ms (repeat run: 342/322/314), 32-bit 8449/7056/7590 ms. `dex2oat` of the three boot jars: 2 s on arm64.
Conditions: a four-VM corpus run was active on the Mac the whole time (load average about 20 on 10 cores), so both sides are slowed.
These are CPU loops. A corpus run also waits on boot, app launch and fixed settle times, so **do not expect 25x for the corpus**; that factor is unmeasured.

On the 32-bit ROM, plain `/system/bin/dalvikvm` (bare or `-Xnorelocate`) segfaults with this jar, so that side uses `app_process`. Not investigated.

## Next (libcore JNI is done; what is missing for the framework)
- libcutils is a 7-file subset; libutils, libbinder, libandroid_runtime and the rest of the framework native layer are not built. The ROM's framework is 4.2.2 and
  keeps native pointers in Java `int` handles, so its Java and JNI need an int-to-long conversion (64-bit clean 5.1 `frameworks/native` and `frameworks/base` are in
  ref/android-5.1 as a source, but they do not match the 4.2.2 Java side as they are). That port is the large item before zygote.
- logd/logcat or the 4.2.2 logcat for arm64, init, ueventd, properties (`/dev/__properties__` does not exist in the VM yet).
- A disk (virtio-blk + ext4 is in the kernel, untested here) instead of the initramfs; display: vfb as today, virtio-gpu would need a newer kernel.
- **Apps with only 32-bit native libraries (armeabi / armeabi-v7a) cannot run in a pure arm64 userspace** on Apple hardware. In corpus/corpus.json that is **5 of 375** apps
  (214 have no native libraries, 156 ship arm64-v8a; counted from the lib/ entries of the APKs). Those 5 stay on the 32-bit run.
