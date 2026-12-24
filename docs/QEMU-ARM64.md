# QEMU arm64 kernel with 32-bit userspace (binder protocol 8 test bed)

Boots our 32-bit ARM 4.2.2 images on a 64-bit kernel. A 64-bit kernel only speaks binder protocol 8, so this is where the libbinder + servicemanager port gets tested.

```
scripts/build-kernel64                      # -> artifacts/qemu64/{Image,.config}   (docker: jbr-k64-build, volume jbr-k64-work, 4 jobs)
scripts/qemu64-run --selftest               # kernel + 32-bit static busybox only; prints PASS
QEMU_EXTRA=-snapshot scripts/qemu64-run artifacts/qemu_art     # full system, images left unchanged
```

## Kernel
- **Linux 3.18.140**, the same tree as the 32-bit harness (`kernel/linux-3.18.140.tar.xz`, 81,520,012 B, https://cdn.kernel.org/pub/linux/kernel/v3.x/linux-3.18.140.tar.xz). It has staging `logger`, `ashmem`, `lowmemorykiller`, `sync`; its binder has no 32-bit protocol on 64-bit kernels (`ANDROID_BINDER_IPC_32BIT` depends on `!64BIT`). No Android common branch needed.
- Config: arm64 `defconfig` + `kernel/android-qemu.fragment` (same as the 32-bit kernel) + `COMPAT`, `ARM64_4K_PAGES`, `RTC_DRV_PL031`, `FB_VIRTUAL`.
- Two one-line source patches (sed in the build script, applied to the volume copy): CP15 barriers stay enabled for 32-bit code (3.18 has no emulation); `/proc/cpuinfo` shows `neon`/`vfp` features to 32-bit tasks.
- No `/dev/alarm`, as on the 32-bit harness kernel (`CONFIG_ANDROID_INTF_ALARM_DEV=y` would add it).
- Compiler: native arm64 `gcc-5 5.4.0-6ubuntu1~16.04.12` (17,618 kB installed, plus `libc6-dev` 2.23, `make` 4.1) from the Ubuntu 16.04 archive (ports.ubuntu.com) in the official `ubuntu:16.04` arm64 image (41 MB). Volume `jbr-k64-work`: 2.0 GB. Image: 8,106,328 B.

## Machine
`qemu-system-aarch64 -M virt -cpu cortex-a53` under TCG (Apple CPUs have no AArch32; tested QEMU 11.1.4). Same disk order as `scripts/qemu-run` (vda = `/system`). `virt` has no PL111, so `/dev/graphics/fb0` is the kernel's virtual framebuffer: no window and no QEMU `screendump`.

The selftest uses `artifacts/scratch/rec-adb/sbin/busybox` (BusyBox 1.38.0, 32-bit ARM static-pie); if that scratch file is gone, pass `BUSYBOX=/path/to/any/32-bit-arm-static-busybox`.

## Result on 2026-12-22 (protocol-7 userspace, `artifacts/qemu_art`)
Kernel boots, 32-bit `init` runs, `/system` and `/data` mount, serial shell works. Binder fails as expected:
```
binder: 960:960 ioctl c0186201 ffac27a0 returned -22          (servicemanager: 24-byte BINDER_WRITE_READ, v8 wants 48)
E/ProcessState( 1265): Binder driver protocol does not match user space protocol!
F/ProcessState( 1265): Binder driver could not be opened.  Terminating.
init: critical process 'servicemanager' exited 4 times in 4 minutes; rebooting into recovery mode
```
The reboot ends QEMU (`-no-reboot`). To keep the shell, run `su 0 stop servicemanager` as soon as the prompt appears.

Not tested at that time: anything past binder.

## Result on 2026-12-23 (protocol-8 userspace)
```
scripts/build-binder8-image.sh     # -> artifacts/qemu_art_b8 (volume jbr-out-b8)
QEMU_RUN=scripts/qemu64-run python3 scripts/qemu-session.py ...            # with QEMU_IMAGES=artifacts/qemu_art_b8
QEMU_RUN=scripts/qemu64-run CORPUS_SETTLE=90 CORPUS_PRELAUNCH=240 scripts/corpus-parallel.sh 4 b8 artifacts/qemu_art_b8
```
The system boots completely (`sys.boot_completed=1`, `system_server` and `servicemanager` up).

Three faults on the way were in the test rig, not in the port:
- **vfb starts at 8 bpp**: gralloc maps a buffer half the needed size and `surfaceflinger` segfaults in a loop. Fixed with `video=640x480-16` in `scripts/qemu64-run`.
- **Stale runtime**: the `qemu_arm` product packages a prebuilt `libart`; the image needs `scripts/art/inject-libart-qemu.sh qemu_art_b8` (done by the build script).
- **No physical keys on `virt`**: `monkey` exits -5 unless run with `--pct-syskeys 0`.

No screenshots on this machine type (no display device).

### App corpus (375 apps), 2026-12-23
| Run | Clean |
|---|---|
| protocol-8 image, full run, 4 VMs | 311 |
| normal r108 image (arm32 emulator), same corpus | 319 (320 after one rerun) |

Ten apps were clean on r108 but not here. None of them turned out to be a binder fault:
- 4 passed when rerun one at a time (lock screen or slow start under load).
- 5 aborted on the **test kernel**: mainline 3.18 emits the arm64 compat syscall table sequentially and slot 383 is only a comment, so `getrandom` (384) ran `memfd_create` and BoringSSL aborted in `RAND_bytes`. Fixed in `scripts/build-kernel64`; all 5 then passed.
- 1 (`azi_demo`) still fails, and always will on a 64-bit kernel: it ships only an arm64 `unzip` and runs it whatever the device says. On a 32-bit kernel `execvp` gets `ENOEXEC` and hands the file to `sh`, which fails silently; a 64-bit kernel accepts the arm64 ELF and then reports `ENOENT` (no `linker64`).

So: **320 of 375 clean after reruns**, the same count as r108, with no failure traced to binder.

Only these ten were rerun on the fixed kernel, not the other 365. Also added along the way: C123, so 32-bit userspace reports `armv8l` instead of `aarch64` (checked on this image with `app_process`). The kernel also has `virtio-rng` now: without it a fresh VM's entropy pool never fills and a blocking `getrandom()` hangs.
