#!/usr/bin/env python3
"""Fork stress: an app that aborts at start is restarted by the framework every ~25 ms. Does zygote survive?
usage: zygote-forkstress.py INITRD PORT SECONDS APK PACKAGE (INITRD, Image74, data.pristine.img in artifacts/scratch/a64/bb/);
APK: corpus/apks/com.simplytranslate_mobile_13.apk (dies in EGL on this target), PACKAGE com.simplytranslate_mobile."""
import os, subprocess, sys, time
D = os.path.dirname(os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))) + "/artifacts/scratch/a64/bb"
initrd, port, secs, apk, pkg = sys.argv[1], sys.argv[2], int(sys.argv[3]), sys.argv[4], sys.argv[5]
S = "127.0.0.1:" + port; data, log = "%s/z%s.img" % (D, port), "%s/z%s.log" % (D, port)
subprocess.run(["cp", "-c", D + "/data.pristine.img", data], check=True)
p = subprocess.Popen(["qemu-system-aarch64", "-M", "virt,gic-version=3", "-accel", "hvf", "-cpu", "host", "-smp", "2", "-m", "1536",
    "-nographic", "-no-reboot", "-drive", "file=%s,if=none,id=d0,format=raw" % data, "-device", "virtio-blk-device,drive=d0",
    "-netdev", "user,id=n0,restrict=on,hostfwd=tcp:%s-:5555" % S, "-device", "virtio-net-device,netdev=n0",
    "-kernel", D + "/Image74", "-initrd", D + "/" + initrd, "-append",
    "console=ttyAMA0 androidboot.hardware=jbrqemu androidboot.console=ttyAMA0 panic=-1 quiet fbcon=map:1 video=vfb:640x480-16 "
    "vfb.videomemorysize=8388608 video=640x480-16 androidboot.zsec=100000 print-fatal-signals=1"],
    stdin=subprocess.DEVNULL, stdout=open(log, "w"), stderr=subprocess.STDOUT)
def adb(*a, t=60):
    try: return subprocess.run(["adb", "-s", S] + list(a), capture_output=True, timeout=t).stdout.decode("utf-8", "replace").strip()
    except subprocess.TimeoutExpired: return "TIMEOUT"
try:
    for i in range(100):
        time.sleep(3); subprocess.run(["adb", "connect", S], capture_output=True, timeout=30)
        if adb("shell", "getprop sys.boot_completed", t=10) == "1": break
    time.sleep(10); adb("install", "-r", apk, t=120); adb("shell", "input keyevent 82")
    adb("shell", "am start -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n $(echo %s/.MainActivity)" % pkg)
    t0 = time.time()
    while time.time() - t0 < secs:
        time.sleep(30)
        z = adb("shell", "/sbin/busybox pidof zygote; echo; /sbin/busybox grep -c 'exited due to signal' /data/logcat.txt; /sbin/busybox grep -c 'Fatal signal 11' /data/logcat.txt").split()
        print(initrd, "t=%d zygote/forks-died/segv:" % (time.time() - t0), z, flush=True)
    print(adb("shell", "/sbin/busybox grep -B3 -A2 -m3 'Fatal signal 11' /data/logcat.txt"))
finally:
    subprocess.run(["adb", "disconnect", S], capture_output=True, timeout=30); p.kill(); p.wait(); os.remove(data)
