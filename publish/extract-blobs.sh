#!/bin/bash
# Fill vendor/samsung/goldenve3g/proprietary/ from YOUR OWN stock firmware (the blobs are never published).
# usage: publish/extract-blobs.sh adb            pull every file in publish/proprietary-files.txt from a connected stock-ROM phone (needs adb, root not required for /system reads)
#        publish/extract-blobs.sh DIR            copy from an unpacked stock system dump (DIR contains system/ ...; e.g. a mounted system.img)
# Missing files are reported, not fatal. Entries are paths relative to the device root (system/bin/atcmdsrv, ...).
set -u
here=$(cd "$(dirname "$0")" && pwd); list=$here/proprietary-files.txt
out=${JBR_SRC:-$here/../aosp-4.2.2}/vendor/samsung/goldenve3g/proprietary
src=${1:?usage: extract-blobs.sh adb|DIR}
miss=0; ok=0
while read -r f; do
  case "$f" in ''|\#*) continue;; esac
  mkdir -p "$out/$(dirname "$f")"
  if [ "$src" = adb ]; then adb pull "/$f" "$out/$f" >/dev/null 2>&1; else cp -p "$src/$f" "$out/$f" 2>/dev/null; fi
  if [ -s "$out/$f" ]; then ok=$((ok+1)); else echo "missing: $f"; miss=$((miss+1)); fi
done < "$list"
echo "extracted $ok, missing $miss -> $out"
