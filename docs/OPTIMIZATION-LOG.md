# OPTIMIZATION-LOG

One row per optimisation. Baseline is frozen at the end of Phase 3. Compat check = corpus run id showing no regression.

| ID | Date | Area | Hypothesis | Expected | Measured (RAM / CPU / boot / size) | Compat check | Status |
|----|------|------|-----------|----------|------------------------------------|--------------|--------|
| F1 | 2026-12-03 | footprint | api-stubgen (2,100+ default-behaviour API 18–29 stubs) is nearly free | <+100 KB | framework.jar 3,984,563→4,026,322 B (+41 KB), core.jar 1,326,731→1,330,984 B (+4 KB), /system 172,240→172,328 kB; smoke MemFree 690 MB right after a cold first boot (745 MB warm earlier: not comparable, re-measure at equal uptime) | corpus ac3j | measured |
| H1 | 2026-12-06 | dalvik-heap | raise `dalvik.vm.heapgrowthlimit` `64m→96m` and `heapsize` `128m→192m` for Compose/DB apps | stops F-Droid Search OOM | Before (`64m`/`128m`, ~12h uptime at 23:37): `MemFree 332852 kB`, `Buffers 4804 kB`, `Cached 256168 kB`, `Total PSS 251498 kB`. After (`96m`/`192m` + `C61–C63`, 32s uptime at 00:02:28): `MemFree 459340 kB`, `Buffers 3736 kB`, `Cached 187560 kB`, `Total PSS 157846 kB` (`MemTotal 871668 kB`) | F-Droid 2.0.3 Search `"vibrator"` still OOMs at `96m` (`24707K/98304K`, `AppDaoInt_Impl.kt:2004`) | measured |
| H2 | 2026-12-06 | dalvik-heap | `ro.jbr.largeheap_packages=org.fdroid.fdroid` (`C64`, grants `192m` `heapsize` without `android:largeHeap`) | stops F-Droid Search OOM | F-Droid (`2.0.3`) Search `"vibrator"` completes cleanly: Dalvik `Size 139608 kB` / `Alloc 139241 kB` / `Pss 147413 kB`, `TOTAL PSS 185776 kB` | `"Vibrator"` result rendered (`fdroid_c64_results4.png`), zero OOM/ANR | measured |
| F2-F3 | 2026-12-06 | storage-fs | Koloses 3.4.5 `f2fs.ko` + `C83` `f2fs-tools 1.4.0` on `/cache` (`mmcblk0p14`, 344 MB) vs stock `ext4` (`journal_async_commit`) | faster small random/SQLite writes on eMMC | Sequential (`fs_bench` 64 MB+`fsync`/drop_caches): `ext4` W `10.11 MB/s` R `43.06 MB/s` vs `f2fs` W `10.70 MB/s` R `42.69 MB/s`. 4 KB random (32 MB): `ext4` syncW `651.1 IOPS` R `1938.1 IOPS` vs `f2fs` syncW `612.3 IOPS` R `1943.7 IOPS`. SQLite3 200 autocommit `INSERT`s (`DELETE` journal): `ext4` `4.83s` (`41.4/s`) vs `f2fs` `9.04s` (`22.1/s`, **1.87x slower**) | `F-1 insmod`, `F-2 mkfs/mount/fsck.f2fs` PASS, zero dmesg errors; `/cache` restored to `ext4`; **STOP before F-4** (no gain on 3.4.5 f2fs vs ext4 `journal_async_commit`) | measured (hold F-4) |
| PW1-P0 | 2026-12-06 | cpufreq / thermal | Switch `cpu0` `scaling_governor` from boot-default `userspace@1248 MHz` to `interactive` (`ondemand` fallback, `312000..1248000` kHz) in `goldenve3g/rootdir/init.pxa988.rc` (`C104`) | idle CPU drops to `312 MHz` OPP, lowering temperature and idle power before ART `dex2oat` | **BEFORE (`userspace`):** Screen-OFF 20.08 s `100.0% @ 1248 MHz` (`+2009` jiffies, `0% @ 312 MHz`), Screen-ON 5.62 s `100.0% @ 1248 MHz`, CPU0 busy `0.55%`/`1.80%`, `sec-fuelgauge`/`battery/temp` **`31.0–32.0 °C`** (`pxa988-thermal` `80000` floor). **AFTER (`interactive`, `boot.img` `4,233,216` B, settled uptime 80.7 s):** Screen-OFF 20.04 s **`95.51% @ 312 MHz`** (`+1914`/`2004`), `1.45% @ 624 MHz`, `3.04% @ 1248 MHz`; Screen-ON 6.64 s `64.6% @ 312 MHz` / `6.3% @ 624` / `2.1% @ 1066` / `27.0% @ 1248`; CPU0 busy `1.75%` off (`cpuidle C1+C2` `97.7%`); **`sec-fuelgauge/battery/temp = 28.0 °C` (`-3.0 to -4.0 °C`)**. Cost: 0 RAM, 0 services, +4 lines in `init.pxa988.rc` | verified on `<DEVICE_SERIAL>` (`boot_completed=1`, `scaling_governor=interactive`) | measured / shipped (`C104`) |
| PW1-P1 | 2026-12-06 | wifi / sensors sleep PM | Stock prebuilt `wpa_supplicant` ignores `DRIVER SETSUSPENDMODE 1` (leaving SD8787 `delay_to_ps=1000 ms` and no firmware MEF multicast filter) and `sensors.mrvl.so` leaves `input7` (`magnetic_sensor`) polled at `5 Hz` with 0 active clients. Mirror `WifiStateMachine` suspend optimizations to `sys.jbr_wifi_ps=1/0` (`mlanutl` `pscfg 0 5 0 0 10 20 1` + `mef.conf` `01:00:5e`/`33:33` drop + `multicast off` on sleep, full restore on wake) and set `/sys/class/input/input7/poll=0` during `DisplayBlankerImpl.blankAllDisplays()` (`200` on unblank) (`C108`) | eliminate screen-OFF `mmc2` wakeups, drop `input_polled_device_work` to `0 Hz`, and leave screen-ON Wi-Fi/compass unchanged | **BEFORE (PW1/P0):** Screen-OFF 20.08 s `mmc2` `+5,952 ms` (`29.6%` `prevent_suspend`, `7–22 evts/s`), `IRQ 71` (`mmc`) `13.84/s` (`34.1/s` active LAN), `IRQ 86` (`i2c-2`) `54.1–57.7/s`, `input_polled_device_work` `25/5s` (`5.0 Hz`), `sec-fuelgauge` `28.0 °C`. **AFTER (`C108`, `boot.img` `4,235,264` B, settled 20.06 s Screen-OFF):** **`mmc2 active_count=+0, event_count=+0 (0.00/s), prevent_suspend=+0 ms (0.00%)`**; `IRQ 71` **`2.54/s` (`+51`, `-82%`)**; **`input_polled_device_work=0/5s` (`0 Hz`)**; `IRQ 86` **`43.77/s`** (remaining floor = stock `zImage` `pm80x_battery_work` `1 Hz` GPADC regmap reads); `97.01% @ 312 MHz`, `C2` `91.94%`, CPU0 busy `1.25%`, **`sec-fuelgauge/temp = 26.0 °C` (`-2.0 °C` vs P0, `-5 to -6 °C` vs baseline)**. Screen-ON (`6.14 s`) auto-restores `poll=200`, `pscfg 0 1 0 0 10 1000 1`, `MULTICAST`, `ping 192.168.1.1` `2/2` (`0%` loss). Cost: 0 resident services, +2 tiny `oneshot` shell transitions on screen toggle | verified on `<DEVICE_SERIAL>` (`WifiStateMachine` in `framework-compat.jar` + `PowerManagerService` + `init.pxa988.rc`) | measured / shipped (`C108`) |
| ART4 | 2026-12-07 | runtime (`ART 5.1` vs `Dalvik`) | Replace 4.2.2 Dalvik JIT with Android 5.1 ART AOT (`boot.art` `4.79 MB`, `boot.oat` `50.4 MB`, `A23` `SIGQUIT` skip, `A24` `interpret-only` >3 MB APKs, `A25` non-system `dexopt` off `AMS` lock, `A26` detached/serialized `/data` `installd` queue + `.tmp` rename & full system-app compile) on `GT-I8200Q` (`PW1-P0/P1` kernel PM) | faster cold app starts & lower idle JIT CPU, without blocking `system_server`/system apps behind long `/data` `dex2oat` runs | **Dalvik (`<DEVICE_SERIAL>` pre-flash):** boot `40.84 s`; cold `Settings` `610 ms`, `Contacts` `514 ms`; idle 15-proc PSS `228,182 kB` (`system_server 41,894`, `Launcher 18,318`, `SystemUI 17,448`, `Settings 13,682`), `/proc/meminfo` `MemFree 42,400 / Cached 551,688 kB`; Screen-OFF (`C108`) `97.01% @ 312 MHz`, `26.0 °C`. **ART4 r4 (`A26`, `<DEVICE_SERIAL>`):** 1st boot `86.73 s`; **warm boots #1/#2 `51.36 s` (`enable_screen 50,947 ms`) / `52.19 s` (`51,186 ms`)** (re-`dex2oat` triggered on every boot by missing `core-libart.jar` / `ENG build` check); cold **`Settings 588 ms`** (warm settled `749 ms`), **`Contacts 735–754 ms`** (down from `3,125–3,618 ms` in r3), **`Camera 859 ms`** (down from `36,765 ms` in r3), **`Browser HTTPS 729 ms`**; warm idle 14-proc PSS **`169,160 kB`** (`system_server 46,245`, `Launcher 24,308`, `SystemUI 23,723`, `Settings 5,401`, `Contacts 5,452`, `MemFree 393,960 / Cached 267,728 kB`; loaded 24-proc `322,962 kB`); 15+ min Watchdog **`system_server 855` survived `17m 10s` (`1,029.9 s`) zero resets**; Screen-OFF during warm-boot `dex2oat` churn `0.00–0.15% @ 312 MHz`, `33.0 °C` (`r3` settled `96.82% @ 312 MHz`, `mmc2 +0`) | Launcher, Settings, Contacts, Camera, Browser HTTPS (`libjbrnet`), `scrcpy 5.0.1` (`288x480` 60f H.264), `RapidSplit` install/uninstall, `SatStat`/`MicroG`, mid-compile raw-dex fallback (0 `CNFE`), `17m 10s` zero-Watchdog run; **open gaps blocking default switch:** (1) warm boots re-compile framework/system/user APKs (`DexFile_isDexOptNeeded` missing `core-libart.jar` + ENG build flag) keeping Screen-OFF busy ~5+ min, (2) `Aurora` `StackOverflowError` (`124KB` stack in Compose `hw4.R0`), (3) `WhatsApp` (`libwhatsappmerged.so` `SoLoader`), (4) `LibreTube` (`dex 038`) | measured (rolled back to Dalvik) |
| – | – | – | – | – | – | – | – |
| KSM1 | 2026-12-10 | kernel (KSM) | Enable CONFIG_KSM in the source-built 3.4 kernel; bionic already madvises anon mmaps MADV_MERGEABLE, so identical pages across the 20+ Java processes merge | save RAM with a bounded CPU cost | **Before (stock zImage, no KSM):** /sys/kernel/mm/ksm absent. **After (artifacts/ksm/boot-ksm.img, zImage 3,873,048 B, CONFIG_LOCALVERSION=-2848715 so the prebuilt galcore.ko loads):** after ~10 min at pages_to_scan=150/sleep 500 ms: `pages_shared=898`, `pages_sharing=13,864` (**56.8 MB saved** = 13,864 x 4 KB), `pages_unshared=20,007`, `full_scans=18`. CPU cost measured over 60 s: ksmd utime+stime 28,520 -> 28,829 jiffies = **309 jiffies / 60 s = 5.15% of one core** (2.6% of the 2 cores) | pending (needs a corpus run; flash verified on <DEVICE_SERIAL>: boot_completed=1, galcore loaded, zram swap mounted) | measured |

## BASELINE — stock AOSP 4.2.2 `jbr_qemu_arm` (2026-12-02, our 64-bit-host build, QEMU vexpress-a9, 2 vCPU, 1024 MB, eng build, no dexpreopt)

Raw log: `artifacts/logs/baseline-qemu_arm-20261202.log` · screenshot: `docs/img/boot-home-4.2.2-qemu.png`. QEMU TCG timings are **relative only**; redo on the real device in Phase 7.

| Metric | Value |
|--------|-------|
| `/system` content (`du -sk system`) | 172,240 kB (≈168 MB); ext4 image content 187,058,824 B; 907 installed files |
| `system/app` / `lib` / `framework` / `fonts` / `usr` / `media` | 68,072 / 40,344 / 18,472 / 12,452 / 9,104 / 8,204 kB (55 APKs in app/) |
| Idle RAM at ~130 s uptime (`/proc/meminfo`) | MemTotal 1,032,628 kB · MemFree 789,128 kB · Cached 127,440 kB · Slab 7,688 kB |
| Boot milestones (ms uptime, events log) | boot_progress_start 3,642 · preload 4,372→7,301 · system_run 7,436 · pms_start 7,564 · pms_ready 8,290 · ams_ready 9,094 · enable_screen 13,521 |
| `sys.boot_completed` | 1; SurfaceFlinger "Boot is finished" at 66,841 ms wall in one run |
| `system` (system_server) PSS | ≈24 MB (`dumpsys meminfo`); **other processes read 0 kB** — kernel lacked `CONFIG_PROC_PAGE_MONITOR` (now in the fragment; re-measure) |

Budgets from `docs/00` are relative to these numbers (+80 MB system, +10 % idle RAM, +15 % boot).

**Re-measure with netfilter/PSS kernel (2026-12-02 18:5x):** `/proc/meminfo` "RAM: 1,032,192 kB total, 786,836 free, 2,408 buffers, 127,696 cached, 31,004 shmem, 7,956 slab" → **used by apps+kernel ≈ 115 MB at idle** (total − free − buffers − cached). `system_server` PSS 24.6 MB. `dumpsys meminfo` shows 0 kB PSS for processes the activity manager has not sampled yet (lazy sampling, not a kernel problem); `procrank` only sees itself on this harness (needs pagemap access) → use `/proc/meminfo` deltas and `dumpsys meminfo <pid>` for A/B comparisons.

## 2026-12-13/14 performance round (modern app on a 1 GB dual-A9 phone; app = ChatGPT 1.2026.335, 60 MB dex)
| change | metric | before | after | notes |
|---|---|---|---|---|
| A78 (invoke-super sharpening root cause) + A79 (installd compiles /data apks with `speed` instead of interpret-only) | cold start until usable UI (`scripts/perf/ready.sh`, median of 5) | ~24 s, 31 s CPU | **~12.5 s, 15.7 s CPU** (`balanced`: 17 s / 21 s) | oat 300 MB (interpret-only 90 MB); on-device compile of ChatGPT 264 s (RSS 250 MB); host AOT 50 s (`scripts/perf/aot-install.sh`) |
| heapmaxfree 8m->16m, heapminfree 2m->4m (jbr_memtune derives them from RAM) | GC over a 60 s cold start (`scripts/perf/gcstats.sh`) | 22 GCs, 749 ms pause, **11.4 s GC CPU** | 15 GCs, 442 ms pause, **6.4 s GC CPU** | 32m/8m gives nothing more; target utilization 0.6-0.75 equivalent, 0.5 worse; growth limit 96m->128m has no measurable effect on this load but avoids OOM for apps with >90 MB live data |
| governor / hotplug experiments | startup | - | no gain | cpu0 sits at 1.25 GHz while busy (65 % of the window), the rest is I/O wait; locking cpu1 online did not help |
| end-to-end chat (r54, guest, "Name three colors", Wi-Fi) | tap send -> reply rendered | ~90 s on the interpreter-only image (r462, 2026-12-13) | **~25 s** (compiled app + GC tuning), no crash | `docs/NIGHT-REPORT-2026-12-14.md` |
| 125-app device corpus, compiled apps (A78/A79/A81) | clean launches | QEMU interpreter baseline run-art36: same 4 fatal apps | 116 clean, same 4 fatal (speed2 and speed3 after the API batches) | no regression |
| NOTE on the startup numbers above | what exactly was measured | - | - | The 24 s -> 12.5 s cold-start rows were measured on the FIRST launch after `pm clear` (onboarding, DB creation, feature-flag fetch: 15-30 s CPU). A returning guest (process force-stopped, data kept, r55) reaches its chat screen in ~4 s with BOTH an interpret-only and a `speed` oat (4 runs each, 3.4-5.0 s): there startup is not code-bound. The compiled code pays off in steady-state work: first chat reply ~90 s -> ~25 s, GC CPU, UI work while streaming. Fair future benchmark = a CPU-bound in-app workload, not `am start`. |
| CPU-bound micro workload (`com.jbr.selftest.PerfBench`: sort 120K Integers, string building, HashMap, sqrt loop; best of 3 rounds, r55) | total time | `-Xint` (pure interpreter, boot code interpreted too): 14.8 s (sort 6.8 s, string 1.4 s, map 4.3 s, math 2.3 s) | compiled (AOT/`speed`): **1.3 s** (sort 0.8 s, string 0.04 s, map 0.4 s, math 0.09 s) | ~11x overall, 24x for arithmetic loops, 40x for string building: the ceiling of what AOT of app code can bring on this CPU. `-Xint` also interprets the boot classpath, so the realistic gain of compiling APP code only is smaller (collections/String are boot code). |

| A90-A94 profile-guided AOT (2026-12-14) | ChatGPT (60 MB apk) compiled ON the phone, filter `speed`, dex2oat -Xmx384m | oat 300,282,288 B, compile 288 s, cold start (`coldstart.sh`) 4.8-5.3 s, first chat reply ~25 s | `--profile-file` from the ART 5.1 runtime sampler (3,121 sampled methods, 16.7k samples after ~3 min of use), top-k 90: **oat 95,334,832 B (-68%), compile 177 s (-39%), cold start 3.3-3.6 s (-30%), first chat reply 25 s (same)**; top-k 60: 93.8 MB / 167 s (the threshold barely matters: leaf methods are always compiled and dominate); RAM: page cache of the 300 MB oat is the cost the profile removes on the 1 GB phone | `scripts/perf/chat-reply-time.py`, `docs/subagents/reviews/profile-guided-aot.md`; needs A91 (dex2oat segfaulted on a real profile: dangling pointer in `ProfileFile::LoadFile`) |
| A90 sampler cost (ChatGPT, first 100 s after launch, utime+stime ticks of the app, ChatGPT compiled) | profiler off: 3288, 3154 (avg 3221) | 500 us interval (5.1 default): 4169, 4406 (+33%); 4 ms: 3313, 4114 (noisy); **2 ms (shipped): 3670, 3042, 3084 (avg 3265, +1%, within noise)** | after a flash the apps' oats are stale: measure only after the dexopt queue is idle (first r67 numbers 9000 ticks = interpreter + compile storm) | `/tmp/cpu.sh` idea: launch, idle 100 s, read /proc/PID/stat |

### 2026-12-24 — colour modes (AC195), r130 -> r131
Frame drawn into a texture (FBO) instead of glCopyTexSubImage2D. Scrolling in Settings, average frame: normal 20.3 -> 21.0 ms, greyscale 58.8 -> 33.3 ms, deutan 85.3 -> 44.0 ms. Off by default, no cost when off.

## Performance phase (from 2026-12-25), measured with `tests/perf/measure.sh`, fresh boot, medians

| Value | r140 (start) |
|---|---|
| system_server start / PMS / AMS / screen, s after kernel start | 16.2 / 17.8 / 19.6 / 24.4 |
| free / available memory after boot, MB | 412 / 693 |
| PSS and private dirty, MB: zygote, system_server, SystemUI, launcher, empty app | 17.8/0.9, 39.4/21.3, 16.9/10.6, 26.7/16.3, 10.5/7.8 |
| scrolling Settings, app drawer: median frame, janky | 16.5 ms 3.9 %, 16.5 ms 1.4 % |
| cold start, ms: Settings, Contacts, Calculator, Clock, Gallery, Calendar, empty app, Aurora Store | 783, 958, 728, 853, 786, 718, 403, 2746 |
| idle with the screen off: CPU busy, ksmd, kworker/u:2, system_server (ms per minute) | 3.1 %, 1500, 600, 70 |

### r141 (AC216: emoji index in the zygote, digits skip the emoji path) against r140
No clear effect in the script: cold starts within noise (Settings 783 -> 774, empty app 403 -> 393 ms), empty app private dirty 7.8 -> 7.9 MB, screen after 24.4 -> 23.7 s, preload 7.9 s in both. The empty app draws no text that needs the index, so the script cannot show the saving; the log shows that apps no longer parse the index themselves. Kept: it costs nothing. Janky frames 3.9 -> 5.2 % and 1.4 -> 2.0 % are 2 to 3 frames of one run each: watch it in r142.

### r142 (AC217: KSM paused with the screen off, cached style lookups; AC218: no GC while preloading) against r141
| Value | r141 | r142 |
|---|---|---|
| zygote preload | 7.9 s | **2.9 s** |
| screen enabled after kernel start | 23.7 s | **19.0 s** |
| CPU busy, screen off | 2.9 % | **1.1 %** (interrupts 111 -> 91 /s, context switches 83 -> 64 /s) |
| cold starts, scrolling | | same within noise |
| private dirty after boot: system_server, SystemUI | 22.2, 10.4 MB | 27.7, 13.6 MB (**worse**; available memory 689 -> 684 MB) |

The memory growth is not explained yet: suspects are the heap's growth limit after a preload without collections (more garbage before the first GC) and the later point of measuring relative to the start. Check with `kill -10` (forced GC) before blaming real use.

### r143 (the preloaded classes in boot.art, `JBR_IMAGE_CLASSES=1`; else equal to r142)
| Value | r140 | r142 | r143 |
|---|---|---|---|
| screen enabled after kernel start | 24.4 s | 19.0 s | **17.7 s** |
| preload in the zygote | 7.9 s | 2.9 s | 2.2 s |
| available memory after boot | 693 MB | 684 MB | **699 MB** |
| PSS of all processes | 212 MB | 222 MB | **206 MB** |
| private dirty: system_server, SystemUI, launcher, empty app (MB) | 21.3, 10.6, 16.3, 7.8 | 27.7, 13.6, 16.4, 7.9 | 27.3, 10.0, 15.7, **7.3** |
| cold start ms: Settings, Contacts, Calculator, Clock, Gallery, Calendar, empty, Aurora | 783, 958, 728, 853, 786, 718, 403, 2746 | 767, 987, 711, 806, 773, 780, 383, 2778 | **698, 897, 621, 789, 750, 748, 354, 2768** |
| CPU busy with the screen off | 3.1 % | 1.1 % | 1.2 % |

boot.art 5.5 -> 10.1 MB, boot.oat 0.7 MB smaller. system_server: about 1.1 MB of its dirty memory goes with a forced GC (24.5 -> 23.4 MB some minutes after the start), so part of the growth since r141 is garbage of the first minutes. Self-test 10,745 pass, 0 fail, 0 crash. Default from now on (0 switches it off).

### 2026-12-25 — camera and video memory shared with apps (AC219, kernel)
MemTotal 871,692 -> 928,912 kB (+56 MB). Photo saved 0.76 -> 0.63 s, camera start unchanged. Large buffers with full memory: 1,200 of 1,200, average 17 to 174 ms, at most 339 ms. Apps used 50 of the 56 MB in one run and about 15 MB in the long run (allocator policy, `cma_balance_ratio` not tuned yet).

### 2026-12-25 — look "Ten" against Holo (r146, two runs each with a reboot, order Ten/Holo/Ten/Holo)
| | Holo | Ten |
|---|---|---|
| screen on after start | 17.8 / 17.6 s | 20.3 (first run after the self-test) / 17.7 s |
| total PSS | 216.2 / 204.0 MB (kB/1000) | 208.0 / 215.5 |
| available memory | 752 / 756 | 755 / 749 |
| SystemUI PSS | 16.5 / 16.4 | 16.7 / 16.9 |
| launcher PSS | 24.0 / 24.4 | 26.8 / 21.3 |
| Settings scroll, mean frame | 17.5 / 17.1 ms | 17.1 / 16.7 ms |
| empty app, cold start / dirty memory | 334, 350 ms / 7.4, 7.5 | 331, 330 ms / 7.5, 7.3 |

No difference above the noise: the limits of docs/LOOK-TEN.md hold.

### 2026-12-26 — class lookup in ART, KSM scan rate (AC238, r154 against r155/r156)
| cold start, median of 5 to 7 | r154 | new |
|---|---|---|
| Aurora Store | 3190 ms (3092 to 3239) | **2925** (2874 to 3388, r155) |
| F-Droid | 4993 ms (4909 to 5208) | **4699** (4662 to 4761, r156) |
| Settings, Contacts, Gallery, Clock, Calculator | 679, 815, 707, 687, 515 | 663, 835, 756, 710, 526 (noise) |

ksmd with the screen on and nothing to merge: 2,880 -> 400 ms CPU per minute, phone 6.3 -> 2.5 % busy (one run each, measured before flashing); on r155 the rate reaches 4 s by itself. Merged pages after a fresh boot 11.5k. Not measured: a day of use.
