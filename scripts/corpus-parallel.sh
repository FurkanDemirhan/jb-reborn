#!/bin/sh
# Run the app corpus in N parallel QEMU VMs (each VM = 2 cores, 1 GB; this Mac has 10 cores) and merge the results.
# usage: scripts/corpus-parallel.sh N TAG [IMAGES_DIR]     IMAGES_DIR default artifacts/qemu_art (ART) - use artifacts/qemu_arm for the Dalvik image
# env: CORPUS_ADAPTIVE=1 (default here) CORPUS_PRELAUNCH=120 CORPUS_SETTLE=45 ; CORPUS_SETUP="guest command after boot"; extra corpus-run args via CORPUS_ARGS (e.g. "--only pkg1,pkg2")
# Do not run while another VM is using the same IMAGES_DIR: each shard works on its own APFS clone (artifacts/<dir>_sI).
R=$(cd "$(dirname "$0")/.." && pwd); N=${1:-4}; TAG=${2:?tag}; SRC=${3:-$R/artifacts/qemu_art}
export CORPUS_ADAPTIVE=${CORPUS_ADAPTIVE:-1}
# a stale libart in the image gives ~100 false crashes (art58, art149): refuse it. qemu_arm (Dalvik) has no libart to compare
case $(basename "$SRC") in qemu_art) docker run --rm --platform linux/amd64 -v "$R/artifacts:/a:ro" jbr-builder sh -c 'debugfs -R "dump /lib/libart.so /tmp/x" /a/qemu_art/system.raw.img >/dev/null 2>&1; cmp /tmp/x /a/art/arm/libart.so' \
  || { echo "stale libart in $SRC: run scripts/art/inject-libart-qemu.sh first"; exit 1; };; esac
# rebuild the corpus disk ONCE here: shards that each rebuild it race on the temp file (art26 lost shard 1)
[ -f $R/artifacts/corpus-fat32.img ] && [ -z "$(find $R/corpus/apks -newer $R/artifacts/corpus-fat32.img | head -1)" ] || $R/scripts/corpus-disk.sh
i=0
while [ $i -lt $N ]; do
  D=${SRC}_s$i; mkdir -p $D
  for f in ramdisk.img system.raw.img userdata.pristine.img; do cp -c $SRC/$f $D/$f 2>/dev/null || cp $SRC/$f $D/$f; done
  cp -c $D/userdata.pristine.img $D/userdata.raw.img 2>/dev/null || cp $D/userdata.pristine.img $D/userdata.raw.img
  (cd $R && QEMU_IMAGES=$D python3 scripts/corpus-run.py --tag $TAG-s$i --shard $i/$N $CORPUS_ARGS > /tmp/corpus-$TAG-s$i.log 2>&1) &
  i=$((i+1)); sleep 20   # stagger the boots
done
wait
python3 - "$R" "$TAG" "$N" <<'PY'
import json, sys
R, tag, n = sys.argv[1], sys.argv[2], int(sys.argv[3]); out = []
for i in range(n):
    try: out += json.load(open("%s/corpus/run-%s-s%d.json" % (R, tag, i)))
    except Exception as e: print("shard", i, "missing:", e)
json.dump(out, open("%s/corpus/run-%s.json" % (R, tag), "w"), indent=1)
ok = lambda x: x.get("install") == "OK" and x.get("launch") == "ok" and not x.get("fatal") and x.get("foreground")
print("merged corpus/run-%s.json: %d apps, %d clean" % (tag, len(out), sum(ok(x) for x in out)))
PY
echo corpus-finished
