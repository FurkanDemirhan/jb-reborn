#!/usr/bin/env python3
"""C94: Storage Access Framework apps: DocumentsUI + ExternalStorageProvider (Android 4.4.4 sources, Holo + ActionBar; the 5.x UI needs Material Toolbar,
which 4.2.2 does not have). Needs C92 + C93. docs/09 #9, docs/04 AC8/AC75.
- frameworks/base/packages/{DocumentsUI,ExternalStorageProvider}: copied from ref/android-4.4-saf/fb/packages (sparse fetch of android-4.4.4_r2; ref/ is not in git:
  re-fetch with scripts/saf/fetch-44.sh), then adapted to 4.2.2:
  * ExternalStorageProvider: StorageVolume.getState/getUuid/getUserLabel/getPathFile -> StorageManager.getVolumeState(path), stable id from the mount path, getDescription().
  * DocumentsUI manifest: the GET_CONTENT filter is removed (D-012: the picker for every "attach file" must not change; only OPEN_DOCUMENT/CREATE_DOCUMENT/MANAGE_ROOT stay).
  * DocumentsUI Android.mk: static support-v4 r19.1.0 jar (DrawerLayout; the 4.2.2 support lib has none) from overlay/jbr-saf/libs (Google Maven, 656,714 B).
- vendor/jbr/apps/jbr-apps.mk: PRODUCT_PACKAGES += DocumentsUI ExternalStorageProvider.
Cost: +~1.3 MB /system (two small APKs, support jar included), no RAM until a provider/picker is used (provider process starts on first use).
Apply when no build runs; commit on jbr-dev in frameworks/base (+ vendor/jbr)."""
import os, re, shutil
R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
SRC = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
REF = SRC + "/ref/android-4.4-saf/fb/packages/"
DST = R + "/aosp-4.2.2/frameworks/base/packages/"
assert os.path.isdir(REF + "DocumentsUI"), "run scripts/saf/fetch-44.sh first"

def copy_tree(name):
    d = DST + name
    if os.path.exists(d + "/.jbr-c94"):
        print("already:", name); return False
    shutil.copytree(REF + name, d)
    open(d + "/.jbr-c94", "w").write("Android 4.4.4_r2 sources adapted by jbr C94\n")
    print("copied:", name)
    return True

if copy_tree("ExternalStorageProvider"):
    p = DST + "ExternalStorageProvider/src/com/android/externalstorage/ExternalStorageProvider.java"
    s = open(p).read()
    pairs = [
        ("""            final boolean mounted = Environment.MEDIA_MOUNTED.equals(volume.getState())
                    || Environment.MEDIA_MOUNTED_READ_ONLY.equals(volume.getState());""",
         """            final String jbrState = mStorageManager.getVolumeState(volume.getPath());   // jbr [C94]: 4.2.2 StorageVolume has no getState()
            final boolean mounted = Environment.MEDIA_MOUNTED.equals(jbrState)
                    || Environment.MEDIA_MOUNTED_READ_ONLY.equals(jbrState);"""),
        ("""            } else if (volume.getUuid() != null) {
                rootId = volume.getUuid();
            } else {
                Log.d(TAG, "Missing UUID for " + volume.getPath() + "; skipping");
                continue;
            }""",
         """            } else {
                rootId = "vol" + Integer.toHexString(volume.getPath().hashCode());   // jbr [C94]: no UUIDs from vold in 4.2.2; stable per mount path
            }"""),
        ("""                final File path = volume.getPathFile();""", """                final File path = new File(volume.getPath());   // jbr [C94]"""),
        ("""                    root.title = volume.getUserLabel();""", """                    root.title = volume.getDescription(getContext());   // jbr [C94]"""),
    ]
    for old, new in pairs:
        assert s.count(old) == 1, old[:60]
        s = s.replace(old, new)
    open(p, "w").write(s)
    print("patched: ExternalStorageProvider.java")

if copy_tree("DocumentsUI"):
    p = DST + "DocumentsUI/AndroidManifest.xml"
    s = open(p).read()
    n = re.subn(r'\s*<intent-filter android:priority="100">\s*<action android:name="android.intent.action.GET_CONTENT" />.*?</intent-filter>', "", s, flags=re.S)
    assert n[1] == 1, "GET_CONTENT filter not found"
    open(p, "w").write(n[0])
    print("patched: DocumentsUI/AndroidManifest.xml (GET_CONTENT removed)")
    os.makedirs(DST + "DocumentsUI/libs", exist_ok=True)
    shutil.copy(SRC + "/overlay/jbr-saf/libs/android-support-v4-r19.1.0.jar", DST + "DocumentsUI/libs/android-support-v4-r19.1.0.jar")
    open(DST + "DocumentsUI/Android.mk", "w").write("""LOCAL_PATH:= $(call my-dir)

# jbr [C94]: support-v4 r19.1.0 (DrawerLayout); the 4.2.2 support library has none
include $(CLEAR_VARS)
LOCAL_PREBUILT_STATIC_JAVA_LIBRARIES := jbr-support-v4-r19:libs/android-support-v4-r19.1.0.jar
include $(BUILD_MULTI_PREBUILT)

include $(CLEAR_VARS)

LOCAL_MODULE_TAGS := optional

LOCAL_SRC_FILES := $(call all-java-files-under, src)

LOCAL_STATIC_JAVA_LIBRARIES := jbr-support-v4-r19 guava

LOCAL_PACKAGE_NAME := DocumentsUI
LOCAL_CERTIFICATE := platform

include $(BUILD_PACKAGE)
""")
    print("wrote: DocumentsUI/Android.mk + libs/")

mk = R + "/aosp-4.2.2/vendor/jbr/apps/jbr-apps.mk"
for path in (mk, SRC + "/overlay/vendor/jbr/apps/jbr-apps.mk"):
    if not os.path.exists(path):
        continue
    s = open(path).read()
    if "DocumentsUI" in s:
        print("already:", path); continue
    s = s.rstrip("\n") + "\n\n# jbr [C94]: Storage Access Framework (picker + local storage provider)\nPRODUCT_PACKAGES += \\\n    DocumentsUI \\\n    ExternalStorageProvider\n"
    open(path, "w").write(s)
    print("patched:", path)
