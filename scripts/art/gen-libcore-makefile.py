#!/usr/bin/env python3
"""ART R5a: compile the Android 5.1 libcore natives (libjavacore) + dalvikvm launcher for ARM with the same toolchain/shims as the libart build.
Output: scripts/art/Makefile.libcore (objects + link of libjavacore.so and dalvikvm). Run: scripts/art/run-libcore-build.sh"""
import os, re
R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
W = "/w/ref/android-5.1"; B = "/w/aosp-4.2.2/bionic"; P = "/w/aosp-4.2.2"
TC = W + "/prebuilts/gcc/linux-x86/arm/arm-linux-androideabi-4.9/bin/arm-linux-androideabi"
GCCINC = W + "/prebuilts/gcc/linux-x86/arm/arm-linux-androideabi-4.9/lib/gcc/arm-linux-androideabi/4.9.x-google/include"
SH = "/w/scripts/art/shim"
SYS = ("-nostdinc -isystem %s/xlocale -isystem %s/bionic -isystem %s -isystem %s/external/libcxx/include -isystem %s/external/libcxxabi/include "
       "-isystem %s/libc/include -isystem %s/libc/arch-arm/include -isystem %s/libc/kernel/common -isystem %s/libc/kernel/arch-arm -isystem %s/libm/include"
       % (SH, SH, GCCINC, W, W, B, B, B, B, B))
NAT = W + "/libcore/luni/src/main/native"
INC = " ".join("-I" + p for p in [SH, W + "/libcore/include", NAT, W + "/libcore/dalvik/src/main/native", W + "/libnativehelper/include/nativehelper", W + "/libnativehelper/include",
        W + "/system/core/include", W + "/external/icu/icu4c/source/common", W + "/external/icu/icu4c/source/i18n", P + "/external/openssl/include", P + "/external/expat/lib",
        P + "/external/zlib", P + "/external/fdlibm", W + "/art/runtime", W + "/art", W + "/external/valgrind/main/include", W + "/external/gtest/include"])
FL = ("-std=gnu++11 -fno-exceptions -fno-rtti -w -O2 -g0 -DNDEBUG -fPIC -fvisibility=hidden -DANDROID -DHAVE_ANDROID_OS "
      "-DHAVE_OFF64_T -DHAVE_SYS_UIO_H -D_FILE_OFFSET_BITS=64 -D__STDC_FORMAT_MACROS -D__STDC_CONSTANT_MACROS -march=armv7-a -mfloat-abi=softfp -mfpu=vfpv3-d16 "
      "-include %s/jbr_c99_compat.h -D_USING_LIBCXX -DOS_SHARED_LIB_FORMAT_STR=\\\"lib%%s.so\\\"" % SH)
def srclist(path):
    t = open(path).read().replace("\\\n", " ")
    m = re.search(r"LOCAL_SRC_FILES\s*:=\s*(.*)", t)
    return [x for x in m.group(1).split() if x.endswith(".cpp")]
luni = srclist(R + "/ref/android-5.1/libcore/luni/src/main/native/sub.mk")
dal = srclist(R + "/ref/android-5.1/libcore/dalvik/src/main/native/sub.mk")
mk = ["CXX=%s-g++\nCC=%s-gcc\nCXXFLAGS=%s %s %s\nOUT=/tmp/artbuild/jobj\n" % (TC, TC, FL, SYS, INC)]
objs = []
for base, files in ((NAT, luni), (W + "/libcore/dalvik/src/main/native", dal)):
    for f in files:
        o = "$(OUT)/%s.o" % f
        mk.append("%s: %s/%s\n\t@mkdir -p $(dir $@) && $(CXX) $(CXXFLAGS) %s -c $< -o $@ 2> $@.log || (head -c 1500 $@.log; false)" % (o, base, f, "-Dsigngam=jbr_fd_signgam" if "StrictMath" in f else ("-Dgetpwuid_r=jbr_getpwuid_r -Dgetpwnam_r=jbr_getpwnam_r -Dsysconf=jbr_sysconf" if "libcore_io_Posix" in f else "")))
        objs.append(o)
# fdlibm (StrictMath): plain C from the 4.2.2 tree
fd = sorted(f for f in os.listdir(R + "/aosp-4.2.2/external/fdlibm") if f.endswith(".c"))
for f in fd:
    o = "$(OUT)/fd_%s.o" % f
    mk.append("%s: %s/external/fdlibm/%s\n\t@mkdir -p $(dir $@) && $(CC) -std=gnu99 -w -O2 -fno-strict-aliasing -D__LITTLE_ENDIAN -fPIC -fvisibility=hidden -DANDROID %s -I%s/external/fdlibm -c $< -o $@ 2> $@.log || (head -c 1000 $@.log; false)" % (o, P, f, SYS, P))
    objs.append(o)
dv = "$(OUT)/dalvikvm.o"
mk.append("%s: %s/art/dalvikvm/dalvikvm.cc\n\t@mkdir -p $(dir $@) && $(CXX) $(CXXFLAGS) -c $< -o $@ 2> $@.log || (head -c 1500 $@.log; false)" % (dv, W))
LIBS = "-L/w/artifacts/art/in -L/w/artifacts/art/arm -l:libc-phone.so -l:libm-phone.so -l:libdl-phone.so -l:liblog-phone.so -l:libz-phone.so -l:libcutils-phone.so -l:libart.so -lgcc"
fa = "$(OUT)/fallocate64.o"
mk.append("%s: %s/scripts/art/shim/fallocate64.c\n\t@mkdir -p $(dir $@) && $(CC) -O2 -fPIC -fvisibility=hidden -DANDROID %s -c $< -o $@" % (fa, W[:-len("/ref/android-5.1")] if W.endswith("/ref/android-5.1") else "/w", SYS))
objs.append(fa)
jn = "$(OUT)/JniInvocation.o"
mk.append("%s: %s/libnativehelper/JniInvocation.cpp\n\t@mkdir -p $(dir $@) && $(CXX) $(CXXFLAGS) -c $< -o $@ 2> $@.log || (head -c 1500 $@.log; false)" % (jn, W))
mk.insert(0, "all: /tmp/artbuild/libjavacore.so /tmp/artbuild/dalvikvm")
mk.append("/tmp/artbuild/libjavacore.so: %s\n\t$(CXX) -shared -fuse-ld=bfd -Wl,--allow-multiple-definition -o $@ -nostdlib %s %s 2> /tmp/artbuild/javacore.link.log || (grep -o \"undefined reference to .*\" /tmp/artbuild/javacore.link.log | sort | uniq -c | sort -rn | head -50; false)" % (" ".join(objs), " ".join(objs), LIBS + " -l:libcrypto-phone.so -l:libexpat-phone.so -l:libicui18n-jbr.so -l:libicuuc-jbr.so"))
mk.append("/tmp/artbuild/dalvikvm: %s\n\t$(CXX) -fuse-ld=bfd -nostdlib -Bdynamic -Wl,-dynamic-linker,/system/bin/linker -Wl,--gc-sections -o $@ /out/target/product/goldenve3g/obj/lib/crtbegin_dynamic.o %s %s %s /out/target/product/goldenve3g/obj/lib/crtend_android.o 2> /tmp/artbuild/dalvikvm.link.log || (head -c 2000 /tmp/artbuild/dalvikvm.link.log; false)" % (dv + " " + jn, dv, jn, LIBS))
open(R + "/scripts/art/Makefile.libcore", "w").write("\n".join(mk) + "\n")
print("libjavacore objects: %d (luni %d, dalvik %d, fdlibm %d)" % (len(objs), len(luni), len(dal), len(fd)))
