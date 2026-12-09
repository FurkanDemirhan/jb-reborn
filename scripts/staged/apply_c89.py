#!/usr/bin/env python3
"""C89: plain `scrcpy` (no --video-encoder) works: MediaCodec.createEncoderByType("video/avc") picks the first AVC encoder in
media_codecs.xml = OMX.MARVELL.VIDEO.HW.CODA7542ENCODER, which only accepts its own contiguous input buffers (camcorder/camera path) and
fails with ERROR(0x80001000) at start() for ordinary byte-buffer input (device agent, C88 test). Apps using the public MediaCodec API
(screen recorders, scrcpy, video editors) always feed byte buffers/surfaces, so for them createEncoderByType("video/avc") now returns the
encoder named in persist.jbr.mc_avc_encoder (default OMX.MARVELL.VIDEO.H264ENCODER, which streamed 288x480 at 12 fps for 1% + 3% CPU) when
that component exists; empty value = old behaviour. The camcorder/camera recording path (native OMXCodec) is not affected.
frameworks/base media/java/android/media/MediaCodec.java."""
import os
R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
p = R + "/aosp-4.2.2/frameworks/base/media/java/android/media/MediaCodec.java"
s = open(p).read()
if "jbr [C89]" in s:
    print("already: MediaCodec.java")
else:
    old = """    public static MediaCodec createEncoderByType(String type) {
        return new MediaCodec(type, true /* nameIsType */, true /* encoder */);
    }
"""
    assert s.count(old) == 1
    new = """    public static MediaCodec createEncoderByType(String type) {
        String pref = jbrPreferredEncoder(type);   // jbr [C89]
        if (pref != null) {
            MediaCodec mc = new MediaCodec(pref, false /* nameIsType */, true /* encoder */);
            mc.mJbrType = type;
            return mc;
        }
        return new MediaCodec(type, true /* nameIsType */, true /* encoder */);
    }

    // jbr [C89]: the public MediaCodec API always feeds byte buffers/surfaces; the first AVC encoder (HW CODA7542) only takes its own buffers
    private static String jbrPreferredEncoder(String type) {
        if (!"video/avc".equalsIgnoreCase(type)) return null;
        String name = android.os.SystemProperties.get("persist.jbr.mc_avc_encoder", "OMX.MARVELL.VIDEO.H264ENCODER");
        if (name.length() == 0) return null;
        for (int i = 0; i < MediaCodecList.getCodecCount(); i++) {
            MediaCodecInfo ci = MediaCodecList.getCodecInfoAt(i);
            if (ci.isEncoder() && ci.getName().equals(name)) return name;
        }
        return null;
    }
"""
    s = s.replace(old, new)
    open(p, "w").write(s)
    print("patched: MediaCodec.java")
