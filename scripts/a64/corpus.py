#!/usr/bin/env python3
"""The APK corpus on the arm64 test target: scripts/corpus-run.py itself (same steps, waits and rules for "clean"), with its
QEMU serial driver replaced by one that boots an a64 VM and talks adb. usage: scripts/a64/corpus.py NAME [-j VMS] [--limit N]
[--only pkg,pkg]    -> corpus/run-a64-NAME.json (screenshots and logs in artifacts/scratch/a64/corpus/artifacts/)
Apps whose native code is 32-bit only get install="ABI": they cannot run on this CPU and are not failures.
Needs scripts/a64/rom/build.sh first. env: CPUS (2) and MEM (2048) per VM; ports 6600+i; KERNEL (Image = 3.18, Image-7.4)."""
import argparse, glob, importlib.util, json, os, re, runpy, subprocess, sys, time, types, zipfile

REPO = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
A64 = REPO + "/artifacts/scratch/a64"
# the fake repository root that corpus-run.py sees: nothing of the real artifacts/ is written. VM=-name (with PORT, A64_SUB) =
# a second run beside the default one.
W = A64 + "/corpus" + os.environ.get("VM", "")


def only32(apk):
    abis = {n.split("/")[1] for n in zipfile.ZipFile(apk).namelist() if re.match(r"lib/[^/]+/.+\.so$", n)}
    return bool(abis) and "arm64-v8a" not in abis


class Vm:
    """qemu_lib.Qemu, as far as corpus-run.py uses it"""

    def __init__(self):
        self.i = int(os.environ["A64_VM"])
        self.serial = "127.0.0.1:%d" % (int(os.environ.get("PORT", "6600")) + self.i)
        self.apk = None
        self.p = None

    def adb(self, *args, timeout=60):
        try:
            p = subprocess.run(["adb", "-s", self.serial] + list(args), capture_output=True, timeout=timeout)
            return (p.stdout + p.stderr).decode("utf-8", "replace").replace("\r", "")
        except subprocess.TimeoutExpired:
            return "TIMEOUT"

    def sh(self, cmd, timeout=10):
        return self.adb("shell", cmd, timeout=max(timeout, 20))

    def boot(self):
        data, self.log = "%s/data%d.img" % (W, self.i), "%s/vm%d.log" % (W, self.i)
        subprocess.run(["cp", "-c", W + "/data.pristine.img", data], check=True)     # fresh /data per VM
        self.p = subprocess.Popen(
            ["qemu-system-aarch64", "-M", "virt,gic-version=3", "-accel", "hvf", "-cpu", "host", "-smp", os.environ.get("CPUS", "2"),
             "-m", os.environ.get("MEM", "2048"), "-nographic", "-no-reboot",
             "-drive", "file=%s,if=none,id=d0,format=raw" % data, "-device", "virtio-blk-device,drive=d0",
             "-netdev", "user,id=n0,restrict=on,hostfwd=tcp:%s-:5555" % self.serial, "-device", "virtio-net-device,netdev=n0",
             "-kernel", A64 + "/out/" + os.environ.get("KERNEL", "Image"), "-initrd", W + "/initrd.gz", "-append",
             "console=ttyAMA0 androidboot.hardware=jbrqemu androidboot.console=ttyAMA0 panic=-1 quiet fbcon=map:1 video=vfb:640x480-16 "
             "vfb.videomemorysize=8388608 video=640x480-16 androidboot.zsec=100000 print-fatal-signals=1"],
            stdin=subprocess.DEVNULL, stdout=open(self.log, "w"), stderr=subprocess.STDOUT, preexec_fn=None)
        end = time.time() + 300
        while time.time() < end and self.p.poll() is None:
            time.sleep(3)
            subprocess.run(["adb", "connect", self.serial], capture_output=True, timeout=30)
            if self.adb("shell", "getprop sys.boot_completed", timeout=10).strip() == "1":
                return True
        # where does it hang: thread states of the native processes, kept next to the worker logs
        open("%s/bootfail-%d-%d.txt" % (W, self.i, time.time()), "w").write(self.sh(
            "for p in $(/sbin/busybox pidof wintest surfaceflinger system_server servicemanager jbrlogd); do echo \"== $p $(/sbin/busybox cat /proc/$p/cmdline)\"; "
            "for t in /proc/$p/task/*; do echo \"$t $(/sbin/busybox cat $t/stat | /sbin/busybox cut -c1-40) $(/sbin/busybox cat $t/wchan)\"; done; done", 40))
        return False

    def alive(self):
        return self.p.poll() is None and "Service window: found" in self.adb("shell", "service check window", timeout=30)

    def wait_for(self, pattern, timeout=180, poll=None):   # the only use: wait for the boot
        return self.boot()

    def send(self, cmd, settle=4):
        if cmd == "ls /mnt/corpus":
            return "\n".join(os.listdir(REPO + "/corpus/apks"))
        out = self.sh(cmd, 30)
        time.sleep(min(settle, 1))
        return out

    def run(self, cmd, until, timeout=120):
        m = re.match(r"pm install -r /mnt/corpus/(\S+)$", cmd)
        if not m:
            return self.adb("shell", cmd, timeout=max(timeout, 30))
        apk = REPO + "/corpus/apks/" + m.group(1)
        if only32(apk):
            return "Failure [ABI: no arm64-v8a code in the APK]"
        out = self.adb("install", "-r", apk, timeout=timeout)
        if os.environ.get("CONVERT16") and "Success" in out:   # 16 KB test: rewrite the extracted libraries (page16/)
            p = subprocess.run([sys.executable, "-I", REPO + "/scripts/a64/page16/push-converted.py", self.serial, apk],
                               capture_output=True, text=True, timeout=600)
            print(p.stdout + p.stderr, flush=True)
        return out

    def start_app(self):
        """called before each app: a VM whose system_server died would fail every app that follows"""
        if not self.alive():
            print("VM %d is dead or without a window manager: rebooting it" % self.i, flush=True)
            self.stop(W + "/vm%d-dead-%d.log" % (self.i, time.time()))
            assert self.boot(), "reboot failed"
            self.adb("shell", "input keyevent 82")

    def shot(self, name):
        """screencap fails on the software GL: read the framebuffer (rom/shot.py)"""
        png = W + "/artifacts/shots/" + name + ".png"
        os.makedirs(os.path.dirname(png), exist_ok=True)
        try:
            subprocess.run([sys.executable, REPO + "/scripts/a64/rom/shot.py", png, self.serial.split(":")[1]], timeout=120, capture_output=True)
        except subprocess.TimeoutExpired:
            pass
        return PNG_NONBLACK(png)

    def stop(self, log=None):
        subprocess.run(["adb", "disconnect", self.serial], capture_output=True, timeout=30)
        if self.p and self.p.poll() is None:
            self.p.terminate()
            try:
                self.p.wait(10)
            except subprocess.TimeoutExpired:
                self.p.kill()
        if log and self.p:
            os.replace(self.log, log)


def PNG_NONBLACK(png):
    spec = importlib.util.spec_from_file_location("corpus_run_device", REPO + "/scripts/corpus-run-device.py")
    m = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(m)
    return m.png_nonblack(png)


class Worker(Vm):
    def sh(self, cmd, timeout=10):
        if cmd == "logcat -c":       # corpus-run.py's first command for an app
            self.start_app()
        return Vm.sh(self, cmd, timeout)


def worker(a):
    fake = types.ModuleType("qemu_lib")
    fake.R, fake.Qemu = W, Worker
    sys.modules["qemu_lib"] = fake
    os.environ.setdefault("CORPUS_ADAPTIVE", "1")
    sys.argv = ["corpus-run.py", "--tag", "a64-%s-s%d" % (a.name, a.worker), "--shard", "%d/%d" % (a.worker, a.j)]
    if a.limit:
        sys.argv[1:1] = ["--limit", str((a.limit + a.j - 1) // a.j)]
    if a.only:
        sys.argv += ["--only", a.only]
    os.environ["A64_VM"] = str(a.worker)
    runpy.run_path(REPO + "/scripts/corpus-run.py", run_name="__main__")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("name"); ap.add_argument("-j", type=int, default=4); ap.add_argument("--limit", type=int, default=0)
    ap.add_argument("--only", default=""); ap.add_argument("--worker", type=int, default=-1)
    a = ap.parse_args()
    if a.worker >= 0:
        return worker(a)
    t0 = time.time()
    os.makedirs(W + "/artifacts/logs", exist_ok=True)
    if not os.path.exists(W + "/corpus"):
        os.symlink(REPO + "/corpus", W + "/corpus")   # apks, corpus.json, and the results land in the real corpus/
    open(W + "/artifacts/corpus-fat32.img", "w").close()   # corpus-run.py wants it newer than the APKs; no disk is used here
    os.utime(W + "/artifacts/corpus-fat32.img")
    subprocess.run(["docker", "run", "--rm", "--name", "jbr-a64-corpus-prep" + os.environ.get("VM", ""), "--ulimit", "core=0", "--platform", "linux/amd64",
                    "--mount", "type=volume,src=jbr-a64,dst=/work,readonly" + (",volume-subpath=" + os.environ["A64_SUB"] if os.environ.get("A64_SUB") else ""), "-v", W + ":/o", "-e", "OUT=" + os.environ.get("OUT_DIR", "/work/rom-out"), "jbr-builder", "sh", "-c",
                    "cp ${OUT:-/work/rom-out}/initrd-rom.gz /o/initrd.gz && rm -f /o/data.pristine.img && "
                    "truncate -s 2G /o/data.pristine.img && mke2fs -q -t ext4 -F /o/data.pristine.img"], check=True)
    procs = []
    for i in range(a.j):
        cmd = [sys.executable, "-u", os.path.abspath(__file__), a.name, "-j", str(a.j), "--worker", str(i), "--limit", str(a.limit), "--only", a.only]
        procs.append(subprocess.Popen(cmd, stdout=open(W + "/worker%d.log" % i, "w"), stderr=subprocess.STDOUT))
        time.sleep(10)
    for p in procs:
        p.wait()
    out = []
    for i in range(a.j):
        f = "%s/corpus/run-a64-%s-s%d.json" % (REPO, a.name, i)
        if os.path.exists(f):
            out += json.load(open(f))
            os.remove(f)
        else:
            print("shard", i, "missing")
    json.dump(out, open("%s/corpus/run-a64-%s.json" % (REPO, a.name), "w"), indent=1)
    ok = lambda x: x.get("install") == "OK" and x.get("launch") == "ok" and not x.get("fatal") and x.get("foreground")
    print("corpus/run-a64-%s.json: %d apps, %d clean, %d abi, %d s" % (a.name, len(out), sum(map(ok, out)),
                                                                   sum(x.get("install") == "ABI" for x in out), time.time() - t0))


if __name__ == "__main__":
    main()
