# security-p0 — Root-by-App Privilege Escalation Fixes (Linux 3.4)

Audit of `aosp-4.2.2/kernel/samsung/goldenve3g` (`Linux 3.4.5`) vs `kernel/src/linux-3.4.113` and upstream fixes (`docs/KERNEL-3x-BACKPORTS.md` P0, `scripts/staged/kernel-check.sh`):

| CVE / Name | Upstream Commit | `goldenve3g` (3.4.5) | `linux-3.4.113` | Action in `3.4/` |
|---|---|---|---|---|
| **CVE-2016-5195** (Dirty COW) | `19be0eaffa3a` | Vulnerable (`0` `FOLL_COW`) | Fixed (`FOLL_COW` + `can_follow_write_pte`) | `0001-mm-dirtycow-cve-2016-5195.patch` |
| **CVE-2014-3153** (towelroot) | `e9c243a5a6de` | Fixed (`uaddr1 == uaddr2`, `futex_proxy_trylock_atomic`, `rt_mutex_finish_proxy_lock(..., 1)` verified) | Fixed | Already present |
| **CVE-2015-3636** (pingpong) | `a134f083e79f` | Vulnerable (no `sk_nulls_node_init`) | Fixed (`net/ipv4/ping.c` line 141) | `0002-net-ping-cve-2015-3636.patch` |
| **CVE-2013-2094** (perf_swevent_init) | — | Fixed (`u64 event_id = event->attr.config;` in `perf_swevent_init` & `sw_perf_event_destroy`) | Fixed | Already present |
| **CVE-2019-2215** (binder UAF) | `7a3cee43e935` | Vulnerable (`POLLFREE` exists in `eventpoll.c`/`poll.h`, missing `wake_up_poll` in `binder_free_thread`) | Vulnerable (`0` `POLLFREE` in `binder.c`) | `0003-binder-pollfree-cve-2019-2215.patch` |

Verification (`ks check`):
- `kernel-patches/tools/ks check aosp-4.2.2/kernel/samsung/goldenve3g --profile art-3.4`: all 3 patches fit cleanly (`0` conflicts).
- `0003-binder-pollfree-cve-2019-2215.patch` also applies cleanly to `linux-3.4.113` (0001 and 0002 are already in 3.4.113).
