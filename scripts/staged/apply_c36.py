#!/usr/bin/env python3
"""C36 (staged): camera2 API skeleton (CameraDevice/CameraCaptureSession/CaptureRequest/CaptureResult/TotalCaptureResult/
CaptureFailure/params.StreamConfigurationMap + all A10 key constants) so CameraX apps link (barcodescanner on ac3x:
NoClassDefFoundError for a CameraDevice.StateCallback subclass). NEW files -> apply between builds."""
import os, shutil
ROOT = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
SRC = "/Volumes/Android-Source/overlay/jbr-compat-src/android/hardware/camera2"
DST = ROOT + "/aosp-4.2.2/frameworks/base/core/java/android/hardware/camera2"
for dp, dn, fn in os.walk(SRC):
    for f in fn:
        rel = os.path.relpath(os.path.join(dp, f), SRC)
        os.makedirs(os.path.dirname(os.path.join(DST, rel)), exist_ok=True)
        shutil.copy(os.path.join(dp, f), os.path.join(DST, rel)); print("copied", rel)
print("C36 applied")
