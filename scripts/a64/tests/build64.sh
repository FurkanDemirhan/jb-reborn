#!/bin/bash
# Host script: the arm64 system in trees of its own (A=/work/bbrom, OUT_DIR=/work/bbrom-out) with binder-both, servicemanager-wait
# and net-permission on top of what rom/build.sh applies -> artifacts/scratch/a64/bb/initrd-patched.gz. Default trees untouched.
R=$(cd "$(dirname "$0")/../../.." && pwd); J=${J:-4}; mkdir -p "$R/artifacts/scratch/a64/bb"
docker run --rm --name jbr-bb-build64 --privileged --platform linux/amd64 --ulimit core=0 --cpus "$J" -e J="$J" -e A=${BBA:-/work/bbrom} \
  -e OUT_DIR=${BBA:-/work/bbrom}-out -v jbr-a64:/work -v jbr-out-art:/o:ro -v "$R:/w:ro" -v "$R/artifacts/scratch/a64/bb:/bb" jbr-builder sh -c '
  mkdir -p $OUT_DIR/host/linux-x86/bin && cp -p /o/host/linux-x86/bin/acp $OUT_DIR/host/linux-x86/bin/ && sh /w/scripts/a64/rom/setup.sh || exit 1
  [ -f $A/done-bb ] || { for p in binder-both servicemanager-wait net-permission; do
      patch -d /aosp -p1 --no-backup-if-mismatch -s < /w/scripts/a64/patches/$p.patch || exit 1; done; touch $A/done-bb; }
  bash /w/scripts/a64/rom/inner-build.sh && sh /w/scripts/a64/rom/image.sh && cp $OUT_DIR/initrd-rom.gz /bb/initrd-patched.gz'
