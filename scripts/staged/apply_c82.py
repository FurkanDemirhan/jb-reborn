#!/usr/bin/env python3
"""C82 (docs/spikes/SC1-scrcpy.md): MediaCodec API 18 pieces scrcpy needs, in Java only (no JNI):
 getName()/getCodecInfo() from the component the codec was created with; createInputSurface()/signalEndOfInputStream() for ENCODERS
 configured with COLOR_FormatSurface (0x7F000789): the codec is configured with a real YUV colour format the component lists
 (I420, else NV12 / packed semi-planar), and android.media.JbrSurfaceInput (new, overlay/jbr-media-src) provides the Surface:
 SurfaceTexture -> GPU RGB->YUV (3 small passes, glReadPixels w*h*1.5 bytes) -> queueInputBuffer, last frame repeated every
 repeat-previous-frame-after us when the screen is static. frameworks/base media/java/android/media/{MediaCodec,JbrSurfaceInput}.java."""
import os, shutil
R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
SRCROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
D = R + "/aosp-4.2.2/frameworks/base/media/java/android/media/"
shutil.copy(SRCROOT + "/overlay/jbr-media-src/JbrSurfaceInput.java", D + "JbrSurfaceInput.java")
p = D + "MediaCodec.java"
s = open(p).read()
if "jbr [C82]" in s:
    print("copied JbrSurfaceInput.java; already: MediaCodec.java")
else:
    pairs = [
        ("    private int mNativeContext;\n", """    private int mNativeContext;

    // jbr [C82]
    private String mJbrName, mJbrType;
    private boolean mJbrEnc, mJbrSurfaceMode;
    private int mJbrW, mJbrH, mJbrFmt;
    private long mJbrRepeatUs;
    private JbrSurfaceInput mJbrIn;
"""),
        ("""            String name, boolean nameIsType, boolean encoder) {
        native_setup(name, nameIsType, encoder);
""", """            String name, boolean nameIsType, boolean encoder) {
        native_setup(name, nameIsType, encoder);
        mJbrName = nameIsType ? null : name;   // jbr [C82]
        mJbrType = nameIsType ? name : null;
        mJbrEnc = encoder;
"""),
        ("""            Surface surface, MediaCrypto crypto, int flags) {
        Map<String, Object> formatMap = format.getMap();
""", """            Surface surface, MediaCrypto crypto, int flags) {
        jbrPrepareSurfaceInput(format, flags);   // jbr [C82]
        Map<String, Object> formatMap = format.getMap();
"""),
        ("    public android.view.Surface createInputSurface() { return null; }\n", """    public android.view.Surface createInputSurface() {   // jbr [C82]
        if (!mJbrSurfaceMode) {
            throw new IllegalStateException("createInputSurface() needs an encoder configured with COLOR_FormatSurface");
        }
        if (mJbrIn == null) mJbrIn = new JbrSurfaceInput(this, mJbrW, mJbrH, mJbrFmt, mJbrRepeatUs);
        return mJbrIn.getSurface();
    }

    // jbr [C82]: encoder + COLOR_FormatSurface -> a colour format the component really supports (the input Surface converts to it)
    private void jbrPrepareSurfaceInput(MediaFormat format, int flags) {
        mJbrSurfaceMode = false;
        if (format == null || (flags & CONFIGURE_FLAG_ENCODE) == 0 || !format.containsKey(MediaFormat.KEY_COLOR_FORMAT)
                || format.getInteger(MediaFormat.KEY_COLOR_FORMAT) != JbrSurfaceInput.COLOR_FormatSurface) {
            return;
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
        format.setInteger(MediaFormat.KEY_COLOR_FORMAT, code);
        long repeat = 0;
        try { repeat = format.getLong("repeat-previous-frame-after"); } catch (RuntimeException e) { }
        mJbrW = w; mJbrH = h; mJbrFmt = fmt; mJbrRepeatUs = repeat; mJbrSurfaceMode = true;
    }
"""),
        ("    public android.media.MediaCodecInfo getCodecInfo() { return null; }\n", """    public android.media.MediaCodecInfo getCodecInfo() {   // jbr [C82]
        String n = getName();
        if (n == null) return null;
        for (int i = 0; i < MediaCodecList.getCodecCount(); i++) {
            MediaCodecInfo ci = MediaCodecList.getCodecInfoAt(i);
            if (ci.getName().equals(n)) return ci;
        }
        return null;
    }
"""),
        ("    public String getName() { return null; }\n", """    public String getName() {   // jbr [C82]
        if (mJbrName != null) return mJbrName;
        if (mJbrType != null) {
            for (int i = 0; i < MediaCodecList.getCodecCount(); i++) {
                MediaCodecInfo ci = MediaCodecList.getCodecInfoAt(i);
                if (ci.isEncoder() != mJbrEnc) continue;
                for (String t : ci.getSupportedTypes()) {
                    if (t.equalsIgnoreCase(mJbrType)) { mJbrName = ci.getName(); return mJbrName; }
                }
            }
        }
        return null;
    }
"""),
        ("    public void signalEndOfInputStream() {  }\n", """    public void signalEndOfInputStream() {   // jbr [C82]
        if (mJbrIn != null) mJbrIn.signalEndOfInputStream();
    }
"""),
    ]
    for old, new in pairs:
        assert s.count(old) == 1, (old[:70], s.count(old))
        s = s.replace(old, new)
    open(p, "w").write(s)
    print("copied JbrSurfaceInput.java; patched: MediaCodec.java")
