#!/bin/sh
# ART A09: convert the jbr-out-art qemu_arm images and boot them headless in QEMU, run the given serial commands. usage: qemu-art-boot.sh LOG WAIT 'cmd1' ['cmd2' ...]
R=$(cd "$(dirname "$0")/../.." && pwd); LOG=$1; WAIT=$2; shift 2
mkdir -p $R/artifacts/qemu_art
docker run --rm --platform linux/amd64 -e KEEP_DATA=$KEEP_DATA -v jbr-out-art:/o -v $R/artifacts:/a jbr-builder sh -c 'P=/o/target/product/qemu_arm; S=/o/host/linux-x86/bin/simg2img; cp $P/ramdisk.img /a/qemu_art/ramdisk.img; $S $P/system.img /a/qemu_art/system.raw.img; [ -n "$KEEP_DATA" ] || cp /a/qemu_art/userdata.pristine.img /a/qemu_art/userdata.raw.img; D=$P/system/framework/arm; printf "cd /framework/arm\nrm boot.art\nrm boot.oat\nwrite $D/boot.art boot.art\nwrite $D/boot.oat boot.oat\n" > /tmp/dbg.cmd; debugfs -w -f /tmp/dbg.cmd /a/qemu_art/system.raw.img' >/dev/null 2>&1
ARGS=""; for c in "$@"; do ARGS="$ARGS --cmd"; ARGS="$ARGS $c"; done
CMDS=""; i=0
python3 - "$R" "$LOG" "$WAIT" "$@" <<'PY'
import subprocess, sys, os
R, LOG, WAIT, cmds = sys.argv[1], sys.argv[2], sys.argv[3], sys.argv[4:]
a = [sys.executable, R + "/scripts/qemu-session.py", "--wait", WAIT, "--settle", "10", "--log", LOG]
for c in cmds: a += ["--cmd", c]
if os.environ.get("QEMU_SHOT"): a += ["--shot", "art-boot.png"]
subprocess.run(a, env=dict(os.environ, QEMU_IMAGES=R + "/artifacts/qemu_art"), stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
PY
strings $LOG | grep -vE "x_tables|untracked pid|option\[|SetThreadName"
