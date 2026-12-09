#!/usr/bin/env python3
"""C97: the primary (internal) storage root of ExternalStorageProvider is no longer FLAG_ADVANCED, so the document picker shows it without
"Display advanced devices" (on 4.2.2 it IS the main storage; Gemini's C92-C95 test found it hidden). Other volumes (SD card) stay as before.
Needs C94. Apply when no build runs; commit on jbr-dev in frameworks/base."""
import os
R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
p = R + "/aosp-4.2.2/frameworks/base/packages/ExternalStorageProvider/src/com/android/externalstorage/ExternalStorageProvider.java"
s = open(p).read()
if "jbr [C97]" in s:
    print("already: ExternalStorageProvider.java")
else:
    old = """                root.flags = Root.FLAG_SUPPORTS_CREATE | Root.FLAG_LOCAL_ONLY | Root.FLAG_ADVANCED
                        | Root.FLAG_SUPPORTS_SEARCH;"""
    new = """                root.flags = Root.FLAG_SUPPORTS_CREATE | Root.FLAG_LOCAL_ONLY | Root.FLAG_SUPPORTS_SEARCH;
                if (!ROOT_ID_PRIMARY_EMULATED.equals(rootId)) root.flags |= Root.FLAG_ADVANCED;   // jbr [C97]: internal storage always listed"""
    assert s.count(old) == 1
    open(p, "w").write(s.replace(old, new))
    print("patched: ExternalStorageProvider.java")
