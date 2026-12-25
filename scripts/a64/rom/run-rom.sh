#!/bin/sh
# Host script: boot the arm64 ROM initramfs under Apple's hypervisor and print the serial log. usage: run-rom.sh [TIMEOUT_S]
R=$(cd "$(dirname "$0")/../../.." && pwd); O=$R/artifacts/scratch/a64/out
docker run --rm --name jbr-a64-copy -v jbr-a64:/work -v "$O:/o" alpine cp ${OUT_DIR:-/work/rom-out}/initrd-rom.gz /o/ || exit 1
: > "$O/vm-rom.log"
qemu-system-aarch64 -M virt,gic-version=3 -accel ${ACCEL:-hvf} -cpu ${CPU:-host} -smp ${CPUS:-4} -m ${MEM:-2048} -nographic -no-reboot \
  -kernel "$O/Image" -initrd "$O/initrd-rom.gz" \
  -append "console=ttyAMA0 androidboot.hardware=jbrqemu androidboot.console=ttyAMA0 panic=-1 quiet video=vfb:enable vfb.videomemorysize=8388608 video=640x480-16" \
  </dev/null > "$O/vm-rom.log" 2>&1 & P=$!
n=0; while kill -0 $P 2>/dev/null && [ $n -lt ${1:-240} ]; do sleep 1; n=$((n+1)); done
kill $P 2>/dev/null; wait $P 2>/dev/null
tr -d '\r' < "$O/vm-rom.log"
grep -q '^WINTEST PASS' "$O/vm-rom.log"
