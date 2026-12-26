#!/bin/sh
# Inside the container: write the two patches from what differs between the overlay (/aosp) and aosp-art. usage: make-patches.sh > nothing
# 64bit-clean.patch = right for both word sizes (merge into the phone tree); arm64.patch = only for this test target.
ARM64="build/core/llvm_config.mk external/libpng/Android.mk frameworks/native/opengl/libs/Android.mk system/core/libcorkscrew/Android.mk
system/core/init/init.c system/core/init/property_service.c system/core/toolbox/Android.mk"
[ ! -f ${A:-/work/rom}/converted ] || { echo "tree holds the converted C++: its diff would end up in the patches. Edit the patches by hand."; exit 1; }
cd ${A:-/work/rom}/up || exit 1
files=$(find . -type f ! -path './jbr-a64/*' ! -path './device/*' ! -path './build/core/combo/*' ! -path './out/*' | sed 's#^\./##' | sort)
d() { if [ -f /w/aosp-art/$1 ]; then diff -u --label a/$1 --label b/$1 /w/aosp-art/$1 /aosp/$1; else diff -u --label /dev/null --label b/$1 /dev/null /aosp/$1; fi; }
: > /tmp/clean; : > /tmp/arm64
for f in $files; do case " $(echo $ARM64) " in *" $f "*) d $f >> /tmp/arm64;; *) d $f >> /tmp/clean;; esac; done
cp /tmp/clean /o/64bit-clean.patch; cp /tmp/arm64 /o/arm64.patch
