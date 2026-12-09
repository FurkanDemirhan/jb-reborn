# Kernel patches for early 3.x kernels (GT-I8200 stock = Samsung Linux 3.4.5) — what JB-Reborn needs, what helps apps

Written 2026-12-04 by the ROM agent for the device agent. **Short answer: the ROM as built today needs NO kernel change** — it is a
4.2.2 userspace and every syscall our bionic additions use exists since ≤ 2.6.27 (checked: `epoll_create1`, `inotify_init1`,
`timerfd_create/settime`, `utimensat`, `sendfile64`, `mmap2`; monotonic condvars use plain `FUTEX_WAIT` with a relative timeout).
Boot with the **stock Samsung kernel first**. The list below is what to backport *afterwards*, in priority order, as a numbered
patch series in `patches/kernel/` (decision D-015: stock tree + ordered series, one feature per patch, each with its source commit).

Kernel source: Samsung GPL drop for GT-I8200 (opensource.samsung.com) or `MasterPlexus/kernel_i8200` (branch `kk4.4`, 3.4.5).
Toolchain: GCC 4.6/4.7 `arm-eabi` (the one in `aosp-4.2.2/prebuilts/gcc/linux-x86/arm/arm-eabi-4.6`) — newer GCCs need extra
fixes on 3.4 (`-fno-pic`, `asm goto`, `__builtin_bswap`, gcc5 inline semantics): avoid unless needed. Build inside the container.

## P0 — security
Upstream commit ids `19be0eaffa3a`, `e9c243a5a6de`, `a134f083e79f`, `7a3cee43e935` **verified** in torvalds/linux (2026-12-04); which I8200 kernels already contain which fix: **`docs/KERNEL-SOURCES-I8200.md`** (checked by code signature). CVE-2013-2094 is already fixed in all of them. The remaining ids/CVEs (2016-0728, 2014-4943, 2017-7533) are not verified yet.
 (a daily-driver phone must have these; small, well-known, upstream-backported to 3.4 by many ROMs)
| CVE / name | fixed upstream | why |
|---|---|---|
| CVE-2016-5195 "Dirty COW" (mm/gup) | 4.9-rc2, backports exist for 3.4 (`19be0eaffa3a` + 3.4 variant) | root by any app |
| CVE-2014-3153 "towelroot" (futex requeue) | 3.15 (`e9c243a5a6de`) | root by any app |
| CVE-2015-3636 "pingpong" (ping_unhash) | 4.1 (`a134f083e79f`) | root by any app |
| CVE-2013-2094 (perf_swevent_init) | 3.9 | root; or disable `CONFIG_PERF_EVENTS` |
| CVE-2019-2215 (binder epoll UAF) | 4.14 (`7a3cee43e935`) | binder is our IPC; Android ships a 3.4/3.10 variant |
| CVE-2016-0728 (keyring refcount), CVE-2014-4943 (PPPoL2TP), CVE-2017-7533 (inotify rename race) | various | lower priority |
Source of ready 3.4 backports: the security patches applied in LineageOS 13/14 trees for 3.4 kernels (e.g. Samsung `lt02`/`lt023g`
PXA986 kernels, same SoC) — cherry-pick, never blind-merge.

## P1 — memory (1 GB RAM device; biggest user-visible win)
- **zram + zsmalloc** (staging in 3.4: `drivers/staging/zram`, `zsmalloc`) — enable `CONFIG_ZRAM`, `CONFIG_ZSMALLOC`, LZO; set up
  a ~256–384 MB zram swap in the device `init.*.rc` + `swapon`. Backport the 3.10/3.14 zram fixes if the 3.4 one is unstable.
- `CONFIG_KSM` (merges identical pages; useful with many Dalvik processes) — test battery impact.
- LowMemoryKiller tuning via `/sys/module/lowmemorykiller/parameters/minfree` (no patch).
- **F2FS (`fs/f2fs`) donor**: `artifacts/device-ref/koloses/` (`Koloses/kernel_i8200` 3.4.5) already includes a complete 3.4.5 `fs/f2fs/` (`include/linux/f2fs_fs.h`, `include/trace/events/f2fs.h`, `CONFIG_F2FS_FS=y`, `XATTR/POSIX_ACL/SECURITY=y`). `aosp-4.2.2/kernel/samsung/goldenve3g` (`zvihell`, `cyanogenmod_goldenve3g_defconfig` with `CONFIG_TOUCHSCREEN_MXT224S=y`) lacks `fs/f2fs/`. Hold switching off the stock prebuilt `zImage` until the user opts into a full source-built kernel + hardware regression pass + `/data` reformat.

## P2 — app compatibility (native code in modern APKs; each has a userspace fallback today, the kernel version is faster/safer)
| feature | upstream | who uses it | fallback without it |
|---|---|---|---|
| `getrandom()` | 3.17 | BoringSSL/Rust/Go runtimes in app .so files | `/dev/urandom` (all handle ENOSYS) — optional |
| `memfd_create()` | 3.17 | some media/IPC libs | ashmem — optional |
| seccomp-bpf + `PR_SET_NO_NEW_PRIVS` | 3.5 | Chromium-based WebViews/browsers bundled in apps (sandbox) | they run unsandboxed or refuse to start — **useful** |
| `O_TMPFILE` | 3.11 | rare | normal temp files |
| `renameat2` | 3.15 | rare | rename |
| ARM vDSO `clock_gettime` | 4.1 | everything (speed) | syscall (slower) — nice-to-have |
Go-built native libraries (gomobile) need ≥ 2.6.32 and newer Go releases want ≥ 3.2: 3.4 is fine.

## P3 — only if the ART/newer-userspace ladder (D-006/D-010) ever reaches the device
Android 5–7 userspace ran on 3.4 (Lollipop/Marshmallow devices shipped it): binder protocol stays 32-bit; ART needs nothing new.
Android 8+ userspace needs SELinux policy features, `CONFIG_SECCOMP_FILTER`, newer binder (scatter-gather, `BINDER_IPC_32BIT` off),
`CONFIG_CGROUP_*` and **kernel ≥ 3.18** per CDD — not realistic on this SoC (vendor GPU/RIL blobs are 4.2-only). Our project keeps
the 4.2.2 userspace for exactly that reason (see docs/07).

## Config checklist (verify on the stock kernel, `/proc/config.gz` if present)
`CONFIG_ANDROID_BINDER_IPC=y`, `CONFIG_ASHMEM=y`, `CONFIG_ANDROID_LOGGER=y`, `CONFIG_ANDROID_LOW_MEMORY_KILLER=y`, `CONFIG_EXT4_FS=y`,
`CONFIG_TUN=y` (VPN apps), `CONFIG_NETFILTER_XT_MATCH_QTAGUID=y` (data usage), `CONFIG_IKCONFIG_PROC=y` (please enable),
`CONFIG_FUSE_FS=y` (storage apps), `CONFIG_INOTIFY_USER=y`, `CONFIG_EPOLL=y`, `CONFIG_SIGNALFD/TIMERFD/EVENTFD=y`.

## How to deliver a kernel change
1. Work in `aosp-4.2.2/kernel/samsung/goldenve3g` (new project, git, branch `jbr-dev`), one commit per patch, message = upstream
   commit id + CVE/feature. 2. `scripts/export-patches` (add the project to its list if needed) → `patches/kernel/`.
3. Build zImage in the container, pack `boot.img` with the stock ramdisk (`mkbootimg` with the stock base/pagesize/cmdline),
   flash only `boot`, keep the stock boot.img at hand. 4. Log every build failure in `docs/BUILD-LOG.md`, findings in `docs/SHARED-NOTES.md`.

## Update 2026-12-06: device-independent library
Everything in this document that is not tied to one phone now lives (or will live) in **`kernel-patches/`** (features + Kconfig fragments + profiles + the `ks` tool), so other devices can take
what fits their kernel version: `kernel-patches/tools/ks check <tree> --profile art-3.4`. Seeded: `art-baseline` (config), `f2fs` (3.4 patches, archived), `memory-zram`, `security-p0` (tracking). VM test kernels:
`scripts/build-kernel-vm 3.4|3.18` (Linux 3.4.113 mirrors the phone's series). Device-specific kernel work stays in the device trees.
