/* Hand-edited copy of the generated stub: concrete like the Android 10 class (apps instantiate it); overlay/jbr-compat-src wins. Licensed under the Apache License, Version 2.0. */

package android.graphics.drawable;

/**
 * jbr [compat stub]: Android API class added after 4.2.2, default behaviour only (see scripts/api-stubgen-classes.py).
 * @hide
 */
public class AnimatedImageDrawable extends android.graphics.drawable.Drawable implements android.graphics.drawable.Animatable2 {
    public static final int REPEAT_INFINITE = -1;
    public AnimatedImageDrawable() { }
    public void clearAnimationCallbacks() {  }
    public void draw(android.graphics.Canvas p0) {  }
    public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    public int getRepeatCount() { return 0; }
    public boolean isAutoMirrored() { return false; }
    public boolean isRunning() { return false; }
    public void registerAnimationCallback(android.graphics.drawable.Animatable2.AnimationCallback p0) {  }
    public void setAlpha(int p0) {  }
    public void setColorFilter(android.graphics.ColorFilter p0) {  }
    public void setRepeatCount(int p0) {  }
    public void start() {  }
    public void stop() {  }
    public boolean unregisterAnimationCallback(android.graphics.drawable.Animatable2.AnimationCallback p0) { return false; }
}
