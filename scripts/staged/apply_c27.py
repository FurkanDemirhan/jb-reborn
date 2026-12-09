#!/usr/bin/env python3
"""C27 (prepared during the ac3w build): in-process media session API 21 (MediaSession/MediaController/MediaSessionManager
hand-written, MediaMetadata = A10 source) + getSystemService("media_session"). Apply only when no build is running."""
import shutil
R = "/Volumes/Android-Source"; F = R + "/aosp-4.2.2/frameworks/base/core/java/"
for rel in ("android/media/MediaMetadata.java", "android/media/session/MediaSession.java",
            "android/media/session/MediaController.java", "android/media/session/MediaSessionManager.java"):
    shutil.copy(R + "/overlay/jbr-compat-src/" + rel, F + rel); print("copied", rel)
def edit(rel, old, new):
    p = F + rel; s = open(p).read()
    if new in s: print("already:", rel); return
    assert old in s, (rel, old[:60]); open(p, "w").write(s.replace(old, new, 1)); print("patched:", rel)
edit("android/app/ContextImpl.java", '        registerService("shortcut", new ServiceFetcher() {',
     '''        registerService("media_session", new ServiceFetcher() {   // jbr [compat API 21] Context.MEDIA_SESSION_SERVICE (in-process sessions)
                public Object createService(ContextImpl ctx) {
                    return new android.media.session.MediaSessionManager(ctx.getOuterContext());
                }});
        registerService("shortcut", new ServiceFetcher() {''')
edit("android/content/Context.java", '        if (c.equals("android.os.BatteryManager")) return "batterymanager";\n',
     '        if (c.equals("android.os.BatteryManager")) return "batterymanager";\n        if (c.equals("android.media.session.MediaSessionManager")) return "media_session";\n')

# Resources.Theme.getResources()/getDrawable(int), Resources.getFloat(int): real bodies (also in scripts/api-stubgen.impl)
edit("android/content/res/Resources.java", "    public android.content.res.Resources getResources() { return null; }",
     "    public android.content.res.Resources getResources() { return Resources.this; }")
edit("android/content/res/Resources.java", "    public android.graphics.drawable.Drawable getDrawable(int p0) throws android.content.res.Resources.NotFoundException { return null; }",
     "    public android.graphics.drawable.Drawable getDrawable(int p0) throws android.content.res.Resources.NotFoundException { return Resources.this.getDrawable(p0);   /* theme-independent drawable inflation on this platform */ }")
edit("android/content/res/Resources.java", "    public float getFloat(int p0) { return 0; }",
     '    public float getFloat(int p0) { android.util.TypedValue v = new android.util.TypedValue(); getValue(p0, v, true); if (v.type == android.util.TypedValue.TYPE_FLOAT) return v.getFloat(); throw new NotFoundException("Resource ID #0x" + Integer.toHexString(p0) + " type #0x" + Integer.toHexString(v.type) + " is not valid"); }')

# usage-ranked stub bodies (stub-usage.py, 2026-12-04 05:50): Typeface weight/italic, Path animators, getButtonDrawable, getClipToPadding, isHorizontallyScrollable
FB = R + '/aosp-4.2.2/frameworks/base/'
def edit2(rel, old, new):
    p = FB + rel; s = open(p).read()
    if new in s: print('already:', rel); return
    assert old in s, (rel, old[:70]); open(p, 'w').write(s.replace(old, new, 1)); print('patched:', rel)
edit2('graphics/java/android/graphics/Typeface.java', 'public static android.graphics.Typeface create(android.graphics.Typeface p0, int p1, boolean p2) { return null; }',
      'public static android.graphics.Typeface create(android.graphics.Typeface p0, int p1, boolean p2) { return create(p0, (p1 >= 600 ? BOLD : NORMAL) | (p2 ? ITALIC : NORMAL));   /* weight 600+ = bold */ }')
edit2('core/java/android/animation/ObjectAnimator.java', 'public static android.animation.ObjectAnimator ofFloat(Object p0, String p1, String p2, android.graphics.Path p3) { return null; }',
      'public static android.animation.ObjectAnimator ofFloat(Object p0, String p1, String p2, android.graphics.Path p3) { android.graphics.PathMeasure pm = new android.graphics.PathMeasure(p3, false); float len = pm.getLength(); int n = 64; Keyframe[] kx = new Keyframe[n + 1], ky = new Keyframe[n + 1]; float[] pos = new float[2]; for (int i = 0; i <= n; i++) { float f = i / (float) n; pm.getPosTan(len * f, pos, null); kx[i] = Keyframe.ofFloat(f, pos[0]); ky[i] = Keyframe.ofFloat(f, pos[1]); } java.util.ArrayList<PropertyValuesHolder> l = new java.util.ArrayList<PropertyValuesHolder>(); if (p1 != null) l.add(PropertyValuesHolder.ofKeyframe(p1, kx)); if (p2 != null) l.add(PropertyValuesHolder.ofKeyframe(p2, ky)); return ofPropertyValuesHolder(p0, l.toArray(new PropertyValuesHolder[l.size()]));   /* first contour only (PathMeasure) */ }')
edit2('core/java/android/animation/ObjectAnimator.java', 'public static <T> android.animation.ObjectAnimator ofFloat(T p0, android.util.Property<T,java.lang.Float> p1, android.util.Property<T,java.lang.Float> p2, android.graphics.Path p3) { return null; }',
      'public static <T> android.animation.ObjectAnimator ofFloat(T p0, android.util.Property<T,java.lang.Float> p1, android.util.Property<T,java.lang.Float> p2, android.graphics.Path p3) { android.graphics.PathMeasure pm = new android.graphics.PathMeasure(p3, false); float len = pm.getLength(); int n = 64; Keyframe[] kx = new Keyframe[n + 1], ky = new Keyframe[n + 1]; float[] pos = new float[2]; for (int i = 0; i <= n; i++) { float f = i / (float) n; pm.getPosTan(len * f, pos, null); kx[i] = Keyframe.ofFloat(f, pos[0]); ky[i] = Keyframe.ofFloat(f, pos[1]); } java.util.ArrayList<PropertyValuesHolder> l = new java.util.ArrayList<PropertyValuesHolder>(); if (p1 != null) l.add(PropertyValuesHolder.ofKeyframe(p1, kx)); if (p2 != null) l.add(PropertyValuesHolder.ofKeyframe(p2, ky)); return ofPropertyValuesHolder(p0, l.toArray(new PropertyValuesHolder[l.size()]));   /* first contour only (PathMeasure) */ }')
edit2('core/java/android/animation/ObjectAnimator.java', 'public static android.animation.ObjectAnimator ofInt(Object p0, String p1, String p2, android.graphics.Path p3) { return null; }',
      'public static android.animation.ObjectAnimator ofInt(Object p0, String p1, String p2, android.graphics.Path p3) { android.graphics.PathMeasure pm = new android.graphics.PathMeasure(p3, false); float len = pm.getLength(); int n = 64; Keyframe[] kx = new Keyframe[n + 1], ky = new Keyframe[n + 1]; float[] pos = new float[2]; for (int i = 0; i <= n; i++) { float f = i / (float) n; pm.getPosTan(len * f, pos, null); kx[i] = Keyframe.ofInt(f, Math.round(pos[0])); ky[i] = Keyframe.ofInt(f, Math.round(pos[1])); } java.util.ArrayList<PropertyValuesHolder> l = new java.util.ArrayList<PropertyValuesHolder>(); if (p1 != null) l.add(PropertyValuesHolder.ofKeyframe(p1, kx)); if (p2 != null) l.add(PropertyValuesHolder.ofKeyframe(p2, ky)); return ofPropertyValuesHolder(p0, l.toArray(new PropertyValuesHolder[l.size()]));   /* first contour only (PathMeasure) */ }')
edit2('core/java/android/animation/ObjectAnimator.java', 'public static <T> android.animation.ObjectAnimator ofInt(T p0, android.util.Property<T,java.lang.Integer> p1, android.util.Property<T,java.lang.Integer> p2, android.graphics.Path p3) { return null; }',
      'public static <T> android.animation.ObjectAnimator ofInt(T p0, android.util.Property<T,java.lang.Integer> p1, android.util.Property<T,java.lang.Integer> p2, android.graphics.Path p3) { android.graphics.PathMeasure pm = new android.graphics.PathMeasure(p3, false); float len = pm.getLength(); int n = 64; Keyframe[] kx = new Keyframe[n + 1], ky = new Keyframe[n + 1]; float[] pos = new float[2]; for (int i = 0; i <= n; i++) { float f = i / (float) n; pm.getPosTan(len * f, pos, null); kx[i] = Keyframe.ofInt(f, Math.round(pos[0])); ky[i] = Keyframe.ofInt(f, Math.round(pos[1])); } java.util.ArrayList<PropertyValuesHolder> l = new java.util.ArrayList<PropertyValuesHolder>(); if (p1 != null) l.add(PropertyValuesHolder.ofKeyframe(p1, kx)); if (p2 != null) l.add(PropertyValuesHolder.ofKeyframe(p2, ky)); return ofPropertyValuesHolder(p0, l.toArray(new PropertyValuesHolder[l.size()]));   /* first contour only (PathMeasure) */ }')
edit2('core/java/android/widget/CompoundButton.java', 'public android.graphics.drawable.Drawable getButtonDrawable() { return null; }',
      'public android.graphics.drawable.Drawable getButtonDrawable() { return mButtonDrawable; }')
edit2('core/java/android/view/ViewGroup.java', 'public boolean getClipToPadding() { return false; }',
      'public boolean getClipToPadding() { return (mGroupFlags & FLAG_CLIP_TO_PADDING) == FLAG_CLIP_TO_PADDING; }')
edit2('core/java/android/widget/TextView.java', 'public boolean isHorizontallyScrollable() { return false; }',
      'public boolean isHorizontallyScrollable() { return mHorizontallyScrolling; }')

# Java 7 Closeable/AutoCloseable on JDK classes (kdeconnect: IncompatibleClassChangeError "interface not implemented" when Kotlin's
# Closeable.closeSafe() gets a DatagramSocket); FileLock.close()/acquiredBy() real bodies (also in scripts/api-stubgen.impl)
LJ = R + '/aosp-4.2.2/libcore/luni/src/main/java/'
def edit3(rel, old, new):
    p = LJ + rel; s = open(p).read()
    if new in s: print('already:', rel); return
    assert old in s, (rel, old[:70]); open(p, 'w').write(s.replace(old, new, 1)); print('patched:', rel)
edit3('java/net/Socket.java', 'public class Socket {', 'public class Socket implements java.io.Closeable {   // jbr [Java 7]')
edit3('java/net/ServerSocket.java', 'public class ServerSocket {', 'public class ServerSocket implements java.io.Closeable {   // jbr [Java 7]')
edit3('java/net/DatagramSocket.java', 'public class DatagramSocket {', 'public class DatagramSocket implements java.io.Closeable {   // jbr [Java 7]')
edit3('java/util/zip/ZipFile.java', 'public class ZipFile implements ZipConstants {', 'public class ZipFile implements java.io.Closeable, ZipConstants {   // jbr [Java 7]')
edit3('java/util/Scanner.java', 'public final class Scanner implements Iterator<String> {', 'public final class Scanner implements Closeable, Iterator<String> {   // jbr [Java 7]')
edit3('java/nio/channels/Selector.java', 'public abstract class Selector {', 'public abstract class Selector implements java.io.Closeable {   // jbr [Java 7]')
edit3('java/nio/channels/FileLock.java', 'public abstract class FileLock {', 'public abstract class FileLock implements AutoCloseable {   // jbr [Java 7]')
edit3('java/nio/channels/FileLock.java', '    public void close() throws java.io.IOException {  }', '    public void close() throws java.io.IOException { release(); }')
edit3('java/nio/channels/FileLock.java', '    public java.nio.channels.Channel acquiredBy() { return null; }', '    public java.nio.channels.Channel acquiredBy() { return channel(); }')
print("C27 applied")
