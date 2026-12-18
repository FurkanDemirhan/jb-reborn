#!/bin/sh
# precheck-fw.sh: the compile checks that failed r81/r82/r85, in one command (about 5-8 min). Run ONLY while no image chain is running (shares the jbr-out-art volume).
#   covers: doclava api stubs (error 110 hidden return types), framework, framework-compat, services, core (libcore), telephony-common, the host layoutlib bridge (AttributeSet implementors)
# usage: scripts/precheck-fw.sh   -> prints PRECHECK OK or the error lines
cd "$(dirname "$0")/.."
LOG=/tmp/precheck-fw.log
JBR_SRC=$PWD/aosp-art JBR_OUT=jbr-out-art scripts/dsh env JBR_LUNCH=jbr_qemu_arm-eng JBR_JOBS=6 /work/scripts/jbr-make -k \
  out/target/common/docs/api-stubs-timestamp framework framework-compat services core telephony-common layoutlib > $LOG 2>&1
if grep -E "error:|error 1[0-9][0-9]:|\*\*\* \[" $LOG | grep -v "^make: \*\*\* \[.*Error 45\]" | head -20 | grep -q . || grep -q "error 110" $LOG; then
  grep -E "error:|error 1[0-9][0-9]:|\*\*\* \[" $LOG | sort -u | head -30; echo "PRECHECK FAILED (full log $LOG)"; exit 1
fi
echo PRECHECK OK
