#!/usr/bin/env python3
"""C62: MediaCodecList/MediaCodecInfo API 21 instance API for ExoPlayer/Media3 (LibreTube: NoSuchMethodError MediaCodecList.<init>(int)).
frameworks/base media/java/android/media:
- MediaCodecList(int kind), REGULAR_CODECS/ALL_CODECS, real getCodecInfos(), findDecoderForFormat/findEncoderForFormat by MIME.
- CodecCapabilities knows its MIME (set by getCapabilitiesForType): getMimeType(), getVideoCapabilities()/getAudioCapabilities() return
  conservative real objects instead of null, getMaxSupportedInstances() = 1.
- VideoCapabilities: sizes up to 1280x720 (either orientation), even alignment, <= 60 fps; AudioCapabilities: 8-96 kHz, 8 channels.
shortcut: limits are fixed (the PXA986 SW/HW decoders handle 720p, measured on device: 0 dropped frames), not read from media_codecs.xml.
Apply when no build runs; commit on jbr-dev in frameworks/base."""
import os
M = os.environ.get("JBR_ROOT", "/Volumes/Android-Source") + "/aosp-4.2.2/frameworks/base/media/java/android/media/"
def patch(rel, pairs, tag="jbr [C62]"):
    p = M + rel; s = open(p).read()
    if tag in s: print("already:", rel); return
    for old, new in pairs:
        assert s.count(old) == 1, (rel, old[:70], s.count(old)); s = s.replace(old, new)
    open(p, "w").write(s); print("patched:", rel)
patch("MediaCodecList.java", [
("    private MediaCodecList() {}", """    private MediaCodecList() {}

    // jbr [C62]: API 21 instance API over the 4.2 static list
    public static final int REGULAR_CODECS = 0;
    public static final int ALL_CODECS = 1;

    public MediaCodecList(int kind) { }

    private static String jbrFind(android.media.MediaFormat format, boolean encoder) {
        String mime = format != null ? format.getString(android.media.MediaFormat.KEY_MIME) : null;
        if (mime == null) return null;
        for (int i = 0; i < getCodecCount(); i++) {
            MediaCodecInfo info = getCodecInfoAt(i);
            if (info.isEncoder() != encoder) continue;
            for (String t : info.getSupportedTypes()) if (t.equalsIgnoreCase(mime)) return info.getName();
        }
        return null;
    }"""),
("    public String findDecoderForFormat(android.media.MediaFormat p0) { return null; }",
 "    public String findDecoderForFormat(android.media.MediaFormat p0) { return jbrFind(p0, false); }"),
("    public String findEncoderForFormat(android.media.MediaFormat p0) { return null; }",
 "    public String findEncoderForFormat(android.media.MediaFormat p0) { return jbrFind(p0, true); }"),
("    public android.media.MediaCodecInfo[] getCodecInfos() { return new android.media.MediaCodecInfo[0]; }",
 """    public android.media.MediaCodecInfo[] getCodecInfos() {
        MediaCodecInfo[] out = new MediaCodecInfo[getCodecCount()];
        for (int i = 0; i < out.length; i++) out[i] = getCodecInfoAt(i);
        return out;
    }""")])
patch("MediaCodecInfo.java", [
("""    public static final class CodecCapabilities {
        public CodecProfileLevel[] profileLevels;""",
 """    public static final class CodecCapabilities {
        String mJbrMime;   // jbr [C62]: set by MediaCodecInfo.getCapabilitiesForType
        public CodecProfileLevel[] profileLevels;"""),
("""        return MediaCodecList.getCodecCapabilities(mIndex, type);""",
 """        CodecCapabilities c = MediaCodecList.getCodecCapabilities(mIndex, type);   // jbr [C62]: remember the MIME
        if (c != null) c.mJbrMime = type;
        return c;"""),
("    public android.media.MediaCodecInfo.AudioCapabilities getAudioCapabilities() { return null; }",
 "    public android.media.MediaCodecInfo.AudioCapabilities getAudioCapabilities() { return mJbrMime != null && mJbrMime.startsWith(\"audio/\") ? new AudioCapabilities() : null; }"),
("    public int getMaxSupportedInstances() { return 0; }", "    public int getMaxSupportedInstances() { return 1; }"),
("    public String getMimeType() { return null; }", "    public String getMimeType() { return mJbrMime; }"),
("    public android.media.MediaCodecInfo.VideoCapabilities getVideoCapabilities() { return null; }",
 "    public android.media.MediaCodecInfo.VideoCapabilities getVideoCapabilities() { return mJbrMime != null && mJbrMime.startsWith(\"video/\") ? new VideoCapabilities() : null; }"),
("""        public android.util.Range<java.lang.Integer> getBitrateRange() { return null; }
        public int getMaxInputChannelCount() { return 0; }
        public android.util.Range<java.lang.Integer>[] getSupportedSampleRateRanges() { return new android.util.Range[0]; }
        public int[] getSupportedSampleRates() { return new int[0]; }
        public boolean isSampleRateSupported(int p0) { return false; }""",
 """        public android.util.Range<java.lang.Integer> getBitrateRange() { return new android.util.Range<Integer>(1, 2000000); }
        public int getMaxInputChannelCount() { return 8; }
        @SuppressWarnings("unchecked")
        public android.util.Range<java.lang.Integer>[] getSupportedSampleRateRanges() { return new android.util.Range[] { new android.util.Range<Integer>(8000, 96000) }; }
        public int[] getSupportedSampleRates() { return null; }   // continuous range (API semantics)
        public boolean isSampleRateSupported(int p0) { return p0 >= 8000 && p0 <= 96000; }"""),
("""        public boolean areSizeAndRateSupported(int p0, int p1, double p2) { return false; }""",
 """        public boolean areSizeAndRateSupported(int p0, int p1, double p2) { return isSizeSupported(p0, p1) && p2 <= 60; }"""),
("""        public android.util.Range<java.lang.Integer> getBitrateRange() { return null; }
        public int getHeightAlignment() { return 0; }
        public android.util.Range<java.lang.Integer> getSupportedFrameRates() { return null; }
        public android.util.Range<java.lang.Double> getSupportedFrameRatesFor(int p0, int p1) { return null; }
        public android.util.Range<java.lang.Integer> getSupportedHeights() { return null; }
        public android.util.Range<java.lang.Integer> getSupportedHeightsFor(int p0) { return null; }""",
 """        public android.util.Range<java.lang.Integer> getBitrateRange() { return new android.util.Range<Integer>(1, 20000000); }
        public int getHeightAlignment() { return 2; }
        public android.util.Range<java.lang.Integer> getSupportedFrameRates() { return new android.util.Range<Integer>(1, 60); }
        public android.util.Range<java.lang.Double> getSupportedFrameRatesFor(int p0, int p1) { return new android.util.Range<Double>(1.0, 60.0); }
        public android.util.Range<java.lang.Integer> getSupportedHeights() { return new android.util.Range<Integer>(2, 1280); }
        public android.util.Range<java.lang.Integer> getSupportedHeightsFor(int p0) { return new android.util.Range<Integer>(2, p0 > 720 ? 720 : 1280); }"""),
("""        public android.util.Range<java.lang.Integer> getSupportedWidths() { return null; }
        public android.util.Range<java.lang.Integer> getSupportedWidthsFor(int p0) { return null; }
        public int getWidthAlignment() { return 0; }
        public boolean isSizeSupported(int p0, int p1) { return false; }""",
 """        public android.util.Range<java.lang.Integer> getSupportedWidths() { return new android.util.Range<Integer>(2, 1280); }
        public android.util.Range<java.lang.Integer> getSupportedWidthsFor(int p0) { return new android.util.Range<Integer>(2, p0 > 720 ? 720 : 1280); }
        public int getWidthAlignment() { return 2; }
        public boolean isSizeSupported(int p0, int p1) {   // jbr [C62]: up to 1280x720 in either orientation
            return p0 >= 2 && p1 >= 2 && Math.max(p0, p1) <= 1280 && Math.min(p0, p1) <= 720;
        }""")])
