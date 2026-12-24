#!/bin/sh
# Download the pinned APKs of apps.lock into apk/ and verify their sha256 (run on the host before building; APKs are not in git).
cd "$(dirname "$0")" || exit 1; mkdir -p apk; rc=0
grep -v '^#' apps.lock | while read name pkg ver url sha; do
  f=apk/$name.apk
  if [ ! -f "$f" ] || [ "$(shasum -a 256 "$f" 2>/dev/null | cut -d' ' -f1)" != "$sha" ]; then curl -sfL -m 900 -o "$f.part" "$url" && mv "$f.part" "$f"; fi
  got=$(shasum -a 256 "$f" | cut -d' ' -f1)
  if [ "$got" = "$sha" ]; then
    rm -rf "apk/lib/$name"; mkdir -p "apk/lib/$name"; unzip -qjo "$f" 'lib/armeabi-v7a/*.so' -d "apk/lib/$name" 2>/dev/null || rm -rf "apk/lib/$name"
    echo "OK   $name ($pkg $ver)"; else echo "BAD  $name: sha256 $got != $sha"; rm -f "$f"; rc=1; fi
done; exit $rc
