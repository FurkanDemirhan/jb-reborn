#!/usr/bin/env python3
"""C83: f2fs userspace for 4.2.2 (user decision 2026-12-06: "backport f2fs to this kernel without moving to another kernel").
Adds external/f2fs-tools (AOSP android-5.1.1_r38, v1.4.0, ~70 KB, copied from ref/android-5.1) with an own Android.mk that builds the
TARGET tools mkfs.f2fs and fsck.f2fs for 4.2.2 (static mkfs for recovery use is NOT done here; dynamic is enough for the /cache
test and for init's first-boot conversion helper), and two small bionic-4.2.2 fixes in lib/libf2fs.c (<linux/fs.h> for BLKSSZGET,
MOUNTED fallback). Both tools are TAG optional: add `mkfs.f2fs fsck.f2fs` to PRODUCT_PACKAGES (device tree, device agent).
The kernel side is scripts/kernel/build-f2fs-module.sh -> artifacts/kernel/f2fs.ko (loadable module for the stock zImage).
Needs libext2_uuid (external/e2fsprogs/lib/uuid, present in 4.2.2). NEW files -> apply between builds."""
import os, shutil
R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
SRCROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
SRC = SRCROOT + "/ref/android-5.1/external/f2fs-tools"
DST = R + "/aosp-4.2.2/external/f2fs-tools"
if not os.path.exists(DST + "/Android.mk"):
    shutil.copytree(SRC, DST, ignore=shutil.ignore_patterns("Android.mk", "Makefile.am", "m4", "scripts", "tools", "configure.ac", "man"))
    open(DST + "/config.h", "w").write("/* jbr [C83]: empty; the 5.1 sources include <config.h> from autoconf */\n")
    open(DST + "/Android.mk", "w").write("""# jbr [C83]: f2fs-tools 1.4.0 (AOSP 5.1) for the 4.2.2 tree: target mkfs.f2fs + fsck.f2fs
LOCAL_PATH:= $(call my-dir)
version_CFLAGS := -DF2FS_MAJOR_VERSION=1 -DF2FS_MINOR_VERSION=4 -DF2FS_TOOLS_VERSION=\\"1.4.0\\" -DF2FS_TOOLS_DATE=\\"2014-10-18\\"
common_C_INCLUDES := $(LOCAL_PATH) $(LOCAL_PATH)/include external/e2fsprogs/lib

include $(CLEAR_VARS)
LOCAL_MODULE := mkfs.f2fs
LOCAL_SRC_FILES := lib/libf2fs.c lib/libf2fs_io.c mkfs/f2fs_format.c mkfs/f2fs_format_main.c mkfs/f2fs_format_utils.c
LOCAL_C_INCLUDES := $(common_C_INCLUDES)
LOCAL_CFLAGS := $(version_CFLAGS)
LOCAL_SHARED_LIBRARIES := libext2_uuid
LOCAL_MODULE_TAGS := optional
include $(BUILD_EXECUTABLE)

include $(CLEAR_VARS)
LOCAL_MODULE := fsck.f2fs
LOCAL_SRC_FILES := fsck/dump.c fsck/fsck.c fsck/main.c fsck/mount.c lib/libf2fs.c lib/libf2fs_io.c
LOCAL_C_INCLUDES := $(common_C_INCLUDES)
LOCAL_CFLAGS := $(version_CFLAGS)
LOCAL_SHARED_LIBRARIES := libext2_uuid
LOCAL_MODULE_TAGS := optional
include $(BUILD_EXECUTABLE)
""")
    print("created external/f2fs-tools")
else:
    print("already: external/f2fs-tools")
p = DST + "/lib/libf2fs.c"
s = open(p).read()
if "jbr [C83]" not in s:
    old = "#include <linux/hdreg.h>\n"
    assert s.count(old) == 1
    s = s.replace(old, old + "#include <linux/fs.h>   /* jbr [C83]: BLKSSZGET */\n#ifndef MOUNTED\n#define MOUNTED \"/etc/mtab\"   /* jbr [C83]: bionic has no <paths.h> MOUNTED */\n#endif\n")
    open(p, "w").write(s)
    print("patched: libf2fs.c")
