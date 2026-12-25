#!/usr/bin/env python3
"""Run the same bench.jar (scripts/a64/make-sysroot.sh) with dalvikvm on the present 32-bit QEMU setup (scripts/qemu-run, TCG).
Boots APFS clones of artifacts/qemu_art, so those images are neither written nor locked. usage: scripts/a64/bench32.py"""
import os, subprocess, sys, time
R = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
sys.path.insert(0, R + "/scripts")
from qemu_lib import Qemu
W = R + "/artifacts/scratch/a64/qemu32"
os.makedirs(W, exist_ok=True)
for f in ("ramdisk.img", "system.raw.img", "userdata.raw.img"):
    subprocess.run(["cp", "-c", "-f", R + "/artifacts/qemu_art/" + f, W + "/" + f], check=True)
jar = open(R + "/artifacts/scratch/a64/out/bench.jar", "rb").read()
open(W + "/bench.img", "wb").write(jar + b"\0" * (-len(jar) % 4096))
os.environ["QEMU_IMAGES"] = W
os.environ["QEMU_DRIVES"] = "-drive file=%s/bench.img,if=none,id=bench,format=raw -device virtio-blk-device,drive=bench" % W
q = Qemu()
try:
    if not q.wait_for(r"(?m)^1$", timeout=900, poll="getprop sys.boot_completed"):
        sys.exit("no boot_completed")
    q.send("su", 15)          # the serial shell is uid shell; dalvik-cache, the block device and "stop" need root
    print(q.sh("id; stop", 30))
    print(q.sh("dd if=/dev/block/vdc of=/data/local/tmp/bench.jar bs=1 count=%d; ls -l /data/local/tmp/bench.jar" % len(jar), 60))
    # plain dalvikvm segfaults on the ROM (bare and with -Xnorelocate); app_process, which am/pm use, is the supported way to run a Java main there
    print(q.run("CLASSPATH=/data/local/tmp/bench.jar app_process /system/bin Bench; echo END-$((40+2))", r"END-42\n|round 3 total", timeout=2400))
    time.sleep(10)
    print(q.sh("ls -l /data/dalvik-cache/arm/ | grep bench", 60))
    print(q.sh("logcat -d | grep -E 'DEBUG|dex2oat' | head -30", 60))
finally:
    q.stop(R + "/artifacts/scratch/a64/out/bench32.log")
