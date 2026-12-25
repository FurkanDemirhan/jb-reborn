#!/bin/sh
# inside the container: run.sh WIDTH HEIGHT [zink]
# the guest protocol is ES 2.0 (like the phone); ES 3.0 is the guest layer's job
export MESA_GLES_VERSION_OVERRIDE=2.0 EGL_PLATFORM=surfaceless ANDROID_EGL_LIB=libEGL.so.1 ANDROID_GLESv1_LIB=libGLESv1_CM.so.1 ANDROID_GLESv2_LIB=libGLESv2.so.2
export LIBGL_ALWAYS_SOFTWARE=1
if [ "$3" = zink ]; then export MESA_LOADER_DRIVER_OVERRIDE=zink GALLIUM_DRIVER=zink VK_DRIVER_FILES=/gvm/vr/icd.json VK_ICD_FILENAMES=/gvm/vr/icd.json XDG_RUNTIME_DIR=/tmp; else export GALLIUM_DRIVER=llvmpipe; fi
exec /build/jbr-glhost $1 $2
