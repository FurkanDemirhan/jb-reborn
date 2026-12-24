#!/bin/sh
# Download the pinned BCR release and unpack it into apk/ (run on the host before building; not in git).
# Source code of exactly this version: https://github.com/chenxiaolong/BCR/tree/v3.12
set -e
cd "$(dirname "$0")"; mkdir -p apk
V=3.12; SHA=8f568248a5e81751631fb42d846f2230e585aae7c24f9ecc4912e18880cb53b6
[ "$(shasum -a 256 apk/bcr.zip 2>/dev/null | cut -d' ' -f1)" = $SHA ] || curl -sfL -m 900 -o apk/bcr.zip https://github.com/chenxiaolong/BCR/releases/download/v$V/BCR-$V-release.zip
[ "$(shasum -a 256 apk/bcr.zip | cut -d' ' -f1)" = $SHA ] || { echo "BAD sha256"; rm -f apk/bcr.zip; exit 1; }
unzip -qop apk/bcr.zip system/priv-app/com.chiller3.bcr/app-release.apk > apk/BCR.apk
unzip -qop apk/bcr.zip LICENSE > apk/LICENSE
unzip -qop apk/BCR.apk lib/armeabi-v7a/libandroidx.graphics.path.so > apk/libandroidx.graphics.path.so
echo "OK BCR $V"
