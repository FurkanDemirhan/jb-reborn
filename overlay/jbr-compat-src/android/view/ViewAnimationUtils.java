/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package android.view;

import android.animation.Animator;
import android.animation.ValueAnimator;

/**
 * jbr [compat API 21], hand-written: circular reveal needs RenderNode clipping that 4.2 does not have. Returns a real
 * Animator over the radius values (listeners, duration and end callbacks work), without clipping the view.
 */
public final class ViewAnimationUtils {
    private ViewAnimationUtils() { }
    public static Animator createCircularReveal(View view, int centerX, int centerY, float startRadius, float endRadius) {
        return ValueAnimator.ofFloat(startRadius, endRadius);
    }
}
