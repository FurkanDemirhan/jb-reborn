#!/bin/sh
# ac3x images are already built (C27+C28+C29) -> hold them; apply C30 and make ac3y in the background; after ac3w.done run the
# ac3x tests from the held images, then the ac3y tests. Markers: artifacts/logs/ac3x.{held,img,done}, ac3y.{make,img,done}.
R=/Volumes/Android-Source; cd $R
A=$R/artifacts
mkdir -p $A/qemu_arm_ac3x
docker run --rm --platform linux/amd64 -v jbr-out:/o -v "$A:/a" jbr-builder sh -c '
  P=/o/target/product/qemu_arm; S=/o/host/linux-x86/bin/simg2img
  cp $P/ramdisk.img /a/qemu_arm_ac3x/ramdisk.img
  for f in system userdata; do $S $P/$f.img /a/qemu_arm_ac3x/$f.raw.img; done; ls -la /a/qemu_arm_ac3x' > $A/logs/hold-ac3x.out 2>&1 || { echo HOLD-FAILED > $A/logs/ac3x.done; exit 1; }
echo HELD > $A/logs/ac3x.held
(
  if python3 scripts/staged/apply_c30.py > $A/logs/apply-c30.out 2>&1; then
    cd aosp-4.2.2
    for d in libcore system/core; do (cd $d; [ "$(git branch --show-current)" = jbr-dev ] || git checkout -q -B jbr-dev; git add -A; git commit -q -m "C30: J1f Arrays.stream/spliterator/setAll (+ JbrArrays in java8.jar: Stream.of, sorted()), toolbox chmod symbolic modes

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"; echo "$d $(git log --oneline -1 | cut -c1-12)")
    done
    cd $R
    scripts/export-patches > $A/logs/export-c30.out 2>&1
    scripts/apply-overlay
    scripts/dsh sh -c 'rm -f /work/src/out/target/product/qemu_arm/userdata.img /work/src/out/target/product/qemu_arm/system/build.prop /work/src/out/target/product/qemu_arm/obj/ETC/system_build_prop_intermediates/build.prop'
    LOG=$A/logs/R6-qemu_arm-ac3y.log
    scripts/dsh env JBR_LUNCH=jbr_qemu_arm-eng /work/scripts/jbr-make systemimage userdataimage ramdisk > "$LOG" 2>&1
    if grep -q "^make: \*\*\*" "$LOG"; then grep "error:" "$LOG" | head -20 | cut -c1-200 > $A/logs/ac3y.err; echo IMG-FAILED > $A/logs/ac3y.make; else echo MAKE-OK > $A/logs/ac3y.make; fi
  else
    echo APPLY30-FAILED > $A/logs/ac3y.make
  fi
) > $A/logs/chain-ac3y-make.out 2>&1 &
# ---- ac3x tests
while [ ! -f $A/logs/ac3w.done ]; do sleep 20; done
for f in ramdisk.img system.raw.img userdata.raw.img; do cp -c $A/qemu_arm_ac3x/$f $A/qemu_arm/$f; done
cp -c $A/qemu_arm/userdata.raw.img $A/qemu_arm/userdata.pristine.img
echo IMG-OK > $A/logs/ac3x.img
cp $A/scratch/jv3/T3.jar $A/scratch/jv3/T.jar
python3 scripts/smoke.py > $A/logs/smoke-ac3x.out 2>&1
(cd $A/scratch/jv3 && timeout 1200 python3 run.py > run-ac3x.out 2>&1)
python3 scripts/corpus-run.py --fast --base ac3w --tag ac3x > $A/logs/ac3x.out 2>&1
python3 scripts/crash-report.py ac3x > /dev/null 2>&1
echo FINISHED > $A/logs/ac3x.done
# ---- ac3y tests
while [ ! -f $A/logs/ac3y.make ]; do sleep 20; done
grep -q MAKE-OK $A/logs/ac3y.make || { echo "ac3y not built: $(cat $A/logs/ac3y.make)" > $A/logs/ac3y.done; exit 1; }
docker run --rm --platform linux/amd64 -v jbr-out:/o -v "$A:/a" jbr-builder sh -c '
  P=/o/target/product/qemu_arm; S=/o/host/linux-x86/bin/simg2img
  cp $P/ramdisk.img /a/qemu_arm/ramdisk.img
  for f in system userdata; do $S $P/$f.img /a/qemu_arm/$f.raw.img; done; cp /a/qemu_arm/userdata.raw.img /a/qemu_arm/userdata.pristine.img; ls -la /a/qemu_arm' > $A/logs/build-img-ac3y.out 2>&1
echo IMG-OK > $A/logs/ac3y.img
python3 scripts/smoke.py > $A/logs/smoke-ac3y.out 2>&1
(cd $A/scratch/jv3 && timeout 1200 python3 run.py > run-ac3y.out 2>&1)
python3 scripts/corpus-run.py --fast --base ac3x --tag ac3y > $A/logs/ac3y.out 2>&1
python3 scripts/crash-report.py ac3y > /dev/null 2>&1
echo FINISHED > $A/logs/ac3y.done
