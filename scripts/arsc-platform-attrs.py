#!/usr/bin/env python3
"""arsc-platform-attrs: which platform attributes added after API 17 do real apps reference in their themes/styles?

Why: modern apps (AppCompat/Material) define style items such as
  <item name="selectableItemBackgroundBorderless">?android:attr/selectableItemBackgroundBorderless</item>
(0x0101045c, API 21). If the attr id is not resolvable on our framework, Resources.Theme.resolveAttribute() fails and
the app throws "Attribute not found". This script ranks those ids over the corpus.

How: a standalone parser for the binary resources.arsc (ResTable, frameworks/base/include/androidfw/ResourceTypes.h
of ref/android-10) read straight out of each APK with zipfile. No aapt, no docker, no build.
For every style (type "style") complex entry it records, per (app, style name):
  key   = a style item whose NAME is a platform attr id in 0x0101028e..0x010105ff
  value = a style item whose VALUE is TYPE_ATTRIBUTE (0x02, "?android:attr/x") to such an id
Configurations (values-v21, values-night ...) of the same style are de-duplicated by (app, style name, id, kind).
Output: ranking (id, name, count, apps, as-key, as-value); name from ref/android-10 public.xml.

usage: scripts/arsc-platform-attrs.py [--sample N | --all] [--seed S] [--out FILE] [--check]
  default: --sample 60 --seed 20261214 (reproducible random subset of corpus/corpus.json)
  --check: assert the chunk walk ends exactly on every chunk boundary (parser self-test) and exit.
"""
import argparse, collections, json, os, random, re, struct, sys, zipfile

R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
CORPUS = os.path.join(R, "corpus")
PUBLIC10 = os.path.join(R, "ref/android-10/frameworks/base/core/res/res/values/public.xml")
OUR_PUBLIC = os.path.join(R, "aosp-4.2.2/frameworks/base/core/res/res/values/public.xml")   # status column
LO, HI = 0x0101028E, 0x010105FF          # first id after the API 17 attrs .. last id of Android 10 attrs
CHUNK_STRINGPOOL, CHUNK_TABLE, CHUNK_PACKAGE = 0x0001, 0x0002, 0x0200
CHUNK_TYPE, CHUNK_TYPE_SPEC = 0x0201, 0x0202
FLAG_COMPLEX, TYPE_ATTRIBUTE, NO_ENTRY = 0x0001, 0x02, 0xFFFFFFFF


def read_pool(buf, off):
    """Decode a ResStringPool chunk at off -> list of str."""
    _, hsz, _ = struct.unpack_from("<HHI", buf, off)
    count, _styles, flags, strings_start, _sstart = struct.unpack_from("<IIIII", buf, off + 8)
    utf8 = bool(flags & (1 << 8))
    offsets = struct.unpack_from("<%dI" % count, buf, off + hsz)
    base, out = off + strings_start, []
    for o in offsets:
        p = base + o
        if utf8:
            p, _chars = _len8(buf, p)            # utf-16 length (unused)
            p, n = _len8(buf, p)                 # utf-8 byte length
            out.append(bytes(buf[p:p + n]).decode("utf-8", "replace"))
        else:
            n = struct.unpack_from("<H", buf, p)[0]; p += 2
            if n & 0x8000:
                n = ((n & 0x7FFF) << 16) | struct.unpack_from("<H", buf, p)[0]; p += 2
            out.append(bytes(buf[p:p + 2 * n]).decode("utf-16-le", "replace"))
    return out


def _len8(buf, p):
    v = buf[p]; p += 1
    if v & 0x80:
        v = ((v & 0x7F) << 8) | buf[p]; p += 1
    return p, v


def walk_package(buf, off, size, hsz):
    """Yield (style_name, attr_id, kind, value_attr) for every platform-attr style item in one package chunk.
    Raises ValueError when a chunk header does not fit (misaligned or truncated arsc)."""
    type_names = read_pool(buf, off + struct.unpack_from("<I", buf, off + 268)[0])
    key_names = read_pool(buf, off + struct.unpack_from("<I", buf, off + 276)[0])
    end = off + size
    p = off + hsz
    while p < end:
        typ, chdr, csize = struct.unpack_from("<HHI", buf, p)
        if csize == 0 or p + csize > end:
            raise ValueError("bad chunk 0x%04x size %d at %d" % (typ, csize, p))
        if typ == CHUNK_TYPE:
            tid = buf[p + 8]
            tname = type_names[tid - 1] if 0 < tid <= len(type_names) else ""
            if tname == "style":
                count, estart = struct.unpack_from("<II", buf, p + 12)
                offs = struct.unpack_from("<%dI" % count, buf, p + chdr)
                for o in offs:
                    if o == NO_ENTRY:
                        continue
                    ent = p + estart + o
                    esz, eflags, key = struct.unpack_from("<HHI", buf, ent)
                    if not eflags & FLAG_COMPLEX:
                        continue
                    style = key_names[key] if key < len(key_names) else "?"
                    _parent, mcount = struct.unpack_from("<II", buf, ent + 8)
                    m = ent + esz                      # ResTable_map[]: name u32, Res_value (size,res0,type,data)
                    for _ in range(mcount):
                        name, _vsz, _res0, dtype, data = struct.unpack_from("<IHBBI", buf, m)
                        m += 12
                        if LO <= name <= HI:
                            yield style, name, "key", None
                        if dtype == TYPE_ATTRIBUTE and LO <= data <= HI:
                            yield style, data, "value", name
        p += csize
    if p != end:
        raise ValueError("package chunk walk ended at %d, expected %d" % (p, end))


def scan_arsc(data):
    buf = memoryview(data)
    typ, hsz, size, npkg = struct.unpack_from("<HHII", buf, 0)
    if typ != CHUNK_TABLE:
        raise ValueError("not a resources.arsc (type 0x%04x)" % typ)
    if size != len(buf):
        raise ValueError("table size %d != file size %d" % (size, len(buf)))
    p = hsz
    typ, _h, ssize = struct.unpack_from("<HHI", buf, p)            # global string pool
    if typ != CHUNK_STRINGPOOL:
        raise ValueError("no global string pool")
    p += ssize
    found = []
    for _ in range(npkg):
        typ, phsz, psize = struct.unpack_from("<HHI", buf, p)
        if typ != CHUNK_PACKAGE:
            raise ValueError("expected package chunk, got 0x%04x" % typ)
        found.extend(walk_package(buf, p, psize, phsz))
        p += psize
    if p != len(buf):
        raise ValueError("table walk ended at %d, file is %d bytes" % (p, len(buf)))
    return found


def arsc_of(apk):
    with zipfile.ZipFile(apk) as z:
        return z.read("resources.arsc")


def public_names():
    names = {}
    text = open(PUBLIC10, encoding="utf-8", errors="replace").read()
    for n, i in re.findall(r'<public\s+type="attr"\s+name="([^"]+)"\s+id="(0x[0-9a-fA-F]+)"', text):
        names[int(i, 16)] = n
    return names


def our_status(path):
    """status of each attr id in our framework public.xml: public (explicit id), padded (reserved, unresolvable), free."""
    text = open(path, encoding="utf-8", errors="replace").read()
    explicit = {int(i, 16) for _n, i in re.findall(r'<public\s+type="attr"\s+name="([^"]+)"\s+id="(0x[0-9a-fA-F]+)"', text)}
    pads = [(int(a, 16), int(b, 16)) for a, b in re.findall(
        r'<public-padding\s+type="attr"\s+name="[^"]+"\s+start="(0x[0-9a-fA-F]+)"\s+end="(0x[0-9a-fA-F]+)"', text)]

    def status(i):
        if i in explicit:
            return "public"
        if any(a <= i <= b for a, b in pads):
            return "padded"
        return "free"
    return status


def self_check(apks):
    # every chunk boundary must line up (scan_arsc raises otherwise); the total style-item count must be > 0 overall
    total, styled = 0, 0
    for apk in apks:
        items = scan_arsc(arsc_of(apk))
        total += len(items)
        styled += 1 if items else 0
    assert total > 0, "no platform-attr style items found in %d APKs: parser broken?" % len(apks)
    print("self-check: %d APKs walked, chunk boundaries consistent, %d platform-attr style items (%d APKs have some)"
          % (len(apks), total, styled))


def main():
    ap = argparse.ArgumentParser()
    g = ap.add_mutually_exclusive_group()
    g.add_argument("--sample", type=int, default=60)
    g.add_argument("--all", action="store_true")
    ap.add_argument("--seed", type=int, default=20261214)
    ap.add_argument("--out")
    ap.add_argument("--check", action="store_true")
    a = ap.parse_args()

    entries = json.load(open(os.path.join(CORPUS, "corpus.json")))
    entries = [e for e in entries if os.path.exists(os.path.join(CORPUS, "apks", e["apk"]))]
    if a.all:
        chosen = entries
    else:
        chosen = random.Random(a.seed).sample(entries, min(a.sample, len(entries)))
    chosen.sort(key=lambda e: e["apk"])
    apks = [os.path.join(CORPUS, "apks", e["apk"]) for e in chosen]
    if a.check:
        self_check(apks[:40])
        return

    names = public_names()
    status = our_status(OUR_PUBLIC)
    count = collections.Counter()      # distinct (app, style, id, kind) over all configs
    as_key = collections.Counter()
    as_value = collections.Counter()
    apps = collections.defaultdict(set)
    failed = []
    for e, apk in zip(chosen, apks):
        seen = set()
        try:
            for style, ident, kind, _extra in scan_arsc(arsc_of(apk)):   # _extra: value attr for kind "value"
                seen.add((style, ident, kind))
        except Exception as ex:                # a broken arsc must not hide the rest of the corpus
            failed.append("%s: %s" % (e["apk"], ex))
            continue
        for style, ident, kind in seen:
            count[ident] += 1
            (as_key if kind == "key" else as_value)[ident] += 1
            apps[ident].add(e["pkg"])

    lines = [
        "# Platform attrs (API 18-29 range) referenced by corpus themes/styles",
        "",
        "Generated by `scripts/arsc-platform-attrs.py %s` (%d APKs scanned, %d parse failures). Range 0x0101028e..0x010105ff."
        % ("--all" if a.all else "--sample %d --seed %d" % (a.sample, a.seed), len(apks), len(failed)),
        "count = distinct (app, style, attr, key-or-value) over all resource configurations; apps = distinct apps.",
        "",
        "status = state in aosp-4.2.2 public.xml: public (resolvable), padded (reserved, not resolvable: the gap), free (no entry).",
        "",
        "| rank | id | name | count | apps | as key | as value | status on 4.2.2 |",
        "|---:|---|---|---:|---:|---:|---:|---|",
    ]
    for rank, (ident, n) in enumerate(sorted(count.items(), key=lambda kv: (-kv[1], kv[0])), 1):
        lines.append("| %d | 0x%08x | %s | %d | %d | %d | %d | %s |" % (
            rank, ident, names.get(ident, "?"), n, len(apps[ident]), as_key[ident], as_value[ident], status(ident)))
    if failed:
        lines += ["", "Parse failures:"] + ["- " + f for f in failed]
    text = "\n".join(lines) + "\n"
    if a.out:
        os.makedirs(os.path.dirname(os.path.abspath(a.out)), exist_ok=True)
        open(a.out, "w").write(text)
    sys.stdout.write(text)


if __name__ == "__main__":
    main()
