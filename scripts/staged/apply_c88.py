#!/usr/bin/env python3
"""C88 (scrcpy step 5, device agent's C87 test): API 21 buffer accessors + a retry-safe surface-input configure.
1. MediaCodec.getInputBuffer(int) / getOutputBuffer(int) / getOutputFormat(int) / getInputFormat() were null stubs (SurfaceEncoder:270 NPE).
   Implemented over getInputBuffers()/getOutputBuffers() (fresh array per call: cheap, and always current).
   getOutputBuffer(i) must return the buffer with position/limit = the encoded data (API 21 semantics) but 4.2.2's JNI
   (android_media_MediaCodec.cpp JMediaCodec::getBuffers) returns buffers with the full capacity window: it now sets
   position(offset) / limit(offset+size) from the codec's own range for OUTPUT buffers (input buffers unchanged). NATIVE change: libmedia_jni.
2. jbrPrepareSurfaceInput (C82) mutated the caller's MediaFormat (a second configure() on the same MediaFormat after a failed first one lost
   COLOR_FormatSurface -> IllegalStateException in createInputSurface). It now works on a copy and logs the colour format list/choice.
frameworks/base media/java/android/media/MediaCodec.java + media/jni/android_media_MediaCodec.cpp."""
import os, re
R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
D = R + "/aosp-4.2.2/frameworks/base/media/"
p = D + "java/android/media/MediaCodec.java"
s = open(p).read()
if "jbr [C88]" in s:
    print("already: MediaCodec.java")
else:
    assert "jbr [C82]" in s, "apply C82 first"
    s = s.replace("        jbrPrepareSurfaceInput(format, flags);   // jbr [C82]\n",
                  "        format = jbrPrepareSurfaceInput(format, flags);   // jbr [C82] [C88]: works on a copy\n", 1)
    a = s.index("    // jbr [C82]: encoder + COLOR_FormatSurface")
    b = s.index("        mJbrW = w; mJbrH = h; mJbrFmt = fmt; mJbrRepeatUs = repeat; mJbrSurfaceMode = true;\n    }\n", a)
    b += len("        mJbrW = w; mJbrH = h; mJbrFmt = fmt; mJbrRepeatUs = repeat; mJbrSurfaceMode = true;\n    }\n")
    new_method = '''    // jbr [C82] [C88]: encoder + COLOR_FormatSurface -> a colour format the component really supports (the input Surface converts to it).
    // Returns the format to configure with: a COPY when changed, so the caller's MediaFormat stays reusable for a retry.
    private MediaFormat jbrPrepareSurfaceInput(MediaFormat format, int flags) {
        mJbrSurfaceMode = false;
        if (format == null || (flags & CONFIGURE_FLAG_ENCODE) == 0 || !format.containsKey(MediaFormat.KEY_COLOR_FORMAT)
                || format.getInteger(MediaFormat.KEY_COLOR_FORMAT) != JbrSurfaceInput.COLOR_FormatSurface) {
            return format;
        }
        int w = format.getInteger(MediaFormat.KEY_WIDTH), h = format.getInteger(MediaFormat.KEY_HEIGHT);
        int fmt = -1, code = 21;
        MediaCodecInfo ci = getCodecInfo();
        int[] have = null;
        try {
            if (ci != null) have = ci.getCapabilitiesForType(format.getString(MediaFormat.KEY_MIME)).colorFormats;
        } catch (RuntimeException e) { }
        boolean planarOk = (w % 8) == 0 && (h % 2) == 0;
        if (have != null) {
            for (int c : have) {
                if (c == 19 && planarOk) { fmt = JbrSurfaceInput.FMT_I420; code = 19; break; }
            }
            if (fmt < 0) {
                for (int c : have) {
                    if (c == 21 || c == 39) { fmt = JbrSurfaceInput.FMT_NV12; code = c; break; }
                }
            }
        }
        if (fmt < 0) { fmt = JbrSurfaceInput.FMT_NV12; code = 21; }   // best guess when the list is unavailable
        StringBuilder sb = new StringBuilder();
        if (have != null) for (int c : have) sb.append("0x").append(Integer.toHexString(c)).append(' ');
        android.util.Log.i("MediaCodec", "surface input for " + getName() + " " + w + "x" + h + ": color formats [" + sb + "] -> 0x"
                + Integer.toHexString(code));
        MediaFormat copy = new MediaFormat(new java.util.HashMap<String, Object>(format.getMap()));
        copy.setInteger(MediaFormat.KEY_COLOR_FORMAT, code);
        long repeat = 0;
        try { repeat = format.getLong("repeat-previous-frame-after"); } catch (RuntimeException e) { }
        mJbrW = w; mJbrH = h; mJbrFmt = fmt; mJbrRepeatUs = repeat; mJbrSurfaceMode = true;
        return copy;
    }
'''
    s = s[:a] + new_method + s[b:]
    pairs = [
        ("    public java.nio.ByteBuffer getInputBuffer(int p0) { return null; }\n",
         "    public java.nio.ByteBuffer getInputBuffer(int p0) {   // jbr [C88]\n        return getInputBuffers()[p0];\n    }\n"),
        ("    public java.nio.ByteBuffer getOutputBuffer(int p0) { return null; }\n",
         "    public java.nio.ByteBuffer getOutputBuffer(int p0) {   // jbr [C88]: position/limit = the encoded range (JNI sets it)\n        return getOutputBuffers()[p0];\n    }\n"),
        ("    public android.media.MediaFormat getOutputFormat(int p0) { return null; }\n",
         "    public android.media.MediaFormat getOutputFormat(int p0) { return getOutputFormat(); }   // jbr [C88]\n"),
        ("    public android.media.MediaFormat getInputFormat() { return null; }\n",
         "    public android.media.MediaFormat getInputFormat() { return mJbrCfg; }   // jbr [C88]: the format given to configure()\n"),
        ("    private JbrSurfaceInput mJbrIn;\n", "    private JbrSurfaceInput mJbrIn;\n    private MediaFormat mJbrCfg;   // jbr [C88]\n"),
        ("        Map<String, Object> formatMap = format.getMap();\n", "        mJbrCfg = format;\n        Map<String, Object> formatMap = format.getMap();\n"),
    ]
    for old, new in pairs:
        assert s.count(old) == 1, (old[:70], s.count(old))
        s = s.replace(old, new)
    open(p, "w").write(s)
    print("patched: MediaCodec.java")

q = D + "jni/android_media_MediaCodec.cpp"
c = open(q).read()
if "jbr [C88]" in c:
    print("already: android_media_MediaCodec.cpp")
else:
    old = """        env->SetObjectArrayElement(
                *bufArray, i, byteBuffer);
"""
    assert c.count(old) == 1
    new = """        if (!input) {
            // jbr [C88]: API 21 semantics for getOutputBuffer(): position/limit = the encoded data of a dequeued buffer
            jclass bufferClass = env->FindClass("java/nio/Buffer");
            jmethodID limitID = env->GetMethodID(bufferClass, "limit", "(I)Ljava/nio/Buffer;");
            jmethodID positionID = env->GetMethodID(bufferClass, "position", "(I)Ljava/nio/Buffer;");
            size_t off = buffer->offset(), end = off + buffer->size();
            if (limitID != NULL && positionID != NULL && end <= buffer->capacity()) {
                jobject r = env->CallObjectMethod(byteBuffer, limitID, (jint)end);
                env->DeleteLocalRef(r);
                r = env->CallObjectMethod(byteBuffer, positionID, (jint)off);
                env->DeleteLocalRef(r);
            }
            env->ExceptionClear();
            env->DeleteLocalRef(bufferClass);
        }

""" + old
    c = c.replace(old, new)
    open(q, "w").write(c)
    print("patched: android_media_MediaCodec.cpp")
