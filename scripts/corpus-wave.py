#!/usr/bin/env python3
"""Pick the next wave of F-Droid apps (minSdk <= 29 only: D-014, user decision 2026-12-08) for the corpus (deterministic: sha1(pkg) order within each minSdk stratum), download them to corpus/staging and write corpus/extra2.json
for scripts/corpus-add-extra.py.  usage: scripts/corpus-wave.py [N=100] [MAX_MB=40]   (ARMv7-compatible only: no native code, or armeabi-v7a/armeabi present)"""
import hashlib, json, os, sys, urllib.request
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__))); C = R + "/corpus"
N = int(sys.argv[1]) if len(sys.argv) > 1 else 100; MAXB = int(sys.argv[2] if len(sys.argv) > 2 else 40) * 1024 * 1024
d = json.load(open(C + "/index-v1.json")); apps = {a["packageName"]: a for a in d["apps"]}
have = {c["pkg"] for c in json.load(open(C + "/corpus.json"))}
strata = [(14, 16), (17, 19), (21, 22), (23, 25), (26, 27), (28, 29)]   # target = minSdk 17-29 (D-014); the ceiling is Android 10, nothing above
cand = {i: [] for i in range(len(strata))}
for pn, vers in d["packages"].items():
    if pn in have or pn not in apps: continue
    sug = apps[pn].get("suggestedVersionCode"); v = next((x for x in vers if x["versionCode"] == sug), vers[0])
    nc = v.get("nativecode") or []
    if nc and not set(nc) & {"armeabi-v7a", "armeabi"}: continue
    if not 20 * 1024 <= v.get("size", 0) <= MAXB: continue
    ms = v.get("minSdkVersion", 1)
    for i, (a, b) in enumerate(strata):
        if a <= ms <= b: cand[i].append((hashlib.sha1(pn.encode()).hexdigest(), pn, v))
per = N // len(strata) + 1; out = []
for i in cand:
    for _, pn, v in sorted(cand[i])[:per]:
        out.append({"pkg": pn, "name": apps[pn].get("name", pn), "versionCode": v["versionCode"], "versionName": v.get("versionName", ""), "minSdk": v.get("minSdkVersion", 1),
                    "targetSdk": v.get("targetSdkVersion", 0), "size": v["size"], "native": v.get("nativecode") or [], "apk": v["apkName"], "sha256": v["hash"],
                    "license": apps[pn].get("license", ""), "url": "https://f-droid.org/repo/" + v["apkName"]})
out = out[:N]; os.makedirs(C + "/staging", exist_ok=True); tot = 0
for e in out:
    dst = C + "/staging/" + e["apk"]
    if not os.path.exists(dst): urllib.request.urlretrieve(e["url"], dst)
    if hashlib.sha256(open(dst, "rb").read()).hexdigest() != e["sha256"]: print("CHECKSUM MISMATCH", e["pkg"]); os.remove(dst); e["bad"] = True; continue
    tot += e["size"]
out = [e for e in out if not e.get("bad")]
json.dump(out, open(C + "/extra2.json", "w"), indent=1)
print(len(out), "apps,", tot // 1048576, "MB ->", C + "/extra2.json")
