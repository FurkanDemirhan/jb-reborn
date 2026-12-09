#!/usr/bin/env python3
"""C64 (device report 2026-12-06 #1, via agent-bus). frameworks/base.
1. Notification.MediaStyle / MessagingStyle / DecoratedCustomViewStyle / DecoratedMediaCustomViewStyle were generated *abstract*
   (Style.build() is abstract) -> Media3 `new Notification.MediaStyle()` = InstantiationError (LibreTube main-thread crash when playback
   starts). They are now concrete and build a plain (unstyled) 4.2 notification; MediaStyle gains setShowActionsInCompactView(int...)
   and its Builder constructor attaches the builder. shortcut: no media/messaging layouts -- the standard notification is shown.
   NOTE: these live inside the jbr-stubgen-classes block; if api-stubgen-classes.py is ever re-run, re-apply C64.
2. MediaCodecList.getCodecInfos() (C62) lists only codecs whose capabilities can actually be queried (cached per process): media_codecs.xml
   names OMX.SEC.aac.dec, whose native capability query throws IllegalArgumentException -> Media3 DecoderQueryException (LibreTube audio).
3. Per-package large heap: packages listed in ro.jbr.largeheap_packages (comma list) get clearGrowthLimit() like android:largeHeap
   (F-Droid search OOMs at 96m: its Room queries over 5,094 apps). Device mk sets the list.
Apply after C62, when no build runs; commit on jbr-dev in frameworks/base."""
import os
F = os.environ.get("JBR_ROOT", "/Volumes/Android-Source") + "/aosp-4.2.2/frameworks/base/"
def patch(rel, pairs, tag="jbr [C64]"):
    p = F + rel; s = open(p).read()
    if tag in s: print("already:", rel); return
    for old, new in pairs:
        assert s.count(old) == 1, (rel, old[:70], s.count(old)); s = s.replace(old, new)
    open(p, "w").write(s); print("patched:", rel)
BUILD = "\n        /** jbr [C64]: plain 4.2 notification (no style-specific layout). */\n        public Notification build() { checkBuilder(); return mBuilder.buildUnstyled(); }\n"
patch("core/java/android/app/Notification.java", [
("""    public static abstract class DecoratedCustomViewStyle extends android.app.Notification.Style {
        public DecoratedCustomViewStyle() { }
""", """    public static class DecoratedCustomViewStyle extends android.app.Notification.Style {
        public DecoratedCustomViewStyle() { }""" + BUILD),
("    public static abstract class DecoratedMediaCustomViewStyle extends android.app.Notification.MediaStyle {",
 "    public static class DecoratedMediaCustomViewStyle extends android.app.Notification.MediaStyle {"),
("""    public static abstract class MediaStyle extends android.app.Notification.Style {
        public MediaStyle() { }
        public MediaStyle(android.app.Notification.Builder p0) { }
        public android.app.Notification.MediaStyle setMediaSession(android.media.session.MediaSession.Token p0) { return this; }
""", """    public static class MediaStyle extends android.app.Notification.Style {
        public MediaStyle() { }
        public MediaStyle(android.app.Notification.Builder p0) { setBuilder(p0); }
        public android.app.Notification.MediaStyle setMediaSession(android.media.session.MediaSession.Token p0) { return this; }
        public android.app.Notification.MediaStyle setShowActionsInCompactView(int... actions) { return this; }""" + BUILD),
("""    public static abstract class MessagingStyle extends android.app.Notification.Style {
        public static final int MAXIMUM_RETAINED_MESSAGES = 25;
""", """    public static class MessagingStyle extends android.app.Notification.Style {
        public static final int MAXIMUM_RETAINED_MESSAGES = 25;""" + BUILD)])
patch("media/java/android/media/MediaCodecList.java", [(
"""    public android.media.MediaCodecInfo[] getCodecInfos() {
        MediaCodecInfo[] out = new MediaCodecInfo[getCodecCount()];
        for (int i = 0; i < out.length; i++) out[i] = getCodecInfoAt(i);
        return out;
    }""",
"""    private static MediaCodecInfo[] sJbrUsable;   // jbr [C64]

    public android.media.MediaCodecInfo[] getCodecInfos() {
        synchronized (MediaCodecList.class) {
            if (sJbrUsable == null) {   // jbr [C64]: drop codecs whose capabilities cannot be queried (missing OMX component)
                java.util.ArrayList<MediaCodecInfo> ok = new java.util.ArrayList<MediaCodecInfo>();
                for (int i = 0; i < getCodecCount(); i++) {
                    MediaCodecInfo info = getCodecInfoAt(i);
                    boolean usable = true;
                    for (String t : info.getSupportedTypes()) {
                        try {
                            info.getCapabilitiesForType(t);
                        } catch (RuntimeException e) {
                            usable = false;
                            android.util.Log.w("MediaCodecList", "jbr: hiding " + info.getName() + " (" + t + "): " + e);
                            break;
                        }
                    }
                    if (usable) ok.add(info);
                }
                sJbrUsable = ok.toArray(new MediaCodecInfo[ok.size()]);
            }
            return sJbrUsable.clone();
        }
    }""")])
patch("core/java/android/app/ActivityThread.java", [(
"""        if ((data.appInfo.flags&ApplicationInfo.FLAG_LARGE_HEAP) != 0) {
            dalvik.system.VMRuntime.getRuntime().clearGrowthLimit();
        }""",
"""        if ((data.appInfo.flags&ApplicationInfo.FLAG_LARGE_HEAP) != 0
                || jbrLargeHeapPackage(data.appInfo.packageName)) {   // jbr [C64]
            dalvik.system.VMRuntime.getRuntime().clearGrowthLimit();
        }"""), (
"""    /** jbr [C61]: hidden API 18 (microG and others reflect on it). @hide */""",
"""    /** jbr [C64]: ro.jbr.largeheap_packages = comma list of packages treated as android:largeHeap="true". */
    private static boolean jbrLargeHeapPackage(String pkg) {
        String list = android.os.SystemProperties.get("ro.jbr.largeheap_packages", "");
        if (pkg == null || list.length() == 0) return false;
        for (String p : list.split(",")) if (pkg.equals(p.trim())) return true;
        return false;
    }

    /** jbr [C61]: hidden API 18 (microG and others reflect on it). @hide */""")])
