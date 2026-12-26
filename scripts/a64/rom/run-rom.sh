#!/bin/sh
# Host script: boot the arm64 ROM initramfs under Apple's hypervisor and print the serial log. usage: run-rom.sh [TIMEOUT_S]
# /data = a fresh 2 GB ext4 disk (KEEP_DATA=1 keeps the last one), network = qemu user mode, adbd on 127.0.0.1:${ADB_PORT:-6555}
# (adb connect 127.0.0.1:6555, then adb -s 127.0.0.1:6555 ...). SECONDS_Z = how long zygote runs before the guest powers off.
# KERNEL = a file in artifacts/scratch/a64/out: Image (3.18, build-kernel.sh, default) or Image-7.4 (build-kernel74.sh), same initramfs.
R=$(cd "$(dirname "$0")/../../.." && pwd); O=$R/artifacts/scratch/a64/out
# VM=-name: own initrd/log/data file names; A64_SUB: see build.sh
V="-v jbr-a64:/work"; [ -z "$A64_SUB" ] || V="--mount type=volume,src=jbr-a64,dst=/work,volume-subpath=$A64_SUB"
docker run --rm --name jbr-a64-copy$VM $V -v "$O:/o" alpine cp ${OUT_DIR:-/work/rom-out}/initrd-rom.gz /o/initrd-rom$VM.gz || exit 1
: > "$O/vm-rom$VM.log"
[ -n "$KEEP_DATA" ] && [ -f "$O/data$VM.img" ] || { rm -f "$O/data$VM.img"; docker run --rm --name jbr-a64-mkfs$VM --ulimit core=0 --platform linux/amd64 --network none \
  -v "$O:/o" jbr-builder sh -c "truncate -s 2G /o/data$VM.img && mke2fs -q -t ext4 -F /o/data$VM.img" || exit 1; }
qemu-system-aarch64 -M virt,gic-version=3 -accel ${ACCEL:-hvf} -cpu ${CPU:-host} -smp ${CPUS:-4} -m ${MEM:-2048} -nographic -no-reboot \
  -drive file="$O/data$VM.img",if=none,id=d0,format=raw -device virtio-blk-device,drive=d0 \
  -netdev user,id=n0,restrict=on,hostfwd=tcp:127.0.0.1:${ADB_PORT:-6555}-:5555 -device virtio-net-device,netdev=n0 \
  -kernel "$O/${KERNEL:-Image}" -initrd "$O/initrd-rom$VM.gz" \
  -append "console=ttyAMA0 androidboot.hardware=jbrqemu androidboot.console=ttyAMA0 panic=-1 quiet fbcon=map:1 video=vfb:640x480-16 vfb.videomemorysize=8388608 video=640x480-16 androidboot.zsec=${SECONDS_Z:-40} print-fatal-signals=1" \
  </dev/null > "$O/vm-rom$VM.log" 2>&1 & P=$!
n=0; while kill -0 $P 2>/dev/null && [ $n -lt ${1:-$((${SECONDS_Z:-40} + 200))} ]; do sleep 1; n=$((n+1)); done
kill $P 2>/dev/null; wait $P 2>/dev/null
tr -d '\r' < "$O/vm-rom$VM.log"
grep -q '^WINTEST PASS' "$O/vm-rom$VM.log"
