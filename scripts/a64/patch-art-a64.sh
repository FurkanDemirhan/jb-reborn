#!/bin/sh
# arm64-only source fixes for ART 5.1, applied to the copy after scripts/art/patch-art.sh. usage: patch-art-a64.sh ARTDIR
A=$1
# a64 [1]: quick compiler literals for code/method/class/string addresses are 8 bytes on 64-bit targets, filled with a host pointer (dedup tag).
# The patchers (oat/image writer) overwrite only the LOW 32 bits, while arm64 loads all 64 (ldr x): the upper half kept 0x0000007f and the first
# compiled boot method that allocates crashed (FinalizerReference.add). Every patched target lives below 4 GB: emit 0 as the upper half.
python3 - "$A" <<'PY'
import sys
p = sys.argv[1] + "/compiler/dex/quick/codegen_util.cc"
s = open(p).read()
old = "    Push32(buf, (data >> 32) & 0xFFFFFFFF);\n"
assert s.count(old) == 1
open(p, "w").write(s.replace(old, "    Push32(buf, 0);   // jbr a64 [1]: see scripts/a64/patch-art-a64.sh\n", 1))
PY
