#!/bin/sh
# C27+C28 image ac3x: apply after the ac3w images were copied out of jbr-out, make in parallel with the ac3w corpus run,
# swap images after ac3w.done, then smoke + guest test (T3.jar: C27/C28 probes) + fast corpus vs ac3w
R=/Volumes/Android-Source; cd $R
while [ ! -f artifacts/logs/ac3w.img ]; do sleep 20; done
python3 artifacts/scratch/c27/apply_c27.py > artifacts/logs/apply-c27.out 2>&1 || { echo APPLY27-FAILED > artifacts/logs/ac3x.done; exit 1; }
python3 artifacts/scratch/c28/apply_c28.py > artifacts/logs/apply-c28.out 2>&1 || { echo APPLY28-FAILED > artifacts/logs/ac3x.done; exit 1; }
cd aosp-4.2.2
for d in frameworks/base libcore; do (cd $d; [ "$(git branch --show-current)" = jbr-dev ] || echo "WARN $d not on jbr-dev"; git add -A; git commit -q -m "C27/C28: in-process media session API 21 + A10 MediaMetadata, Theme.getResources, usage-ranked stub bodies (Typeface weight, Path animators, getClipToPadding ...), Java 7 Closeable on JDK classes, FileLock close; Conscrypt class names for the 4.2 TLS socket (OkHttp platform detection + SNI)

Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>"; echo "$d $(git log --oneline -1 | cut -c1-12)")
done
cd $R
(scripts/export-patches > artifacts/logs/export-c27.out 2>&1; echo export=$? >> artifacts/logs/export-c27.out) &
scripts/apply-overlay || exit 1
scripts/dsh sh -c 'rm -f /work/src/out/target/product/qemu_arm/userdata.img /work/src/out/target/product/qemu_arm/system/build.prop /work/src/out/target/product/qemu_arm/obj/ETC/system_build_prop_intermediates/build.prop'
LOG="$R/artifacts/logs/R6-qemu_arm-ac3x.log"
scripts/dsh env JBR_LUNCH=jbr_qemu_arm-eng /work/scripts/jbr-make systemimage userdataimage ramdisk > "$LOG" 2>&1
if grep -q "^make: \*\*\*" "$LOG"; then echo IMG-FAILED > artifacts/logs/ac3x.done; grep "error:" "$LOG" | head -20 | cut -c1-200 > artifacts/logs/ac3x.err; exit 1; fi
echo MAKE-OK > artifacts/logs/ac3x.make
while [ ! -f artifacts/logs/ac3w.done ]; do sleep 20; done
docker run --rm --platform linux/amd64 -v jbr-out:/o -v "$R/artifacts:/a" jbr-builder sh -c '
  P=/o/target/product/qemu_arm; S=/o/host/linux-x86/bin/simg2img
  cp $P/ramdisk.img /a/qemu_arm/ramdisk.img
  for f in system userdata; do $S $P/$f.img /a/qemu_arm/$f.raw.img; done; cp /a/qemu_arm/userdata.raw.img /a/qemu_arm/userdata.pristine.img; ls -la /a/qemu_arm' > artifacts/logs/build-img-ac3x.out 2>&1
echo IMG-OK > artifacts/logs/ac3x.img
cp artifacts/scratch/jv3/T3.jar artifacts/scratch/jv3/T.jar
python3 scripts/smoke.py > artifacts/logs/smoke-ac3x.out 2>&1
(cd artifacts/scratch/jv3 && timeout 1200 python3 run.py > run-ac3x.out 2>&1)
python3 scripts/corpus-run.py --fast --base ac3w --tag ac3x > artifacts/logs/ac3x.out 2>&1
python3 scripts/crash-report.py ac3x > /dev/null 2>&1
echo FINISHED > artifacts/logs/ac3x.done
