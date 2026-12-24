#!/bin/bash
# Download the sources in sources.txt and unpack them to DEST/{pdfium,deps/*}. usage: fetch.sh DL_DIR DEST (both new or empty)
set -e
H=$(cd "$(dirname "$0")" && pwd); DL=$1; DEST=$2
mkdir -p "$DL" "$DEST/deps"
grep -v '^#' "$H/sources.txt" | while read -r n url rev want; do
  d=$DEST/deps/$n; [ $n = pdfium ] && d=$DEST/pdfium
  [ -d "$d" ] && continue
  curl -sSfL -o "$DL/$n-$rev.tar.gz" "$url/+archive/$rev.tar.gz"
  mkdir "$d" && tar -xzf "$DL/$n-$rev.tar.gz" -C "$d"
  got=$(cd "$d" && find . -type f | LC_ALL=C sort | tr '\n' '\0' | xargs -0 shasum -a 256 | shasum -a 256 | cut -c1-64)
  [ "$got" = "$want" ] || { echo "CHECKSUM MISMATCH $n: $got" >&2; exit 1; }
done
echo fetched
