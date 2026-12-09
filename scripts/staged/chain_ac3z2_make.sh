#!/bin/sh
# ac3z2 = ac3z + C36 (camera2 skeleton) + C37 (FontFamily): apply + commit after ac3z.make, then make only (images replace the
# untested ac3z images in jbr-out; ac3z2 is a superset). Marker: artifacts/logs/ac3z2.make
R=/Volumes/Android-Source; cd $R; A=$R/artifacts
while [ ! -f $A/logs/ac3z.make ]; do sleep 15; done
python3 scripts/staged/apply_c36.py > $A/logs/apply-c36.out 2>&1 && python3 scripts/staged/apply_c37.py > $A/logs/apply-c37.out 2>&1 || { echo APPLY-FAILED > $A/logs/ac3z2.make; exit 1; }
(cd aosp-4.2.2/frameworks/base && git add -A && git commit -q -m "C36/C37: camera2 skeleton + A10 key constants (CameraX links); hidden FontFamily + Typeface.createFromFamiliesWithDefault (AndroidX font resources)

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>")
scripts/export-patches > $A/logs/export-c37.out 2>&1
scripts/apply-overlay
scripts/dsh sh -c 'rm -f /work/src/out/target/product/qemu_arm/userdata.img /work/src/out/target/product/qemu_arm/system/build.prop /work/src/out/target/product/qemu_arm/obj/ETC/system_build_prop_intermediates/build.prop'
LOG=$A/logs/R6-qemu_arm-ac3z2.log
scripts/dsh env JBR_LUNCH=jbr_qemu_arm-eng /work/scripts/jbr-make systemimage userdataimage ramdisk > "$LOG" 2>&1
if grep -q "^make: \*\*\*" "$LOG"; then grep "error:" "$LOG" | head -20 | cut -c1-200 > $A/logs/ac3z2.err; echo IMG-FAILED > $A/logs/ac3z2.make; else echo MAKE-OK > $A/logs/ac3z2.make; fi
