#!/bin/bash
# ART ladder rung R0 (docs/spikes/ART2-ladder.md): extra read-only reference trees ART 5.1 needs that ref/android-5.1 lacks.
# Shallow clones of tag android-5.1.1_r38 into ref/android-5.1/<path>; sizes are logged (CLAUDE.md rule 8).
set -u
T=android-5.1.1_r38
cd "$(dirname "$0")/.."
for p in external/libcxx external/libcxxabi external/libunwind external/compiler-rt external/valgrind external/gtest prebuilts/gcc/linux-x86/arm/arm-linux-androideabi-4.9; do
  d=ref/android-5.1/$p
  if [ -d "$d/.git" ] || [ -n "$(ls -A "$d" 2>/dev/null)" ]; then echo "have $p"; continue; fi
  mkdir -p "$d"
  B=$T; case "$p" in prebuilts/*) B=marshmallow-release;; esac   # prebuilts have branches, not tags (gcc 4.9 as shipped with M)
  git clone -q --depth 1 -b $B https://android.googlesource.com/platform/$p "$d" 2>&1 | tail -2
  rm -rf "$d/.git"
  echo "fetched $p $(du -sh "$d" | cut -f1)"
done
