#!/usr/bin/env python3
"""Boot the QEMU harness headless, run serial shell commands, take framebuffer screenshots.
usage: scripts/qemu-session.py [--wait 90] [--cmd 'getprop sys.boot_completed' ...] [--shot name.png ...] [--log out.log] [--input 'tap x y']
Screenshots land in artifacts/shots/ (PPM from the QEMU monitor, converted to PNG with macOS sips)."""
import argparse, os, socket, subprocess, sys, time, threading
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
ap = argparse.ArgumentParser()
ap.add_argument("--wait", type=int, default=90, help="seconds to let Android boot before commands")
ap.add_argument("--cmd", action="append", default=[], help="shell command on the serial console (repeatable)")
ap.add_argument("--shot", action="append", default=[], help="screenshot file name (repeatable, taken after the commands)")
ap.add_argument("--log", default=os.path.join(R, "artifacts/logs/session.log"))
ap.add_argument("--settle", type=int, default=6, help="seconds to wait after each command")
a = ap.parse_args()
port = 5600 + os.getpid() % 300
env = dict(os.environ, QEMU_EXTRA="-vnc none -monitor tcp:127.0.0.1:%d,server,nowait " % port + os.environ.get("QEMU_EXTRA", ""))
# QEMU_RUN=scripts/qemu64-run boots QEMU_IMAGES on the arm64 kernel instead (no screenshots there)
run = [env["QEMU_RUN"], env["QEMU_IMAGES"]] if env.get("QEMU_RUN") else [os.path.join(R, "scripts/qemu-run"), "headless"]
p = subprocess.Popen(run, env=env, stdin=subprocess.PIPE,
                     stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
out = []
def pump():
    for line in iter(lambda: p.stdout.read1(4096), b""): out.append(line)
threading.Thread(target=pump, daemon=True).start()
def send(s): p.stdin.write((s + "\r").encode()); p.stdin.flush()
def monitor(cmd):
    for _ in range(20):
        try:
            c = socket.create_connection(("127.0.0.1", port), timeout=5); break
        except OSError: time.sleep(1)
    c.recv(4096); c.sendall((cmd + "\n").encode()); time.sleep(2); c.close()
try:
    time.sleep(a.wait)
    for c in a.cmd:
        send(c); time.sleep(a.settle)
    for s in a.shot:
        ppm = os.path.join(R, "artifacts/shots", s.rsplit(".", 1)[0] + ".ppm")
        monitor("screendump " + ppm)
        subprocess.run(["sips", "-s", "format", "png", ppm, "--out", os.path.join(R, "artifacts/shots", s)], capture_output=True)
        os.remove(ppm); print("shot:", os.path.join(R, "artifacts/shots", s))
finally:
    p.terminate()
    time.sleep(1)
    open(a.log, "wb").write(b"".join(out).replace(b"\r", b""))
    print("log:", a.log)
