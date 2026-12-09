#!/usr/bin/env python3
"""ca-refresh: replace libcore's trusted CA store (luni/src/main/files/cacerts, installed to /system/etc/security/cacerts) by the current
Mozilla root bundle (https://curl.se/ca/cacert.pem, TLS server-auth roots only).  File names are OpenSSL 1.0 subject hashes (`<hash>.<n>`),
which is what libcore's TrustedCertificateStore expects.  usage: scripts/ca-refresh.py [--apply]   (needs docker + jbr-builder for openssl 1.0)"""
import os, re, subprocess, sys, urllib.request, shutil
R = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
W = os.path.join(R, "artifacts/scratch/ca"); os.makedirs(W, exist_ok=True)
DEST = os.path.join(R, "aosp-4.2.2/libcore/luni/src/main/files/cacerts")
pem = os.path.join(W, "cacert.pem")
if not os.path.exists(pem): urllib.request.urlretrieve("https://curl.se/ca/cacert.pem", pem)
txt = open(pem).read()
certs = re.findall(r"-----BEGIN CERTIFICATE-----.*?-----END CERTIFICATE-----\n", txt, flags=re.S)
print("certificates in the bundle:", len(certs))
shutil.rmtree(os.path.join(W, "in"), ignore_errors=True); os.makedirs(os.path.join(W, "in"))
for i, c in enumerate(certs): open(os.path.join(W, "in/%03d.pem" % i), "w").write(c)
out = subprocess.run(["docker", "run", "--rm", "--platform", "linux/amd64", "-v", W + ":/w", "jbr-builder", "sh", "-c",
                      "cd /w/in && for f in *.pem; do echo $f $(openssl x509 -noout -subject_hash_old -in $f); done"], capture_output=True, text=True, check=True).stdout
names, count = {}, {}
for line in out.split("\n"):
    if not line.strip(): continue
    f, h = line.split(); n = count.get(h, 0); count[h] = n + 1; names[f] = "%s.%d" % (h, n)
print("hashed file names:", len(names))
if "--apply" in sys.argv:
    old = set(os.listdir(DEST)) if os.path.isdir(DEST) else set()
    for f in old: os.remove(os.path.join(DEST, f))
    for f, n in names.items(): shutil.copyfile(os.path.join(W, "in", f), os.path.join(DEST, n))
    print("old %d -> new %d; added %d, removed %d" % (len(old), len(names), len(set(names.values()) - old), len(old - set(names.values()))))
