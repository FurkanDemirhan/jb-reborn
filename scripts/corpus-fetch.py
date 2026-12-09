#!/usr/bin/env python3
"""Build the APK test corpus from F-Droid (open-source apps, redistributable). Deterministic, checksum-verified.
usage: scripts/corpus-fetch.py   -> corpus/corpus.json (metadata), corpus/apks/*.apk (not tracked by git)
Strata: apps per minSdkVersion (>=14..29), only ARMv7-compatible (no native code or armeabi-v7a/armeabi), size <= 8 MB."""
import hashlib, json, os, sys, urllib.request
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(R, "corpus"); os.makedirs(os.path.join(OUT, "apks"), exist_ok=True)
IDX = os.path.join(OUT, "index-v1.json")
if not os.path.exists(IDX):
    print("downloading F-Droid index ..."); urllib.request.urlretrieve("https://f-droid.org/repo/index-v1.json", IDX)
d = json.load(open(IDX)); apps = {a["packageName"]: a for a in d["apps"]}
WANT = {14: 2, 15: 2, 16: 2, 17: 6, 18: 6, 19: 8, 21: 8, 22: 6, 23: 8, 24: 8, 25: 4, 26: 8, 27: 4, 28: 6, 29: 6}
cand = {}
for pn, vers in d["packages"].items():
    if pn not in apps: continue
    sug = apps[pn].get("suggestedVersionCode"); v = next((x for x in vers if x["versionCode"] == sug), vers[0])
    nc = v.get("nativecode") or []
    if nc and not set(nc) & {"armeabi-v7a", "armeabi"}: continue
    if v.get("size", 0) > 8 * 1024 * 1024 or v.get("size", 0) < 20 * 1024: continue
    ms = v.get("minSdkVersion", 1)
    stratum = max(k for k in WANT if k <= ms) if ms >= 14 else None
    if stratum is None or ms > 29: continue
    cand.setdefault(ms if ms in WANT else stratum, []).append((hashlib.sha1(pn.encode()).hexdigest(), pn, v))
picked = []
for ms, n in WANT.items():
    for _, pn, v in sorted(cand.get(ms, []))[:n]:
        picked.append(dict(pkg=pn, name=(apps[pn].get("name") or pn), versionCode=v["versionCode"], versionName=v.get("versionName"),
                           minSdk=v.get("minSdkVersion", 1), targetSdk=v.get("targetSdkVersion"), size=v["size"],
                           native=v.get("nativecode") or [], apk=v["apkName"], sha256=v["hash"], license=apps[pn].get("license")))
for a in picked:
    f = os.path.join(OUT, "apks", a["apk"])
    if not (os.path.exists(f) and hashlib.sha256(open(f, "rb").read()).hexdigest() == a["sha256"]):
        urllib.request.urlretrieve("https://f-droid.org/repo/" + a["apk"], f)
        if hashlib.sha256(open(f, "rb").read()).hexdigest() != a["sha256"]:
            os.remove(f); print("CHECKSUM MISMATCH", a["pkg"]); a["error"] = "checksum"; continue
    print("ok minSdk=%-3s target=%-3s %s" % (a["minSdk"], a["targetSdk"], a["pkg"]))
# apps that are not in the main F-Droid repo (user requests): corpus/extra.json, fetched from the URL given there
extra_f = os.path.join(OUT, "extra.json")
for a in (json.load(open(extra_f)) if os.path.exists(extra_f) else []):
    f = os.path.join(OUT, "apks", a["apk"])
    if not (os.path.exists(f) and hashlib.sha256(open(f, "rb").read()).hexdigest() == a["sha256"]):
        urllib.request.urlretrieve(a["url"], f)
        if hashlib.sha256(open(f, "rb").read()).hexdigest() != a["sha256"]:
            os.remove(f); print("CHECKSUM MISMATCH", a["pkg"]); continue
    print("ok (extra) minSdk=%-3s target=%-3s %s" % (a["minSdk"], a["targetSdk"], a["pkg"]))
    picked.append({k: v for k, v in a.items() if k not in ("url", "note")})
json.dump([a for a in picked if "error" not in a], open(os.path.join(OUT, "corpus.json"), "w"), indent=1)
print(len(picked), "apps; total %.0f MB" % (sum(a["size"] for a in picked) / 1048576))
