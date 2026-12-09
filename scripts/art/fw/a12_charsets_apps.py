#!/usr/bin/env python3
"""A12 (ART framework port, tree aosp-art/): java.nio.charset.Charsets (hidden, removed in 5.0) -> StandardCharsets in the system apps. Idempotent."""
import os, re
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
files = ["packages/apps/Exchange/exchange2/src/com/android/exchange/utility/UriCodec.java", "packages/apps/Tag/canon/src/com/android/apps/tagcanon/TagCanon.java",
         "packages/apps/Nfc/src/com/android/nfc/NfcDispatcher.java", "packages/apps/Nfc/src/com/android/nfc/P2pLinkManager.java"]
for f in files:
    p = T + "/" + f
    s = open(p, encoding="utf-8").read()
    t = s.replace("import java.nio.charset.Charsets;", "import java.nio.charset.StandardCharsets;")
    t = re.sub(r"(?<![A-Za-z.])Charsets\.(UTF_8|US_ASCII|ISO_8859_1|UTF_16)", r"StandardCharsets.\1", t)
    if t != s:
        open(p, "w", encoding="utf-8").write(t); print("patched:", f)
    else:
        print("already:", f)
