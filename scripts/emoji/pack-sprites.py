#!/usr/bin/env python3
"""E1b: pack Emoji 18.0 sprites -> artifacts/emoji/emoji18.bin (installed as /system/fonts/emoji18.bin by C84).
Input: artifacts/emoji/{NotoColorEmoji.ttf,sequences.tsv} (see build-emoji-assets.py). Needs: pip install fonttools pillow.
Container (big-endian):
  magic 'JEM1' | u16 sprite_px | u16 reserved | u32 nseq | u32 nsprite
  nseq entries: u8 len | len x u24 codepoints | u16 sprite_index        (sequences.tsv order = sorted)
  (nsprite+1) x u32 sprite offsets (relative to data start) | PNG blobs (64x64, <=64 colours, optimised)"""
import io, os, struct, sys
from fontTools.ttLib import TTFont
from PIL import Image
R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
D = R + "/artifacts/emoji/"
PX = int(os.environ.get("EMOJI_PX", "64")); COLORS = int(os.environ.get("EMOJI_COLORS", "64"))
tt = TTFont(D + "NotoColorEmoji.ttf", lazy=True)
sd = tt["CBDT"].strikeData[0]
rows = [l.rstrip("\n").split("\t") for l in open(D + "sequences.tsv")]
glyphs = sorted(set(r[1] for r in rows))
gidx = {g: i for i, g in enumerate(glyphs)}
blobs = []
for g in glyphs:
    im = Image.open(io.BytesIO(sd[g].imageData)).convert("RGBA").resize((PX, PX), Image.LANCZOS)
    q = im.quantize(colors=COLORS, method=Image.FASTOCTREE)
    b = io.BytesIO(); q.save(b, "PNG", optimize=True); blobs.append(b.getvalue())
out = io.BytesIO()
out.write(b"JEM1" + struct.pack(">HHII", PX, 0, len(rows), len(glyphs)))
for r in sorted(rows, key=lambda r: [int(x, 16) for x in r[0].split()]):
    cps = [int(x, 16) for x in r[0].split()]
    out.write(struct.pack(">B", len(cps)))
    for c in cps: out.write(struct.pack(">I", c)[1:])
    out.write(struct.pack(">H", gidx[r[1]]))
off = 0; offs = []
for b in blobs: offs.append(off); off += len(b)
offs.append(off)
out.write(struct.pack(">%dI" % len(offs), *offs))
for b in blobs: out.write(b)
open(D + "emoji18.bin", "wb").write(out.getvalue())
print("emoji18.bin: %d sequences, %d sprites, %.2f MB (%dpx, %d colours)" % (len(rows), len(glyphs), len(out.getvalue()) / 1e6, PX, COLORS))
