# Sourced in the guest: boot class path and the arm64 boot image (compiled once per boot by the on-target dex2oat).
export PATH=/sbin:/system/bin LD_LIBRARY_PATH=/system/lib ANDROID_ROOT=/system ANDROID_DATA=/data
. /bcp.sh
boot_image() {
  F=/system/framework; [ -s $F/arm64/boot.art ] && return 0
  A=""; for j in $(echo $BOOTCLASSPATH | /sbin/busybox tr : ' '); do A="$A --dex-file=$j --dex-location=$j"; done
  t0=$(/sbin/busybox date +%s)
  dex2oat $A $IMAGE_CLASSES --oat-file=$F/arm64/boot.oat --oat-location=$F/arm64/boot.oat --image=$F/arm64/boot.art --base=0x70000000 \
    --instruction-set=arm64 --instruction-set-features=default --runtime-arg -Xms64m --runtime-arg -Xmx512m
  rc=$?; echo "dex2oat rc=$rc $(($(/sbin/busybox date +%s) - t0)) s $(/sbin/busybox ls -l $F/arm64/boot.oat)"
  [ $rc = 0 ] || /sbin/busybox timeout 2 /sbin/busybox cat /dev/log/main | /sbin/busybox strings | /sbin/busybox grep -v -E "^dex2oat$|Skipping class|SurfaceFlinger|trace file" |
    /sbin/busybox grep -B3 -A3 -m6 -E "Check failed|rror|Exception|Abort|annot|Failed" | /sbin/busybox cut -c1-250
  return $rc
}
