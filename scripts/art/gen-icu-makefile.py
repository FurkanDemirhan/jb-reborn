#!/usr/bin/env python3
"""ART WP-A: generate scripts/art/Makefile.icu to compile Android 5.1 ICU 53
(common -> libicuuc-jbr.so, i18n -> libicui18n-jbr.so) + icu_smoke_test for ARM."""
import os
import re

R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
W = "/w/ref/android-5.1"
B = "/w/aosp-4.2.2/bionic"
TC = W + "/prebuilts/gcc/linux-x86/arm/arm-linux-androideabi-4.9/bin/arm-linux-androideabi"
GCCINC = W + "/prebuilts/gcc/linux-x86/arm/arm-linux-androideabi-4.9/lib/gcc/arm-linux-androideabi/4.9.x-google/include"
SH = "/w/scripts/art/shim"
ICU = W + "/external/icu/icu4c/source"
ICU_HOST = R + "/ref/android-5.1/external/icu/icu4c/source"

SYS_C = (
    "-nostdinc -isystem %s/xlocale -isystem %s/bionic -isystem %s "
    "-isystem %s/libc/include -isystem %s/libc/arch-arm/include "
    "-isystem %s/libc/kernel/common -isystem %s/libc/kernel/arch-arm -isystem %s/libm/include"
    % (SH, SH, GCCINC, B, B, B, B, B)
)
SYS_CXX = (
    "-nostdinc -isystem %s/xlocale -isystem %s/bionic -isystem %s "
    "-isystem %s/external/libcxx/include -isystem %s/external/libcxxabi/include "
    "-isystem %s/libc/include -isystem %s/libc/arch-arm/include "
    "-isystem %s/libc/kernel/common -isystem %s/libc/kernel/arch-arm -isystem %s/libm/include"
    % (SH, SH, GCCINC, W, W, B, B, B, B, B)
)

COMMON_DEFS = (
    "-DANDROID -DHAVE_ANDROID_OS -D_REENTRANT -DU_HAVE_NL_LANGINFO_CODESET=0 "
    "-DU_DISABLE_RENAMING=0 "
    "'-DICU_DATA_DIR_PREFIX_ENV_VAR=\"ANDROID_ROOT\"' '-DICU_DATA_DIR=\"/usr/icu\"' "
    "-DHAVE_OFF64_T -D_FILE_OFFSET_BITS=64"
)
ARCH = "-march=armv7-a -mfloat-abi=softfp -mfpu=vfpv3-d16 -DPIC -fPIC -fvisibility=hidden -O2 -g0 -DNDEBUG -w"
CFLAGS = "-std=gnu99 %s %s %s" % (ARCH, COMMON_DEFS, SYS_C)
CXXFLAGS = "-std=gnu++11 -frtti -fno-exceptions %s %s -include %s/jbr_c99_compat.h -D_USING_LIBCXX %s" % (
    ARCH,
    COMMON_DEFS,
    SH,
    SYS_CXX,
)
INC = "-I%s/common -I%s/i18n" % (ICU, ICU)


def parse_src_files(mk_path):
    """Extract .c and .cpp paths from src_files := / += assignments in Android.mk."""
    text = open(mk_path).read().replace("\\\n", " ")
    files = []
    for line in text.splitlines():
        m = re.match(r"^\s*src_files\s*[:+]=\s*(.*)$", line)
        if m:
            for tok in m.group(1).split():
                if tok.endswith((".c", ".cpp")):
                    files.append(tok)
    return files


cmn_srcs = parse_src_files(ICU_HOST + "/common/Android.mk")
i18n_srcs = parse_src_files(ICU_HOST + "/i18n/Android.mk")

mk = [
    "CC=%s-gcc" % TC,
    "CXX=%s-g++" % TC,
    "CFLAGS=%s %s" % (CFLAGS, INC),
    "CXXFLAGS=%s %s" % (CXXFLAGS, INC),
    "OUT=/tmp/artbuild/icuobj",
    "",
]

def emit_group(tag, base, srcs, impl_flag):
    objs = []
    for rel in srcs:
        clean = rel.replace("../stubdata/", "stubdata_").replace("/", "_")
        obj = "$(OUT)/%s/%s.o" % (tag, clean)
        src = "%s/%s" % (base, rel)
        if rel.endswith(".c"):
            cmd = "$(CC) $(CFLAGS) %s -c $< -o $@ 2> $@.log || (head -c 1500 $@.log; false)" % impl_flag
        else:
            cmd = "$(CXX) $(CXXFLAGS) %s -c $< -o $@ 2> $@.log || (head -c 1500 $@.log; false)" % impl_flag
        mk.append("%s: %s\n\t@mkdir -p $(dir $@) && %s" % (obj, src, cmd))
        objs.append(obj)
    return objs


cmn_objs = emit_group("cmn", ICU + "/common", cmn_srcs, "-DU_COMMON_IMPLEMENTATION")
i18n_objs = emit_group("i18n", ICU + "/i18n", i18n_srcs, "-DU_I18N_IMPLEMENTATION")

libuc = "/tmp/artbuild/libicuuc-jbr.so"
libi18n = "/tmp/artbuild/libicui18n-jbr.so"
smoke = "/tmp/artbuild/icu-smoke-test"

BASE_LIBS = (
    "-L/w/artifacts/art/in -L/w/artifacts/art/arm "
    "-l:libc-phone.so -l:libm-phone.so -l:libdl-phone.so -l:liblog-phone.so "
    "-l:libart.so -lgcc"
)

mk.append(
    "%s: %s\n"
    "\t$(CXX) -shared -fuse-ld=bfd -nostdlib -Wl,-soname,libicuuc-jbr.so "
    "-Wl,--no-undefined -Wl,--as-needed -o $@ %s %s "
    "2> /tmp/artbuild/icuuc.link.log || "
    "(grep -o \"undefined reference to .*\" /tmp/artbuild/icuuc.link.log | sort | uniq -c | sort -rn | head -50; "
    "head -c 1500 /tmp/artbuild/icuuc.link.log; false)"
    % (libuc, " ".join(cmn_objs), " ".join(cmn_objs), BASE_LIBS)
)

mk.append(
    "%s: %s %s\n"
    "\t$(CXX) -shared -fuse-ld=bfd -nostdlib -Wl,-soname,libicui18n-jbr.so "
    "-Wl,--no-undefined -Wl,--as-needed -o $@ %s -L/tmp/artbuild -l:libicuuc-jbr.so %s "
    "2> /tmp/artbuild/icui18n.link.log || "
    "(grep -o \"undefined reference to .*\" /tmp/artbuild/icui18n.link.log | sort | uniq -c | sort -rn | head -50; "
    "head -c 1500 /tmp/artbuild/icui18n.link.log; false)"
    % (libi18n, " ".join(i18n_objs), libuc, " ".join(i18n_objs), BASE_LIBS)
)

smoke_o = "$(OUT)/icu_smoke_test.o"
mk.append(
    "%s: /w/scripts/art/icu_smoke_test.c\n"
    "\t@mkdir -p $(dir $@) && $(CC) $(CFLAGS) -c $< -o $@ 2> $@.log || (head -c 1500 $@.log; false)"
    % smoke_o
)
mk.append(
    "%s: %s %s %s\n"
    "\t$(CC) -fuse-ld=bfd -nostdlib -Bdynamic -Wl,-dynamic-linker,/system/bin/linker -Wl,--gc-sections "
    "-Wl,--allow-shlib-undefined -o $@ /out/target/product/goldenve3g/obj/lib/crtbegin_dynamic.o %s "
    "-L/tmp/artbuild -l:libicui18n-jbr.so -l:libicuuc-jbr.so %s "
    "/out/target/product/goldenve3g/obj/lib/crtend_android.o "
    "2> /tmp/artbuild/icusmoke.link.log || (head -c 2000 /tmp/artbuild/icusmoke.link.log; false)"
    % (smoke, smoke_o, libuc, libi18n, smoke_o, BASE_LIBS)
)

mk.insert(0, "all: %s %s %s\n" % (libuc, libi18n, smoke))

out_mk = R + "/scripts/art/Makefile.icu"
open(out_mk, "w").write("\n".join(mk) + "\n")
print("icu objects: common %d, i18n %d -> %s" % (len(cmn_objs), len(i18n_objs), out_mk))
