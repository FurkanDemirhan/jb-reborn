#!/bin/sh
# jbr [AC216]: before/after performance numbers of the phone. Needs root adb, an unlocked screen (no PIN), < 8 minutes.
#   measure.sh SERIAL TAG        -> results/TAG.txt next to this script, one "name value unit" per line
#   measure.sh compare TAG1 TAG2
# env: REBOOT=1 reboot first (fresh boot numbers, about 3 minutes more); ROUNDS=5; CORPUS="pkg pkg pkg"
# Silent: touch and lock sounds are off during the run and put back afterwards. The test app is uninstalled at the end.
HERE=$(cd "$(dirname "$0")" && pwd)
export HERE
exec python3 -I - "$@" <<'PYEOF'
import os, re, subprocess, sys, time

HERE = os.environ['HERE']
ADB = os.environ.get('ADB', 'adb')
RESULTS = os.path.join(HERE, 'results')
EMPTY_APK = os.path.normpath(os.path.join(HERE, 'empty/empty.apk'))
EMPTY = 'com.jbr.perf.empty'
BUILTIN = [('settings', 'com.android.settings/.Settings'),
           ('contacts', 'com.android.contacts/.activities.PeopleActivity'),
           ('calculator', 'com.android.calculator2/.Calculator'),
           ('clock', 'com.android.deskclock/.DeskClock'),
           ('gallery', 'com.android.gallery3d/.app.Gallery'),
           ('calendar', 'com.android.calendar/.AllInOneActivity')]
QUIET_CORPUS = ['org.fdroid.fdroid', 'com.aurora.store', 'com.openai.chatgpt',
                'org.thoughtcrime.securesms', 'org.telegram.messenger']
SOUND_KEYS = ['sound_effects_enabled', 'lockscreen_sounds_enabled']
BUDGET_STARTS_UNTIL = 420   # s since the start (without reboot); later rounds are dropped, not the run

def median(v):
    s = sorted(v); n = len(s)
    return s[n // 2] if n % 2 else (s[n // 2 - 1] + s[n // 2]) / 2.0

def mad(v):
    m = median(v)
    return 1.4826 * median([abs(x - m) for x in v])

# ---------- parsers ----------
def parse_smaps_dump(text):
    """'@@ /proc/N' + cmdline line + smaps, per process -> {cmdline: (pss_kb, private_dirty_kb)}, total pss"""
    procs, total = {}, 0
    for block in text.split('@@ /proc/')[1:]:
        lines = block.split('\n')
        name = lines[1].split('\0')[0].strip() if len(lines) > 1 else ''
        pss = sum(int(x) for x in re.findall(r'(?m)^Pss:\s+(\d+)', block))
        dirty = sum(int(x) for x in re.findall(r'(?m)^Private_Dirty:\s+(\d+)', block))
        total += pss
        if name and pss:
            old = procs.get(name, (0, 0))
            procs[name] = (old[0] + pss, old[1] + dirty)
    return procs, total

def parse_boot(events):
    marks = {}
    for name, ms in re.findall(r'boot_progress_(\w+)\s*\(\s*\d+\): (\d+)', events):
        marks.setdefault(name, int(ms))
    return marks

def parse_snapshot(text):
    """/proc/stat, wakeup_sources (or wakelocks) and /proc/N/stat of one moment"""
    r = {'procs': {}, 'wake': {}}
    m = re.search(r'(?m)^cpu\s+(.+)$', text)
    f = [int(x) for x in m.group(1).split()[:7]]
    r['total'] = sum(f); r['idle'] = f[3] + f[4]
    r['ctxt'] = int(re.search(r'(?m)^ctxt (\d+)', text).group(1))
    r['intr'] = int(re.search(r'(?m)^intr (\d+)', text).group(1))
    part = None
    for line in text.split('\n'):
        w = line.split()
        if line.startswith('name') and 'active_count' in line: part = 'ws'; continue
        if line.startswith('name') and 'expire_count' in line: part = 'wl'; continue
        if line.startswith('@@P'): part = 'p'; continue
        if part in ('ws', 'wl') and len(w) >= 6 and w[1].isdigit():
            r['wake'][w[0].strip('"')] = int(w[1])
        elif part == 'p':
            s = re.match(r'(\d+) \((.*)\) \S (.*)', line)
            if s:
                v = s.group(3).split()
                r['procs'][s.group(1)] = (s.group(2), int(v[10]) + int(v[11]))
    return r

def parse_latency(text):
    """SurfaceFlinger --latency: refresh period, then 'app vsync set' ns per frame -> (period_ms, frame intervals in ms)"""
    lines = [l.split() for l in text.split('\n') if l.strip()]
    period = next((int(l[0]) / 1e6 for l in lines if len(l) == 1 and l[0].isdigit()), 16.7)
    t = [int(l[1]) for l in lines if len(l) == 3 and l[1].isdigit() and 0 < int(l[1]) < 9 * 10 ** 18]
    d = [(b - a) / 1e6 for a, b in zip(t, t[1:]) if 0 < b - a < 250 * 10 ** 6]   # longer = the screen was at rest
    return period or 16.7, d

def parse_start(text):
    m = re.search(r'TotalTime: (\d+)', text)
    if not m or 'Status: timeout' in text or int(m.group(1)) == 0: return None
    return int(m.group(1))

# ---------- device ----------
class Phone:
    def __init__(self, serial):
        self.serial = serial
    def adb(self, args, timeout=60):
        p = subprocess.run([ADB, '-s', self.serial] + args, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                           timeout=timeout, errors='replace')
        return p.stdout.replace('\r', '')
    def sh(self, cmd, timeout=60):
        return self.adb(['shell', cmd], timeout)
    def root(self):
        if 'uid=0' in self.sh('id'): return
        self.adb(['root']); time.sleep(3); self.adb(['wait-for-device'])
        if 'uid=0' not in self.sh('id'): sys.exit('adb is not root')
    def awake(self):
        """screen on and past the keyguard; SHIFT only restarts the screen timeout"""
        if not re.search(r'mWakefulness=Awake|mScreenOn=true|Display Power: state=ON', self.sh('dumpsys power')):
            self.sh('input keyevent 26; sleep 1; input keyevent 82; sleep 1')
        else:
            self.sh('input keyevent 59')

class Out:
    def __init__(self, tag):
        os.makedirs(RESULTS, exist_ok=True)
        self.f = open(os.path.join(RESULTS, tag + '.txt'), 'w')
    def put(self, name, value, unit, raw=None):
        line = '%s %s %s' % (name, ('%.1f' % value) if isinstance(value, float) else value, unit)
        if raw: line += ' raw=' + ','.join('%g' % round(x, 1) for x in raw)
        print(line); sys.stdout.flush()
        self.f.write(line + '\n'); self.f.flush()

def boot_and_memory(ph, out):
    up = float(ph.sh('cat /proc/uptime').split()[0])
    out.put('info.uptime', up, 's')
    marks = parse_boot(ph.sh('logcat -b events -d'))
    for name in ['start', 'preload_start', 'preload_end', 'system_run', 'pms_ready', 'ams_ready', 'enable_screen']:
        out.put('boot.' + name, marks.get(name, 'NA'), 'ms')
    m = re.search(r'\[\s*([\d.]+)\] Freeing init memory', ph.sh('dmesg'))
    out.put('boot.kernel', int(float(m.group(1)) * 1000) if m else 'NA', 'ms')
    info = {k: int(v) for k, v in re.findall(r'(\w+):\s+(\d+) kB', ph.sh('cat /proc/meminfo'))}
    out.put('mem.free', info['MemFree'], 'kB')
    out.put('mem.available', info['MemFree'] + info.get('Buffers', 0) + info.get('Cached', 0), 'kB')
    out.put('mem.anon', info.get('AnonPages', 0), 'kB')
    out.put('mem.swap_used', info.get('SwapTotal', 0) - info.get('SwapFree', 0), 'kB')
    ph.awake(); ph.sh('input keyevent 82; sleep 1; input keyevent 3; sleep 3')
    procs, total = parse_smaps_dump(ph.sh('for p in /proc/[0-9]*; do echo "@@ $p"; cat $p/cmdline 2>/dev/null; echo; '
                                          'cat $p/smaps 2>/dev/null; done', 90))
    out.put('pss.total', total, 'kB')
    for key, name in [('zygote', 'zygote'), ('system_server', 'system_server'),
                      ('systemui', 'com.android.systemui'), ('launcher', 'com.android.launcher')]:
        pss, dirty = procs.get(name, ('NA', 'NA'))
        out.put('pss.' + key, pss, 'kB'); out.put('dirty.' + key, dirty, 'kB')

def idle(ph, out):
    snap = ('cat /proc/stat; cat /sys/kernel/debug/wakeup_sources 2>/dev/null || cat /proc/wakelocks; '
            'echo "@@P"; for p in /proc/[0-9]*; do cat $p/stat 2>/dev/null; done')
    ph.awake()
    # one shell call: no adb traffic while measuring
    text = ph.sh('input keyevent 26; sleep 10; echo @@A; %s; sleep 60; echo @@B; %s' % (snap, snap), 150)
    ph.awake()
    a, b = [parse_snapshot(x) for x in text.split('@@A', 1)[1].split('@@B', 1)]
    total = max(1, b['total'] - a['total'])
    out.put('idle.cpu_busy', 100.0 * (total - (b['idle'] - a['idle'])) / total, '%')
    out.put('idle.ctxt', (b['ctxt'] - a['ctxt']) / 60.0, '/s')
    out.put('idle.irq', (b['intr'] - a['intr']) / 60.0, '/s')
    wake = {k: v - a['wake'].get(k, 0) for k, v in b['wake'].items()}
    out.put('idle.wakeups', sum(wake.values()), '/min')
    for name, n in sorted(wake.items(), key=lambda x: -x[1])[:5]:
        if n: out.put('info.wake.' + name.replace(' ', '_'), n, '/min')
    cpu = [(t - a['procs'].get(pid, (n, 0))[1], n) for pid, (n, t) in b['procs'].items()]
    for ticks, name in sorted(cpu, reverse=True)[:6]:
        if ticks: out.put('info.idlecpu.' + name.replace(' ', '_'), ticks * 10, 'ms/min')

def scroll_window(ph, out, key, package, swipes):
    layers = [l for l in ph.sh('dumpsys SurfaceFlinger --list').split('\n') if l.startswith(package + '/')]
    if not layers:
        out.put('scroll.%s.frame_median' % key, 'NA', 'ms'); return
    q = "'%s'" % layers[0].strip()
    all_d, medians, period = [], [], 16.7
    for s in swipes:
        ph.awake()
        period, d = parse_latency(ph.sh('dumpsys SurfaceFlinger --latency-clear %s >/dev/null; input swipe %s; sleep 1.5; '
                                        'dumpsys SurfaceFlinger --latency %s' % (q, s, q)))
        all_d += d
        if len(d) >= 5: medians.append(median(d))
    if len(all_d) < 10:
        out.put('scroll.%s.frame_median' % key, 'NA', 'ms'); return
    all_d.sort()
    out.put('scroll.%s.frames' % key, len(all_d), 'n')
    out.put('scroll.%s.frame_median' % key, median(all_d), 'ms', medians)
    out.put('scroll.%s.frame_mean' % key, sum(all_d) / len(all_d), 'ms')
    out.put('scroll.%s.frame_p90' % key, all_d[int(len(all_d) * 0.9)], 'ms')
    out.put('scroll.%s.janky' % key, 100.0 * sum(1 for x in all_d if x > 1.5 * period) / len(all_d), '%')

def scroll(ph, out):
    m = re.search(r'init=(\d+)x(\d+)', ph.sh('dumpsys window displays'))
    w, h = (int(m.group(1)), int(m.group(2))) if m else (480, 800)
    ph.awake()
    ph.sh('am force-stop com.android.settings; am start -W -n com.android.settings/.Settings; sleep 2', 90)
    up = '%d %d %d %d' % (w // 2, h * 8 // 10, w // 2, h * 3 // 10)
    down = '%d %d %d %d' % (w // 2, h * 3 // 10, w // 2, h * 8 // 10)
    scroll_window(ph, out, 'settings', 'com.android.settings', [up, down] * 3)
    ph.awake(); ph.sh('input keyevent 3; sleep 2')
    xml = ph.sh('uiautomator dump /data/local/tmp/jbr_perf_ui.xml >/dev/null 2>&1; cat /data/local/tmp/jbr_perf_ui.xml; '
                'rm /data/local/tmp/jbr_perf_ui.xml')
    m = re.search(r'content-desc="Apps"[^>]*?bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', xml)
    x, y = ((int(m.group(1)) + int(m.group(3))) // 2, (int(m.group(2)) + int(m.group(4))) // 2) if m else (w // 2, h - h // 16)
    ph.sh('input tap %d %d; sleep 2' % (x, y))
    left = '%d %d %d %d' % (w * 9 // 10, h // 2, w // 10, h // 2)
    right = '%d %d %d %d' % (w // 10, h // 2, w * 9 // 10, h // 2)
    scroll_window(ph, out, 'drawer', 'com.android.launcher', [left, right] * 3)
    ph.sh('input keyevent 3')

def starts(ph, out, apps, rounds, deadline):
    cold = {k: [] for k, _ in apps}; warm = {k: [] for k, _ in apps}
    done = 0
    for r in range(rounds):
        if r >= 3 and time.time() > deadline: break
        for key, target in apps:
            ph.awake()
            pkg = target.split('/')[0]
            how = '-n %s' % target if '/' in target else '-a android.intent.action.MAIN -c android.intent.category.LAUNCHER %s' % target
            text = ph.sh('am force-stop %s; sync; echo 3 > /proc/sys/vm/drop_caches; sleep 1; am start -W %s; sleep 1; '
                         'input keyevent 4; sleep 1; echo @@W; am start -W %s; sleep 0.5' % (pkg, how, how), 90)
            parts = text.split('@@W')
            for store, part in zip((cold, warm), parts):
                t = parse_start(part)
                if t is not None: store[key].append(t)
            ph.sh('am force-stop %s' % pkg)
        done += 1
    out.put('info.start_rounds', done, 'n')
    for key, _ in apps:
        for kind, store in (('cold', cold), ('warm', warm)):
            v = store[key]
            out.put('start.%s.%s' % (kind, key), median(v) if v else 'NA', 'ms', v)

def empty_pss(ph, out):
    ph.awake()
    ph.sh('am start -W -n %s/.Main; sleep 4' % EMPTY)
    procs, _ = parse_smaps_dump(ph.sh('for p in /proc/[0-9]*; do echo "@@ $p"; cat $p/cmdline 2>/dev/null; echo; '
                                      'cat $p/smaps 2>/dev/null; done', 90))
    pss, dirty = procs.get(EMPTY, ('NA', 'NA'))
    out.put('pss.empty_app', pss, 'kB'); out.put('dirty.empty_app', dirty, 'kB')

def run(serial, tag):
    ph = Phone(serial)
    if not re.match(r'[\w.-]+$', tag): sys.exit('TAG: letters, digits, . _ - only')
    ph.adb(['wait-for-device'])
    ph.root()
    if os.environ.get('REBOOT') == '1':
        ph.adb(['reboot']); time.sleep(20); ph.adb(['wait-for-device'], 300)
        for _ in range(150):
            if ph.sh('getprop sys.boot_completed').strip() == '1': break
            time.sleep(2)
        time.sleep(90); ph.root()
    begin = time.time()
    out = Out(tag)
    out.put('info.build', ph.sh('getprop ro.build.date.utc').strip() or 'NA', 'utc')
    saved = {}
    installed = False
    try:
        for k in SOUND_KEYS:
            v = ph.sh('settings get system %s' % k).strip()
            if v.isdigit() and v != '0':
                saved[k] = v
                ph.sh('settings put system %s 0' % k)
        boot_and_memory(ph, out)
        idle(ph, out)
        scroll(ph, out)
        apps = list(BUILTIN)
        installed = 'Success' in ph.adb(['install', '-r', EMPTY_APK], 120)
        if installed: apps.append(('empty_app', EMPTY + '/.Main'))
        have = re.findall(r'(?m)^package:(\S+)$', ph.sh('pm list packages'))
        want = os.environ.get('CORPUS', '').split() or QUIET_CORPUS
        apps += [(p, p) for p in want if p in have][:3]
        starts(ph, out, apps, int(os.environ.get('ROUNDS', '5')), begin + BUDGET_STARTS_UNTIL)
        if installed: empty_pss(ph, out)
    finally:
        for k, v in saved.items(): ph.sh('settings put system %s %s' % (k, v))
        if installed:
            ph.adb(['uninstall', EMPTY], 120)
            ph.sh('rm /data/dalvik-cache/profiles/%s /data/dalvik-cache/profiles/%s.cnt 2>/dev/null' % (EMPTY, EMPTY))
        ph.sh('input keyevent 3')
        out.put('info.duration', int(time.time() - begin), 's')

# ---------- compare ----------
HIGHER_IS_BETTER = ('mem.free', 'mem.available', 'scroll.settings.frames', 'scroll.drawer.frames')

def load(tag):
    r = {}
    for line in open(os.path.join(RESULTS, tag + '.txt')):
        w = line.split()
        if len(w) < 3 or w[1] == 'NA' or w[0].startswith('info.'): continue
        raw = [float(x) for x in w[3][4:].split(',')] if len(w) > 3 else []
        r[w[0]] = (float(w[1]), w[2], raw)
    return r

def verdict(name, a, b, raw_a, raw_b):
    """a change counts when it exceeds twice the spread of the repeated values and 3 % of the old value"""
    spread = max([mad(v) for v in (raw_a, raw_b) if len(v) >= 3] or [None], key=lambda x: x or 0)
    limit = max(2 * (spread or 0), 0.03 * abs(a))
    if abs(b - a) <= limit: return spread, 'same'
    better = (b > a) == (name in HIGHER_IS_BETTER)
    return spread, 'better' if better else 'worse'

def compare(t1, t2):
    a, b = load(t1), load(t2)
    print('%-34s %10s %10s %8s %8s  %s' % ('metric', t1[:10], t2[:10], 'delta%', 'noise', 'verdict'))
    for name in a:
        if name not in b: continue
        x, y = a[name][0], b[name][0]
        spread, word = verdict(name, x, y, a[name][2], b[name][2])
        print('%-34s %10g %10g %8s %8s  %s' % (name, x, y, '%+.1f' % (100.0 * (y - x) / x) if x else '-',
              '-' if spread is None else '%.1f' % spread, word))

args = sys.argv[1:]
if len(args) == 3 and args[0] == 'compare': compare(args[1], args[2])
elif len(args) == 2: run(args[0], args[1])
else: sys.exit('usage: measure.sh SERIAL TAG | measure.sh compare TAG1 TAG2')
PYEOF
