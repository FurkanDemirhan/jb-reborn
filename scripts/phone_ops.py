#!/usr/bin/env python3
"""phone_ops: a SAFE, allow-listed action executor for the phone (adb). Used by `scripts/subagent device` (the model proposes ONE action per turn,
this module decides whether it is allowed and runs it) and usable by hand:  scripts/phone_ops.py launch com.example.app
There is deliberately NO generic shell, no flashing, no reboot, no su, no file writes outside /sdcard/jbr-*, no uninstall of anything this session did not install.
Actions: devices | info | launch PKG | stop PKG | install APK | uninstall PKG | foreground | ui | tap X Y | tap_text TEXT | swipe X1 Y1 X2 Y2 [MS]
         key NAME | type TEXT | wait SEC | logcat [LINES] [LEVEL] [PKG] | logcat_clear | screenshot | prop NAME | meminfo PKG | pids PKG | ps_apps | home | back"""
import json, os, re, subprocess, sys, time, xml.etree.ElementTree as ET

R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SHOTS = os.path.join(R, "artifacts/shots")
APK_DIRS = [os.path.join(R, "corpus/apks"), os.path.join(R, "corpus/staging"), os.path.join(R, "artifacts/apps")]
KEYS = {"HOME": 3, "BACK": 4, "MENU": 82, "ENTER": 66, "TAB": 61, "DPAD_UP": 19, "DPAD_DOWN": 20, "DPAD_LEFT": 21, "DPAD_RIGHT": 22, "DPAD_CENTER": 23,
        "PAGE_UP": 92, "PAGE_DOWN": 93, "DEL": 67, "SEARCH": 84, "APP_SWITCH": 187, "ESCAPE": 111}
PROP_OK = re.compile(r"^(ro\.build\.[a-z._]+|ro\.jbr\.[A-Za-z0-9._]+|persist\.jbr\.[A-Za-z0-9._]+|ro\.product\.[a-z._]+|sys\.boot_completed|ro\.sf\.lcd_density|ro\.kernel\.[a-z._]+|dalvik\.vm\.[A-Za-z0-9._]+|debug\.jbr\.[A-Za-z0-9._]+|ro\.config\.[a-z._]+)$")
PKG_RE = re.compile(r"^[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z0-9_]+)+$")
PROTECTED = re.compile(r"^(android|com\.android\.(systemui|settings|phone|launcher|inputmethod\.latin|server\.telecom|providers\..*)|com\.sec\..*|com\.samsung\..*|com\.jbr\..*)$")
SCRUB = [(re.compile(r"\b[A-Za-z0-9._%+\-]+@[A-Za-z0-9.\-]+\.[A-Za-z]{2,}\b"), "<email>"), (re.compile(r"\b4790[0-9a-f]{12}\b"), "<serial>"),
         (re.compile(r"\b[0-9a-f]{2}(:[0-9a-f]{2}){5}\b", re.I), "<mac>"), (re.compile(r"(?i)\b(imei|meid)\b[^0-9\n]{0,12}\d{14,17}"), "<imei>"),
         (re.compile(r"(?i)(password|token|authorization|bearer)([\s:=]+)[^\s\"']{6,}"), r"\1\2<redacted>")]
def scrub(t):
    for rx, rep in SCRUB: t = rx.sub(rep, t)
    return t

class Phone:
    def __init__(self, serial=None, allow_pkgs=()):
        self.serial = serial or self._only_device()
        self.installed = set(); self.allow = set(allow_pkgs)      # packages this session may stop/uninstall
        self.nodes = []; self.screen = (480, 800); self.last_t = 0.0
        self.shot_dir = os.path.join(SHOTS, "phone-session-" + time.strftime("%Y%m%d-%H%M%S")); self.shot_n = 0
    def _only_device(self):
        out = subprocess.run(["adb", "devices"], capture_output=True, text=True).stdout.split("\n")[1:]
        devs = [l.split()[0] for l in out if l.strip().endswith("device")]
        if len(devs) != 1: raise SystemExit("need exactly one adb device in 'device' state, found %d" % len(devs))
        return devs[0]
    def adb(self, *args, timeout=60, raw=False):
        try:
            p = subprocess.run(["adb", "-s", self.serial] + list(args), capture_output=True, timeout=timeout)
            return p.stdout if raw else (p.stdout + p.stderr).decode("utf-8", "replace")
        except subprocess.TimeoutExpired: return b"" if raw else "TIMEOUT"
    def sh(self, cmd, timeout=60): return self.adb("shell", cmd, timeout=timeout)
    def _pace(self):
        d = time.time() - self.last_t
        if d < 0.4: time.sleep(0.4 - d)
        self.last_t = time.time()
    def ok_pkg(self, pkg, system_ok=False):
        if not isinstance(pkg, str) or not PKG_RE.match(pkg): raise ValueError("bad package name")
        if PROTECTED.match(pkg) and not system_ok: raise PermissionError("protected system package")
        return pkg
    def third_party(self):
        return {l.split(":", 1)[1].strip() for l in self.sh("pm list packages -3").split("\n") if l.startswith("package:")}

    # ---- actions: each returns a short text observation ----
    def a_devices(self): return subprocess.run(["adb", "devices"], capture_output=True, text=True).stdout.replace(self.serial, "<serial>")
    def a_info(self):
        return "\n".join("%s=%s" % (k, self.sh("getprop " + k).strip()) for k in ("ro.build.fingerprint", "ro.jbr.compat.maxminsdk", "sys.boot_completed", "ro.sf.lcd_density", "ro.build.version.sdk")) + "\nuptime: " + self.sh("cat /proc/uptime").strip()
    def a_launch(self, pkg):
        self.ok_pkg(pkg, system_ok=False)
        if pkg not in self.installed | self.allow | self.third_party(): raise PermissionError("not a third-party package of this session")
        out = self.sh("monkey -p %s -c android.intent.category.LAUNCHER 1" % pkg, timeout=45)
        return "monkey: " + ("injected" if "Events injected: 1" in out else out[-300:])
    def a_stop(self, pkg):
        self.ok_pkg(pkg)
        if pkg not in self.installed | self.allow | self.third_party(): raise PermissionError("not a third-party package of this session")
        return self.sh("am force-stop " + pkg).strip() or "stopped"
    def a_install(self, apk):
        p = os.path.realpath(os.path.join(R, apk) if not os.path.isabs(apk) else apk)
        if not any(p.startswith(os.path.realpath(d) + os.sep) for d in APK_DIRS) or not p.endswith(".apk") or not os.path.isfile(p): raise PermissionError("apk must be an existing .apk under corpus/apks, corpus/staging or artifacts/apps")
        out = self.adb("install", "-r", p, timeout=300); m = re.search(r"Success|Failure[^\n]*", out)
        pk = re.findall(r"package:\s*(\S+)", subprocess.run(["aapt", "dump", "badging", p], capture_output=True, text=True).stdout) if False else []
        return (m.group(0) if m else out[-300:]) + ("  (installed this session: use `pids`/`launch` with its package name)")
    def a_uninstall(self, pkg):
        self.ok_pkg(pkg)
        if pkg not in self.installed: raise PermissionError("only packages installed by this session can be uninstalled (use `install` first; the runner records the package)")
        return self.adb("uninstall", pkg, timeout=120).strip()
    def a_foreground(self):
        out = self.sh("dumpsys window windows | grep -E 'mCurrentFocus|mFocusedApp'")
        return scrub(out.strip()[:600]) or "unknown"
    def a_ui(self):
        self._pace(); self.sh("rm -f /sdcard/jbr-ui.xml"); self.sh("uiautomator dump /sdcard/jbr-ui.xml", timeout=40)
        xml = self.adb("shell", "cat /sdcard/jbr-ui.xml", timeout=30)
        if "<hierarchy" not in xml: return "uiautomator dump failed: " + xml[:200]
        try: root = ET.fromstring(xml[xml.index("<hierarchy"):].strip())
        except ET.ParseError as e: return "dump not parseable: %s" % e
        self.nodes = []; lines = []
        for n in root.iter("node"):
            a = n.attrib; m = re.match(r"\[(\d+),(\d+)\]\[(\d+),(\d+)\]", a.get("bounds", ""))
            if not m: continue
            x1, y1, x2, y2 = map(int, m.groups()); self.screen = (max(self.screen[0], x2), max(self.screen[1], y2))
            txt, desc, rid = a.get("text", ""), a.get("content-desc", ""), a.get("resource-id", "")
            if not (txt or desc or rid) and a.get("clickable") != "true": continue
            node = {"i": len(self.nodes), "cls": a.get("class", "").rsplit(".", 1)[-1], "text": scrub(txt)[:60], "desc": scrub(desc)[:60], "id": rid.split("/")[-1] if rid else "",
                    "cx": (x1 + x2) // 2, "cy": (y1 + y2) // 2, "click": a.get("clickable") == "true", "pw": a.get("password") == "true", "checked": a.get("checked") == "true", "enabled": a.get("enabled") != "false", "focused": a.get("focused") == "true", "pkg": a.get("package", "")}
            self.nodes.append(node)
            lines.append("[%d] %s %s%s%s @%d,%d%s%s%s" % (node["i"], node["cls"], '"%s" ' % node["text"] if node["text"] else "", "desc=%s " % node["desc"] if node["desc"] else "", "#%s" % node["id"] if node["id"] else "",
                         node["cx"], node["cy"], " CLICK" if node["click"] else "", " PASSWORD" if node["pw"] else "", " checked" if node["checked"] else ""))
        pk = self.nodes[0]["pkg"] if self.nodes else "?"
        return "screen %dx%d, package %s, %d elements\n%s" % (self.screen[0], self.screen[1], pk, len(lines), "\n".join(lines[:90]))
    def _inside(self, x, y):
        if not (isinstance(x, int) and isinstance(y, int) and 0 <= x <= self.screen[0] and 0 <= y <= self.screen[1]): raise ValueError("coordinates outside the screen %s" % (self.screen,))
    def a_tap(self, x, y):
        self._inside(x, y); self._pace(); self.sh("input tap %d %d" % (x, y)); return "tapped %d,%d" % (x, y)
    def a_tap_text(self, text):
        cand = [n for n in self.nodes if text.lower() in (n["text"] + " " + n["desc"] + " " + n["id"]).lower() and n["enabled"]]
        if not cand: return "no element matching %r in the last `ui` dump (run `ui` again)" % text
        cand.sort(key=lambda n: (not n["click"], n["i"])); n = cand[0]
        self._pace(); self.sh("input tap %d %d" % (n["cx"], n["cy"])); return "tapped [%d] %s at %d,%d" % (n["i"], n["text"] or n["desc"] or n["id"], n["cx"], n["cy"])
    def a_swipe(self, x1, y1, x2, y2, ms=300):
        for x, y in ((x1, y1), (x2, y2)): self._inside(x, y)
        self._pace(); self.sh("input swipe %d %d %d %d %d" % (x1, y1, x2, y2, max(50, min(int(ms), 2000)))); return "swiped"
    def a_key(self, name):
        if name not in KEYS: raise ValueError("key not allowed; allowed: " + ",".join(KEYS))
        self._pace(); self.sh("input keyevent %d" % KEYS[name]); return "key " + name
    def a_home(self): return self.a_key("HOME")
    def a_back(self): return self.a_key("BACK")
    def a_type(self, text):
        if any(n["pw"] and n["focused"] for n in self.nodes): raise PermissionError("a password field has focus: typing is refused")
        if not re.fullmatch(r"[A-Za-z0-9 .,:/_@+\-]{1,80}", text): raise ValueError("text must be 1-80 chars of [A-Za-z0-9 .,:/_@+-]")
        if re.search(r"(?i)pass|secret|token", text): raise PermissionError("looks like a credential: refused")
        self._pace(); self.sh("input text '%s'" % text.replace(" ", "%s")); return "typed %d chars" % len(text)
    def a_wait(self, sec): time.sleep(max(0, min(float(sec), 60))); return "waited %ss" % sec
    def a_logcat_clear(self): self.adb("logcat", "-c"); return "logcat cleared"
    def a_logcat(self, lines=150, level="W", pkg=None):
        if level not in ("V", "D", "I", "W", "E"): raise ValueError("level")
        if pkg: self.ok_pkg(pkg, system_ok=True)
        raw = self.adb("logcat", "-d", "-v", "time", "*:" + level, timeout=60).split("\n")
        if pkg:
            pids = set(self.a_pids(pkg).split()) if True else set()
            raw = [l for l in raw if any("(%s)" % p in l or "( %s)" % p in l or "(%5s)" % p in l for p in pids) or pkg in l or "FATAL" in l or "DEBUG" in l]
        important = [l for l in raw if re.search(r"FATAL EXCEPTION|AndroidRuntime|Fatal signal|DEBUG   |ANR in|Force finishing|has died|Caused by|signal \d+ \(", l)]
        tail = raw[-int(max(10, min(int(lines), 400))):]
        seen, out = set(), []
        for l in important[-60:] + tail:
            if l not in seen: seen.add(l); out.append(l)
        return scrub("\n".join(out))[-9000:] or "(no log lines)"
    def a_screenshot(self):
        os.makedirs(self.shot_dir, exist_ok=True); self.shot_n += 1; p = os.path.join(self.shot_dir, "%02d.png" % self.shot_n)
        self.sh("screencap -p /sdcard/jbr-shot.png", timeout=40)          # exec-out screencap returns nothing on this build
        self.adb("pull", "/sdcard/jbr-shot.png", p, timeout=40); self.sh("rm -f /sdcard/jbr-shot.png")
        if not os.path.exists(p) or os.path.getsize(p) < 1000: return "screencap produced no image"
        return "saved %s (%d bytes)" % (os.path.relpath(p, R), os.path.getsize(p))
    def a_prop(self, name):
        if not PROP_OK.match(name): raise PermissionError("property not on the read allow-list")
        return self.sh("getprop " + name).strip()
    def a_pids(self, pkg):
        self.ok_pkg(pkg, system_ok=True); return " ".join(l.split()[1] for l in self.sh("ps").split("\n") if l.strip().endswith(pkg) and len(l.split()) > 1)
    def a_meminfo(self, pkg):
        self.ok_pkg(pkg, system_ok=True); o = self.sh("dumpsys meminfo " + pkg, timeout=40)
        return "\n".join(l for l in o.split("\n") if re.search(r"TOTAL|Native Heap|Dalvik Heap|Pss|Objects|Views|Activities", l))[:1500] or o[:300]
    def a_ps_apps(self): return "\n".join(l for l in self.sh("ps").split("\n") if re.search(r"\.[a-z]", l.split()[-1] if l.split() else "") and "com.android" not in l)[:3000]

    def run(self, action, args=None):
        args = args or {}
        fn = getattr(self, "a_" + str(action), None)
        if fn is None or action.startswith("_"): return "REFUSED: unknown action %r" % action
        try:
            if action == "install":
                before = self.third_party(); out = fn(**args); self.installed |= (self.third_party() - before); return out + "  new packages: %s" % sorted(self.third_party() - before)
            return fn(**args)
        except (PermissionError, ValueError, TypeError) as e: return "REFUSED: %s" % e

def main():
    if len(sys.argv) < 2: print(__doc__); return
    ph = Phone(); act = sys.argv[1]; args = sys.argv[2:]
    def conv(v):
        try: return int(v)
        except ValueError: return v
    names = {"launch": ["pkg"], "stop": ["pkg"], "install": ["apk"], "uninstall": ["pkg"], "tap": ["x", "y"], "tap_text": ["text"], "swipe": ["x1", "y1", "x2", "y2", "ms"], "key": ["name"], "type": ["text"], "wait": ["sec"],
             "logcat": ["lines", "level", "pkg"], "prop": ["name"], "meminfo": ["pkg"], "pids": ["pkg"]}.get(act, [])
    if act == "tap_text": args = [" ".join(args)]
    kw = {k: conv(v) for k, v in zip(names, args)}
    if act in ("tap_text",): ph.a_ui()
    print(ph.run(act, kw))

if __name__ == "__main__": main()
