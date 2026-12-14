#!/bin/sh
# Read-only fact sheet of an Android device over adb: everything needed to decide whether and how JB-Reborn can be ported.
# usage: scripts/port/collect-device-info.sh [OUT_DIR]     (device connected with USB debugging; nothing is written to the device)
OUT=${1:-artifacts/port/device-info-$(date +%Y%m%d-%H%M)}; mkdir -p "$OUT"
A="adb shell"
adb get-state >/dev/null 2>&1 || { echo "no adb device (enable Developer options > USB debugging)"; exit 1; }
run() { f=$1; shift; echo "== $f"; "$@" > "$OUT/$f.txt" 2>&1; }
run getprop            $A getprop
run cpuinfo            $A cat /proc/cpuinfo
run meminfo            $A cat /proc/meminfo
run version            $A cat /proc/version
run cmdline            $A cat /proc/cmdline
run partitions         $A cat /proc/partitions
run mounts             $A cat /proc/mounts
run mtd                $A cat /proc/mtd
run fstab              $A 'cat /fstab.* /system/etc/fstab* 2>/dev/null'
run by-name            $A 'ls -l /dev/block/platform/*/by-name /dev/block/by-name 2>/dev/null'
run modules            $A lsmod
run input-devices      $A cat /proc/bus/input/devices
run display            $A 'cat /sys/class/graphics/fb0/modes /sys/class/graphics/fb0/virtual_size 2>/dev/null; dumpsys display | head -40'
run packages           $A 'pm list packages -f'
run mdm-candidates     $A 'pm list packages | grep -iE "mdm|knox|device.?admin|meb|fatih|eba|kiosk|lock|policy|afw"'
run build-fingerprint  $A getprop ro.build.fingerprint
run ls-system          $A 'ls -l / /system /system/lib /system/lib/hw /system/vendor /system/vendor/lib 2>/dev/null'
run sensors            $A 'dumpsys sensorservice | head -60'
run wifi-bt            $A 'ls /sys/class/net; getprop | grep -iE "wifi|wlan|bt\."; lsmod | grep -iE "wlan|8188|8723|bcm|mlan|rtl|ath"'
run dmesg              $A 'dmesg 2>/dev/null | head -400'
run iomem              $A 'cat /proc/iomem 2>/dev/null | head -80'
run hal-libs           $A 'ls -l /system/lib/hw /vendor/lib/hw /system/vendor/lib/hw 2>/dev/null'
run root-state         $A 'id; which su; getprop ro.secure; getprop ro.debuggable; getprop ro.boot.verifiedbootstate; getprop ro.boot.flash.locked'
adb pull /proc/config.gz "$OUT/config.gz" >/dev/null 2>&1 && echo "== kernel config.gz pulled"
# PRIVACY: this folder is meant to be shared with the people/agents who port the device -> drop serials, IMEI, MACs, accounts, fingerprints of the owner
for f in "$OUT"/*.txt; do
  sed -E -e 's/(serialno|serial|imei|meid|esn|android_id|bt\.addr|wifi\.addr|macaddr)([^]]*\]: \[)[^]]+/\1\2<redacted>/I' \
         -e 's/([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}/<mac>/g' -e 's/[0-9]{15}/<imei?>/g' "$f" > "$f.tmp" && mv "$f.tmp" "$f"
done
echo; echo "Done: $OUT"; echo "Chip:    $(grep -m1 -iE 'hardware|model name' $OUT/cpuinfo.txt)"
echo "Android: $(grep -m1 ro.build.version.release $OUT/getprop.txt)  SDK: $(grep -m1 ro.build.version.sdk $OUT/getprop.txt)"
echo "ABI:     $(grep -m1 ro.product.cpu.abi\] $OUT/getprop.txt)   Platform: $(grep -m1 'ro.board.platform' $OUT/getprop.txt)"
echo "Next: sh scripts/port/dump-partitions.sh   (back up boot/recovery/system first), then python3 scripts/port/gen-device-tree.py $OUT --boot <dump>/boot.img"
