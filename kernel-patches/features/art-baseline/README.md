What ART needs from the kernel (measured by `overlay/external/jbr-art-probe/a2-probe.c`, result `artifacts/device/art-a2-probe.txt`): private futex WAIT/WAKE/BITSET,
SIGSEGV with sigaltstack (implicit null / stack-overflow checks, handler resumes), mmap NORESERVE + mprotect growth + madvise + mremap, a 512 MB PROT_NONE reserve,
ashmem MAP_PRIVATE, CLOCK_MONOTONIC/REALTIME/THREAD_CPUTIME/PROCESS_CPUTIME, `/proc/self/maps`. All present in mainline 3.4+; this feature only pins the Kconfig
(`config/art.config`) so a device defconfig cannot lose them. Re-run the probe on every new kernel/device before booting ART.
