# GT-I8200 kernel sources — survey and recommendation (2026-12-04, rom-agent)

Several community kernels exist; they differ in version, completeness and fixes. All five were shallow-cloned to
`artifacts/device-ref/` (git-ignored) and checked with the same read-only script, **`scripts/staged/kernel-check.sh <dir>`**
(version, defconfigs, board files, GPU driver, security fixes by code signature, zram, seccomp, getrandom/memfd).
Upstream fix commits verified to exist in torvalds/linux (GitHub API): `19be0eaffa3a` (Dirty COW), `e9c243a5a6de` (towelroot),
`a134f083e79f` (ping_unhash), `7a3cee43e935` (binder waitqueue, CVE-2019-2215).

| repo (branch, HEAD date) | version | GT-I8200 support | GPU kernel driver | Dirty COW | towelroot | pingpong | binder 2019-2215 | perf 2013-2094 | zram/zsmalloc | seccomp-bpf |
|---|---|---|---|---|---|---|---|---|---|---|
| MasterPlexus/kernel_i8200 (`kk4.4`, 2016-02-12) | 3.4.5 | `pxa986_golden_rev02_defconfig`, board-golden* | galcore_src 4.6.9 **b4651** | ✘ | ✘ | ✘ | ✘ | ✔ | ✔ staging | ✘ |
| MasterPlexus/kernel_i8200 (`Masterreset`, 2016-02-12) | 3.4.5 | same + `…_selinux` defconfig (2 files differ from kk4.4) | same | ✘ | ✘ | ✘ | ✘ | ✔ | ✔ | ✘ |
| astrit1/kernel_samsung_i8200 (`master`, 2018-06-03) | 3.4.5 | only `pxa986_goldennf_rev02_defconfig` (NFC variant), modified clock/DVFS (OC?) | b4651 (21 files differ) | ✘ | ✔ | ✘ | ✘ | ✔ | ✔ | ✘ |
| **Koloses/kernel_i8200** (`master`, 2016-03-06) | 3.4.5 | **widest**: golden rev00/rev02, goldennf rev00/rev02, lt023g, cs023g, harrison → looks like Samsung's multi-device PXA986 GPL drop | b4651 | ✘ | ✔ | ✘ | ✘ | ✔ | ✔ | ✘ |
| yahiashamaa/android_kernel_samsung_lt02 (`master`, 2025-02-24; Tab 3 7.0, postmarketOS uses it) | **3.4.113** | ✘ no golden board files (lt02/lt023g only) | galcore_4x 4.6.9 **b8290** | ✔ | ✔ | ✔ | ✘ | ✔ | ✔ | ✔ |

Other branches seen: MasterPlexus `NeuMaster`, `governorWork`, `master`; lt02 `fix_audio_with_alsa_patches`, `fix_zram`, `source`.
A third-party repo (github.com/cluade95-spec/galaxy-s3) claims Koloses commit `44afe4c` matches Samsung's March-2015 GT-I8200 kernel image —
**unverified**; our clone is the newer HEAD `039bfcd3`.

## Update (same day): user priority = completeness → see `docs/DEVICE-SOURCES-I8200.md`
A sixth kernel was found and is now the recommendation: **zvihell/android_kernel_samsung_goldenve3g** (2020-03-11) = Koloses + `cyanogenmod_goldenve3g_defconfig` + cpufreq/sched/LZO work, galcore b4651, towelroot fixed; it lacks exFAT/F2FS (restore from Koloses). The security-oriented order below is secondary now.

## Recommendation (security-oriented, superseded by DEVICE-SOURCES-I8200.md)
1. **First boot: the stock kernel from the phone's firmware** (no source needed — see KERNEL-3x-BACKPORTS). Read
   `/proc/version` and the Vivante user-space build (`strings /system/lib/libGAL.so | grep -i build`, or `/proc/driver/gc`) on the phone.
2. **Base for our own kernel: Koloses/kernel_i8200** — most complete Samsung-like I8200 drop, GPU driver b4651 (must equal the
   stock libGAL build, verify), towelroot already fixed. Compare its `pxa986_golden_rev02_defconfig` with the phone's
   `/proc/config.gz` and check for its earlier commit `44afe4c` (deepen the clone). Alternatives: MasterPlexus `Masterreset` (has an
   SELinux defconfig, fewer fixes), astrit1 (NFC variant only, clock tweaks — avoid as a base).
3. **Fixes: cherry-pick from the lt02 3.4.113 tree** (same SoC, has Dirty COW / pingpong / seccomp-bpf and the whole 3.4.y stable
   series) — individual commits, **not** a merge, and **never its galcore_4x** (b8290 ≠ the 4.2 blobs → GPU breaks). Binder
   CVE-2019-2215 is missing everywhere → backport `7a3cee43e935` (Android 3.4/3.10 variants exist).
4. Then zram (already in staging, just config + init), seccomp-bpf (from lt02) — see KERNEL-3x-BACKPORTS P1/P2.
