#!/bin/bash
# Create the /system/xbin/<applet> -> busybox symlinks inside a built system.img (the Android.mk rule creates them in the out dir but they did not reach the image).
# usage: scripts/art/inject-busybox-links.sh IN_DIR OUT_DIR   (artifacts/IN_DIR/{system.img,boot.img})
R=$(cd "$(dirname "$0")/../.." && pwd); IN=$1; OUT=$2
APPLETS="find head tail wc sed tar sort uniq cut tr comm diff strings xxd hexdump od stat readlink realpath basename dirname seq split tee tac paste md5sum sha1sum sha256sum sha512sum cksum sum bzip2 bunzip2 gzip gunzip xzcat lzcat zcat zip unzip bzcat env expr printf nohup timeout watch which pgrep pidof pkill killall killall5 lsof netstat ifconfig route ping ping6 traceroute traceroute6 flock mktemp install ionice renice setsid usleep more less vi awk"
mkdir -p $R/artifacts/$OUT; cp $R/artifacts/$IN/boot.img $R/artifacts/$OUT/boot.img
docker run --rm --platform linux/amd64 -e APPLETS="$APPLETS" -v jbr-out-art:/o -v $R/artifacts:/a jbr-builder sh -c 'B=/o/host/linux-x86/bin; cd /tmp; $B/simg2img /a/'$IN'/system.img r.img && { echo "cd /xbin"; for a in $APPLETS; do echo "symlink $a busybox"; done; } > c && debugfs -w -f c r.img >/dev/null 2>&1; $B/e2fsck -fn r.img | tail -1; $B/img2simg r.img /a/'$OUT'/system.img && debugfs -R "ls /xbin" r.img 2>/dev/null | tr " " "\n" | grep -c -E "^(awk|tail|find|vi)$"'
