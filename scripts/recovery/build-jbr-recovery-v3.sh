#!/bin/sh
# Build JB-Reborn recovery v3: our kernel (3.4.113-jbr1) + AOSP 4.2.2 user space built from source. No Samsung files.
# usage: scripts/recovery/build-jbr-recovery-v3.sh   -> artifacts/recovery/jbr-recovery-v3.img (+ v3-tools/ for the installer)
# Needs: the built goldenve3g tree in the docker volume jbr-out (static libs, init, adbd; mounted read-only, run
# `scripts/dsh` + `make recoveryimage` once if it is missing). Does not flash anything. Sources are not edited.
set -e
R=$(cd "$(dirname "$0")/../.." && pwd)
W=$R/artifacts/stage-sREC
mkdir -p "$W/bb" "$R/artifacts/recovery/v3-tools"
run() { docker run --rm --platform linux/amd64 --cpus 3 -v "$R/aosp-4.2.2:/src:ro" -v "$R/overlay/recovery:/ov:ro" "$@"; }
[ -x "$W/bb/busybox" ] || run -v "$W/bb:/out" jbr-builder bash /ov/build-busybox.sh
run -v "${JBR_OUT:-jbr-out}:/o:ro" -v "$W/bb/busybox:/bb:ro" -v "$W/bb/busybox.applets:/applets:ro" -v "$R/artifacts/kernel-jbr1/zImage:/zImage:ro" \
    -v "$R/artifacts/recovery:/out" jbr-builder bash /ov/build-ramdisk.sh
ls -l "$R/artifacts/recovery/jbr-recovery-v3.img"
