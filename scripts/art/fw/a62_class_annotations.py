#!/usr/bin/env python3
"""A62 (aosp-art/libcore + patch-art.sh): java.lang.Class.getDeclaredAnnotation / getDeclaredAnnotationsByType (Java 8 AnnotatedElement, API 24).  Adding virtual methods to Class needs
spare slots in the runtime's hard-coded Class vtable length (class.h, patch-art.sh A36: 66 + 2 -> 66 + 4, r181 incident).  This script only documents the libcore half, which was applied by hand
(Class.java end of file); idempotent check."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
s = open(T + "/libcore/libart/src/main/java/java/lang/Class.java", encoding="utf-8").read()
print("present" if "getDeclaredAnnotationsByType" in s else "MISSING: re-apply the two methods from docs/04 AC109")
