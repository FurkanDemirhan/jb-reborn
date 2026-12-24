/* Hand-edited copy of the generated stub: concrete like the Android 10 class (apps instantiate it); overlay/jbr-compat-src wins. Licensed under the Apache License, Version 2.0. */

package android.graphics.drawable;

/**
 * jbr [compat stub]: Android API class added after 4.2.2, default behaviour only (see scripts/api-stubgen-classes.py).
 * @hide
 */
public class ColorStateListDrawable extends android.graphics.drawable.Drawable implements android.graphics.drawable.Drawable.Callback {
    public ColorStateListDrawable() { }
    private android.content.res.ColorStateList mJbrColorStateList;
    private int mJbrAlpha = -1;   // -1: the colour's own alpha is used (Android 10 mState.mAlpha)
    private android.graphics.ColorFilter mJbrColorFilter;
    public ColorStateListDrawable(android.content.res.ColorStateList p0) { mJbrColorStateList = p0; }
    public void clearAlpha() { mJbrAlpha = -1; }
    /** Android 10: an explicit alpha replaces the alpha of the current colour; otherwise the colour's own alpha. */
    public int getAlpha() {
        // Android 10 only applies the alpha while a ColorStateList is set (onStateChange returns early otherwise).
        int color = mJbrColorStateList != null ? mJbrColorStateList.getColorForState(getState(), mJbrColorStateList.getDefaultColor()) : 0;
        if (mJbrColorStateList != null && mJbrAlpha != -1) color = (color & 0xFFFFFF) | (Math.max(0, Math.min(255, mJbrAlpha)) << 24);
        return android.graphics.Color.alpha(color);
    }
    public void draw(android.graphics.Canvas p0) {  }
    /** Android 10 default: a ColorStateList of colour 0 when none was set. */
    public android.content.res.ColorStateList getColorStateList() { return mJbrColorStateList != null ? mJbrColorStateList : android.content.res.ColorStateList.valueOf(0); }
    public int getOpacity() {
        if (mJbrColorFilter != null) return android.graphics.PixelFormat.TRANSLUCENT;   // jbr [AC204]
        int alpha = android.graphics.Color.alpha(mJbrColorStateList != null ? mJbrColorStateList.getDefaultColor() : 0);
        return alpha == 255 ? android.graphics.PixelFormat.OPAQUE : alpha == 0 ? android.graphics.PixelFormat.TRANSPARENT : android.graphics.PixelFormat.TRANSLUCENT;
    }
    public boolean hasFocusStateSpecified() { return false; }
    public void invalidateDrawable(android.graphics.drawable.Drawable p0) {  }
    public void scheduleDrawable(android.graphics.drawable.Drawable p0, Runnable p1, long p2) {  }
    public void setAlpha(int p0) { mJbrAlpha = p0; }
    public void setColorFilter(android.graphics.ColorFilter p0) { mJbrColorFilter = p0; }
    public android.graphics.ColorFilter getColorFilter() { return mJbrColorFilter; }
    public void setColorStateList(android.content.res.ColorStateList p0) { mJbrColorStateList = p0; }
    public void unscheduleDrawable(android.graphics.drawable.Drawable p0, Runnable p1) {  }
}
