#!/bin/bash
# Update the GitHub copy of JB-Reborn in one go. Needs a NEW personal access token (the old one is revoked).
#   usage:  GH_TOKEN=<token> publish/update-github.sh            # or run it without GH_TOKEN: it asks (hidden input)
#           publish/update-github.sh --dry-run                    # build + scrub + scan, no network, no token needed
# What it does: (1) git archive HEAD of the umbrella repo -> scrub (device serial, local user/host, e-mail) -> scan for secrets,
#   (2) clone FurkanDemirhan/jb-reborn, replace its content with the scrubbed tree, commit with the SAME author as its last commit, push,
#   (3) push new commits of aosp-4.2.2/device/samsung/goldenve3g to FurkanDemirhan/android_device_samsung_goldenve3g (default branch).
# The token goes only into an http.extraheader on the command line (nothing in .git/config, nothing on disk). Never commit the token.
set -euo pipefail
cd "$(dirname "$0")/.."
OWNER=FurkanDemirhan; REPO=jb-reborn; DEVREPO=android_device_samsung_goldenve3g
DRY=0; [ "${1:-}" = "--dry-run" ] && DRY=1
W=$(mktemp -d /tmp/jbr-publish.XXXXXX); trap 'rm -rf "$W"' EXIT

echo "1/4 archive + scrub"
SHA=$(git rev-parse HEAD)   # pinned once: archive and commit message must describe the same commit
mkdir "$W/src"; git archive "$SHA" | tar -x -C "$W/src"
# serial, local macOS user name, personal e-mail -> placeholders (same as the earlier publications)
{ find "$W/src" -type f -size -80000k -print0 | xargs -0 grep -IlE '<DEVICE_SERIAL>|user|furkan\.demirhan\.dev@gmail\.com' 2>/dev/null || true; } | while read -r f; do
  perl -pi -e 's/<DEVICE_SERIAL>/<DEVICE_SERIAL>/g; s/user/user/g; s/furkan\.demirhan\.dev\@gmail\.com/noreply\@users.noreply.github.com/g' "$f"
done

echo "2/4 scan for secrets"
bad=0
for pat in '<DEVICE_SERIAL>' 'user' 'gmail\.com' 'ghp_[A-Za-z0-9]{20}' 'github_pat_[A-Za-z0-9_]{20}' 'gh[ousr]_[A-Za-z0-9]{30}' 'AKIA[0-9A-Z]{12}' 'BEGIN (RSA|OPENSSH|EC|DSA) PRIVATE' 'IMEI[^0-9]{0,12}[0-9]{14,15}'; do
  hits=$(grep -rIlE "$pat" "$W/src" 2>/dev/null | grep -vE '/overlay/external/(libvpx_vp9|libopus)/AUTHORS$' || true); n=$(printf '%s' "$hits" | grep -c . || true)
  echo "   $pat: $n files"; [ "$n" != 0 ] && { printf '%s\n' "$hits" | head -3 | sed "s#$W/src/#      #"; bad=1; }
done
{ find "$W/src" \( -name '*.pem' -o -name '*.key' -o -name '*.jks' -o -name '*.keystore' -o -name '*.p12' -o -name '*.img' -o -name '*.ipsw' \) | head -3 | sed "s#$W/src/#   forbidden file: #"; } > "$W/forbidden"; cat "$W/forbidden"
[ -s "$W/forbidden" ] && bad=1
if [ $bad = 1 ]; then echo "STOP: the scan found something above. Fix it (or extend the scrub) and run again."; exit 3; fi
echo "   clean; $(find "$W/src" -type f | wc -l | tr -d ' ') files, $(du -sh "$W/src" | cut -f1)"
if [ $DRY = 1 ]; then echo "dry run done (nothing pushed)."; exit 0; fi

if [ -z "${GH_TOKEN:-}" ]; then read -rsp "GitHub token (hidden): " GH_TOKEN; echo; fi
H="Authorization: basic $(printf 'x-access-token:%s' "$GH_TOKEN" | base64 | tr -d '\n')"
git_gh() { git -c "http.extraheader=$H" "$@"; }

echo "3/4 umbrella repo $OWNER/$REPO"
git_gh clone -q "https://github.com/$OWNER/$REPO.git" "$W/repo"
AN=$(git -C "$W/repo" log -1 --format=%an); AE=$(git -C "$W/repo" log -1 --format=%ae)
rsync -a --delete --exclude=.git "$W/src/" "$W/repo/"
cd "$W/repo"; git add -A
if git diff --cached --quiet; then echo "   nothing changed"; else
  MSG="Sync to $(git -C "$OLDPWD" rev-parse --short "$SHA"): $(git -C "$OLDPWD" log -1 --format=%s "$SHA" | cut -c1-70)"
  GIT_AUTHOR_NAME="$AN" GIT_AUTHOR_EMAIL="$AE" GIT_COMMITTER_NAME="$AN" GIT_COMMITTER_EMAIL="$AE" git commit -q -m "$MSG"
  git_gh push -q origin HEAD; echo "   pushed: $MSG"
fi
cd "$OLDPWD"

echo "4/4 device tree $OWNER/$DEVREPO"
D=aosp-4.2.2/device/samsung/goldenve3g
LOCAL=$(git -C $D log --format='%ae %ce' | grep -cE 'user|\.local' || true)   # not grep -q: with pipefail its early exit counted as "nothing found"
if [ "$LOCAL" != 0 ]; then
  echo "   skipped: its commits carry the local computer name; rewrite the authors in an export clone first"
elif [ -d $D/.git ]; then
  BR=$(git_gh ls-remote --symref "https://github.com/$OWNER/$DEVREPO.git" HEAD | awk '/^ref:/ {sub("refs/heads/","",$2); print $2; exit}')
  git_gh -C $D push -q "https://github.com/$OWNER/$DEVREPO.git" "jbr-dev:${BR:-main}" && echo "   pushed jbr-dev -> ${BR:-main}" || echo "   device tree push refused (diverged?): do it by hand"
fi
echo "done. Revoke the token on GitHub when finished."
