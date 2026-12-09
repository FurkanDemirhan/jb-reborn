#!/usr/bin/env python3
"""C74: (re)generate overlay/jbr-compat-src/android/hardware/camera2/** = Android 5.1 camera2 + LEGACY layer (ref/android-5.1)
with our in-process pieces (scripts/camera2/hand/*.java: CameraManager, ICameraDeviceUser/Callbacks) and the A10 constants/callbacks
of the earlier link-only stubs (scripts/camera2/a10-stubs/*.java) merged in. Idempotent. Run from anywhere; JBR_ROOT honoured.
See docs/spikes/C1-camera2-legacy.md."""
import os, re, shutil, sys
R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
SRC = R + "/ref/android-5.1/frameworks/base/core/java/android/hardware/"
OV = R + "/overlay/jbr-compat-src/android/hardware/"
HAND = R + "/scripts/camera2/hand/"
STUBS = R + "/scripts/camera2/a10-stubs/"
SKIP = {"DngCreator.java"}      # needs TIFF JNI; nothing in the LEGACY path uses it

# 1. fresh camera2 tree
shutil.rmtree(OV + "camera2", ignore_errors=True)
n = 0
for dp, dn, fn in os.walk(SRC + "camera2"):
    for f in fn:
        if not f.endswith(".java") or f in SKIP: continue
        rel = os.path.relpath(os.path.join(dp, f), SRC)
        dst = OV + rel
        os.makedirs(os.path.dirname(dst), exist_ok=True)
        s = open(os.path.join(dp, f)).read()
        s = s.replace("@SafeVarargs", "")        # java.lang.SafeVarargs is not in this libcore
        open(dst, "w").write(s); n += 1
for f in os.listdir(HAND):
    shutil.copyfile(HAND + f, OV + "camera2/" + f); n += 1
shutil.copyfile(SRC + "CameraInfo.java", OV + "CameraInfo.java")
# the A10-promoted copy of a utils class would clash with the 5.1 one
dup = R + "/overlay/jbr-promoted-src/android/hardware/camera2"
shutil.rmtree(dup, ignore_errors=True)

# android.util.Range (A10, promoted) calls HashCodeHelpers.hashCodeGeneric, which 5.1's helper lacks
hp = OV + "camera2/utils/HashCodeHelpers.java"
h = open(hp).read()
if "hashCodeGeneric" not in h:
    i = h.rstrip().rfind("}")
    h = h[:i] + """
    /** jbr [C74]: from Android 10 (used by android.util.Range). */
    public static <T> int hashCodeGeneric(T... array) {
        if (array == null) {
            return 0;
        }
        int h = 1;
        for (T o : array) {
            int x = (o == null) ? 0 : o.hashCode();
            h = ((h << 5) - h) ^ x; // (h * 31) XOR x
        }
        return h;
    }
}
"""
    open(hp, "w").write(h)

# 2. merge what the link-only stubs offered beyond 5.1: constants and non-abstract callback methods
const_re = re.compile(r"^\s*(?:/\*\*.*?\*/\s*)?public static final [\w<>\[\], ?]+ (\w+) = .*;\s*$")
cb_re = re.compile(r"^\s*public void (on\w+)\(.*\) \{ \}\s*$")
for name in ("CameraCharacteristics", "CaptureRequest", "CaptureResult", "CameraDevice", "CameraCaptureSession", "CameraAccessException"):
    tgt = OV + "camera2/" + name + ".java"
    s = open(tgt).read()
    add = []
    for line in open(STUBS + name + ".java"):
        m = const_re.match(line)
        if m and not re.search(r"\b%s\b\s*=" % m.group(1), s):
            add.append(line.rstrip())
        c = cb_re.match(line)
        if c and not re.search(r"\b%s\(" % c.group(1), s):
            add.append(line.rstrip())
    if add:
        if "import android.view.Surface;" not in s and "Surface" in "".join(add):
            s = re.sub(r"(\npackage [\w.]+;\n)", r"\1\nimport android.view.Surface;", s, count=1)
        i = s.rstrip().rfind("}")
        s = s[:i] + "\n    // jbr [C74]: Android 10 members the 5.1 sources lack (link-only)\n" + "\n".join(add) + "\n}\n"
        open(tgt, "w").write(s)
    print("%-26s +%d A10 members" % (name, len(add)))

# 3. DroidDoc (api-stubs) rejects public API that mentions @hide types (error 110, 39x on the 5.1 tree). camera2 is not part of the
#    4.2.2 SDK surface anyway (apps compile against the Android 10 SDK), so every top-level class is documented @hide, like the C36 stubs.
decl = re.compile(r"^(?:public\s+)?(?:(?:final|abstract|static)\s+)*(?:class|interface|enum|@interface)\s+\w+", re.M)
def add_hide(path):
    t = open(path).read()
    m = decl.search(t)
    if not m: return False
    head = t[:m.start()]
    # skip annotations directly above the declaration
    k = len(head.rstrip())
    while True:
        mm = re.search(r"@\w+(?:\([^)]*\))?\s*$", head[:k])
        if not mm: break
        k = len(head[:mm.start()].rstrip())
    before = head[:k]
    if before.endswith("*/"):
        i = before.rfind("/**")
        if i >= 0 and "@hide" not in before[i:]:
            c = before[i:]
            c = c[:-2].rstrip("\n ") + "\n * @hide\n */"
            t = before[:i] + c + head[k:] + t[m.start():]
            open(path, "w").write(t); return True
        return False
    t = before + "\n/** @hide */" + head[k:] + t[m.start():]
    open(path, "w").write(t); return True
h = 0
for dp, dn, fn in os.walk(OV + "camera2"):
    for f in fn:
        if f.endswith(".java"): h += add_hide(os.path.join(dp, f))
h += add_hide(OV + "CameraInfo.java")
print("camera2 overlay: %d files, %d classes marked @hide" % (n, h))
