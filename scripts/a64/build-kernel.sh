#!/bin/bash
# Host script: arm64 test kernel that boots under Apple's hypervisor (GICv3) -> artifacts/scratch/a64/out/{Image,kernel.config}.
# Same 3.18.140 tree and fixes as scripts/build-kernel64, plus: GICv3 Group-1 setup, devtmpfs, virtio console.
set -e
R=$(cd "$(dirname "$0")/../.." && pwd); mkdir -p "$R/artifacts/scratch/a64/out"
exec docker run --rm -i --name jbr-a64-kernel --cpus 6 --platform linux/arm64 \
  -v jbr-a64:/work -v "$R/kernel:/in:ro" -v "$R/artifacts/scratch/a64/out:/out" ubuntu:16.04 bash -es <<'IN'
ulimit -c 0
apt-get update -qq; DEBIAN_FRONTEND=noninteractive apt-get install -y -qq gcc libc6-dev make bc xz-utils >/dev/null
S=/work/k/linux-3.18.140
[ -d $S ] || { mkdir -p /work/k; tar -C /work/k -xf /in/linux-3.18.140.tar.xz; }
cd $S
sed -i 's/\.word\t0x0405d11d\t/.word\t0x0405d13d\t/' arch/arm64/mm/proc.S
sed -i 's/if (personality(current->personality) == PER_LINUX32) {/if (test_thread_flag(TIF_32BIT) || personality(current->personality) == PER_LINUX32) {/' arch/arm64/kernel/setup.c
grep -q '^__SYSCALL(383,' arch/arm64/include/asm/unistd32.h || sed -i '/383 for seccomp/a __SYSCALL(383, sys_ni_syscall)' arch/arm64/include/asm/unistd32.h
# GICv3 without firmware: every interrupt resets to Group 0 and 3.18 only enables Group 1, so under HVF/TCG no timer tick ever arrives
# (mainline 7c9b973061b0 does the same; KVM hid it). 0x80 = GICD_IGROUPR / GICR_IGROUPR0.
F=drivers/irqchip/irq-gic-v3.c
grep -q 'a64: group 1' $F || sed -i \
 -e '/gic_dist_config(base, gic_data.irq_nr, gic_dist_wait_for_rwp);/a\	for (i = 32; i < gic_data.irq_nr; i += 32)	/* a64: group 1 */\n		writel_relaxed(~0, base + 0x80 + i / 8);' \
 -e '/gic_cpu_config(rbase, gic_redist_wait_for_rwp);/a\	writel_relaxed(~0, rbase + 0x80);	/* a64: group 1 */' $F
[ $(grep -c 'a64: group 1' $F) = 2 ]
# 3.18 reads the FP field of ID_AA64PFR0 as "0 or absent"; 1 (FP16, every Apple core) means present too. Only 0xf means no FP.
sed -i 's/if (pfr & (0xf << 16)) {/if (((pfr >> 16) \& 0xf) == 0xf) {/; s/if (pfr & (0xf << 20))$/if (((pfr >> 20) \& 0xf) == 0xf)/; s/if (pfr & (0xf << 20)) {/if (((pfr >> 20) \& 0xf) == 0xf) {/' arch/arm64/kernel/fpsimd.c
grep -q '(pfr >> 16) & 0xf' arch/arm64/kernel/fpsimd.c; grep -q '(pfr >> 20) & 0xf' arch/arm64/kernel/fpsimd.c
# The dex2oat SIGSEGV (docs/spikes/A64-corpus.md): 3.18 loads a PIE in the mmap area and then moves its brk up by up to 1 GB, which can
# put the heap right below the main stack; the 1 MB stack guard gap then refuses to grow the stack. Load PIEs at ELF_ET_DYN_BASE (mainline 4.13).
F=fs/binfmt_elf.c
sed -i 's|if (current->flags \& PF_RANDOMIZE)$|if ((current->flags \& PF_RANDOMIZE) \&\& !elf_interpreter)	/* a64: brk */|' $F
[ $(grep -c 'a64: brk' $F) = 1 ]
make -s O=/work/kout defconfig
cat > /tmp/a64.fragment <<F
CONFIG_COMPAT=y
CONFIG_ARM64_4K_PAGES=y
CONFIG_RTC_DRV_PL031=y
CONFIG_FB_VIRTUAL=y
CONFIG_HW_RANDOM=y
CONFIG_HW_RANDOM_VIRTIO=y
CONFIG_DEVTMPFS=y
CONFIG_DEVTMPFS_MOUNT=y
CONFIG_VIRTIO_CONSOLE=y
CONFIG_NET_NS=y
F
./scripts/kconfig/merge_config.sh -m -O /work/kout /work/kout/.config /in/android-qemu.fragment /tmp/a64.fragment >/dev/null
make -s O=/work/kout olddefconfig
for o in SMP ARM64_4K_PAGES ANDROID_BINDER_IPC ASHMEM ANDROID_LOGGER ANDROID_LOW_MEMORY_KILLER VIRTIO_BLK VIRTIO_NET VIRTIO_CONSOLE VIRTIO_MMIO HW_RANDOM_VIRTIO DEVTMPFS EXT4_FS ARM_GIC_V3; do
  grep -q "^CONFIG_$o=y" /work/kout/.config || { echo "missing CONFIG_$o"; exit 1; }
done
make -s O=/work/kout -j6 Image
cp /work/kout/arch/arm64/boot/Image /out/Image; cp /work/kout/.config /out/kernel.config; ls -l /out
IN
