#!/bin/sh
# usage: check.sh <kernel dir>  -> one-line-per-item report (read-only greps)
K=$1; cd "$K" || exit 1
v=$(awk -F' = ' '/^VERSION/{a=$2}/^PATCHLEVEL/{b=$2}/^SUBLEVEL/{c=$2}/^NAME/{n=$2}END{print a"."b"."c" ("n")"}' Makefile)
echo "version: $v | last commit: $(git log -1 --format='%h %ad' --date=short)"
echo "defconfigs: $(ls arch/arm/configs | grep -iE 'golden|i8200|pxa98|lt02' | tr '\n' ' ')"
echo "board files (mach-mmp golden*/lt02*): $(ls arch/arm/mach-mmp 2>/dev/null | grep -iE 'golden|lt02' | tr '\n' ' ')"
echo "vivante GPU driver (galcore/gc_hal): $(find drivers -path '*gc_hal*' -o -name 'galcore*' 2>/dev/null | head -1)"
echo "CVE-2016-5195 dirtycow (FOLL_COW): $(grep -rl FOLL_COW mm include/linux/mm.h 2>/dev/null | wc -l | tr -d ' ') files"
echo "CVE-2014-3153 towelroot (uaddr1 == uaddr2): $(grep -c 'uaddr1 == uaddr2' kernel/futex.c)"
echo "CVE-2015-3636 pingpong (sk_nulls_node_init in ping.c): $(grep -c sk_nulls_node_init net/ipv4/ping.c)"
B=$(find drivers -name binder.c | head -1); echo "CVE-2019-2215 binder ($B, POLLFREE): $(grep -c POLLFREE "$B" 2>/dev/null)"
echo "CVE-2013-2094 perf (u64 event_id): $(grep -c 'u64 event_id' kernel/events/core.c)"
echo "zram: $(ls drivers/staging/zram 2>/dev/null | grep -c zram_drv) zsmalloc: $(ls drivers/staging/zsmalloc 2>/dev/null | grep -c zsmalloc-main) | seccomp-bpf: $(grep -c SECCOMP_FILTER kernel/seccomp.c 2>/dev/null) | getrandom: $(grep -c 'SYSCALL_DEFINE3(getrandom' drivers/char/random.c) | memfd: $(grep -c memfd_create mm/shmem.c)"
