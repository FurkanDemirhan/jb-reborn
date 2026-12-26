#!/usr/bin/env python3
"""Pointer truncation is an error: every "loses precision" / int-pointer warning in the build log must be listed here as
harmless, with its reason (the arm64 combo compiles with -fpermissive, so the compiler itself only warns).
usage: truncation.py build.log TREE     exit 1 = a warning that is not listed
shortcut: only files compiled in this run warn; a clean OUT_DIR is the full check."""
import re, sys

# (file regex, source line regex, reason)
HARMLESS = [
    (r"external/jpeg/jdcolor\.c$", r".", "low bits of a pointer, alignment test"),
    (r"servicemanager/binder\.c$", r"\(uint32_t\) ?ptr", "the pointer-typed value is a 32-bit binder handle"),
    (r"libs/hwui/DisplayListRenderer\.h$", r".", "hwui is not built: no code of this header is called"),
    (r"androidfw/ResourceTypes\.cpp$", r"ALOGW|%p|\)\(.*\)|dtohl|dtohs|^\s*\(void\*\)", "offsets printed with %p in a log call"),
    (r"android_opengl_GLES\w*\.cpp$|gles_jni_GLImpl\.cpp$", r"\(const GLvoid ?\*\)offset", "offset into a bound GL buffer, not an address"),
    (r"android_opengl_GLES20\.cpp$", r"\(char ?\*\)(name|source)", "stock bug of a deprecated overload (broken on 32-bit too)"),
    (r"android_util_AssetManager\.cpp$", r"cookie|getTableCookie", "asset cookies are small indices"),
    (r"android_debug_JNITest\.cpp$", r".", "developer test code"),
    (r"gles_jni_EGLImpl\.cpp$", r"nativeConfigs|gConfig_EGLConfigFieldID", "EGLConfig of the software GL is a small index"),
    (r"libs/binder/(IPCThreadState|Parcel)\.cpp$", r"\(void\*\)err", "error code printed as a pointer"),
    (r"libagl/egl\.cpp$", r"\(EGLConfig\)i|\(void\*\)error", "config index, error code"),
    (r"system/core/init/logo\.c$", r"KD_GRAPHICS", "ioctl constant"),
    (r"system/core/adb/(transport_local|services)\.c$", r"cookie|port|arg\b|pid|atoi", "small integers (fd, port, pid) passed through void*"),
    (r"libpixelflinger/codeflinger/", r"CONTEXT_(ADDR_)?(LOAD|STORE)|GGL_OFFSETOF", "offset of a field in context_t"),
    (r"modules/gralloc/gralloc\.cpp$", r"hnd->offset = ", "offset inside the framebuffer"),
    (r"VibratorService\.cpp$", r"vibrator_on\(timeout_ms\)", "a duration in ms, not a handle"),
    (r"android_opengl_EGL14\.cpp$", r"\(EGLNativeDisplayType\)display_id|\(EGLClientBuffer\)buffer", "public int parameter: a display id; a buffer pointer cannot fit the API"),
]
WARN = re.compile(r"^(\S+?):(\d+):\d+: (?:warning|error): .*(loses precision|to pointer from integer|from pointer to integer|int-to-pointer|pointer-to-int)")
# -Wconversion: a handle (jlong, intptr_t) or a pointer given to an int (an int parameter, local or return value); nothing else
# of the many conversion warnings. An explicit (int) cast of a jlong stays silent.
NARROW = re.compile(r"^(\S+?):(\d+):\d+: warning: (?:conversion to .(?:j?int|unsigned int|u?int32_t)(?: \{aka [^}]*\})?. from .(?:jlong|u?intptr_t)\b"
                    r"|invalid conversion from .[^']*\*[^']*. to .(?:j?int|unsigned int|u?int32_t)\b)")

log, tree = sys.argv[1:]
bad, seen = [], set()
for line in open(log, errors="replace"):
    m = WARN.match(line) or NARROW.match(line)
    if not m or (m.group(1), m.group(2)) in seen:
        continue
    seen.add((m.group(1), m.group(2)))
    path = m.group(1)
    text = open(path if path.startswith("/") else tree + "/" + path, errors="replace").read().split("\n")[int(m.group(2)) - 1]
    if not any(re.search(f, path) and re.search(t, text) for f, t, _ in HARMLESS):
        bad.append("%s:%s: %s" % (path, m.group(2), text.strip()))
for b in bad:
    print("pointer truncation: " + b)
print("truncation check: %d warnings, %d not listed as harmless" % (len(seen), len(bad)))
sys.exit(1 if bad else 0)
