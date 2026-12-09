#!/usr/bin/env python3
"""res-public-ids: give framework-res the PUBLIC resource ids of Android 5-10 (API 21-29) with the official names.

Why: aapt numbers private resources right after the last public id of each type. On 4.2 the ids that Android 5+ made public
(e.g. style 0x01030287 = Widget.Material.TextView) therefore belong to random PRIVATE 4.2 resources (0x01030287 =
Widget.Holo.Light.ImageWell, a grey well) -> every AppCompat/Material TextView inherited a grey box. This script reserves every
A10 public id under its A10 name:
  style       -> alias style to the closest Holo/DeviceDefault equivalent (Holo look stays; C2 rule), values/styles_jbr_public.xml
  id          -> <item type="id">                                          values/ids_jbr_public.xml
  string/bool/color/dimen -> A10 value when it is a literal, else a neutral default    values/jbr_public_values.xml
  interpolator-> A10 xml copied (PathInterpolator is supported), res/interpolator/
  transition  -> A10 xml copied (androidx.transition inflates android:transition/move etc.)
  others      -> <public-padding> (id reserved, nothing resolvable; apps only reach them on API >= 21 code paths)
usage: scripts/res-public-ids.py [--apply]       (reads ref/android-10; idempotent: rewrites only its own files/blocks)"""
import os, re, shutil, sys, collections
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES4 = os.path.join(R, "aosp-4.2.2/frameworks/base/core/res/res")
RES10 = os.path.join(R, "ref/android-10/frameworks/base/core/res/res")
PUB4, PUB10 = os.path.join(RES4, "values/public.xml"), os.path.join(RES10, "values/public.xml")
BEGIN, END = "  <!-- jbr-public-ids begin (scripts/res-public-ids.py) -->", "  <!-- jbr-public-ids end -->"
apply = "--apply" in sys.argv

def pubs(p):
    d = collections.defaultdict(dict)
    for t, n, i in re.findall(r'<public\s+type="(\w+)"\s+name="([^"]+)"\s+id="(0x[0-9a-fA-F]+)"', open(p).read()):
        d[t][int(i, 16)] = n
    pads = []
    for t, n, a, b in re.findall(r'<public-padding\s+type="(\w+)"\s+name="([^"]+)"\s+start="(0x[0-9a-fA-F]+)"\s+end="(0x[0-9a-fA-F]+)"', open(p).read()):
        pads.append((t, int(a, 16), int(b, 16)))
    return d, pads

pub4_text = open(PUB4).read()
pub4_clean = re.sub(re.escape(BEGIN) + ".*?" + re.escape(END) + "\n?", "", pub4_text, flags=re.S)
open("/dev/null", "w")
_tmp = os.path.join(R, "artifacts/scratch/_pub4_clean.xml"); os.makedirs(os.path.dirname(_tmp), exist_ok=True)
open(_tmp, "w").write(pub4_clean)
a4, pads4 = pubs(_tmp)
a10, _ = pubs(PUB10)
padded = lambda t, i: any(pt == t and a <= i <= b for pt, a, b in pads4)

# names defined in our values (styles, ids, strings ...) -- exclude our own generated files
def defined(kind_re):
    names = set()
    vd = os.path.join(RES4, "values")
    for f in os.listdir(vd):
        if f.endswith(".xml") and "jbr_public" not in f and f != "public.xml":
            names |= set(re.findall(kind_re, open(os.path.join(vd, f), errors="replace").read()))
    return names
styles4 = defined(r'<style\s+name="([^"]+)"')
ids4 = defined(r'<item\s+type="id"\s+name="([^"]+)"') | set(a4.get("id", {}).values())
values10 = {}
for f in os.listdir(os.path.join(RES10, "values")):
    if f.endswith(".xml"):
        for t, n, v in re.findall(r'<(string|bool|color|dimen|integer)\s+name="([^"]+)"[^>/]*>([^<]*)</\1>', open(os.path.join(RES10, "values", f), errors="replace").read()):
            values10.setdefault((t, n), v.strip())   # literal values only (no markup, no self-closing elements)
defined4 = {t: defined(r'<%s\s+name="([^"]+)"' % t) for t in ("string", "bool", "color", "dimen", "integer")}

def style_parent(n):
    cands = []
    for a, b in (("Material.Light", "Holo.Light"), ("Material", "Holo"), ("DeviceDefault.Light", "DeviceDefault.Light"), ("DeviceDefault", "DeviceDefault")):
        if a in n: cands.append(n.replace(a, b, 1))
    cands.append(n)
    for c in cands:
        parts = c.split(".")
        while parts:
            cand = ".".join(parts)
            if cand in styles4 and cand != n: return cand
            parts.pop()
    if n.startswith("ThemeOverlay"): return ""
    if n.startswith("TextAppearance"): return "TextAppearance"
    if n.startswith("Theme"): return "Theme.Holo.Light" if ".Light" in n else "Theme.Holo"
    if n.startswith("Widget"): return "Widget"
    return ""

pub_lines, style_lines, id_lines, val_lines, copies, pad_lines, stats = [], [], [], [], [], [], collections.Counter()
for t in sorted(a10):
    for i in sorted(a10[t]):
        n = a10[t][i]
        if i in a4.get(t, {}) or padded(t, i): continue
        # attrs: the hand-written block (BUILD-LOG C4/C8) covers API 21 up to 0x010104cc; every later A10 attr id is padded here,
        # else aapt gives those ids to PRIVATE 4.2 attrs and ?android:attr/colorBackgroundFloating (0x010104e2) resolved to a
        # Holo drawable (C26, calculatorYou CardView). Padded = unresolvable in framework themes = "not set" (TypedArray C10).
        if t == "style":
            if n not in styles4:
                p = style_parent(n)
                style_lines.append('    <style name="%s"%s />' % (n, ' parent="%s"' % p if p else ' parent=""'))
            pub_lines.append('  <public type="style" name="%s" id="0x%08x" />' % (n, i)); stats["style"] += 1
        elif t == "id":
            if n not in ids4: id_lines.append('    <item type="id" name="%s" />' % n)
            pub_lines.append('  <public type="id" name="%s" id="0x%08x" />' % (n, i)); stats["id"] += 1
        elif t in ("string", "bool", "color", "dimen", "integer"):
            if n not in defined4[t]:
                v = values10.get((t, n), "")
                if not v or v.startswith("@") or v.startswith("?"):
                    v = {"string": n.replace("_", " "), "bool": "false", "color": "#00000000", "dimen": "0dp", "integer": "0"}[t]
                val_lines.append('    <%s name="%s">%s</%s>' % (t, n, v, t))
            pub_lines.append('  <public type="%s" name="%s" id="0x%08x" />' % (t, n, i)); stats[t] += 1
        elif t in ("interpolator", "transition") and os.path.exists(os.path.join(RES10, t, n + ".xml")):   # transition: needs aapt res/transition + attr slideEdge (hand-written in public.xml)
            copies.append((os.path.join(RES10, t, n + ".xml"), os.path.join(RES4, t, n + ".xml")))
            pub_lines.append('  <public type="%s" name="%s" id="0x%08x" />' % (t, n, i)); stats[t] += 1
        else:
            pad_lines.append('  <public-padding type="%s" name="jbr_%s_pub_%x" start="0x%08x" end="0x%08x" />' % (t, t, i & 0xffff, i, i)); stats["pad-" + t] += 1

# aapt: a public index must be < the number of symbols of its type -> pad every unassigned index inside each type's new range
taken = collections.defaultdict(set)
for l in pub_lines + pad_lines:
    m = re.search(r'type="(\w+)".*?(?:id|start)="0x([0-9a-f]+)"', l); taken[m.group(1)].add(int(m.group(2), 16))
for t, ids_ in list(taken.items()):
    lo = max(a4.get(t, {}) or [min(ids_) - 1]) + 1
    for i in range(lo, max(ids_)):
        if i not in ids_ and i not in a4.get(t, {}) and not padded(t, i):
            pad_lines.append('  <public-padding type="%s" name="jbr_%s_gap_%x" start="0x%08x" end="0x%08x" />' % (t, t, i & 0xffff, i, i)); stats["gap-" + t] += 1
print("reserved:", dict(stats))
print("new alias styles:", len(style_lines), " new ids:", len(id_lines), " new values:", len(val_lines), " interpolators copied:", len(copies))
for l in style_lines[:12]: print("  ", l.strip())
if apply:
    block = BEGIN + "\n  <!-- Android 5-10 public ids (names and ids from ref/android-10 public.xml); generated, do not edit -->\n" + "\n".join(pub_lines + pad_lines) + "\n" + END + "\n"
    out = pub4_clean.replace("</resources>", block + "</resources>")
    open(PUB4, "w").write(out)
    hdr = '<?xml version="1.0" encoding="utf-8"?>\n<!-- Generated by scripts/res-public-ids.py: Android 5-10 public resources aliased to 4.2 equivalents. -->\n<resources>\n'
    open(os.path.join(RES4, "values/styles_jbr_public.xml"), "w").write(hdr + "\n".join(style_lines) + "\n</resources>\n")
    open(os.path.join(RES4, "values/ids_jbr_public.xml"), "w").write(hdr + "\n".join(id_lines) + "\n</resources>\n")
    open(os.path.join(RES4, "values/jbr_public_values.xml"), "w").write(hdr + "\n".join(val_lines) + "\n</resources>\n")
    for a, b in copies: shutil.copy(a, b)
    print("APPLIED")
