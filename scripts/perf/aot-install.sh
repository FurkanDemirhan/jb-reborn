#!/bin/bash
# AOT-compile an installed app on the Mac (host dex2oat against the device boot image) and install the oat on the phone.
# usage: scripts/perf/aot-install.sh PACKAGE [FILTER=speed]     (needs the A78 dex2oat: artifacts/art/bin/dex2oat built by scripts/art/run-host-build.sh)
R=$(cd "$(dirname "$0")/../.." && pwd); cd $R
P=$1; F=${2:-speed}
DEV=$(adb shell pm path $P | tr -d '\r' | head -1 | sed 's/^package://')
[ -n "$DEV" ] || { echo "no such package $P"; exit 1; }
mkdir -p artifacts/aot/apk artifacts/aot/out; adb pull $DEV artifacts/aot/apk/$P.apk >/dev/null 2>&1
NAME=$(echo "$DEV" | sed 's#^/##; s#/#@#g')@classes.dex
scripts/art/aot-app.sh artifacts/aot/apk/$P.apk $DEV $F artifacts/aot/out/$P > /tmp/aot-$P.log 2>&1 || { echo "$P: compile failed (see /tmp/aot-$P.log)"; exit 2; }
adb shell "am force-stop $P" >/dev/null 2>&1
adb push artifacts/aot/out/$P/$NAME /data/local/tmp/aot.oat >/dev/null 2>&1
adb shell "cp /data/local/tmp/aot.oat /data/dalvik-cache/arm/$NAME; rm -f /data/local/tmp/aot.oat"
echo "$P: $F oat installed ($(ls -la artifacts/aot/out/$P/$NAME | awk '{print $5}') bytes)"
