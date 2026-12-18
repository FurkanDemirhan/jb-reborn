#!/usr/bin/env python3
"""readme-tracker: draw docs/img/api-tracker.svg (shown in README.md) from docs/api-tracker/SUMMARY.md, which scripts/api-tracker.py regenerates.
No dependencies. Refresh everything with scripts/refresh-readme-tracker.sh, then publish (publish/update-github.sh).
usage: scripts/readme-tracker.py [--selftest]"""
import os, re, sys, datetime
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
SUM = os.path.join(R, "docs/api-tracker/SUMMARY.md")
OUT = os.path.join(R, "docs/img/api-tracker.svg")
C = {"real": "#2da44e", "partial": "#bf8700", "stub": "#fb8500", "missing": "#cf222e", "match": "#2da44e", "lenient": "#8250df",
     "tostring": "#6e7781", "differs": "#cf222e", "untested": "#afb8c1", "ran": "#54aeff"}

def rows(text):
    """every table row of SUMMARY.md: name -> dict (members, base, done, partial, stub, missing)"""
    out = {}
    for ln in text.splitlines():
        m = re.match(r"\|\s*([^|]+?)\s*\|\s*(\d+)\s*\|\s*(\d+)\s*\|\s*(\d+)\s*\|\s*(\d+)\s*\|\s*(\d+)\s*\|\s*(\d+)\s*\|", ln)
        if m and m.group(1) not in out:
            n = [int(x) for x in m.groups()[1:]]
            out[m.group(1)] = dict(members=n[0], real=n[1] + n[2], partial=n[3], stub=n[4], missing=n[5])
    return out

def behaviour(text):
    m = re.search(r"Behaviour check[^:]*:\s*(.+)", text)
    return {k: int(v) for k, v in re.findall(r"(\w+) (\d+)", m.group(1))} if m else {}

def bar(x, y, w, h, parts, total):
    s, cx = [], x
    for key, v in parts:
        pw = w * v / total if total else 0
        if pw >= 0.5: s.append('<rect x="%.1f" y="%d" width="%.1f" height="%d" fill="%s"><title>%s: %d</title></rect>' % (cx, y, pw, h, C[key], key, v))
        cx += pw
    return "".join(s)

def build(text):
    t, b = rows(text), behaviour(text)
    W, L, BW = 860, 250, 440
    el, y = [], 70
    el.append('<text x="24" y="34" font-size="20" font-weight="bold">JB-Reborn: how much of Android 10 is there?</text>')
    el.append('<text x="24" y="54" font-size="12" fill="#57606a">measured %s by scripts/api-tracker.py and scripts/api-diff.py; green = real code, orange = placeholder, red = missing</text>' % datetime.date.today().isoformat())
    for name in ("ALL Android 10 public API", "IN SCOPE only", "in scope, used by a corpus app"):
        r = t.get(name)
        if not r: continue
        tot = r["members"] - 0
        el.append('<text x="24" y="%d" font-size="13">%s</text>' % (y + 14, name))
        el.append(bar(L, y, BW, 20, [("real", r["real"]), ("partial", r["partial"]), ("stub", r["stub"]), ("missing", r["missing"])], tot))
        el.append('<text x="%d" y="%d" font-size="13" font-weight="bold">%.1f %% real</text>' % (L + BW + 12, y + 15, 100.0 * (r["real"] + r["partial"]) / tot if tot else 0))
        y += 30
    y += 14
    el.append('<text x="24" y="%d" font-size="15" font-weight="bold">By package (in scope, most placeholders first)</text>' % y)
    y += 14
    pk = [(n, r) for n, r in t.items() if n.startswith(("android.", "java.")) and r["members"] >= 150]
    pk = sorted(pk, key=lambda x: -x[1]["stub"])[:10]
    for n, r in pk:
        el.append('<text x="24" y="%d" font-size="12">%s</text>' % (y + 12, n))
        el.append(bar(L, y, BW, 14, [("real", r["real"]), ("partial", r["partial"]), ("stub", r["stub"]), ("missing", r["missing"])], r["members"]))
        el.append('<text x="%d" y="%d" font-size="11" fill="#57606a">%d members</text>' % (L + BW + 12, y + 11, r["members"]))
        y += 20
    y += 16
    if b:
        el.append('<text x="24" y="%d" font-size="15" font-weight="bold">Behaviour: same call on real Android 10 and on the ROM</text>' % y)
        y += 14
        order = [k for k in ("match", "lenient", "tostring", "differs", "untested", "ran") if k in b]
        tot = sum(b[k] for k in order)
        el.append(bar(24, y, W - 48, 22, [(k, b[k]) for k in order], tot))
        y += 38
        x = 24
        for k in order:
            el.append('<rect x="%d" y="%d" width="11" height="11" fill="%s"/><text x="%d" y="%d" font-size="12">%s %d (%.0f %%)</text>' % (x, y - 10, C[k], x + 16, y, k, b[k], 100.0 * b[k] / tot))
            x += 135
        y += 10
    el.append('<text x="24" y="%d" font-size="11" fill="#57606a">match = identical result; lenient = we accept input Android 10 rejects (on purpose); tostring = only the printed text differs; untested/ran = no usable comparison.</text>' % (y + 16))
    H = y + 34
    return ('<svg xmlns="http://www.w3.org/2000/svg" width="%d" height="%d" viewBox="0 0 %d %d" font-family="Helvetica,Arial,sans-serif" fill="#1f2328">'
            '<rect width="%d" height="%d" rx="10" fill="#ffffff" stroke="#d0d7de"/>%s</svg>' % (W, H, W, H, W, H, "".join(el)))

if __name__ == "__main__":
    text = open(SUM).read()
    if "--selftest" in sys.argv:
        r = rows("| ALL Android 10 public API | 100 | 60 | 20 | 5 | 10 | 5 | 80.0 | 10.0 | 5.0 | 0 |")
        assert r["ALL Android 10 public API"] == dict(members=100, real=80, partial=5, stub=10, missing=5), r
        assert behaviour("Behaviour check (BEHAVIOUR.md): match 5, ran 2, differs 1.") == {"match": 5, "ran": 2, "differs": 1}
        import xml.dom.minidom; xml.dom.minidom.parseString(build(text)); print("ok"); sys.exit()
    svg = build(text)
    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    open(OUT, "w").write(svg)
    print("wrote docs/img/api-tracker.svg (%d bytes)" % len(svg))
