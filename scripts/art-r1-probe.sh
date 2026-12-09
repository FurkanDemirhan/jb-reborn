#!/bin/sh
R=/w/ref/android-5.1
INC="-I$R/art/runtime -I$R/art/compiler -I$R/art -I$R/art/runtime/arch -I$R/libnativehelper/include -I$R/libnativehelper/include/nativehelper -I$R/system/core/include -I$R/system/core/libbacktrace/include -I$R/system/core/base/include -I$R/external/valgrind/main/include -I$R/external/valgrind/main -I$R/external/zlib -I$R/external/gtest/include -I$R/system/core/libziparchive/include -I$R/external/libselinux/include -I$R/external/icu/icu4c/source/common"
for f in runtime/utils.cc runtime/dex_file.cc runtime/runtime.cc compiler/driver/compiler_driver.cc dex2oat/dex2oat.cc; do
  echo "== $f"
  g++-4.8 -std=gnu++11 -fsyntax-only -DART_TARGET_ANDROID=0 -DART_BASE_ADDRESS=0x60000000 -DART_DEFAULT_GC_TYPE_IS_CMS -DIMT_SIZE=64 -D__STDC_FORMAT_MACROS -D__STDC_CONSTANT_MACROS -DART_USE_PORTABLE_COMPILER=0 -D__linux__ -D_FILE_OFFSET_BITS=64 -include limits.h -I$R/art/sigchainlib $INC $R/art/$f 2>&1 | grep -E "error|fatal" | head -4
done
