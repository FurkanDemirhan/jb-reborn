# A64: the same arm64 userspace on mainline Linux 7.4 (2026-12-26)

Test target only (decision D-042: one userspace for 3.4, 3.18 and current mainline). The kernel is unpatched; every difference is
handled in userspace, at run time, and only when the old interface is missing.

## Commands
```
scripts/a64/build-kernel74.sh      # -> artifacts/scratch/a64/out/Image-7.4 (defconfig + kernel74.fragment, ~12 min at J=4)
scripts/a64/build-userspace.sh     # bionic/linker (arm64 patch), then:
scripts/a64/rom/build.sh           # applies patches/mainline-kernel.patch once per tree; the same initramfs boots 3.18 and 7.4
KERNEL=Image-7.4 scripts/a64/rom/run-rom.sh
KERNEL=Image-7.4 MEM=1536 scripts/a64/corpus.py NAME -j 8
```
Source: https://cdn.kernel.org/pub/linux/kernel/v7.x/linux-7.4.tar.xz, 164,871,804 bytes, sha256
59e4a4492710120c2bbbb4308a230137d40e5c3addfda656ef443153f02c5db6 (matches sha256sums.asc there; the PGP signature of that file was
not checked), kept in `kernel/`. Toolchain: container `debian:trixie-slim` (clang 19, rustc 1.85.1, bindgen 0.71.1, LLVM=1).

## Result
`WINTEST PASS`, `M3 PASS`, `HOME PASS, crashes: 0` on 7.4 and on 3.18 with the same initramfs. All 375 corpus apps, 8 VMs, MEM=1536:

| run | kernel | image | clean | ABI | time |
|---|---|---|---|---|---|
| `run-a64-check1` (before) | 3.18 | old | 292 | 5 | ~14 min |
| `run-a64-k318-full` | 3.18 | new | 291 | 5 | 864 s |
| `run-a64-k74-full` | 7.4 | new | 292 | 5 | 874 s |

Per app, only two differ anywhere, both flaky on 3.18 too: `com.amaze.filemanager` (no window in time; alone it draws on both
kernels) and `org.solovyev.android.calculator`. First 40 apps: 31 clean on 7.4 (3.18 gave 35 of 40 apps only, see "Open").
Speed: boot image dex2oat 4-5 s on both; sum of per-app times 5551 s on 7.4, 5431 s on 3.18 (new image), 5382 s before; median 8 s
on all three. Kernel image 43.8 MB (untuned arm64 defconfig) against 8.1 MB (3.18). RAM use not compared.

Alarms on 7.4: five timerfds in system_server (clock ids 8, 0, 9, 7, 0), CapEff has bit 35, TIME_TICK and a calendar wake alarm
fired, setting the time (`service call alarm 4`) gave `TIME_SET` broadcasts. `logcat -g/-c/-b events` work.

## Interfaces
| interface | on 7.4 | solution (only when the old one is missing) | size | for the 32-bit phone tree |
|---|---|---|---|---|
| ashmem | removed (5.18) | `libcutils/ashmem-dev.c`: memfd with F_SEAL_GROW/SHRINK; protection mask = F_SEAL_FUTURE_WRITE; size = fstat, ENOTTY for other fds; pin/unpin answer "not purged". All users (ART, MemoryHeapBase, CursorWindow, MemoryFile, pixelflinger) go through this file | ~110 lines | ready: `access()` once per process; memfd_create (not in 3.4) is only reached without /dev/ashmem |
| logger /dev/log/* | removed | userspace daemon `system/core/jbrlogd` (4 x 256 KB rings, same record format, root+log group read) on two unix sockets; `liblog` writes datagrams (Android 5 logdw format), `logcat` and `EventLog.readEvents` read SEQPACKET | daemon ~260 lines, liblog/logcat/header ~200 | ready: daemon exits at once if /dev/log/main exists; phone init.rc needs the service lines to use it on mainline |
| /dev/alarm | removed | SystemClock: CLOCK_BOOTTIME, settimeofday. AlarmManagerService JNI: 4 timerfds + one TFD_TIMER_CANCEL_ON_SET (the clock-change event) behind epoll. system_server gets CAP_WAKE_ALARM in the Zygote JNI (else wake alarms get EPERM) | ~120 lines | ready: one failed open decides; 3.4 keeps /dev/alarm and its capability set |
| binder | **the C driver is gone: only the Rust one, nodes only through binderfs** | kernel CONFIG_RUST + ANDROID_BINDER_IPC_RUST; init.rc mounts binderfs and links /dev/binder; protocol 8 as before; libbinder and servicemanager unchanged | 4 init.rc lines | init.rc lines ready (on 3.4/3.18: an empty directory and three failed commands). **Protocol 7 is the blocker, see below** |
| low memory killer | removed (4.12) | nothing: AMS's writes to /sys/module/lowmemorykiller fail quietly; /proc/PID/oom_adj still works (deprecated warning), so the kernel OOM killer follows Android's priorities | 0 | unchanged. A real device on mainline needs an lmkd (PSI) |
| qtaguid | never mainline | nothing: the framework disables what needs it; per-app traffic statistics are zero and ThrottleService logs errors | 0 | unchanged |
| android_usb, timed_output, earlysuspend | never mainline | nothing: the services check the paths | 0 | unchanged (a phone needs configfs gadget / LED class code) |
| wake_lock files | optional | CONFIG_PM_WAKELOCKS=y | config | - |
| fbdev | vfb changed | cmdline `video=vfb:640x480-16` (7.4 takes any vfb option as the mode: `vfb:enable` gave 8 bpp and SurfaceFlinger crashed) and `fbcon=map:1` (the console on fb0 pans back to page 0: black screen). Both are fine on 3.18 | cmdline | n/a (device drivers) |
| devtmpfs, ueventd | same | nothing | 0 | - |
| cgroup v1 /dev/cpuctl | still there | nothing (this image never mounted it) | 0 | - |
| SELinux, compat, ptrace, ping group | | SELinux not built; no 32-bit binaries; `ping_group_range` not set (unprivileged ICMP sockets refused); not examined further | 0 | - |
| paranoid network (gid inet) | never mainline (nor on the 3.18 target) | `net-permission.patch`: seccomp filter or empty network namespace from zygote (below) | ~80 lines | inert on 3.4 (the kernel refuses first) |
| vDSO processor tags | DT_AARCH64_BTI_PLT | 5.1 linker warned on stderr of every program (broke `adb shell getprop` parsing): silent for d_tag >= DT_LOPROC | 1 line | arm64 only (bionic 5.1) |
| libc's own fatal messages | no /dev/log | bionic 5.1 `libc_logging.cpp`: same datagram to jbrlogd ("Fatal signal" lines) | ~20 lines | arm64 only; 4.2.2 bionic on the phone would need the same |

Files: `scripts/a64/patches/mainline-kernel.patch` (for both word sizes), `scripts/a64/patch-bionic-a64.py` (arm64 only),
`scripts/a64/rom/image/init.rc`, `scripts/a64/{build-kernel74.sh,kernel74.fragment}`, `KERNEL=` in run-rom.sh and corpus.py.

Behaviour that differs on the memfd path: nothing is ever purged under memory pressure; maps show `/memfd:NAME` (dumpsys meminfo
does not class it as dalvik/CursorWindow); ART's private mappings of a memfd may keep zero pages that ashmem would not allocate
(not measured).

## What a current mainline kernel means for real devices
This work removes the Android-specific kernel interfaces from the list, **for the 64-bit userspace**. It removes nothing from the
driver list.
- **Any mainline phone, iPhone 7 with Orchard Linux (arm64)**: needs a kernel built with the Rust binder (distro kernels may not
  have it: check `grep BINDER /proc/config.gz`), and an fbdev device (`/dev/graphics/fb0`: DRM drivers give one only with
  CONFIG_DRM_FBDEV_EMULATION; page flipping through it is not guaranteed). Rendering stays software (libagl, ES 1). Not solved:
  GPU, display beyond fbdev, touch mapping, modem/RIL, camera, audio, Wi-Fi setup, battery, suspend. Orchard itself was not looked at.
- **Apple TV 3 (32-bit, A5)**: the userspace here is arm64; the 32-bit build is the phone tree, so it needs the blocker below.

## What still ties the 32-bit phone build to old kernels
1. **Binder protocol 7**: solved in `patches/binder-both.patch` (below), tested on both protocols, not merged into the phone tree.
2. Vendor blobs and drivers of the 3.4 kernel (gralloc, RIL, camera, Wi-Fi, ION).
3. netd/bandwidth: Android's xt_qtaguid/quota rules.

## To test on the phone (3.4) after merging the patch
Boot; `ls -l /dev/log /dev/socket` (no logdw/jbrlogr, jbrlogd gone from `ps`); `logcat -d`, `-c`, `-g`; EventLog (`logcat -b events`);
contacts/settings lists (CursorWindow over ashmem); an AlarmClock alarm with the screen off (wakes); set the date in Settings;
`elapsedRealtime` still counts across suspend; `dumpsys meminfo` unchanged.

## Open
- Boot hang on 3.18: found, a boot-order race older than these patches (section below).
- Not tested: a wake alarm across a real suspend, purging under memory pressure, binderfs on a distro kernel, `--reboot` path of
  corpus.py, touch input, the 32-bit side beyond compiling (below), kernel 3.4.
- 32-bit compile check: `scripts/a64/rom/check32-mainline.sh` (4.2.2 bionic, `jbr_qemu_arm`): all eight patched sources compile;
  nothing was linked or run (the check tree's libpng needs a host clang, as before).

## Boot hang on 3.18: found, older than the new image (2026-12-26 13:30)
Alternating cold boots of the old and the new image (`artifacts/scratch/a64/bb/boots.py`, until wintest): old 1 hang of 100, new 2 of 99,
the same picture each time: `wintest` repeats "Waiting for service SurfaceFlinger", surfaceflinger idles in `binder_thread_read`.
Cause: init starts servicemanager and surfaceflinger together; an `addService` sent before servicemanager is context manager gets a dead
reply, which surfaceflinger ignores (4.2.2 libbinder; AOSP 5.0 pings handle 0 and waits). Proof: with servicemanager started 3 s late
(`initrd-late`), 4 of 4 boots hang that way; the same delay with the fix, 4 of 4 boots pass. Fix: `patches/servicemanager-wait.patch` (the upstream behaviour; separate, because it also
changes the phone: one ping transaction per process at its first use of servicemanager). The phone has the same race in principle.

## Binder protocol 7 and 8 in one library (`patches/binder-both.patch`)
**What.** A `BINDER_IPC_32BIT` build (the phone) asks `BINDER_VERSION` once and speaks what the kernel says. 64-bit builds are unchanged.
The `Parcel`/`IBinder`/`ProcessState` API and ABI stay protocol 7 (`size_t` offsets, 16-byte `flat_binder_object` in signatures). Only
with protocol 8: a flat object inside the data is 24 bytes (type, flags, binder/handle where they were; cookie at 16 instead of 12),
`IPCThreadState` converts `binder_write_read`, `binder_transaction_data`, command numbers, pointer words and the offsets array at the
driver. servicemanager is C with compile-time structs: `servicemanager` asks the version and execs `servicemanager8` (same sources,
`-UBINDER_IPC_32BIT`).
**Why one library.** Two libraries (chosen by `LD_LIBRARY_PATH` or a bind mount) would cost nothing on the phone, but init.rc 4.2 has no
condition to pick one with, setuid programs ignore `LD_LIBRARY_PATH`, and both would still need the same source changes to keep one ABI.
Templates would mean duplicating `IPCThreadState`, whose layout is public.
**Caveat.** A library that calls `Parcel::readObject` itself and reads `->cookie` would see the wrong word on protocol 8; nothing outside
libbinder does, and `vendor/samsung/goldenve3g` imports no `Parcel` symbol. `writeObject` with the 16-byte struct works on both.
**Tests.** `scripts/a64/tests/`: `binder/binder_test.cpp` (nested callbacks, binder and fd passing, appendFrom, weak refs, one-way, error
status, death notification, bench), `build32.sh`, `inject32.sh`, `run32.py DIR 7|8`.
**Results (32-bit images; 2026-12-26).** Same image on the harness kernel: `BINDER PASS protocol 7`, 60 services, no crash; on the
arm64 kernel: `BINDER PASS protocol 8`, `servicemanager8` running, 60 services, Settings and Launcher run (one unexplained FATAL log
line in one of four boots, not seen again). The same failing test lines appeared with the unpatched libbinder (the bug below).
**Cost on protocol 7.** A load and a branch per driver call, command and flat object. Original and patched library alternating in one
VM (`qemu-system-arm`, `LD_LIBRARY_PATH`, 6 x 20,000 calls each, loaded host), medians: empty 5730 -> 5418, 32 bytes 5636 -> 5798,
binder object 3376 -> 3374, descriptor 5040 -> 5051 round trips/s; runs of one library differ by 15%, no sign is consistent.
`libbinder.so` 140,564 -> 144,660 bytes (one page), `servicemanager8` 9.7 KB more on disk.
**Found on the way (4.2.2, not from this patch, not fixed):** `Parcel::setDataSize(0)` on an own parcel with objects frees the offsets
array twice (`realloc(p, 0)`), SIGSEGV `deadbaad`.

## INTERNET permission without the paranoid patch (`patches/net-permission.patch`)
**What.** In the zygote child (still root, app groups set): app uid and no group inet -> ask the kernel (drop `CAP_NET_RAW`,
`socket(AF_INET)`). `EACCES` = Android kernel (phone): nothing more. Else a seccomp filter: `socket`/`socketpair` only for `AF_UNIX`,
`AF_NETLINK`, `AF_BLUETOOTH` (others `EACCES`), `socketcall` refused, `io_uring_setup` `ENOSYS`, both ARM ABIs, other ABIs killed. No
`no_new_privs` (su keeps working). No seccomp -> empty network namespace; neither -> the app does not start. System uids are not touched.
| way | why not (or only as fallback) |
|---|---|
| seccomp | chosen: ~60 lines, inherited over exec and threads, same `EACCES` as the phone's kernel |
| network namespace | fallback: no network at all, but abstract unix sockets (jdwp) go too and the error is `ENETUNREACH` |
| cgroup BPF (Android 9+) | kernel 4.14+, cgroup2, a BPF loader; none on 3.18 |
| iptables owner match | filters packets, not sockets; per-uid rules kept current by netd; `xt_owner` must be in the kernel |
**As with paranoid network:** a socket passed to the app by a process that may open one works; name lookup through netd is not affected.
**Differs:** an app of a system uid without inet is not restricted (the phone's kernel would refuse it); a SELinux policy that denied the
zygote's probe socket with `EACCES` would be taken for the Android kernel (no SELinux in these builds).
**Kernel needs:** `CONFIG_SECCOMP_FILTER` (7.4 defconfig has it) or `CONFIG_NET_NS`. The arm64 3.18 test kernel and the 32-bit harness
kernel have **neither**: with this patch apps without INTERNET do not start there until one is configured.

**Results.** `scripts/a64/tests/net/` (a raw-syscall C client, arm and arm64, started from two APKs with and without the permission),
`net64.py`, `run32.py` + `kernel32.sh`.
| image, kernel | without INTERNET | with INTERNET |
|---|---|---|
| unpatched, 7.4 | TCP, UDP, IPv6, listen all work | work |
| patched, 7.4 arm64 (seccomp) | every inet/packet/SMC/RxRPC socket `EACCES`, Java `SocketException: EACCES`; also from exec'd native code, high bits set in the family, `socketpair`; `io_uring_setup` `ENOSYS`; unix, netlink, bluetooth as before | unchanged |
| the same, exec'd 32-bit binary (TCG, cortex-a53: Apple cores have no AArch32) | the same, plus `socketcall` `EACCES` | unchanged |
| patched 32-bit, 3.18 + seccomp | the same | unchanged |
| patched 32-bit, 3.18 + NET_NS only; arm64 3.18 + NET_NS | sockets open but reach nothing (`ENETUNREACH`, own namespace) | unchanged |
| patched 32-bit, 3.18 with neither | the app is not started (`uid N has no INTERNET permission and the kernel cannot enforce it`); launcher and systemui loop | unchanged |

`scripts/a64/build-kernel.sh` now sets `CONFIG_NET_NS=y` (the next 3.18 arm64 kernel build has the fallback).
**Cost.** Phone: `capget`, `capset` and one refused `socket()` per app start. Filtered processes: up to ~10 BPF instructions per
system call (not measured). Nothing for processes with the permission.
**To test on the phone:** an app without INTERNET still gets `EACCES`, `grep Seccomp /proc/PID/status` prints nothing or 0 (3.4 has no
seccomp filters; the phone config has `CONFIG_ANDROID_PARANOID_NETWORK=y`), apps start as fast as before; for binder: boot, `selftest`,
media, camera, Bluetooth, RIL (the vendor blobs), `dumpsys`.
**Before merging:** the qemu_arm harness kernel needs `CONFIG_SECCOMP=y CONFIG_SECCOMP_FILTER=y`, or its corpus runs lose every app
without INTERNET. `rom/build.sh` does not apply the three patches; `tests/build64.sh` does, in trees of its own.

## Found on the way: zygote dies after many forks (arm64, not from these patches, open)
During the corpus run one VM lost its zygote (`Fatal signal 11` in pid of zygote, thread "main", right after it restarted its threads;
every later app start fails with `ZygoteStartFailedEx`). Cause of the load: `com.simplytranslate_mobile` aborts at start and is
restarted every ~25 ms. `scripts/a64/tests/zygote-forkstress.py` reproduces it: the **unpatched** image died after about 11,000
forks, the patched one after about 23,000, same signature (one run each: no rate). Probably the same family as the GCDaemon crash
under investigation. `init` does not restart zygote in this test image (`oneshot` in `framework.rc`).

