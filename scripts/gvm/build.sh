#!/bin/sh
# inside the gvm-host container
set -e
mkdir -p /build/inc/cutils /build/inc/utils
# headers the 4.2 renderer takes from the Android tree
cp -R /inc-core/log /inc-core/android /inc-core/system /build/inc/ 2>/dev/null || true
cp /inc-core/cutils/*.h /build/inc/cutils/; cp -R /inc-native/utils/. /build/inc/utils/; cp -Rn /inc-core/utils/. /build/inc/utils/ 2>/dev/null || true
S=/src/sdk/emulator/opengl; O=/build; mkdir -p $O/gen $O/o
g++ -O2 -w -fpermissive -include unistd.h -include getopt.h -I$S/host/tools/emugen $S/host/tools/emugen/*.cpp -o $O/emugen
for d in GLESv1_dec:gl GLESv2_dec:gl2 renderControl_dec:renderControl; do
  $O/emugen -i $S/host/libs/${d%:*} -D $O/gen ${d#*:}
done
# jbr: emugen keeps GLsizeiptr/GLintptr at 32 bits on the wire but reads them with the host's 64-bit type (broke every VBO)
sed -i -E 's/\*\((GLsizeiptr|GLintptr) \*\)/*(int32_t *)/g' $O/gen/*_dec.cpp
INC="-I/build/inc -I$O/gen -I$S/host/include -I$S/host/include/libOpenglRender -I$S/shared/OpenglCodecCommon -I$S/shared -I$S/shared/OpenglOsUtils -I$S/host/libs/libOpenglRender -I$S/host/libs/GLESv1_dec -I$S/host/libs/GLESv2_dec -I$S/host/libs/renderControl_dec"
FL="-O2 -g -fPIC -fpermissive -w -include /gvm/pre.h -DWITH_GLES2 -DEGL_EGLEXT_PROTOTYPES -DGL_GLEXT_PROTOTYPES -DLOG_NDEBUG=1 -DHAVE_PTHREADS"
R=$S/host/libs/libOpenglRender
SRC="$R/render_api.cpp $R/ColorBuffer.cpp $R/EGLDispatch.cpp $R/FBConfig.cpp $R/FrameBuffer.cpp $R/GLDispatch.cpp $R/GL2Dispatch.cpp $R/RenderContext.cpp $R/WindowSurface.cpp $R/RenderControl.cpp $R/ThreadInfo.cpp $R/RenderThread.cpp $R/ReadBuffer.cpp $R/RenderServer.cpp $R/NativeLinuxSubWindow.cpp
$S/host/libs/GLESv1_dec/GLDecoder.cpp $S/host/libs/GLESv2_dec/GL2Decoder.cpp
$(ls $O/gen/*.cpp)
$S/shared/OpenglCodecCommon/glUtils.cpp $S/shared/OpenglCodecCommon/SocketStream.cpp $S/shared/OpenglCodecCommon/TcpStream.cpp $S/shared/OpenglCodecCommon/TimeUtils.cpp $S/shared/OpenglCodecCommon/UnixStream.cpp
$S/shared/OpenglOsUtils/osDynLibrary.cpp $S/shared/OpenglOsUtils/osProcessUnix.cpp $S/shared/OpenglOsUtils/osThreadUnix.cpp
/gvm/shim.cpp /gvm/main.cpp"
rm -f $O/o/*
for f in $SRC; do n=$(echo $f | tr / _); g++ $FL $INC -c $f -o $O/o/$n.o || echo FAIL $f; done
g++ $O/o/*.o -o /build/jbr-glhost -lX11 -ldl -lpthread
