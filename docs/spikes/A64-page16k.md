# A64: 16 KB pages (scaffold, 2026-12-26)

Test target only, **not** an iPhone port: no device code. Why: Apple A10 supports only 16 KB pages (docs/DEVICE-RESEARCH-IPHONE7.md 6.1).

## Run
```
PAGE=16k J=4 scripts/a64/build-kernel74.sh        # -> artifacts/scratch/a64/out/Image-7.4-16k (tree /work/p16k74)
scripts/a64/page16/prove.sh [Image-7.4]           # a static program prints the page size (default kernel: the 16k one)
export A64_SUB=p16 A64_PAGE16=1 J=4               # own /work = volume jbr-a64 subdirectory p16; the patch is opt-in
scripts/a64/build-userspace.sh && scripts/a64/build-art.sh && scripts/a64/rom/build.sh
python3 -I scripts/a64/page16/check-elf.py artifacts/scratch/a64/out/initrd-rom-p16.gz   # after the first run-rom.sh
VM=-p16 ADB_PORT=6755 KERNEL=Image-7.4-16k scripts/a64/rom/run-rom.sh                    # also KERNEL=Image-7.4 and Image
VM=-p16 PORT=6700 KERNEL=Image-7.4-16k scripts/a64/corpus.py p16-NAME -j 4
```
Without `A64_SUB`/`A64_PAGE16`/`VM` every script behaves as before (4 KB default path, not changed).

## Kernel (proven)
`CONFIG_ARM64_16K_PAGES` works under HVF on this Mac: `PAGESIZE kernel 7.4.0 AT_PAGESZ=16384 sysconf=16384
mprotect(base+4096)=Invalid argument`; the 4 KB image says `AT_PAGESZ=4096 ... mprotect(base+4096)=ok`.

## 4096 assumptions in the arm64 userspace
Design: **one build, page size read at run time**; the only compile-time value is ART's `kPageSize = 16384` (largest page), used
for file formats and space alignment. Patch: `scripts/a64/patches/page-size.patch` (applied only with `A64_PAGE16=1`).

| place | assumption | effect on 16 KB | fix |
|---|---|---|---|
| GNU ld `common-page-size` 4 KB (all our ELF files; segments were 64 KB aligned already) | RELRO ends on 4 KB | linker rounds up and makes `.data` read-only: 67 of 87 files | `-z common-page-size=16384` (`mk/build.mk`, arm64 combo); check `page16/check-elf.py` |
| bionic `PAGE_SIZE 4096` in libc | getpagesize, sysconf, pthread stack/guard rounding | wrong page size for everyone; misaligned stacks | `private/jbr_page.h`: run-time value inside libc (`getauxval(AT_PAGESZ)`); public header unchanged |
| linker `PAGE_START/END`, offsets | same | cannot map any library | `g_jbr_page_size`, set before the linker relocates itself |
| linker RELRO rounding (app libs) | RELRO ends on a page | 62 corpus libraries **aligned to 16 KB or more** would still crash | if writable data shares the last page, leave that page writable (only when page > 4 KB) |
| pthread: `PTHREAD_STACK_MIN` stack includes the guard | guard 4 KB of 16 KB | 16 KB stack = all guard | grow to guard + 16 KB when page > 4 KB |
| linker block allocator | struct of one page | does not compile with a run-time size | fixed 4096-byte block (16 KB pages waste 12 KB per block) |
| ART `kPageSize` (image, oat, ELF writer, spaces, patch delta) | 4096; `CHECK_EQ(sysconf, kPageSize)` | abort at start | 16384; CHECK = kPageSize is a multiple of the real page |
| ART low-4GB allocator (`mem_map.cc`) | msync() of kPageSize finds used pages | on 4 KB a small mapping inside 16 KB would look free | probe one real page at a time, keep 16 KB alignment |
| ART rosalloc | allocator page = kPageSize | - (cost on 4 KB if 16 KB) | unit = real page, runs keep their byte size: **4 KB behaviour unchanged** |
| ART large object threshold `3 * kPageSize` | 12 KB | would become 48 KB | `3 * 4096` |
| ART stack guard 4 KB (`thread.h`) | one page | misaligned mprotect | real page size |
| ashmem/memfd, MemoryHeapBase, MemoryDealer, CursorWindow, MemoryFile, FileMap (dex, zip, assets), libcore mmap, dlmalloc | already `getpagesize()`/`sysconf`, or map from offset 0 | works | none |
| binder (`1M - 8K`), servicemanager 128K, property area 128K | mmap length | rounded up by the kernel | none |
| gralloc `roundUpToPageSize` (public PAGE_SIZE 4096), SurfaceFlinger, fbdev | sizes rounded to 4 KB | kernel rounds again; fb offsets are not mmap offsets | none |
| SQLite WAL shm (32 KB regions) | offsets multiple of 16 KB | works | none |
| `ProcessList.PAGE_SIZE = 4096` (Java) | low memory killer `minfree` is in pages | 4x too high on a 16 KB kernel **with** that killer; 7.4 has none | open: `sysconf` when a real device needs it |
| `toolbox r`, `iftop` | debug tools | wrong or unusable | left |

## Boot: one image on three kernels (`initrd-rom-p16.gz`)
`WINTEST PASS`, `M3 PASS`, `HOME PASS, crashes: 0` on **7.4 16 KB** (`KernelPageSize: 16 kB` in `/proc/self/smaps`), **7.4 4 KB** and
**3.18**. All 87 ELF files of the image pass `check-elf.py` (the image without the patch: 20 of 87).

Bug found on the way (fixed): ART's main-thread stack probe stepped by `kPageSize`; on 4 KB kernels it stopped short of the 4 KB guard
and zygote aborted (`Unable to create protected region in stack ... Out of memory`). On 16 KB it did not show.

## Memory (one boot each, 40 s after boot_completed, VM with 2 GB; kB)
| | 7.4 4 KB, old image | 7.4 4 KB, p16 image | 7.4 16 KB, p16 image |
|---|---|---|---|
| PSS zygote | 21,033 | 20,823 | 22,157 |
| PSS system_server | 38,649 | 39,360 | 45,417 |
| PSS SystemUI | 24,375 | 22,432 | 25,184 |
| PSS launcher | 26,099 | 25,612 | 29,486 |
| PSS surfaceflinger | 1,692 | 1,709 | 2,471 |
| MemFree | 1,521,176 | 1,520,232 | 1,467,200 |
| MemAvailable | 1,516,976 | 1,516,120 | 1,352,144 |

- The patch on 4 KB: inside the noise of one boot (old image is the other tree's build of the same day).
- 16 KB pages: about +15 MB PSS (+13%) over these five processes and 53 MB less free memory. The larger drop of MemAvailable
  (164 MB) is probably mostly kernel reserves (transparent huge pages are 32 MB there); not checked. On a 512 MB or 1 GB device this
  matters and needs its own tuning.
- Size: segments were 64 KB aligned already; `common-page-size` adds at most 12 KB of address space per file.

## Corpus on 16 KB (375 apps, 6 VMs, MEM=1536)
| run | apps | clean | ABI |
|---|---|---|---|
| `run-a64-k74-full` (4 KB, old image; reference) | 375 | 292 | 5 |
| `run-a64-p16-40` (16 KB, first 40) | 40 | 31, the same apps as on 4 KB | 1 |
| `run-a64-p16-full` (16 KB, plain) | 375 | **288** | 5 |
| `run-a64-p16-conv` (16 KB, converter; the 21 apps with 4 KB libraries) | 21 | 11, the same apps as on 4 KB | 0 |

Against 4 KB: **5 apps lost to library alignment** (`org.mattvchandler.a2050`, `com.github.gschwind.fiddle_assistant`,
`org.vi_server.androidudpbus`: easy; `com.etesync.notes`, `com.eanema.graph89`: relro), all 5 clean again with converted libraries;
1 gained (`com.amaze.filemanager`, known flaky). The other apps with 4 KB libraries are either not clean on 4 KB too or did not
load such a library in this run (start of the main activity only), so "clean" does not prove their libraries work.
The plain failure said `empty/missing DT_HASH` (the linker mapped shifted file content); it now says
`segments not aligned for 16384-byte pages` (checked on a2050; the full run used the linker without this check).

## Apps with 4 KB libraries: can they be converted?
`python3 -I scripts/a64/page16-scan.py` (375 apps): 214 no native code, 126 fine as they are, 9 `tail` (aligned but RELRO ends
mid-page: need the linker change above or the converter), 5 32-bit only, **21 with a 4 KB library** (6 easy, 9 relro, 6 mixed).
The first version of the scan counted the `tail` apps as fine: with an unchanged linker they crash. Its `relro` class also needs more
than a layout change: the plain linker makes the shared page read-only after relocation and so removes its execute right.

| | (a) install-time converter (`page16/convert-elf.py`) | (b) linker copies segments at load |
|---|---|---|
| what changes | the extracted copy in `/data/app-lib`; virtual addresses, APK and signature untouched | linker only |
| memory | file-backed as before: clean pages stay evictable and shared | anonymous copy of the whole library: private, not evictable (size of the library per process) |
| disk | 103 files of 30 apps: 140.1 -> 144.1 MB | none |
| W^X | RELRO is cut to whole pages; a page with code and data is writable+executable (29 libraries: relro + mixed). A linker that restores R+X after relocation would leave only `mixed` (7) | same problem for a page with code and lasting data; no file layout can give it two protections |
| misses | libraries an app unpacks or downloads itself and `dlopen`s from its own directory | nothing |
| cost | ~100 lines here; on a device it belongs in installd / NativeLibraryHelper, and must run again on app update | linker work, every process pays |

Android 16 has a compatibility mode in this direction (its linker loads 4 KB libraries on a 16 KB kernel, per app, with a warning):
that is variant (b). It is above this ROM's Android 10 ceiling as a feature; described here as an option for the owner, not built, and
its details were not checked against its source. Recommendation: (a) first, (b) only for what (a) cannot reach.

**4096 compiled into a library** (own allocator, `mprotect` of 4 KB, `mmap` offsets) is a separate class that no layout change fixes.
Cheap filter: libraries that import `mmap`/`mprotect`/`madvise` but none of `getpagesize`/`sysconf`/`getauxval`: 25 of 404 libraries
(25 apps), 22 of them AndroidX `libdatastore_shared_counter.so`. It is only a filter (false both ways: Go reads the auxv itself, and a
library can ask and still use 4096). Real detection is running the app on 16 KB and looking for `EINVAL` from these calls (strace or a
logging wrapper in libc when an argument is not page aligned), or disassembly for `0xfffffffffffff000` masks next to them.

## What a real 16 KB device still needs
Its kernel and drivers (display through fbdev or a gralloc for DRM, input, storage, Wi-Fi: nothing here is for any device); Rust binder
in that kernel; a low memory killer with `ProcessList.PAGE_SIZE` fixed; vendor blobs, if any, aligned to 16 KB; memory tuning; the
converter in the package installer; a dalvik-cache from a 4 KB build is rejected and recompiled. Apple A10 also has the fast/slow core
AArch32 problem, irrelevant for this arm64 userspace.

## State and not tested
- Opt-in: nothing changes without `A64_PAGE16=1`. Making it the default is a later decision. Shared scripts got only the `A64_SUB` /
  `VM` / `PORT` / `A64_PAGE16` / `CONVERT16` switches (`build-kernel74.sh`: `PAGE=16k`).
- Not tested: the default `build-userspace.sh`/`build-art.sh`/`rom/build.sh` paths after these edits (shell syntax only), a full
  corpus run of the p16 image on 4 KB or 3.18, GC or memory pressure on 16 KB, reinstall/upgrade with an old dalvik-cache, apps beyond
  their first screen, touch, CheckJNI, the converter anywhere but on a development host, 32-bit (the patch is arm64 only).
- Leftovers to delete when done: volume `jbr-a64` `/work/p16`, `/work/p16k74`; `artifacts/scratch/a64/{p16,corpus-p16,corpus-p16c}`,
  `artifacts/scratch/a64/out/{data,initrd-rom,vm-rom}-p16*`.
