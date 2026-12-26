#!/usr/bin/env python3
"""The permission test on the arm64 target. usage: scripts/a64/tests/net64.py KERNEL INITRD   (names in artifacts/scratch/a64/bb/)
ACCEL=tcg emulates a CPU with 32-bit support (Apple cores have none). Boots, installs nettest-{with,without}.apk, starts both, prints what each could open, then Seccomp state per process. Port 6740."""
import os, subprocess, sys, time
R = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__)))))
D = R + "/artifacts/scratch/a64/bb"; S = "127.0.0.1:%s" % os.environ.get("PORT", "6740")
kernel, initrd = sys.argv[1], sys.argv[2]
data, log = D + "/netdata.img", D + "/net-%s.log" % kernel
subprocess.run(["cp", "-c", D + "/data.pristine.img", data], check=True)
p = subprocess.Popen(["qemu-system-aarch64", "-M", "virt,gic-version=3", "-accel", os.environ.get("ACCEL", "hvf"), "-cpu", "cortex-a53" if os.environ.get("ACCEL") == "tcg" else "host", "-smp", "2", "-m", "2048",
    "-nographic", "-no-reboot", "-drive", "file=%s,if=none,id=d0,format=raw" % data, "-device", "virtio-blk-device,drive=d0",
    "-netdev", "user,id=n0,restrict=on,hostfwd=tcp:%s-:5555" % S, "-device", "virtio-net-device,netdev=n0",
    "-kernel", D + "/" + kernel, "-initrd", D + "/" + initrd, "-append",
    "console=ttyAMA0 androidboot.hardware=jbrqemu androidboot.console=ttyAMA0 panic=-1 quiet fbcon=map:1 video=vfb:640x480-16 "
    "vfb.videomemorysize=8388608 video=640x480-16 androidboot.zsec=100000 print-fatal-signals=1"],
    stdin=subprocess.DEVNULL, stdout=open(log, "w"), stderr=subprocess.STDOUT)
def adb(*a, t=120):
    try: return subprocess.run(["adb", "-s", S] + list(a), capture_output=True, timeout=t).stdout.decode("utf-8", "replace").replace("\r", "")
    except subprocess.TimeoutExpired: return "TIMEOUT\n"
def sh(c, t=120): return adb("shell", c, t=t)
try:
    for i in range(600):
        time.sleep(3)
        subprocess.run(["adb", "connect", S], capture_output=True, timeout=30)
        if sh("getprop sys.boot_completed", 10).strip() == "1": break
    else: sys.exit("boot failed, " + log)
    time.sleep(15)
    print("booted", initrd, "on", kernel, sh("/sbin/busybox uname -r").strip())
    for v in ("with", "without"): print(adb("install", "-r", "%s/net/nettest-%s.apk" % (D, v)).strip())
    for n in ("net_test64", "net_test32"):
        adb("push", "%s/net/%s" % (D, n), "/data/local/tmp/" + n.replace("64", ""))
    print(sh("chmod 755 /data/local/tmp/net_test /data/local/tmp/net_test32"))
    sh("logcat -c")
    for v in ("with", "without"):
        sh("am start -n jbr.nettest.%s/jbr.nettest.Main" % v); time.sleep(12)
        print(sh("logcat -d -v raw -s NETTEST:I | /sbin/busybox grep jbr.nettest.%s" % v))
        print(sh("for p in $(/sbin/busybox pidof jbr.nettest.%s); do echo pid $p; /sbin/busybox grep -E 'Uid|Groups|Seccomp' /proc/$p/status; /sbin/busybox ls -l /proc/$p/ns/net; done" % v))
    print(sh("logcat -d -v brief | /sbin/busybox grep -E 'INTERNET permission|FATAL EXCEPTION|Fatal signal|RuntimeAbort|Zygote' | /sbin/busybox head -12"))
    print(sh("cd /data/local/tmp; ./net_test32 >/dev/null; echo net_test32 rc=$? as root; ./net_test32 | /sbin/busybox head -3"))
    print("filtered processes:", sh("for p in /proc/[0-9]*; do /sbin/busybox grep -q '^Seccomp:.2' $p/status && /sbin/busybox cat $p/cmdline && echo; done"))
finally:
    subprocess.run(["adb", "disconnect", S], capture_output=True, timeout=30)
    p.kill(); p.wait()
