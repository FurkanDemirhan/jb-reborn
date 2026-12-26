#!/bin/bash
# Host script: the 32-bit harness kernel (kernel/out/.config, 3.18.140, no paranoid network) with one more option, for the
# network permission tests. usage: kernel32.sh seccomp|netns -> artifacts/scratch/a64/bb/k32-NAME/{zImage,vexpress-v2p-ca9.dtb}
# (boot with KERNEL32=that dir scripts/a64/tests/run32.py). "netns" = no seccomp filters, so the fallback runs.
R=$(cd "$(dirname "$0")/../../.." && pwd); N=$1; D=$R/artifacts/scratch/a64/bb/k32-$N; mkdir -p "$D"
case $N in seccomp) OPT="CONFIG_SECCOMP=y CONFIG_SECCOMP_FILTER=y";; netns) OPT="CONFIG_NET_NS=y";; *) exit 2;; esac
exec docker run --rm --name jbr-bb-kernel32 --platform linux/amd64 --ulimit core=0 --cpus ${J:-2} -e OPT="$OPT" -e N="$N" -e J=${J:-2} \
  -v jbr-a64:/work -v "$R/kernel:/in:ro" -v "$R/aosp-4.2.2/prebuilts:/pre:ro" -v "$D:/out" jbr-builder bash -c '
  set -e; export PATH=/pre/gcc/linux-x86/arm/arm-eabi-4.6/bin:$PATH; O=/work/bb/k32-$N; mkdir -p $O; cd /in/src/linux-3.18.140
  M="make -s O=$O ARCH=arm CROSS_COMPILE=arm-eabi-"
  cp /in/out/.config $O/.config; for o in $OPT; do sed -i "/${o%=y}[ =]/d" $O/.config; echo $o >> $O/.config; done
  $M olddefconfig; for o in $OPT; do grep -q "^$o" $O/.config || { echo "missing $o"; exit 1; }; done
  $M -j$J zImage dtbs > $O/build.log 2>&1 || { tail -30 $O/build.log; exit 1; }
  cp $O/arch/arm/boot/zImage $O/arch/arm/boot/dts/vexpress-v2p-ca9.dtb /out/; ls -l /out'
