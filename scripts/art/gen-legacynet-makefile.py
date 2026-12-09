#!/usr/bin/env python3
"""ART A05: libjbrnet.so = the 4.2.2 luni natives that the legacy JSSE/RawSocket classes (jbr-legacy-net.jar) need (NativeCrypto against the 4.2.2 OpenSSL, RawSocket),
compiled for ARM with the same toolchain/shims as libjavacore. Output scripts/art/Makefile.legacynet. Run: scripts/art/run-legacynet-build.sh"""
import os, re
R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
W = "/w/ref/android-5.1"; B = "/w/aosp-4.2.2/bionic"; P = "/w/aosp-4.2.2"; A = "/w/aosp-art"
TC = W + "/prebuilts/gcc/linux-x86/arm/arm-linux-androideabi-4.9/bin/arm-linux-androideabi"
GCCINC = W + "/prebuilts/gcc/linux-x86/arm/arm-linux-androideabi-4.9/lib/gcc/arm-linux-androideabi/4.9.x-google/include"
SH = "/w/scripts/art/shim"
SYS = ("-nostdinc -isystem %s/xlocale -isystem %s/bionic -isystem %s -isystem %s/external/libcxx/include -isystem %s/external/libcxxabi/include "
       "-isystem %s/libc/include -isystem %s/libc/arch-arm/include -isystem %s/libc/kernel/common -isystem %s/libc/kernel/arch-arm -isystem %s/libm/include"
       % (SH, SH, GCCINC, W, W, B, B, B, B, B))
NAT = A + "/libcore/luni/src/main/native"
INC = " ".join("-I" + p for p in [SH, NAT, W + "/libnativehelper/include/nativehelper", W + "/libnativehelper/include", P + "/external/openssl/include", P + "/external/icu4c/common", P + "/external/icu4c/i18n", W + "/system/core/include", A + "/libcore/include"])
FL = ("-std=gnu++11 -fno-exceptions -fno-rtti -w -O2 -g0 -DNDEBUG -fPIC -fvisibility=hidden -DANDROID -DHAVE_ANDROID_OS -DHAVE_OFF64_T -DHAVE_SYS_UIO_H -D_FILE_OFFSET_BITS=64 "
      "-D__STDC_FORMAT_MACROS -D__STDC_CONSTANT_MACROS -march=armv7-a -mfloat-abi=softfp -mfpu=vfpv3-d16 -include %s/jbr_c99_compat.h -include cutils/log.h -D_USING_LIBCXX" % SH)
files = ["org_apache_harmony_xnet_provider_jsse_NativeCrypto.cpp", "libcore_net_RawSocket.cpp", "AsynchronousSocketCloseMonitor.cpp",
         "NetworkUtilities.cpp", "JniException.cpp"]
mk = ["CXX=%s-g++\nCC=%s-gcc\nCXXFLAGS=%s %s %s\nOUT=/tmp/artbuild/lobj\n" % (TC, TC, FL, SYS, INC)]
objs = []
for f in files + ["jbrnet_onload.cpp", "jbrnet_JniConstants.cpp"]:
    src = (SH + "/" + f) if f.startswith("jbrnet") else (NAT + "/" + f)
    o = "$(OUT)/%s.o" % f
    mk.append("%s: %s\n\t@mkdir -p $(dir $@) && $(CXX) $(CXXFLAGS) -c $< -o $@ 2> $@.log || (head -c 1500 $@.log; false)" % (o, src)); objs.append(o)
LIBS = "-L/w/artifacts/art/in -L/w/artifacts/art/arm -l:libc-phone.so -l:libm-phone.so -l:libdl-phone.so -l:liblog-phone.so -l:libcutils-phone.so -l:libssl-phone.so -l:libcrypto-phone.so -l:libart.so -lgcc"
mk.insert(0, "all: /tmp/artbuild/libjbrnet.so")
mk.append("/tmp/artbuild/libjbrnet.so: %s\n\t$(CXX) -shared -fuse-ld=bfd -Wl,--allow-multiple-definition -o $@ -nostdlib %s %s 2> /tmp/artbuild/jbrnet.link.log || (grep -o \"undefined reference to .*\" /tmp/artbuild/jbrnet.link.log | sort | uniq -c | sort -rn | head -40; head -c 1000 /tmp/artbuild/jbrnet.link.log; false)" % (" ".join(objs), " ".join(objs), LIBS))
open(R + "/scripts/art/Makefile.legacynet", "w").write("\n".join(mk) + "\n")
print("legacynet objects:", len(objs))
