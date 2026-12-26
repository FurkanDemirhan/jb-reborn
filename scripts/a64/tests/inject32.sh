#!/bin/bash
# Host script: clone artifacts/qemu_art into DIR and put FILES (name -> /bin or /lib by suffix) into its system image.
# usage: scripts/a64/tests/inject32.sh DIR FILES_DIR [names...]   (.so -> /lib, .apk -> /app, else /bin; artifacts/qemu_art only read)
R=$(cd "$(dirname "$0")/../../.." && pwd); mkdir -p "$1"; D=$(cd "$1" && pwd); F=$(cd "$2" && pwd); shift 2
for f in ramdisk.img system.raw.img userdata.pristine.img; do cp -c "$R/artifacts/qemu_art/$f" "$D/"; done; cp -c "$D/userdata.pristine.img" "$D/userdata.raw.img"
docker run --rm -i --name jbr-bb-inject --platform linux/amd64 -v "$D:/d" -v "$F:/f:ro" jbr-builder bash -s -- "$@" <<'IN'
cd /tmp; : > c
for n in "$@"; do
  case $n in *.so) dir=/lib m=0100644 g=0;; *.apk) dir=/app m=0100644 g=0;; *) dir=/bin m=0100755 g=2000;; esac
  printf 'cd %s\nrm %s\nwrite /f/%s %s\nsif %s mode %s\nsif %s uid 0\nsif %s gid %s\n' $dir $n $n $n $n $m $n $n $g >> c
done
debugfs -w -f c /d/system.raw.img > log 2>&1; grep -i -E "full|could not|error" log; e2fsck -fn /d/system.raw.img | tail -1
IN
