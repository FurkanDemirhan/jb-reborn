# 3.4.5 -> 3.4.113 merge conflicts (branch jbr-k-34113, merge commit 4c3de711)

"ours" = vendor tree (a74bf172), "theirs" = kernel.org 3.4.113. "Built" = compiled by config-ksm.
None of these decisions has been run on the phone.

| File | Built | Decision |
|---|---|---|
| arch/arm/Kconfig | yes (config) | ours: it already holds ERRATA_775420 plus Marvell PJ4B errata |
| arch/arm/include/asm/uaccess.h | yes (header) | theirs: put_user() temporary pointer fix; ours was the older form |
| arch/arm/kernel/perf_event.c | no | theirs: newer group validation (enable_on_exec) |
| arch/arm/mach-pxa/smemc.c | no | both: write CSMSADRCFG, then ours mutex_unlock |
| arch/arm/mm/cache-v7.S | yes | ours: vendor already returns -EFAULT from the fault path and has the erratum dsb |
| arch/arm/vfp/entry.S | yes | ours: comment only, matches the vendor register use (r2) |
| drivers/base/power/main.c | yes | vendor error path, with upstream resume_event(state) |
| drivers/hid/hid-logitech-dj.c | no | theirs: whole logi_dj_recv_send_report() |
| drivers/media/dvb/siano/smsusb.c | no | ours: vendor moved the id table away |
| drivers/mmc/card/block.c (1) | yes | both: vendor status-poll timeout and upstream stop-response check |
| drivers/mmc/card/block.c (2) | yes | secure discard only if REQ_SECURE, host has SECURE_ERASE_EN (vendor) and no SEC_ERASE_TRIM_BROKEN quirk (upstream) |
| drivers/mmc/card/block.c (3) | yes | ours: CID_MANFID defines (superset) |
| drivers/mmc/host/sdhci.c | yes | theirs: same as vendor logic plus the mmc->card NULL check |
| drivers/net/tun.c | yes | ours (Android paranoid-network CAP_NET_ADMIN check) with theirs' opening brace |
| drivers/staging/zram/zram_sysfs.c | yes | upstream init_lock around the vendor computation (vendor has no pages_expand) |
| drivers/staging/zsmalloc/zsmalloc-main.c | yes | ours zs_copy_unmap_object(); drop zs_initialized as upstream did |
| fs/buffer.c | yes | theirs (gfp argument), BUT blockdev pages stay non-movable: `gfp & ~__GFP_MOVABLE` (vendor had removed __GFP_MOVABLE, for CMA) |
| fs/ecryptfs/file.c | yes | ours: same upstream logic plus the Samsung WTL filter block |
| fs/ecryptfs/inode.c | yes | theirs (whitespace) |
| fs/ecryptfs/keystore.c | yes | theirs: **vendor code removed on purpose** - it called kfree(auth_tok_sig), a pointer into the middle of auth_tok (heap corruption) |
| fs/ecryptfs/main.c | yes | theirs: superset (also forces read-only for encrypted_view) |
| fs/ecryptfs/mmap.c (1) | yes | ours: Samsung pass-through writepage for unencrypted files |
| fs/ecryptfs/mmap.c (2) | yes | theirs (indentation) |
| fs/ext4/ialloc.c | yes | ours: vendor already journals the inode bitmap this way |
| fs/ext4/inode.c | yes | theirs: same need_datasync fix, fixed indentation |
| fs/ext4/namei.c (7) | yes | theirs' IS_ERR() checks placed after the vendor's CONFIG_SDCARD_FS_CI_SEARCH variants |
| fs/jbd2/transaction.c | yes | ours: equivalent barrier handling |
| include/linux/mmc/card.h | yes (header) | both quirk bits (bit 10 was free) |
| kernel/cgroup.c | no | upstream rcu_read_lock around the vendor release check |
| kernel/futex.c (1-3) | yes | whole lookup_pi_state() from 3.4.113 (the vendor had the same upstream rework) |
| kernel/futex.c (4) | yes | theirs: queue_unlock() on the -EINVAL path (vendor left the bucket locked) |
| kernel/power/suspend.c | yes | both includes |
| kernel/sched/core.c | yes | ours: this_cpu_loadx() for ZRAM_FOR_ANDROID |
| kernel/signal.c | yes | theirs: __ARCH_HAS_SA_RESTORER |
| kernel/sys.c | yes | theirs: migrate_to_reboot_cpu() |
| kernel/time/timekeeping.c | yes | theirs (same overflow fix) |
| kernel/timeconst.pl | build tool | theirs |
| kernel/workqueue.c | yes | theirs' worker->current_func, inside the Samsung sec_debug_work_log() hooks |
| lib/idr.c | yes | theirs: compute n/max after reading idp->top |
| mm/internal.h | yes (header) | both declarations |
| mm/memory_hotplug.c | no | ours: same fix with the vendor build_all_zonelists() signature |
| mm/rmap.c | yes | vendor rwsem anon_vma locking plus upstream might_sleep() and degree count |
| mm/slub.c | yes | ours loop (__cmpxchg_double_slab), theirs declaration |
| mm/vmscan.c | yes | theirs: clear kswapd flags and reclaim state on exit |
| net/netfilter/xt_socket.c | yes | theirs: extract_icmp6_fields() takes ipv6_var |
| security/selinux/ss/services.c | no | theirs (comment typo) |
| virt/kvm/iommu.c | no | theirs |

Automatic-merge checks done: no added block appears more often than in 3.4.113; upstream added lines missing
from the conflict files are only the ones the decisions above replace.
