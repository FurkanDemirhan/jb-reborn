#!/bin/sh
# Back up the flashable partitions of a device over adb (needs root: 'adb root', a rooted phone with su, or a custom recovery with adbd root).
# usage: sh scripts/port/dump-partitions.sh [OUT_DIR] [--all]
#   default  = boot, recovery, system, cache-less set (NO identity data).  --all also dumps efs/nvm/modem/persist (they contain the IMEI/serial/calibration:
#   keep them PRIVATE, never publish, never commit; you need them to restore a bricked radio).  Nothing is written to the device except /data/local/tmp scratch.
ALL=0; OUT=""
for a in "$@"; do [ "$a" = "--all" ] && ALL=1 || OUT=$a; done
OUT=${OUT:-artifacts/port/dump-$(date +%Y%m%d-%H%M)}; mkdir -p "$OUT"
adb get-state >/dev/null 2>&1 || { echo "no adb device"; exit 1; }
SU=""
if adb shell id | grep -q 'uid=0'; then :
elif adb shell 'su -c id' 2>/dev/null | grep -q 'uid=0'; then SU="su -c"
else adb root >/dev/null 2>&1; sleep 2; adb shell id | grep -q 'uid=0' || { echo "need root (adb root / su / a custom recovery). Without root use the vendor firmware package instead."; exit 1; }; fi
BN=$(adb shell 'ls -d /dev/block/platform/*/by-name /dev/block/by-name 2>/dev/null | head -1' | tr -d '\r')
[ -z "$BN" ] && { echo "no by-name directory; read /proc/partitions and /proc/mtd (collect-device-info.sh) and dump with explicit mmcblk/mtd names"; exit 1; }
echo "partition table: $BN"; adb shell "ls -l $BN" | tr -d '\r' > "$OUT/by-name.txt"
PRIV='^(efs|nvm|nvram|modemst[12]?|persist|protect_[fs]|radio|cpd|param|sec_efs|fsg|fsc|ssd|mdm|nvdata|nvcfg|proinfo|seccfg|expdb|frp|keystore|secro|ldfw|bootloader|sbl[0-9]?|tz|aboot|rpm|sbl|dsp|wcnss_.*|apnhlos|modem)$'
for p in $(awk '{print $(NF-2)}' "$OUT/by-name.txt" | sed 's/.*\///' | grep -v '^$'); do
  case "$p" in userdata|data|media|sdcard|cache|CACHE|USERDATA) continue;; esac
  if echo "$p" | grep -qiE "$PRIV" && [ $ALL = 0 ]; then echo "  skip $p (identity/radio/bootloader; use --all, keep private)"; continue; fi
  echo "  dump $p"; adb shell "$SU dd if=$BN/$p bs=1048576 2>/dev/null" > "$OUT/$p.img"
  [ -s "$OUT/$p.img" ] || { echo "    (empty, removed)"; rm -f "$OUT/$p.img"; }
done
(cd "$OUT" && for f in *.img; do shasum -a 256 "$f" 2>/dev/null || sha256sum "$f"; done > SHA256SUMS 2>/dev/null)
echo "Done: $OUT   (keep it; if you used --all it contains personal radio data: never publish it)"
