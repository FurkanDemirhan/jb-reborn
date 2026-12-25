#!/bin/sh
# Host script: pack busybox + /work/out (bionic, ART) into an initramfs and run a shell script inside the arm64 VM under Apple's hypervisor.
# usage: scripts/a64/run-vm.sh GUEST_SCRIPT [TIMEOUT_S]     CPUS=4 MEM=2048 ACCEL=hvf; serial log -> artifacts/scratch/a64/out/vm.log
R=$(cd "$(dirname "$0")/../.." && pwd); O=$R/artifacts/scratch/a64/out; [ -f "$1" ] || { sed -n 2,3p "$0"; exit 2; }
cp "$1" "$O/cmd.sh" || exit 1
docker run --rm -i --name jbr-a64-initrd -v jbr-a64:/work -v "$R/artifacts/scratch/a64/dl/busybox:/bb:ro" -v "$O:/o" jbr-builder sh -es 2>/dev/null <<'IN' || { echo "initramfs failed"; exit 1; }
T=/tmp/r; mkdir -p $T/bin $T/proc $T/sys $T/dev $T/tmp $T/data/dalvik-cache/arm64 $T/system/bin $T/system/lib64 $T/system/framework/arm64
cp /bb/busybox $T/bin/busybox
cp /work/out/bin/* $T/system/bin/
cp /work/out/lib/*.so $T/system/lib64/
[ -d /work/sysroot ] && cp -a /work/sysroot/. $T/
cp /o/cmd.sh $T/cmd.sh
cat > $T/init <<'INIT'
#!/bin/busybox sh
b=/bin/busybox
$b --install -s /bin
export PATH=/bin:/system/bin ANDROID_ROOT=/system ANDROID_DATA=/data
mount -t proc proc /proc; mount -t sysfs sysfs /sys; mount -t devtmpfs devtmpfs /dev
# Android's ueventd puts the logger devices under /dev/log/
mkdir -p /dev/log; for l in main events radio system; do ln -s /dev/log_$l /dev/log/$l; done
ulimit -c 0
sh /cmd.sh
echo A64DONE
poweroff -f
INIT
chmod 755 $T/init $T/bin/busybox $T/system/bin/*
(cd $T && find . | cpio -o -H newc 2>/dev/null | gzip -1) > /o/initrd.gz
IN
: > "$O/vm.log"
qemu-system-aarch64 -M virt,gic-version=3 -accel ${ACCEL:-hvf} -cpu ${CPU:-host} -smp ${CPUS:-4} -m ${MEM:-2048} -nographic -no-reboot \
  -kernel "$O/Image" -initrd "$O/initrd.gz" -append "console=ttyAMA0 panic=-1 quiet" </dev/null > "$O/vm.log" 2>&1 & P=$!
n=0; while kill -0 $P 2>/dev/null && [ $n -lt ${2:-120} ]; do sleep 1; n=$((n+1)); done
kill $P 2>/dev/null; wait $P 2>/dev/null
tr -d '\r' < "$O/vm.log"
grep -q '^A64DONE' "$O/vm.log" || { echo "VM did not finish (timeout ${2:-120}s)"; exit 1; }
