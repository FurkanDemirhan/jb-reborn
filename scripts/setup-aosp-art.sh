#!/bin/sh
# Create the ART 5.1 source tree `aosp-art/` from a patched aosp-4.2.2 checkout (run AFTER scripts/apply-patches).
#   aosp-art = copy of aosp-4.2.2 (with our jbr-dev commits) + publish/art/aosp-art.diff.xz (libcore of Android 5.1, ART glue, jbr-legacy-net, ...)
# Needs the reference trees (scripts/sync-ref android-5.1 ...) for the ART sources themselves: see docs/BUILD-ART-IMAGE.md.
set -e
R=$(cd "$(dirname "$0")/.." && pwd); SRC=${JBR_SRC:-$R/aosp-4.2.2}; DST=${JBR_ART_DIR:-$R/aosp-art}
[ -d "$SRC/.repo" ] || [ -d "$SRC/frameworks/base" ] || { echo "no AOSP checkout at $SRC (run repo sync + scripts/apply-patches first)"; exit 1; }
[ -e "$DST" ] && { echo "$DST exists; remove it first"; exit 1; }
echo "copying $SRC -> $DST (use an APFS clone / reflink copy to save space: cp -c -R on macOS, cp --reflink=auto -a on btrfs/xfs)"
cp -c -R "$SRC" "$DST" 2>/dev/null || cp --reflink=auto -a "$SRC" "$DST" || cp -a "$SRC" "$DST"
xz -dc "$R/publish/art/aosp-art.diff.xz" | patch -p1 -s -d "$DST"
echo "aosp-art ready. Next: docs/BUILD-ART-IMAGE.md (build libart/dex2oat/libjavacore, then the device image)."
