#!/bin/sh
# Friendly preflight for a JB-Reborn port: checks the tools and the disk, tells you what to fix, and prints the next steps.
# usage: sh scripts/port/setup.sh        (read-only; installs nothing)
ok=0; bad=0
chk() { # name, command, hint
  if sh -c "$2" >/dev/null 2>&1; then echo "  [ok]   $1"; ok=$((ok+1)); else echo "  [MISSING] $1  ->  $3"; bad=$((bad+1)); fi; }
echo "JB-Reborn port setup check ($(uname -s) $(uname -m))"
chk "git"            "git --version"            "install git"
chk "python3"        "python3 --version"        "install python 3.8+"
chk "xz"             "xz --version"             "install xz (brew install xz / apt install xz-utils)"
chk "adb"            "adb version"              "install Android platform-tools (https://developer.android.com/tools/releases/platform-tools)"
chk "docker daemon"  "docker info"              "install Docker (macOS: Colima + 'colima start --arch x86_64 --vm-type vz --vz-rosetta --cpu 8 --memory 24 --disk 400'; Linux: docker.io)"
chk "docker can run x86_64 images" "docker run --rm --platform linux/amd64 alpine true" "on Apple Silicon enable Rosetta in Colima/Docker; the 4.2.2 host tools are x86_64"
# disk space (GB free where the repo lives)
free=$(df -Pk . | awk 'NR==2{print int($4/1048576)}')
[ "$free" -ge 200 ] && { echo "  [ok]   free disk ${free} GB (need ~200)"; ok=$((ok+1)); } || { echo "  [MISSING] only ${free} GB free, need ~200 GB for AOSP + builds"; bad=$((bad+1)); }
# case-sensitive filesystem (AOSP needs it; macOS: create a case-sensitive APFS volume)
t=.jbr-case-$$; touch "$t" 2>/dev/null; if [ -e "$(echo $t | tr a-z A-Z)" ] && [ "$t" != "$(echo $t | tr a-z A-Z)" ]; then echo "  [MISSING] this filesystem is case-INsensitive  ->  put the work dir on a case-sensitive volume (macOS: Disk Utility > add APFS volume (Case-sensitive))"; bad=$((bad+1)); else echo "  [ok]   case-sensitive filesystem"; ok=$((ok+1)); fi; rm -f "$t"
mem=$( (sysctl -n hw.memsize 2>/dev/null || awk '/MemTotal/{print $2*1024}' /proc/meminfo) | awk '{print int($1/1073741824)}')
[ "${mem:-0}" -ge 16 ] && echo "  [ok]   RAM ${mem} GB" || echo "  [warn] RAM ${mem} GB (32 GB recommended; builds will be slow or fail)"
echo; echo "$ok ok, $bad to fix."
[ "$bad" -gt 0 ] && { echo "Fix the MISSING items and run this again."; exit 1; }
cat <<'TXT'

All good. Next steps:
  1. Connect the device (USB debugging on) and take the fact sheet:      sh scripts/port/collect-device-info.sh
  2. Back up the partitions (read docs/PORTING.md section 3 first):     sh scripts/port/dump-partitions.sh
  3. Inspect the stock boot image:                                      python3 scripts/port/bootimg.py artifacts/port/<dump>/boot.img
  4. Generate a device-tree skeleton:                                   python3 scripts/port/gen-device-tree.py artifacts/port/device-info-* --boot artifacts/port/<dump>/boot.img
  5. Then follow docs/PORTING.md from "Phase 4". Paste docs/PORTING-QUICKSTART-PROMPT.md into your AI agent to automate the rest.
TXT
