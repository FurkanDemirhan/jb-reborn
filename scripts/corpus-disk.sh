#!/bin/sh
# Build artifacts/corpus-fat32.img: an MBR disk with one FAT32 partition holding corpus/apks (QEMU's fat: driver is FAT16, max ~516 MB).
# The guest mounts it exactly like the old virtual disk (vfat on /dev/block/vdc1). Rebuilt by corpus-run.py when corpus/apks changes.
set -e
R=$(cd "$(dirname "$0")/.." && pwd)
MB=$(( $(du -sm "$R/corpus/apks" | cut -f1) * 115 / 100 + 64 ))
docker run --rm -v "$R/corpus/apks:/apks:ro" -v "$R/artifacts:/o" alpine sh -c "
  apk add -q dosfstools mtools sfdisk >/dev/null
  rm -f /o/corpus-fat32.img.tmp && truncate -s ${MB}M /o/corpus-fat32.img.tmp
  echo 'start=2048, type=c' | sfdisk -q /o/corpus-fat32.img.tmp
  mkfs.vfat -F 32 -n CORPUS --offset 2048 /o/corpus-fat32.img.tmp >/dev/null
  mcopy -i /o/corpus-fat32.img.tmp@@1M /apks/* ::/
  mv /o/corpus-fat32.img.tmp /o/corpus-fat32.img"
echo "corpus disk: $MB MB -> $R/artifacts/corpus-fat32.img"
