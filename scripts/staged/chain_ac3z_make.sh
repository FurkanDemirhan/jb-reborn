#!/bin/sh
# ac3z = ac3y + C31..C34 (already committed in the tree): make only, after the ac3y images were copied out of jbr-out
# (ac3y.img). Images stay in jbr-out -> next session: copy (see chain_ac3xy.sh) + smoke + guest + corpus. Marker: ac3z.make
R=/Volumes/Android-Source; cd $R; A=$R/artifacts
while [ ! -f $A/logs/ac3y.img ] && ! grep -qs "not built" $A/logs/ac3y.done; do sleep 20; done
scripts/apply-overlay
scripts/dsh sh -c 'rm -f /work/src/out/target/product/qemu_arm/userdata.img /work/src/out/target/product/qemu_arm/system/build.prop /work/src/out/target/product/qemu_arm/obj/ETC/system_build_prop_intermediates/build.prop'
LOG=$A/logs/R6-qemu_arm-ac3z.log
scripts/dsh env JBR_LUNCH=jbr_qemu_arm-eng /work/scripts/jbr-make systemimage userdataimage ramdisk > "$LOG" 2>&1
if grep -q "^make: \*\*\*" "$LOG"; then grep "error:" "$LOG" | head -20 | cut -c1-200 > $A/logs/ac3z.err; echo IMG-FAILED > $A/logs/ac3z.make; else echo MAKE-OK > $A/logs/ac3z.make; fi
