#!/usr/bin/env python3
"""E1 (docs/spikes/EM1-emoji-18.md, EM2): coverage report + sprite index for Emoji 18.0.
For every fully-qualified sequence in artifacts/emoji/emoji-test.txt (Unicode 18.0) shape it with HarfBuzz against
artifacts/emoji/NotoColorEmoji.ttf (CBDT); a sequence is RESOLVED when it shapes to ONE non-.notdef glyph that has a CBDT bitmap.
Writes artifacts/emoji/coverage.txt and artifacts/emoji/sequences.tsv (hex codepoints -> glyph name); the sprite packer
(--pack, next step) consumes sequences.tsv.  Needs: pip install fonttools uharfbuzz."""
import os, sys, re, collections
import uharfbuzz as hb
from fontTools.ttLib import TTFont
R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
D = R + "/artifacts/emoji/"
blob = hb.Blob.from_file_path(D + "NotoColorEmoji.ttf")
face = hb.Face(blob)
font = hb.Font(face)
tt = TTFont(D + "NotoColorEmoji.ttf", lazy=True)
order = tt.getGlyphOrder()
cbdt_names = set()
for strike in tt["CBDT"].strikeData:
    cbdt_names.update(strike.keys())
seqs = []
for line in open(D + "emoji-test.txt", encoding="utf-8"):
    if line.startswith("#") or ";" not in line: continue
    cps, rest = line.split(";", 1)
    status = rest.split("#")[0].strip()
    if status != "fully-qualified": continue
    name = rest.split("#", 1)[1].strip() if "#" in rest else ""
    seqs.append(([int(x, 16) for x in cps.split()], name))
ok, bad = [], []
for cps, name in seqs:
    buf = hb.Buffer()
    buf.add_str("".join(chr(c) for c in cps))
    buf.guess_segment_properties()
    hb.shape(font, buf, {"ccmp": True, "liga": True, "clig": True, "rlig": True, "calt": True})
    gids = [i.codepoint for i in buf.glyph_infos]
    names = [order[g] for g in gids]
    if len(gids) == 1 and gids[0] != 0 and names[0] in cbdt_names:
        ok.append((cps, names[0], name))
    else:
        bad.append((cps, names, name))
with open(D + "sequences.tsv", "w") as f:
    for cps, g, name in ok:
        f.write(" ".join("%X" % c for c in cps) + "\t" + g + "\t" + name + "\n")
with open(D + "coverage.txt", "w") as f:
    f.write("Emoji 18.0 fully-qualified sequences: %d\nresolved to one CBDT glyph: %d\nunresolved: %d\nunique glyphs used: %d\n"
            % (len(seqs), len(ok), len(bad), len(set(g for _, g, _ in ok))))
    for cps, names, name in bad[:200]:
        f.write("MISSING %s %s -> %s\n" % (" ".join("%X" % c for c in cps), name, names))
print(open(D + "coverage.txt").read()[:1500])
