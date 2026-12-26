#!/bin/sh
# Host script: the arm64 system (native part) and its initramfs, after scripts/a64/build-userspace.sh and build-art.sh. Then scripts/a64/rom/run-rom.sh.
# usage: scripts/a64/rom/build.sh       J=jobs (4)  A=overlay dir (/work/rom)  OUT_DIR=build output (/work/rom-out), both in volume jbr-a64.
# After a change to scripts/a64/{rom,patches} or to a header: use new A and OUT_DIR (dependencies were once not picked up).
# A64_SUB=DIR: use that directory of volume jbr-a64 as /work (own trees); A64_PAGE16=1: apply patches/page-size.patch (docs/spikes/A64-page16k.md).
V="-v jbr-a64:/work"; [ -z "$A64_SUB" ] || V="--mount type=volume,src=jbr-a64,dst=/work,volume-subpath=$A64_SUB"
R=$(cd "$(dirname "$0")/../../.." && pwd); J=${J:-4}; A=${A:-/work/rom}; OUT_DIR=${OUT_DIR:-/work/rom-out}
# converted framework (kept between builds: remove artifacts/scratch/a64/m4/jars after a change to aosp-art or the converter)
[ -f "$R/artifacts/scratch/a64/m4/jars/framework.jar" ] || sh "$R/scripts/a64/rom/java.sh" || exit 1
# host acp (file copy tool of the build system): taken from the 32-bit build, read-only
docker run --rm --name jbr-a64-acp$VM -v jbr-out-art:/o:ro $V -e O="$OUT_DIR" alpine sh -c \
  'mkdir -p $O/host/linux-x86/bin; cp -p /o/host/linux-x86/bin/acp $O/host/linux-x86/bin/' || exit 1
exec docker run --rm --name jbr-a64-rom-build$VM --privileged --platform linux/amd64 --ulimit core=0 --cpus "$J" \
  -e J="$J" -e A="$A" -e OUT_DIR="$OUT_DIR" -e CHECKJNI -e A64_PAGE16="$A64_PAGE16" $V -v jbr-out-art:/o:ro -v "$R:/w:ro" jbr-builder \
  sh -c 'sh /w/scripts/a64/rom/setup.sh && bash /w/scripts/a64/rom/inner-build.sh && sh /w/scripts/a64/rom/image.sh'
