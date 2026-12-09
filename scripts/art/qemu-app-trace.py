#!/usr/bin/env python3
"""Install + launch corpus apps on the ART QEMU image and dump their crash stack traces (the corpus run only keeps one-line summaries).
usage: scripts/art/qemu-app-trace.py OUT_DIR pkg [pkg ...]   env: QEMU_IMAGES (default artifacts/qemu_art), CORPUS_PRELAUNCH (s to wait for dex2oat, default 90), CORPUS_SETTLE (default 40)"""
import json, os, re, sys, time
R = os.path.abspath(os.path.join(os.path.dirname(__file__), "../.."))
sys.path.insert(0, R + "/scripts")
os.environ.setdefault("QEMU_IMAGES", R + "/artifacts/qemu_art")
import qemu_lib
out, pkgs = sys.argv[1], sys.argv[2:]
os.makedirs(out, exist_ok=True)
corpus = {c["pkg"]: c for c in json.load(open(R + "/corpus/corpus.json"))}
img = R + "/artifacts/corpus-fat32.img"
os.environ["QEMU_DRIVES"] = "-drive file=%s,format=raw,if=none,id=corp,readonly=on -device virtio-blk-device,drive=corp" % img
q = qemu_lib.Qemu()
try:
    assert q.wait_for(r"(?m)^1\s*$", timeout=900, poll="getprop sys.boot_completed"), "boot failed"
    q.send("svc power stayon true", 6); time.sleep(15)
    q.send("input keyevent 224", 8); q.send("input keyevent 82", 10)
    for c in filter(None, os.environ.get("PREP_CMDS", "").split(";")):   # e.g. PREP_CMDS="setprop debug.jbr.dex2oat.filter interpret-only"
        q.send(c, 4)
    for p in pkgs:
        a = corpus[p]
        q.send("logcat -c", 2)
        o = q.run("pm install -r /mnt/corpus/%s" % a["apk"], r"Success|Failure[^\n]*", 240)
        time.sleep(int(os.environ.get("CORPUS_PRELAUNCH", "90")))
        q.send("monkey -p %s -c android.intent.category.LAUNCHER 1" % p, 30)
        time.sleep(int(os.environ.get("CORPUS_SETTLE", "40")))
        log = q.send(os.environ.get("TRACE_LOGCAT", "logcat -d -v time -b main -b system '*:E'"), int(os.environ.get("TRACE_LOGCAT_WAIT", "25")))
        open("%s/%s.log" % (out, p), "w").write(log)
        try: q.shot("../" + os.path.basename(out) + "-" + p + ".png")
        except Exception: pass
        q.send("pm uninstall %s" % p, 15)
        print(p, "traced", len(log), "bytes", flush=True)
finally:
    q.stop(os.path.join(out, "serial.log"))
