#!/usr/bin/env python3
"""C87 (scrcpy step 4, found by the device agent on the C82 test): scrcpy's ScreenCapture mirrors the display with the static
android.view.SurfaceControl display API (createDisplay/setDisplaySurface/setDisplayLayerStack/setDisplayProjection/openTransaction/
closeTransaction/getBuiltInDisplay/blank/unblank). In 4.2.2 these live as static methods of android.view.Surface (they moved to
SurfaceControl in 4.3), so the generated SurfaceControl stub made them NoSuchMethodException. This adds static forwarders to Surface.*
(same JNI, nothing else changes). frameworks/base core/java/android/view/SurfaceControl.java."""
import os
R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
p = R + "/aosp-4.2.2/frameworks/base/core/java/android/view/SurfaceControl.java"
s = open(p).read()
if "jbr [C87]" in s:
    print("already: SurfaceControl.java")
else:
    old = "    public static final android.os.Parcelable.Creator<android.view.SurfaceControl> CREATOR = null;\n"
    assert s.count(old) == 1
    new = old + '''
    // jbr [C87]: API 18 display-mirroring statics (4.2.2 keeps them on android.view.Surface)
    public static void openTransaction() { android.view.Surface.openTransaction(); }
    public static void closeTransaction() { android.view.Surface.closeTransaction(); }
    public static android.os.IBinder getBuiltInDisplay(int builtInDisplayId) { return android.view.Surface.getBuiltInDisplay(builtInDisplayId); }
    public static android.os.IBinder createDisplay(String name, boolean secure) { return android.view.Surface.createDisplay(name, secure); }
    public static void destroyDisplay(android.os.IBinder displayToken) { /* 4.2.2 has no explicit destroy: the token's last reference removes the display */ }
    public static void setDisplaySurface(android.os.IBinder displayToken, android.view.Surface surface) { android.view.Surface.setDisplaySurface(displayToken, surface); }
    public static void setDisplayLayerStack(android.os.IBinder displayToken, int layerStack) { android.view.Surface.setDisplayLayerStack(displayToken, layerStack); }
    public static void setDisplayProjection(android.os.IBinder displayToken, int orientation, android.graphics.Rect layerStackRect, android.graphics.Rect displayRect) {
        android.view.Surface.setDisplayProjection(displayToken, orientation, layerStackRect, displayRect);
    }
    public static void blankDisplay(android.os.IBinder displayToken) { android.view.Surface.blankDisplay(displayToken); }
    public static void unblankDisplay(android.os.IBinder displayToken) { android.view.Surface.unblankDisplay(displayToken); }
'''
    s = s.replace(old, new)
    open(p, "w").write(s)
    print("patched: SurfaceControl.java")
