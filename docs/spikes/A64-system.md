# A64 system: home screen and app install on the arm64 image (2026-12-26)

Follows `A64-zygote.md`. Test target only; `aosp-art`, `ref`, `overlay` unchanged; `jbr-out-art` read-only.

## Commands (default trees `/work/rom`, `/work/rom-out`)
```
scripts/a64/rom/java.sh     # converted jars, ~10 min; stops if a public API signature changed
scripts/a64/rom/build.sh    # native modules + initramfs; stops on an unlisted pointer truncation
scripts/a64/rom/run-rom.sh  # exit 0 = WINTEST PASS; the log ends with "HOME PASS|FAIL, crashes: N"
  # /data = fresh 2 GB ext4 disk (KEEP_DATA=1), qemu user network, adbd on 127.0.0.1:6555, SECONDS_Z = run time after M3
  # SECONDS_Z=900 keeps it up: adb connect 127.0.0.1:6555; adb -s 127.0.0.1:6555 install X.apk
scripts/a64/rom/shot.py OUT.png   # framebuffer of the running VM
```
`adb shell`: no toolbox, use `/sbin/busybox ps` etc.; Java stacks: `kill -3 PID`, then `/data/anr/traces.txt`.
`CHECKJNI=1 build.sh` builds with CheckJNI (not tried). After a change to `scripts/a64/{rom,patches}` or a header use new `A=`/`OUT_DIR=`.

## Result
Zygote (2,529 classes, resources), system_server, SystemUI (status bar, wallpaper), Launcher2, `pm install` through
DefaultContainerService, installd and dex2oat, and the installed app (`com.dosse.dozeoff`) on screen.

## Guards
- `apicheck.py` (in `convert.sh`): a public/protected signature of `docs/api-tracker/members.csv` must survive.
- `rom/truncation.py`: every int/pointer size warning must be listed with a reason. Now also `-Wconversion` (arm64 combo),
  filtered to jlong/intptr_t/uintptr_t -> int and pointer -> int: the silent narrowings. It found one real bug
  (`RSA_crypt_operation(.. jint pkeyRef ..)`, RSA of the legacy TLS/crypto). Not seen: explicit `(int)` of a jlong, and
  modules built with `-w`. A clean OUT_DIR is the full check.

## Flaky start
- The `NoClassDefFoundError` abort is a consequence, not the cause, and deterministic: ART renames `core.jar` in
  BOOTCLASSPATH to `core-libart.jar` (`parsed_options.cc`); the image had no such file, so whenever `boot.art` was missing,
  zygote's own dex2oat lacked `java.lang.*`. Fixed (symlink in `image.sh`), proven by forcing the failure.
- The first failure in that boot was `dex2oat rc=139` (SIGSEGV) in `test.sh`. **Root cause not found.** Reproduced twice more
  in the 20-boot run (boot 6, log `artifacts/scratch/a64/flaky/boot-segv.log`): SIGSEGV on the main thread with PC at the
  first instruction of `art::MIRGraph::AllocateSSAUseData` (libart-compiler+0xb85d0, `stp x29,x30,[sp,#-80]!`, called from
  `DoSSAConversion`), sp 0x30 above a page boundary: the push into the next stack page faulted. (The load address was
  deduced with `flaky/sym.py` from another run's maps; one other candidate fits worse.) Lead: main-thread stack growth, i.e.
  ART's `InstallImplicitProtection` or the 3.18 kernel under HVF; not examined. Next step: `echo 1 >
  /proc/sys/debug/exception-trace` for the fault address and `/proc/PID/maps` at the crash.
  Boot 14 of the same run had it too, in another function (PC 0x7fb399ba90), with sp again 0x30 above a page boundary.
- Also seen: dex2oat hanging with `Thread suspension timed out: 1` (2 of about 260 compiles), a compiler thread waiting to
  suspend the main thread.
- Workaround in `image/art.sh`: up to 3 tries, 120 s each; a failed try prints the kernel registers and dex2oat's log.
  `dex2oat try 2` in a boot log = it happened again.
- Proof with the workaround: **20 of 20 cold boots reached the launcher, 0 app crashes** (`flaky/boots2.sh`, under load
  from a build). The first dex2oat try failed in 4 of them (boots 6 and 14 SIGSEGV, 17 and 18 hang, 121 s), the second
  worked each time. So about 1 boot in 5 needs a retry. installd's dex2oat and app processes have **no** retry.
- 32-bit: the `core-libart.jar` rename cannot bite the phone (it ships that jar). Whether the SIGSEGV/hang can happen
  there is unknown (ART is the same source; the phone compiles the boot image rarely).

## Fixed this round, by kind
| kind | what |
|---|---|
| pointers in a file format | 9-patch: `uint32_t` offsets as in Android 5.0, aapt writes the same bytes (`64bit-clean.patch`) |
| jlong -> int helper | NativeCrypto RSA (`hand-all.py`) |
| no daemon / hardware (`hand-all.py`, only `ro.kernel.qemu`) | NsdService and MountService waits (netd, vold), RenderScript disk cache at app start |
| no audioflinger | `android_media_AudioSystem.cpp` natives return at once (`hand-native.py`), AudioService runs |
| image | `setrlimit 13 40 40` (Launcher died raising its priority), `core-libart.jar`, `pm`/`am`/`input`/`settings` with shebang, BOOTCLASSPATH for adb, `/data/app-lib` etc., `/cache`, FusedLocation, DefaultContainerService, InputDevices, libsoundpool, libdefcontainer_jni |

## Left out / left to do
- Missing: media (stagefright, mediaserver), camera, RenderScript, webkit, hwui, netd (no network configuration from the
  framework), vold, conscrypt. Apps that need them crash. Only the system apps listed in `image.sh` (no MediaProvider,
  Contacts, IME ...). No runner for the 375-app corpus yet.
- The netd/vold/mdns connectors log an error every few seconds (`logcat` fills; filter `Connector`).
- Wake/rotation/input: only `am start` tried; no touch input.

## Verified from nothing (2026-12-26 05:00-05:16)
`java.sh` (no `m4/`), `build.sh` (no `/work/rom`, `/work/rom-out`), `run-rom.sh`: all rc 0, 0 public signatures changed,
`truncation check: 126 warnings, 0 not listed`, `WINTEST PASS`, `M3 PASS`, `HOME PASS, crashes: 0`. Then `adb install` of
`com.dosse.dozeoff`: `Success`, `Displayed com.dosse.dozeoff/.MainActivity`. Old trees kept, safe to delete: volume jbr-a64
`/work/{rom.old-0400,rom-out.old-0400,rom-b,rom-outb,a32.old-0400}`, `artifacts/scratch/a64/m4.old-0400`.

## Not tested
32-bit: `check32.sh` compiles the 9-patch users (ResourceTypes, BitmapFactory, NinePatch, NinePatchImpl, NinePatchPeeker,
GLES20Canvas) without an error; it still ends `make rc=2` (libpng wants a host clang), so nothing is linked or run. The
new aapt was syntax-checked (64-bit host) only: its output was not compared byte for byte with the old one. 9-patch
scaling on a density other than 160. CheckJNI. TLS/RSA at run time. Touch input. `adb install` leaves the pushed APK in
`/data/local/tmp` (no `rm` on PATH).
