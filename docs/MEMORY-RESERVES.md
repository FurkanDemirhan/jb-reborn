# Memory reserves of the GT-I8200Q, and whether they can be shared (sMEM, 2026-12-25)

Read from the kernel source (`aosp-4.2.2/kernel/samsung/goldenve3g`, paths below are relative to it) and
`phone.txt`. Nothing was run on the phone. "Estimate" marks numbers I calculated, not measured.

## Short answer
- Full "unified memory" is not possible: codec, camera and display take **physical addresses** and I found no
  IOMMU driver for them. Only the GPU (GC1000, own MMU) can use scattered pages.
- Cheap and low risk: **about +34 MiB** (GPU reserve 32->16, ION carveout 80->64, log buffers), always, also while
  a video runs. Needs a patched kernel unless the bootloader appends the boot.img cmdline (experiment 1).
- Larger: turn the ION carveout into CMA: **up to +80 MiB** for app and file pages while camera/video are idle.
  Real kernel work with real failure modes. Not the first step.

## 1. Map of the 1024 MiB
| Phys / size | Block | Reserved by | Used by, when | Shareable? |
|---|---|---|---|---|
| 0x00000000 1 MiB | OBM (boot ROM code, memory dump) | `arch/arm/mach-mmp/pxa988.c:689` | next reboot | no |
| 0x06000000 32 MiB | **modem (CP)**, `cpmem=` | `pxa988.c:666`, `:680` | modem, always | **OFF LIMITS** |
| 0x08000000 1 MiB | power management (reset, low power) | `pxa988.c:704` | suspend, hotplug | no |
| 0x08100000 256 KiB | ram console | `pxa988.c:597-598` (`memblock_reserve` in persistent_ram.c) | crash log | keep |
| 0x08140000 1 MiB | sec_log (`sec_log=` cmdline) | `sec_log.c:95` | last_kmsg | keep |
| 0x09000000 **80 MiB** | ION carveout (`ioncarv=`; board default 16 M at `pxa988.c:618`) | `pxa988.c:661`, `:716` | codec, camera, video gralloc buffers; **0 bytes used at idle** | yes: shrink, or CMA |
| 0x17000000 5 MiB | boot framebuffer (`disp_start_addr=`) | `drivers/video/pxa168fb.c:1659`; size `include/mach/pxa168fb.h:60-66` | LCD scan-out, 3 x 480x800x4 = 4.4 MiB, always | no |
| 0x2e000000 **32 MiB** | GPU (`reserve_gpu=`, default 16 M) | `gpu_mem.c:89`, `:194` | galcore video memory | yes: shrink |
| 0x00108000 ~12 MiB | kernel code, data, bss (System.map jbr1) | | always | ~2.5 MiB (logs) |
| - 8 MiB | `struct page` (262,144 x 32 B) | | always | no |
| - a few MiB | page tables, hashes, per-cpu, early slab | | | no |

Check: 1,048,576 - MemTotal 871,692 = 172.7 MiB = 151 MiB of reserves above + ~22 MiB kernel.
`initrd=0x01100000,16m` costs nothing: `free_initrd_mem` (`arch/arm/mm/init.c:763`) gives it back.

## 2. Can each block be shared?
### (a) ION carveout as CMA
- `CONFIG_CMA=y`, `CONFIG_CMA_SIZE_MBYTES=128` (artifacts/ksm/config-ksm:983,989); `cma=0` switches the global
  area off. Removing `cma=0` alone gains nothing and does not touch the carveout.
- There is **no ION CMA heap** in `drivers/gpu/ion` (only carveout, system, tegra). The carveout heap must be
  rewritten: `dma_declare_contiguous(&device_ion.dev, 80M, 0x09000000, 0)` in place of `memblock_reserve`,
  allocate with `dma_alloc_from_contiguous`, same heap id so the closed blobs notice nothing (estimate 150 lines).
- Trap: once any area exists, `cma_available=1` (`drivers/base/dma-contiguous.c:398`) and `dma_alloc_coherent`
  takes the CMA path (`arch/arm/mm/dma-mapping.c:599,690`). With `cma=0` there is no default area, so devices
  without their own area would get nothing. The patch must also declare a default area.
- Helpful: this tree has `NR_FREE_CMA_PAGES`, the low-memory killer subtracts it (`lowmemorykiller.c:244-245`),
  and Marvell/Samsung added CMA balancing (`mm/page_alloc.c:1096`).
- Known 3.4 risks: migration fails on pinned pages (user pages held by drivers, ext4 buffer heads) so the camera
  or a video does not start; start delay while pages move (guess: 0.1-0.5 s for 40 MiB on Cortex-A9);
  kernel (unmovable) allocations cannot use the area.

### (b) GPU reserve
- galcore takes the block as is (`gc_hal_kernel_driver.c` probe, `gcvPOOL_SYSTEM`). When it is full,
  `hal/kernel/gc_hal_kernel.c:660-726` falls back: ION pmem (disabled, limit 0 per dmesg) -> reserve ->
  contiguous pages -> paged "virtual" memory through the GPU MMU. So a smaller reserve is a path the shipped
  driver already has. Spilled memory is ordinary RAM, so a smaller reserve never costs more than it frees.
- Exception: tile status needs contiguous memory unless the chip has MC20 (same file, :719-724). Not verified.
- The closed user-space GL asks for the default pool and the kernel chooses; same driver version, no ABI change.
- Risk: a UI buffer that lands in virtual memory cannot be scanned out by the LCD overlay or a 2D path that
  wants physical addresses. Test overlay video, rotation, screenshots. Speed: paged buffers cost MMU misses and
  cache work; measure, do not assume.
- **0 is not safe**: `pxa_reserve_gpu_memblock` returns early and `__prepare_gpu_resources` then builds the
  resource start=0, end=0xffffffff. Use 8 M as the floor, start with 16 M.

### (c) 5 MiB, ram console, sec_log, modem
5 MiB is the framebuffer: keep. ram console and sec_log (1.25 MiB) are our crash evidence: keep.
Modem, OBM, PM: do not touch.

### (d) What the carveout really needs (estimates, NV12 = 1.5 B/pixel)
| Use | Estimate |
|---|---|
| 1080p H.264 decode (3.0 MiB/frame, 9-11 buffers + bitstream/work) | 35-45 MiB |
| 720p decode | 20-28 MiB |
| 720p recording (capture 6-8, encoder 2-3, copies) | 20-25 MiB |
| 5 MP still (2560x1920 YUV422 9.4 MiB x 1-3, JPEG, preview) | 30-45 MiB |
| snapshot during recording, video call | up to ~60 MiB |

So 64 MiB looks safe and 48 MiB does not, until measured (`measure.sh ... watch`). The codec library is closed,
so these cannot be derived exactly. Users of the heap: libcoda7542hal/libionhelper, libstagefrighthw, gralloc,
camera.mrvl; UI buffers do not come from it (empty at idle).

## 3. Where the cmdline comes from
- `CONFIG_CMDLINE_FROM_BOOTLOADER=y`: the ATAG replaces `CONFIG_CMDLINE` (`arch/arm/kernel/setup.c:729-742`).
  So editing `CONFIG_CMDLINE` does nothing; `EXTEND` puts the bootloader's values last and they win; `FORCE`
  would drop disp_start_addr, serial number, and so on. Do not use it.
- Our boot.img header cmdline is **empty**, so everything comes from the bootloader. Unknown: whether it
  appends, replaces with, or ignores a header cmdline. Only the phone can tell (experiment 1).
- If ignored: clamp the values in the kernel (patches 0001/0002).
- Recovery: the RECOVERY partition is not touched. Phone off, Volume down + Home + Power,
  `artifacts/heimdall/src/build/bin/heimdall flash --KERNEL boot-now.img` (docs/CUSTOM-RECOVERY.md).

## 4. Gain and side effects
| Option | Gain normal use | While video/camera | Risk | Effort |
|---|---|---|---|---|
| 1. GPU 32->16 (patch 0001 or cmdline) | +16 MiB minus GPU spill | same | low | 1 h + test |
| 2. log buffers (patch 0003) | +2.1 MiB (radio 2 MiB->256 K, printk 512->128 K) | same | very low; shorter radio log | with 1 |
| 3. ION 80->64 (patch 0002 or cmdline) | +16 MiB | same | low-medium: 5 MP / record may fail | 1 h + camera test |
| 4. GPU 16->8 | +8 more | same | medium (spill, speed) | cmdline/patch |
| 5. SEC_DEBUG_SCHED_LOG off | +0.4 MiB | same | loses crash trace; not worth it | - |
| 6. ION carveout as CMA | +up to 80 MiB (+64 on top of option 3) for movable pages | ~0 | medium-high | 2-4 days |

- 1+2+3 = **~34 MiB**, about 4 % of MemTotal; 1-4 = ~42 MiB. With CMA about 100 MiB total.
- LMK: more free and file pages, so later kills. Thresholds are fixed numbers, no change needed. With CMA, free
  memory inside the area does not count for the killer here, which is right.
- **vmalloc=0xF000000: leave it.** HighTotal (256 MiB) is usable memory; a smaller vmalloc area only moves the
  highmem border, gains 0 MiB, and LowFree is 490 MiB. It could make GPU/driver mappings fail.
- zram, min_free_kbytes, gralloc caches: not reserves. ION page pools are empty (phone.txt). zram tuning belongs
  to the performance work.

## 5. Newer Android and mainline
They use CMA for codec/camera (DMA-BUF CMA heap) or an IOMMU with the system heap, and the GPU always uses
ordinary pages through its MMU. This phone can do the GPU part now and the CMA part with option 6. The IOMMU
step is not available in hardware support I can see.

## 6. Experiment plan (one change per flash; `S=<serial>`, `adb root` first)
**0. Baseline, read only.**
```
sh artifacts/stage-sMEM/measure.sh $S base
sh artifacts/stage-sMEM/measure.sh $S base watch   # meanwhile: 720p + 1080p video, record 720p, snapshot while
                                                   # recording, 5 MP photo, front camera, a 3D game; Ctrl-C
adb -s $S shell dd if=/dev/block/mmcblk0p10 of=/sdcard/boot-now.img   # KERNEL partition (read)
adb -s $S pull /sdcard/boot-now.img artifacts/scratch/sMEM/boot-now.img
```
Keep boot-now.img: it is the rollback image. Note `/proc/version`.
If `min free carveout` is below 16 MiB, skip option 3. `mem_stats` shows how much of the 32 MiB GPU block is used.

**1. Does the bootloader take the header cmdline?** (kernel and ramdisk unchanged)
```
sh artifacts/stage-sMEM/make-boot.sh artifacts/scratch/sMEM/boot-now.img artifacts/scratch/sMEM/boot-probe.img "jbr_probe=1"
heimdall flash --KERNEL artifacts/scratch/sMEM/boot-probe.img        # phone in download mode
sh artifacts/stage-sMEM/measure.sh $S probe     # compare the whole cmdline line with base
```
Risk: low-medium. A bootloader that *replaces* its cmdline with ours would lose `disp_start_addr` and others and
may not boot: flash boot-now.img back. Results:
- old cmdline **plus** `jbr_probe=1` at the end: no kernel change needed. Step 2a.
- `jbr_probe` absent, or before the bootloader's values: step 2b.
- only `jbr_probe=1`, rest gone: restore, use 2b, never use the header cmdline.

**2a.** `make-boot.sh boot-now.img boot-gpu16.img "reserve_gpu=16M"`, flash, test; then
`"reserve_gpu=16M ioncarv=64M@0x09000000"`.

**2b.** Patched kernel:
```
sh artifacts/stage-sMEM/compile-test.sh 0001-gpu-reserve-16M.patch 0003-smaller-log-buffers.patch   # later: no args = all
KERNEL=artifacts/stage-sMEM/out/zImage sh artifacts/stage-sMEM/make-boot.sh \
  artifacts/scratch/sMEM/boot-now.img artifacts/scratch/sMEM/boot-gpu16.img ""
```
Order: 0001 + 0003 (independent, no hardware risk in 0003), then add 0002. The build uses the jbr1 `.config`
(artifacts/kernel-jbr1/.config). Building from the bare `jbr_goldenve3g_defconfig` with the script's
`oldconfig` step gave `USB_MV_UDC=m` and failed in modpost, so do not use that file as the config.
Note: the source HEAD is two commits past jbr1 (`3014c440` uio, `8bf46222` vibrator; they are the paused jbr2
work). If `/proc/version` shows the phone runs a build without them, either accept them or build from `8623befd`.
LOCALVERSION stays `-jbr1`, so the modules on /system (galcore.ko) still load.

Compile-tested 2026-12-25 with all three patches: `make rc=0`, zImage 3,895,856 B in `artifacts/stage-sMEM/out`,
vermagic `3.4.113-jbr1`; kernel `_end` is 2.12 MiB lower than in jbr1 (patch 0003, from System.map).
The memory effect of 0001/0002 is only computed, not booted.

**After each flash** (`measure.sh $S <tag>` again):
- MemTotal up by the expected amount (+16384 kB for 0001, +16384 for 0002, ~+2100 for 0003).
- Boot, launcher, GL app and game, rotation, screenshot, screenrecord, video 720p/1080p (hardware codec, check
  logcat for ION/VPU errors), camera back/front preview, photo, record, snapshot while recording, 10 open/close
  cycles, sleep/wake, HDMI: the phone has none, a voice call and mobile data (untouched code, check anyway; needs
  a SIM, never tested in this project).
- `dmesg | grep -iE 'galcore|ion|allocation failure'`, gfx frame times with `tests/perf/measure.sh`.

**Stop and roll back** on: no boot; black or corrupted screen; SurfaceFlinger or GL crash; any camera or video
failure that does not happen on base; `ion_alloc` errors; clearly worse frame times.

**3. Only if 1-2 are good and more is wanted:** GPU 8 M; then decide about CMA (option 6) on a separate branch,
judged by: 50 camera opens and video starts after filling memory with apps, zero failures, start time +< 0.3 s.

## Open questions (phone only)
1. Does the bootloader append the boot.img cmdline?
2. Peak carveout use (5 MP, snapshot while recording, 1080p).
3. GPU reserve actually used (`/sys/devices/platform/galcore/gpu/mem_stats`), and behaviour when spilling.
4. Does GC1000 rev 0x5037 keep tile status in virtual memory (MC20)?
