#!/bin/sh
# Sparse, depth-1 fetch of the Android 4.4.4_r2 DocumentsUI + ExternalStorageProvider sources into ref/android-4.4-saf/fb (about 2 MB; ref/ is not in git).
set -e
D="$(cd "$(dirname "$0")/../.." && pwd)/ref/android-4.4-saf/fb"
mkdir -p "$D"; cd "$D"
[ -d .git ] || git init -q .
git remote get-url origin >/dev/null 2>&1 || git remote add origin https://android.googlesource.com/platform/frameworks/base
git config core.sparseCheckout true
printf 'packages/DocumentsUI\npackages/ExternalStorageProvider\n' > .git/info/sparse-checkout
git fetch --depth 1 --filter=blob:none origin refs/tags/android-4.4.4_r2
git checkout -q FETCH_HEAD
ls packages
