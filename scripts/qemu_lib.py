"""Small driver for the JB-Reborn QEMU harness (boots scripts/qemu-run, talks to the serial shell and the QEMU monitor)."""
import os, re, socket, subprocess, threading, time

R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SHOTS = os.path.join(R, "artifacts/shots")


class Qemu:
    def __init__(self):
        os.makedirs(SHOTS, exist_ok=True)
        self.port = 5600 + os.getpid() % 300
        env = dict(os.environ, QEMU_EXTRA="-vnc none -monitor tcp:127.0.0.1:%d,server,nowait" % self.port)
        # QEMU_RUN=scripts/qemu64-run boots QEMU_IMAGES on the arm64 kernel instead (no screenshots there)
        run = [env["QEMU_RUN"], env["QEMU_IMAGES"]] if env.get("QEMU_RUN") else [os.path.join(R, "scripts/qemu-run"), "headless"]
        self.p = subprocess.Popen(run, env=env,
                                  stdin=subprocess.PIPE, stdout=subprocess.PIPE, stderr=subprocess.STDOUT)
        self.buf = b""
        self.t0 = time.time()
        threading.Thread(target=self._pump, daemon=True).start()

    def _pump(self):
        for chunk in iter(lambda: self.p.stdout.read1(4096), b""):
            self.buf += chunk

    @property
    def text(self):
        return self.buf.decode("utf-8", "replace").replace("\r", "")

    def send(self, cmd, settle=4):
        """Run a shell command on the serial console; return only the new output it produced."""
        mark = len(self.buf)
        self.p.stdin.write((cmd + "\r").encode()); self.p.stdin.flush()
        time.sleep(settle)
        return self.buf[mark:].decode("utf-8", "replace").replace("\r", "")

    def sh(self, cmd, timeout=10):
        """Like send(), but returns as soon as the command has finished (an echo marker comes back) instead of sleeping a fixed time: for pure queries (ps, dumpsys, logcat, df)."""
        self._n = getattr(self, "_n", 0) + 1; tag = "@@%d@@" % self._n; mark = len(self.buf)
        self.p.stdin.write(('%s; echo @@""%d@@\r' % (cmd, self._n)).encode()); self.p.stdin.flush()
        end = time.time() + timeout
        while time.time() < end:
            out = self.buf[mark:].decode("utf-8", "replace").replace("\r", "")
            if "\n" + tag in out: return out
            time.sleep(0.1)
        return self.buf[mark:].decode("utf-8", "replace").replace("\r", "")

    def run(self, cmd, until, timeout=120):
        """Send a command and wait until regex `until` appears in its new output (for slow commands)."""
        mark = len(self.buf)
        self.p.stdin.write((cmd + "\r").encode()); self.p.stdin.flush()
        end = time.time() + timeout
        while time.time() < end:
            out = self.buf[mark:].decode("utf-8", "replace").replace("\r", "")
            if re.search(until, out): return out
            time.sleep(0.25)
        return self.buf[mark:].decode("utf-8", "replace").replace("\r", "")

    def wait_for(self, pattern, timeout=180, poll=None):
        """Wait until `pattern` (regex) appears in the console output, or (if poll=cmd) in that command's output."""
        end = time.time() + timeout
        while time.time() < end:
            out = self.send(poll, 3) if poll else self.text
            if re.search(pattern, out): return True
            if not poll: time.sleep(2)
        return False

    def monitor(self, cmd):
        for _ in range(20):
            try:
                c = socket.create_connection(("127.0.0.1", self.port), timeout=5); break
            except OSError: time.sleep(1)
        c.recv(4096); c.sendall((cmd + "\n").encode()); time.sleep(2); c.close()

    def shot(self, name):
        """Screenshot -> artifacts/shots/<name>.png; returns fraction of non-black pixels."""
        ppm = os.path.join(SHOTS, name + ".ppm"); png = os.path.join(SHOTS, name + ".png")
        self.monitor("screendump " + ppm)
        if not os.path.exists(ppm): return -1.0   # no display (arm64 virt machine)
        data = open(ppm, "rb").read()
        subprocess.run(["sips", "-s", "format", "png", ppm, "--out", png], capture_output=True)
        # P6 header: "P6\nW H\n255\n" then RGB bytes
        m = re.match(rb"P6\s+(\d+)\s+(\d+)\s+255\s", data); px = data[m.end():]
        nonblack = sum(1 for i in range(0, len(px), 3 * 97) if px[i] or px[i + 1] or px[i + 2])
        os.remove(ppm)
        return nonblack / max(1, len(px) // (3 * 97))

    def stop(self, log=None):
        self.p.terminate(); time.sleep(1)
        if log: open(log, "w").write(self.text)
