#!/bin/sh
# Host script: boot kernel $1 (file in artifacts/scratch/a64/out) under HVF with pagesize.c as the only program.
R=$(cd "$(dirname "$0")/../../.." && pwd); O=$R/artifacts/scratch/a64/out; T=$R/artifacts/scratch/a64/p16; mkdir -p "$T"
[ -f "$T/pagesize.cpio.gz" ] || docker run --rm --name jbr-a64-p16prove --ulimit core=0 --platform linux/arm64 -v "$R/scripts/a64/page16:/s:ro" -v "$T:/o" debian:trixie-slim sh -ec \
  'apt-get update -qq; DEBIAN_FRONTEND=noninteractive apt-get install -y -qq --no-install-recommends gcc libc6-dev cpio >/dev/null
   mkdir /tmp/r && cd /tmp/r && gcc -static -O2 -o init /s/pagesize.c && echo init | cpio -o -H newc | gzip > /o/pagesize.cpio.gz' || exit 1
qemu-system-aarch64 -M virt,gic-version=3 -accel hvf -cpu host -smp 1 -m 512 -nographic -no-reboot -kernel "$O/${1:-Image-7.4-16k}" \
  -initrd "$T/pagesize.cpio.gz" -append "console=ttyAMA0 panic=-1 quiet" </dev/null > "$T/prove.log" 2>&1 & P=$!
n=0; while kill -0 $P 2>/dev/null && [ $n -lt 60 ]; do sleep 1; n=$((n+1)); done; kill $P 2>/dev/null; wait $P 2>/dev/null
tr -d '\r' < "$T/prove.log" | grep PAGESIZE
