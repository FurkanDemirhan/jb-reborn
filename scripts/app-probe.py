#!/usr/bin/env python3
"""app-probe: boot a PRIVATE snapshot QEMU on artifacts/qemu_arm (safe next to a corpus run), install the APKs of a directory,
launch each and print its logcat (AndroidRuntime/ActivityManager/dalvikvm/own pid) + the focused window.
usage: scripts/app-probe.py <dir-with-apks> <pkg>[,<pkg>...]      (the dir is mounted read-only as /mnt/corpus, keep it small)"""
import os, re, sys, time
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
sys.path.insert(0, os.path.join(R, "artifacts/scratch/jv2")); sys.path.insert(0, os.path.join(R, "scripts/staged"))
try:
    from run_guest import private_qemu
except ImportError:
    from importlib.machinery import SourceFileLoader
    private_qemu = SourceFileLoader("rg", os.path.join(R, "scripts/staged/guest-test-run_guest.py")).load_module().private_qemu
d, pkgs = sys.argv[1], sys.argv[2].split(",")
p, send = private_qemu(os.path.abspath(d))
send("svc power stayon true", 6); send("input keyevent 224", 8); send("input keyevent 82", 10)   # wake + dismiss keyguard (as corpus-run)
for f in sorted(os.listdir(d)):
    if f.endswith(".apk"): print(send("pm install -r /mnt/corpus/%s" % f, 60)[-200:])
for pkg in pkgs:
    send("logcat -c", 2)
    print(send("monkey -p %s -c android.intent.category.LAUNCHER 1" % pkg, 10)[-300:])
    time.sleep(25)
    print(send("dumpsys window windows | grep Focus", 6))
    print(send("logcat -d -v brief | grep -E 'ACRA caught|FATAL|^E/AndroidRuntime.*(Exception|Error)|Caused by' | grep -v 'unable to resolve'", 15)[:6000])   # heads first (ACRA eats FATAL)
    print(send("logcat -d -v brief | grep -v 'unable to resolve' | grep -iE 'AndroidRuntime|ActivityManager|%s|W/dalvikvm|E/' " % pkg.split(".")[-1], 15)[-6000:])   # no tail(1) on 4.2
p.kill()
