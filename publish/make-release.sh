#!/bin/bash
# Make a GitHub release like v2026.12.09: patches tarball (patches + overlay + kernel-patches), aosp-art.diff.xz, the two manifests.
#   usage: GH_TOKEN=<token> publish/make-release.sh [--dry-run]     run publish/update-github.sh first (the tag points at main)
# Everything is scrubbed like update-github.sh (serial, local user, e-mail). No blobs, no images. Token only in curl headers.
set -euo pipefail
cd "$(dirname "$0")/.."
OWNER=FurkanDemirhan; REPO=jb-reborn; D=$(date +%Y-%m-%d); TAG="v${D//-/.}"; DRY=0; [ "${1:-}" = "--dry-run" ] && DRY=1
NAME="JB-Reborn $D (${RELNOTE_IMAGE:-r101} sources)"
W=$(mktemp -d /private/tmp/jbr-release.XXXXXX)
SHA=$(git rev-parse HEAD); mkdir "$W/src"; git archive "$SHA" | tar -x -C "$W/src"
scrub() { perl -pi -e 's/<DEVICE_SERIAL>/<DEVICE_SERIAL>/g; s/user/user/g; s/furkan\.demirhan\.dev\@gmail\.com/noreply\@users.noreply.github.com/g' "$@"; }
{ find "$W/src" -type f -size -80000k -print0 | xargs -0 grep -IlE '<DEVICE_SERIAL>|user|furkan\.demirhan\.dev@gmail\.com' 2>/dev/null || true; } | while read -r f; do scrub "$f"; done
A="$W/assets"; mkdir "$A"
tar -czf "$A/jbr-patches-$D.tar.gz" -C "$W/src" patches overlay kernel-patches
cp "$W/src/publish/manifests/default.xml" "$A/jbr-default-manifest.xml"; cp "$W/src/publish/local_manifests/jbr.xml" "$A/jbr-local-manifest.xml"
xz -dc publish/art/aosp-art.diff.xz > "$W/art.diff"; scrub "$W/art.diff"; xz -9 -T4 -c "$W/art.diff" > "$A/aosp-art.diff.xz"
bad=0
for pat in '<DEVICE_SERIAL>' 'user' 'gmail\.com' 'gh[pousr]_[A-Za-z0-9]{30}' 'github_pat_' 'BEGIN (RSA|OPENSSH|EC|DSA) PRIVATE'; do
  n=$({ tar -xzOf "$A/jbr-patches-$D.tar.gz" | grep -aEc "$pat" || true; }); m=$({ grep -aEc "$pat" "$W/art.diff" || true; })
  echo "   $pat: tarball $n, diff $m"; [ "$n" != 0 ] || [ "$m" != 0 ] && bad=1
done
ls -l "$A" | awk 'NR>1 {printf "   %-34s %.1f MB\n", $9, $5/1048576}'
[ $bad = 0 ] || { echo "STOP: secret-like text in the assets"; exit 3; }
BODY="Patches (our commits for every AOSP project, as git-am patches), overlay, kernel patch library, the local manifest (device tree + upstream kernel), the AOSP default manifest and aosp-art.diff.xz (the ART 5.1 tree as a diff against the patched AOSP 4.2.2 tree). Build recipe: docs/BUILD-ART-IMAGE.md. No proprietary vendor blobs and no flashable images (they contain Samsung blobs).

State at this release (source commit ${SHA:0:7}): image r101 on the GT-I8200, phone self-test 10,306 checks, 319 of 375 corpus apps start cleanly (QEMU), 83.8% of the Android 10 public API present and 5,029 of 6,550 calls identical to real Android 10 (chart in the README). New since 2026-12-09: Android 10 behaviour checks and signature checks, real value classes for print/audio/keystore/text-classifier/companion/BLE scan records, profile-guided AOT, Settings > JB-Reborn > Compatibility (API level shown to apps, system-wide or per app, off by default), scripts/cycle (build/flash/test loop), Apple TV 3 research and port prompt (docs/DEVICE-RESEARCH-APPLETV3.md)."
if [ $DRY = 1 ]; then echo "dry run done (nothing published): tag $TAG, name '$NAME'"; exit 0; fi
: "${GH_TOKEN:?set GH_TOKEN}"
api() { curl -sS -H "Authorization: Bearer $GH_TOKEN" -H "Accept: application/vnd.github+json" "$@"; }
if api "https://api.github.com/repos/$OWNER/$REPO/releases/tags/$TAG" | grep -q '"id"'; then echo "release $TAG already exists"; exit 4; fi
JSON=$(python3 -c "import json,sys; print(json.dumps({'tag_name':sys.argv[1],'target_commitish':'main','name':sys.argv[2],'body':sys.argv[3],'draft':False,'prerelease':False}))" "$TAG" "$NAME" "$BODY")
REL=$(api -X POST "https://api.github.com/repos/$OWNER/$REPO/releases" -d "$JSON")
ID=$(printf '%s' "$REL" | python3 -c "import sys,json; print(json.load(sys.stdin)['id'])")
echo "created release $TAG (id $ID)"
for f in "$A"/*; do
  api -X POST -H "Content-Type: application/octet-stream" --data-binary @"$f" "https://uploads.github.com/repos/$OWNER/$REPO/releases/$ID/assets?name=$(basename "$f")" | python3 -c "import sys,json; d=json.load(sys.stdin); print('   uploaded', d.get('name'), d.get('size'))"
done
echo "done: https://github.com/$OWNER/$REPO/releases/tag/$TAG"
