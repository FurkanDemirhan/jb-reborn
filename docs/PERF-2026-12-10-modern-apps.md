# Optimisation report - modern apps on a 1 GB device (GT-I8200Q)

Date: 2026-12-10. Method: no app source or APK was modified; every lever tested lives on
the ROM/runtime side (ART compiler filter, heap, LMK, HWUI caches, stock service diet,
I/O scheduler, zram). All numbers were taken on the device with `adb`.

Baseline (idle, r291 + hotfixes): MemTotal 871,668 kB, MemFree ~170-179 MB, zram 320 MB
(3.3 MB used), 129 processes, LMK minfree 32/40/48/56/64/80 MB, 2x Cortex-A9 interactive
governor (CPU1 comes online under load), GPU Vivante GC1000 GLES 1.1.

## Results

| # | Lever | Change | Measurement | Verdict |
|---|---|---|---|---|
| 1 | App AOT compile (large app) | `dex2oat --compiler-filter=speed` (ChatGPT, 90 MB dex) | dex2oat grew to ~460 MB RSS and was **killed by the LMK** after 3m47s (RC=137), leaving a 300 MB partial oat | **Not viable** (does not fit in 1 GB) |
| 2 | App AOT compile (small app) | Aurora Store `speed` | compile 41 s, oat 12.9 -> 35 MB; start **2413 -> 2065/2107 ms (~14% faster)**, PSS **39.3 -> 49.6 MB (+10 MB)**; an ANR appeared in the first test but was caused by my wrong oat ownership restore - it ran clean as `system:u0_a50` | **Partial**: works for small apps; costs RAM |
| 3 | HWUI cache sizes | `ro.hwui.texture_cache_size 24->8`, `layer_cache_size 16->8` | Aurora PSS with small caches: 3 runs 47.3/48.7/49.0 MB; with default ~52.3/52.3 MB. Dalvik heap varies 21-34 MB run to run = noise | **Inconclusive**, needs a boot-to-boot re-measure (`ro.*` props cannot change without a reboot) |
| 4 | I/O scheduler | cfq vs deadline vs noop | 64 MB write: cfq 151.1, deadline 152.2, noop 144.9 MB/s | **No difference**; cfq kept |
| 5 | Process limit | AMS `MAX_HIDDEN_APPS=24` (16 empty + 8 hidden) | found in source; this `am` version cannot change it live | Candidate (needs a new build) |
| 6 | Stock service diet | Exchange, MusicFX, DeskClock, Calendar(+Provider), Bluetooth, FusedLocation, smspush... | together hold ~77 MB PSS | Candidate (product list) |
| 7 | KSM | not in the kernel (CONFIG_KSM off) | - | Candidate (kernel rebuild) |

## Recommended next steps (in order)

1. **Selective AOT for small/hot apps**: not at install time; compile with `speed` in the
   background (screen off, charging) after the app has been used. Never attempt full AOT
   for large apps like ChatGPT; improve memory/IO for those instead.
2. **Stock service diet** (cheapest wins): drop Music, MusicFX, Calendar(+Provider),
   DeskClock, Exchange2, VoiceDialer from `generic_no_telephony.mk`; disable the Bluetooth
   PAN service; make FusedLocation on-demand.
3. **Lower the process limit** (`MAX_HIDDEN_APPS` 24 -> 12): keep 12 empty apps instead
   of 24, leaving more RAM for the foreground app.
4. **KSM**: rebuild the kernel with `CONFIG_KSM=y`; share pages across the 20+ Java
   processes; turn it on while the screen is off.
5. Set the HWUI cache sizes at boot and re-run the real A/B.

Every change must land in docs/OPTIMIZATION-LOG.md with a before/after number and a corpus
run (CLAUDE.md rule 9).

## Round 2 (2026-12-10): zero-RAM-cost levers - all neutral

Repeated Aurora Store cold start (`am start -W`, 3 runs each, on the same device):

| Lever | Baseline | Changed | Verdict |
|---|---|---|---|
| read_ahead_kb 128 -> 512 | 2110/2151/2243 ms | 2212/2266/2266 ms | no gain (worse) - restored 128 |
| interactive governor: go_hispeed_load 99->80, timer_rate 20->10 ms, min_sample 80->40 ms, hotplug lock=1 | 2152/2164/2222 ms | 2170/2186/2230 ms | no gain - restored |
| /data remount without `discard` (continuous TRIM cost) | 2243 avg | 2181/2189/2226 ms | no gain (same as noise) - mount restored |
| `debug.hwui.render_dirty_regions=false` | 2179 avg | 2105/2238/2438 ms | no gain - prop reset |

Conclusion: the runtime side is already tuned; the remaining wins are structural
(fewer boot services = less RAM, lower process limit, KSM in the kernel, selective AOT
for small apps). Measured app-start noise on this device is about +/-150 ms, so only a
change bigger than that is worth acting on.

## Round 3 (2026-12-10): source-level scan, no-RAM-cost levers

Idle CPU profile (30 s, /proc/<pid>/stat deltas): system_server 31% of one core,
background ChatGPT 19%, SystemUI 11%, kworker 7%, surfaceflinger 4%. The stock
daemons are cheap; the Java processes dominate.

| Lever | Baseline (5 runs avg) | Changed (5 runs avg) | Verdict |
|---|---|---|---|
| Dalvik heap: heapmaxfree 8m->4m, heapminfree 2m->1m, heaptargetutilization 0.75->0.6 | 2234 ms | 2232 ms | no gain - keep the current values |
| TCP buffers (tcp_rmem/wmem, window scaling, SACK) | already 512K/1M/2M auto-tuned, all enabled | - | nothing to change |
| CheckJNI | already opt-in (A18) | - | nothing to change (kernel param ignored) |

## KSM (item 3)

The 3.4 source (`kernel/samsung/goldenve3g`, zvihell) ships `mm/ksm.c`; the stock
`zImage` on the phone was built without `CONFIG_KSM`. A kernel with `CONFIG_KSM=y`
was built from the in-tree source with the AOSP arm-eabi-4.6 toolchain
(see docs/BUILD-LOG.md). It needs a boot.img flash and then a measurement of
`/sys/kernel/mm/ksm/pages_shared * 4096` saved bytes vs the CPU cost while scanning.

### KSM build detail (2026-12-10)

- `cyanogenmod_goldenve3g_defconfig` has `# CONFIG_SWAP is not set`, `# CONFIG_ZRAM is not set`,
  `# CONFIG_ZSMALLOC is not set`, `# CONFIG_KSM is not set` - the vendor
  `pxa986_golden_rev02_defconfig` has SWAP/ZRAM/ZRAM_FOR_ANDROID/ZRAM_FOR_RTCC2 enabled, so the
  phone's stock kernel does have zram (that is why the zram daemon works there).
- The source-built kernel is built with SWAP, ZRAM, ZSMALLOC, KSM added on top of the cyanogen
  defconfig (artifacts/ksm/{zImage-ksm,config-ksm}, packed boot: artifacts/ksm/boot-ksm.img).
- zram_setup.c turns KSM on (pages_to_scan 150, sleep 500 ms) when /sys/kernel/mm/ksm exists.

### Flash attempt 1 (2026-12-10): stuck at the Samsung logo

The KSM + ZRAM + RTCC2 boot image was flashed: the kernel booted (zram `Adding 327676k swap on /dev/block/zram0`, `/sys/kernel/mm/ksm` present, ksmd running) but SurfaceFlinger segfaulted in `eglCreateContext` and the system hung at the Samsung logo. The GPU driver is the prebuilt `/system/lib/modules/galcore.ko` (from `vendor/samsung/goldenve3g/proprietary`) with vermagic `3.4.5-2848715`: the stock kernel reports exactly that, while the rebuilt kernel reported `3.4.5-CyanogenMod-perf-ga74bf17-dirty`, so `insmod` was rejected and `/dev/graphics/galcore` was missing. The phone was rolled back to the working boot image (`artifacts/device/boot-backup/boot-current.img`, sha256 `19e47d896ec93673e8c15ac402f63694bb9838c3043e3c715fa0c0eaad879b0c`) and boots normally; the next build sets `CONFIG_LOCALVERSION="-2848715"` with `CONFIG_LOCALVERSION_AUTO` off. No KSM savings have been measured yet - `pages_shared` will be re-measured once the corrected kernel boots.

## Round 4 (2026-12-10): why swap stays near zero

Measured on the phone (art-r291, uptime 2 h, `zram_setup` running):

| Metric | Value |
|---|---|
| MemFree / Cached | 265,152 / 277,728 kB |
| SwapTotal / SwapFree | 327,676 / 323,860 kB (3,816 kB used) |
| pswpout (lifetime) | 1,373 pages (~5.4 MB in 2 h) |
| LMK params | min_interval=20, nr_reclaim=4096, min_reclaim=1000000, min_freeswap=8192 |

Source analysis of the 3.4 kernel (`kernel/samsung/goldenve3g`):

- The stock kernel is built with `CONFIG_ZRAM_FOR_ANDROID` + `CONFIG_ZRAM_FOR_RTCC2`
  (the `/sys/class/kcompcache/rtcc_trigger` node exists and the RTCC LMK params are live).
- With `CONFIG_ZRAM_FOR_ANDROID`, `mm/vmscan.c` sets `may_swap = 0` for direct reclaim
  (`try_to_free_pages`, l.2567), kswapd (l.2817) and zone reclaim (l.3678). Only the
  Samsung RTCC reclaim path (`rtcc_reclaim_pages`, l.3435, a separate thread woken by
  `rtcc_trigger` or LMK/cgroup hooks) reclaims with `may_swap = 1`.
- Our AOSP 4.2.2 framework never calls Samsung's RTCC trigger, which is exactly why
  `zram_setup` pokes `/sys/class/kcompcache/rtcc_trigger` manually.
- Consequence: when free memory drops, anonymous pages are *not* swapped by normal
  kernel reclaim; the LMK kills apps instead. Swap only grows in the 16 MB chunks the
  daemon requests (min_reclaim=1000000 disarms the thread after each run).

So "swap never used" is stock-by-design, not a bug - but it means zram only helps when
our daemon drives it. Options to improve this are the next decision point.

### Kernel rebuild with the stock zram options (2026-12-10)

The first rebuilt kernel had `CONFIG_ZRAM=y` but `ZRAM_FOR_ANDROID`/`ZRAM_FOR_RTCC2` off: `oldconfig`
answers the new prompts with the default `n`. Appending the two options *after* the first `oldconfig`
and running a second pass enables them (`depends on ZRAM && ANDROID`, both already `y`).

Final config (artifacts/ksm/config-ksm): `CONFIG_SWAP=y CONFIG_ZRAM=y CONFIG_ZSMALLOC=y CONFIG_KSM=y
CONFIG_ANDROID=y CONFIG_ZRAM_FOR_ANDROID=y CONFIG_ZRAM_FOR_RTCC2=y`. zImage 3,872,936 B.

`artifacts/ksm/boot-ksm.img` (4,235,264 B) was packed with `scripts/staged/pack-ksm-boot.sh`; its
header matches a known-good boot.img (kernel @ 0x10008000, ramdisk @ 0x11000000, second @ 0x10f00000,
tags @ 0x10000100, page 2048) - only the sizes differ. **Not flashed yet: needs the user's approval.**

## Round 5 (2026-12-10): process census + source scan

Idle process census (119 processes, total RSS 767,316 kB): ChatGPT 181 MB, system_server 74 MB,
Aurora 63 MB, SystemUI 50 MB, GMS 44 MB, LatinIME 44 MB, Play Store 40 MB, Launcher 39 MB,
GMS:persistent 36 MB, media 33 MB, Bluetooth 28 MB, phone 27 MB, fused location 26 MB, smspush 26 MB.

| Finding | Cost | Action |
|---|---|---|
| `MAX_HIDDEN_APPS = 24` (ProcessList.java) | up to 24 cached app processes held | **C98**: lowered to 12 in both trees |
| `com.android.location.fused` bound at boot by `LocationManagerService.loadProvidersLocked` | 26 MB RSS + 11 threads always | candidate: bind lazily on the first location request |
| `com.android.smspush` (WAPPushManager, from full_base) | 25 MB RSS at boot | candidate: leave out of the product (only WAP-push SMS) |
| `com.android.bluetooth` bound at boot for name/address even when off (C68 retry logic) | 27 MB RSS | candidate: skip the boot bind when the address is already stored |
| `MADV_MERGEABLE` in bionic `mmap.c` | every anon private mmap is already mergeable | KSM kernel is the matching enabler (no code change) |
| `ro.config.low_ram` | only an API stub in this 4.2.2 - no built-in low-RAM behaviour | nothing to switch on |

The KSM kernel plus the already-mergeable bionic heaps is the main memory lever: it saves duplicated
pages across the 20+ Java processes without removing any feature.
