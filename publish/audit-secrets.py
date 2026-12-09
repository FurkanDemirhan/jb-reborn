#!/usr/bin/env python3
"""Sensitive-data audit of everything that would be published: (1) the umbrella repo history, (2) every locally-committed AOSP project (commits not in any remote ref).
Reads only. Reports counts + the first matches; exit code 1 if anything in the HIGH class is found.
usage: python3 publish/audit-secrets.py [projects-file]"""
import re, subprocess, sys, os
R = os.path.abspath(os.path.join(os.path.dirname(__file__), ".."))
HIGH = {
 "private key": r"-----BEGIN (RSA |EC |OPENSSH |DSA |PGP )?PRIVATE KEY",
 "github token": r"\b(ghp|gho|ghu|ghs|ghr)_[A-Za-z0-9]{30,}|github_pat_[A-Za-z0-9_]{30,}",
 "aws key": r"\bAKIA[0-9A-Z]{16}\b",
 "google api key": r"\bAIza[0-9A-Za-z_\-]{35}\b",
 "slack token": r"\bxox[abprs]-[A-Za-z0-9-]{10,}",
 "imei (labelled)": r"(?i)\bIMEI[^0-9\n]{0,12}[0-9]{14,15}\b",
 "wifi psk": r"(?i)\b(psk|wpa_passphrase)\s*=\s*\"?[^\"\s]{8,}",
 "password literal": r"(?i)\b(password|passwd|secret|api[_-]?key|token)\s*[:=]\s*[\"'][^\"'\s]{10,}[\"']",
}
INFO = {
 "device serial": r"<device-serial>",
 "local email": r"[A-Za-z0-9._-]+@[A-Za-z0-9-]+\.local\b",
 "private IPv4": r"\b192\.168\.\d+\.\d+\b",
}
BADFILE = re.compile(r"(\.(pem|key|jks|keystore|p12|pfx|der|crt|cer)$|(^|/)(nv_data|nvm|efs|modem|cp_|bootloader|param|sboot)[^/]*\.(bin|img|mdc|tar|zip)$|(^|/)(id_rsa|\.env|credentials|.*\.kdbx)$|\.(img|tar\.gz|tgz|zip|7z|ap|md5)$)", re.I)
def run(cmd, cwd):
    return subprocess.run(cmd, cwd=cwd, capture_output=True, text=True, errors="replace").stdout
def scan(label, cwd, rev_args):
    log = run(["git", "log", "-p", "--no-color"] + rev_args, cwd)
    names = run(["git", "log", "--diff-filter=A", "--name-only", "--format=", "--no-color"] + rev_args, cwd).split("\n")
    bad = sorted({n for n in names if n and BADFILE.search(n)})
    out = {"label": label, "bytes": len(log), "high": {}, "info": {}, "badfiles": bad}
    added = "\n".join(l for l in log.split("\n") if l.startswith("+") and not l.startswith("+++"))
    for k, p in HIGH.items():
        m = re.findall(p, added); 
        if m: out["high"][k] = len(m)
    for k, p in INFO.items():
        m = re.findall(p, added)
        if m: out["info"][k] = len(m)
    return out
res = [scan("umbrella repo", R, ["--all"])]
plist = open(sys.argv[1]).read().split() if len(sys.argv) > 1 else open(os.path.join(os.path.dirname(os.path.abspath(__file__)), "modified-projects.txt")).read().split()
for p in plist:
    d = os.path.join(R, "aosp-4.2.2", p)
    if os.path.isdir(d): res.append(scan(p, d, ["HEAD", "--not", "--remotes"]))
worst = 0
for r in res:
    flag = "HIGH" if r["high"] else ("files" if r["badfiles"] else ("info" if r["info"] else "ok"))
    if r["high"] or r["badfiles"]: worst = 1
    print("%-5s %-45s %9d B  %s %s %s" % (flag, r["label"], r["bytes"], r["high"] or "", r["info"] or "", ("BADFILES:" + ",".join(r["badfiles"][:4])) if r["badfiles"] else ""))
sys.exit(worst)
