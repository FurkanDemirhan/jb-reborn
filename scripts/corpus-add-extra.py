#!/usr/bin/env python3
"""usage: scripts/corpus-add-extra.py [corpus/extra2.json]
Install the apps of corpus/extra.json (or the given file) into the live corpus (corpus/apks + corpus/corpus.json).  APKs come from corpus/staging/<apk>
(or are downloaded from `url`), sha256 is verified.  Do NOT run while a corpus run is in progress: its virtual disk reads corpus/apks live."""
import hashlib, json, os, shutil, sys, urllib.request
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
C = os.path.join(R, "corpus")
corpus = json.load(open(os.path.join(C, "corpus.json"))); extra = json.load(open(sys.argv[1] if len(sys.argv) > 1 else os.path.join(C, "extra.json")))
have = {c["pkg"] for c in corpus}; added = 0
for e in extra:
    if e["pkg"] in have: continue
    dst = os.path.join(C, "apks", e["apk"]); src = os.path.join(C, "staging", e["apk"])
    if not os.path.exists(src) and e["pkg"] == "com.github.libretube": src = os.path.join(C, "staging", "libretube-v32.1.apk")
    if not os.path.exists(src): urllib.request.urlretrieve(e["url"], src)
    if hashlib.sha256(open(src, "rb").read()).hexdigest() != e["sha256"]: print("CHECKSUM MISMATCH", e["pkg"]); continue
    shutil.copyfile(src, dst); corpus.append({k: v for k, v in e.items() if k not in ("url", "note")}); added += 1; print("added", e["pkg"])
json.dump(corpus, open(os.path.join(C, "corpus.json"), "w"), indent=1); print(added, "apps added;", len(corpus), "in the corpus")
