#!/bin/sh
# C26 image ac3w: make now (parallel to the ac3v corpus run), swap images only after ac3v.done, then smoke + guest test + fast corpus vs ac3v
R=/Volumes/Android-Source; cd $R
scripts/apply-overlay || exit 1
scripts/dsh sh -c 'rm -f /work/src/out/target/product/qemu_arm/userdata.img /work/src/out/target/product/qemu_arm/system/build.prop /work/src/out/target/product/qemu_arm/obj/ETC/system_build_prop_intermediates/build.prop'
LOG="$R/artifacts/logs/R6-qemu_arm-ac3w.log"
scripts/dsh env JBR_LUNCH=jbr_qemu_arm-eng /work/scripts/jbr-make systemimage userdataimage ramdisk > "$LOG" 2>&1
if grep -q "^make: \*\*\*" "$LOG"; then echo IMG-FAILED > artifacts/logs/ac3w.done; grep "error:" "$LOG" | head -20 | cut -c1-200 > artifacts/logs/ac3w.err; exit 1; fi
echo MAKE-OK > artifacts/logs/ac3w.make
while [ ! -f artifacts/logs/ac3v.done ]; do sleep 20; done
docker run --rm --platform linux/amd64 -v jbr-out:/o -v "$R/artifacts:/a" jbr-builder sh -c '
  P=/o/target/product/qemu_arm; S=/o/host/linux-x86/bin/simg2img
  cp $P/ramdisk.img /a/qemu_arm/ramdisk.img
  for f in system userdata; do $S $P/$f.img /a/qemu_arm/$f.raw.img; done; cp /a/qemu_arm/userdata.raw.img /a/qemu_arm/userdata.pristine.img; ls -la /a/qemu_arm' > artifacts/logs/build-img-ac3w.out 2>&1
echo IMG-OK > artifacts/logs/ac3w.img
python3 scripts/smoke.py > artifacts/logs/smoke-ac3w.out 2>&1
(cd artifacts/scratch/jv3 && timeout 1200 python3 run.py > run-ac3w.out 2>&1)
python3 scripts/corpus-run.py --fast --base ac3v --tag ac3w > artifacts/logs/ac3w.out 2>&1
python3 scripts/crash-report.py ac3w > /dev/null 2>&1
echo FINISHED > artifacts/logs/ac3w.done
