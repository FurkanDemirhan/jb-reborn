#!/usr/bin/env python3
"""C48 (user report: the status bar covers the top of some apps): edge-to-edge apps (AndroidX WindowCompat/EdgeToEdge set
LAYOUT_FULLSCREEN/LAYOUT_STABLE, which 4.2 honours) draw behind the status bar and pad themselves from View.OnApplyWindowInsetsListener
callbacks (API 20) -- which this ROM stored but never called. Now 4.2's fitSystemWindows() pass calls a view's listener first
(guarded: a listener that falls back to v.onApplyWindowInsets() reaches the legacy padding), consumed insets stop the pass, unconsumed
(possibly reduced) insets continue to the children; View.getRootWindowInsets() returns the window's insets (was null).
4.2's dispatch order and views without a listener are unchanged. Apply when no build uses the tree; commit on jbr-dev in frameworks/base."""
import os
T = os.environ.get("JBR_ROOT", "/Volumes/Android-Source") + "/aosp-4.2.2/frameworks/base/core/java/android/view/View.java"
s = open(T).read()
if "jbr [C48]" in s: raise SystemExit("already applied")
def rep(old, new):
    global s
    assert old in s, old[:70]; s = s.replace(old, new, 1)
rep("""    protected boolean fitSystemWindows(Rect insets) {
        if ((mViewFlags & FITS_SYSTEM_WINDOWS) == FITS_SYSTEM_WINDOWS) {""",
"""    protected boolean fitSystemWindows(Rect insets) {
        // jbr [C48]: the root records the window insets (getRootWindowInsets) ...
        if (mAttachInfo != null && mParent instanceof ViewRootImpl) {
            mAttachInfo.mJbrRootInsets = new WindowInsets(new Rect(insets));
        }
        // ... and an API 20 OnApplyWindowInsetsListener (AndroidX edge-to-edge) gets the insets first
        if (mJbrInsetsListener != null && !mJbrInInsetsListener) {
            mJbrInInsetsListener = true;
            try {
                WindowInsets r = mJbrInsetsListener.onApplyWindowInsets(this, new WindowInsets(new Rect(insets)));
                if (r == null || r.isConsumed()) {
                    return true;
                }
                insets.set(r.getSystemWindowInsetLeft(), r.getSystemWindowInsetTop(),
                        r.getSystemWindowInsetRight(), r.getSystemWindowInsetBottom());   // remaining insets go on to children
                return false;
            } finally {
                mJbrInInsetsListener = false;
            }
        }
        if ((mViewFlags & FITS_SYSTEM_WINDOWS) == FITS_SYSTEM_WINDOWS) {""")
rep("""    private OnApplyWindowInsetsListener mJbrInsetsListener;
""", """    private OnApplyWindowInsetsListener mJbrInsetsListener;
    /** jbr [C48]: set while the listener runs, so a listener calling v.onApplyWindowInsets() reaches the legacy padding */
    private boolean mJbrInInsetsListener;
""")
rep("    public android.view.WindowInsets getRootWindowInsets() { return null; }",
    "    public android.view.WindowInsets getRootWindowInsets() { return mAttachInfo != null ? mAttachInfo.mJbrRootInsets : null; }   // jbr [C48]")
rep("""    static class AttachInfo {
""", """    static class AttachInfo {
        /** jbr [C48]: the last window insets the root view received (View.getRootWindowInsets) */
        WindowInsets mJbrRootInsets;

""")
open(T, "w").write(s); print("C48 applied")
