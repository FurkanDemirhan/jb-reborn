# A64: the app corpus on the arm64 test target (2026-12-26)

Follows `A64-system.md`. Test target only; `aosp-art`, `ref`, `overlay` unchanged.

## Commands
```
scripts/a64/rom/java.sh && scripts/a64/rom/build.sh     # as before (A64-system.md)
scripts/a64/corpus.py NAME [-j 4] [--limit N] [--only pkgs]   # -> corpus/run-a64-NAME.json   (OUT_DIR=... for another build tree)
scripts/a64/compare.py NAME [art154]                    # what is clean on 32-bit and not here, grouped by cause
```
`corpus.py` runs `scripts/corpus-run.py` itself (same waits, same rules for "clean") with an adb driver in place of the serial one,
so nothing in `scripts/` or `artifacts/` is touched. Each VM: 2 CPUs, 2 GB, fresh /data, ports 6600+i. APKs with 32-bit code only
get `install=ABI`. Screenshots (from the framebuffer: `screencap` fails on the software GL) and logs: `artifacts/scratch/a64/corpus/artifacts/`.

## The dex2oat SIGSEGV and hang: two separate faults, both fixed
| | SIGSEGV | hang ("Thread suspension timed out") |
|---|---|---|
| fault | kernel 3.18 loads a PIE in the mmap area and moves its brk up by a random 0..1 GB: the heap can land below the main stack | `art::Mutex::ExclusiveUnlock` (and ReaderWriterMutex): seq_cst CAS, then a relaxed load of the waiter count |
| evidence | 6 crashes under `trace`: `[heap]` ends exactly 1 MB (the stack guard gap) below `[stack]`, fault just under the stack VMA | hang dump: one compiler thread asleep in `ExclusiveLock`, every other thread idle; arm64 code is `ldaxr/stlxr` then a plain `ldr` |
| rate before | 1 CPU 3/60, 4 CPUs -j1 2/80 (so: not SMP, not compiler threads) | 1 in 87 (4 CPUs, under trace); never on 1 CPU |
| fix | `build-kernel.sh`: PIEs at ELF_ET_DYN_BASE (as mainline 4.13) | `patch-art-a64.sh` [2]: `LoadSequentiallyConsistent` (ldar) |
| after | 0 crashes in ~590 compiles (kernel fix) | 0 hangs in 277 compiles with both fixes |

- HVF against TCG was not run: the maps already show a kernel layout fault, and the hang has its cause in the machine code.
- The lost wakeup itself was not caught with the futex word printed (`trace` prints it now); the old ART ran 130 more compiles without a hang.
- **32-bit phone**: the hang cannot happen there (the ARM code has `dmb` after `strex`, checked in `artifacts/art/arm/libart.so`).
  The crash needs the heap to grow about 96 MB by brk (ARM 3.4: brk moves at most 32 MB, mmap_base is 128 MB under the stack): unlikely,
  not measured on the phone (`/proc/PID/maps` of a large dex2oat would tell).
- The retry in `image/art.sh` is gone; a failed boot compile prints `!!!!! BOOT IMAGE COMPILE FAILED`.

## Added to the image
libandroid, libjnigraphics, libGLESv3 (the ROM's stub), libOpenSLES (stub: loads, engine creation fails), libmedia_jni +
libaudioeffect_jni (generated stub, `rom/gen-mediajni.py`; no media server), AudioSystem gives up when there is no audioflinger,
toolbox, dumpsys, service, screencap, monkey, svc, providers (Contacts, Media, Calendar, Download, UserDictionary, Telephony,
Applications), KeyChain, CertInstaller, PackageInstaller and a few apps, a "mounted" SD card in RAM, and in bionic 5.1:
DT_GNU_HASH and `__register_atfork` (`patch-bionic-a64.py`).

## Not there
libwebcore (4.2.2's V8 has no arm64), GLES 2 (libagl is ES 1 only), audio, camera, Bluetooth, RenderScript, hwui, netd, vold,
conscrypt, IME (LatinIME's native part needs an arm64 NDK), libmediandk, libvulkan.

## Result (`corpus/run-a64-full2.json`, 4 VMs, 25 min)
**292 of 375 clean**, 5 `ABI` (4 of them clean on 32-bit); the 32-bit run `art154` has 324. First run before the SD card, GNU hash
and `__register_atfork` fixes: 284 (`run-a64-full1.json`, 26 min). Clean on 32-bit and not here (29):

| n | cause | apps |
|---|---|---|
| 21 | WebView (no libwebcore) | yourrights, caniwebview, my.district, gotosleep, tunefriend, de.baumann.browser, timetracker, veldsoft overflow/complica4/tri.peaks, azi_demo, sepia, whatsappwebtogo, keeply, lws.qr, mather, assistral, anewjkuapp, windvolt, PeakOrama, squeezer |
| 3 | no audio HAL (AudioTrack error / OpenSL stub) | fm.helio, accordion (zanshin: "app died", cause not examined, probably the same) |
| 1 | no window, cause not examined | unlicense.launcher |
| 1 | hwui (`lockHardwareCanvas` is null) | com.omelan.cofi |
| 1 | no Bluetooth | tpmsmonitor |
| 1 | libmediandk | chiaki |
| 1 | no netd (NsdService stub) | freedombox |

`org.solovyev.android.calculator` was clean in full1 and not in full2 (known flaky); `com.pronaycoding.blankee` is clean here and not on 32-bit.
Apps that fail on both sides are not compared. Before a new use: 20 of 20 cold boots reached the launcher with one dex2oat run each.

## Not tested
The reboot path of `corpus.py` (no VM died). TLS and real network (`restrict=on`). Touch input. What the stubs return to an app that
really uses media or audio. The 32-bit build of anything changed here (only target files and the two ART/kernel patches of the target).

## Speed (2026-12-26)
4 VMs: 25:16, 292 clean, twice the same list. 8 VMs with `MEM=1536`: 14:13, 291 clean (`com.amaze.filemanager` had no window in time while other builds ran). 32-bit in QEMU: 67 min.
