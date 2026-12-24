/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.graphics.drawable;

import android.animation.Animator;
import android.animation.AnimatorInflater;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.os.Handler;
import android.util.AttributeSet;
import android.util.Log;

import com.android.internal.R;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

import java.io.IOException;
import java.util.ArrayList;

/**
 * jbr [compat API 21], hand-written after 5.1: runs the &lt;target&gt; property animators on the groups/paths of the vector
 * drawable and redraws every frame while one is running (UI thread; no RenderThread).
 * shortcut: &lt;propertyValuesHolder&gt; targets (API 23) are skipped, add them to AnimatorInflater when an app needs them.
 * @hide
 */
public class AnimatedVectorDrawable extends Drawable implements Animatable {
    private Drawable mDrawable;
    private int mAlpha = 255;
    private ColorFilter mColorFilter;   // shortcut: alpha/filter set before inflate() are not pushed to mDrawable, upgrade by applying them after mutate()
    private final ArrayList<Animator> mAnimators = new ArrayList<Animator>();
    private ArrayList<Animatable2.AnimationCallback> mCallbacks;
    private int mPending;   // animators started and not yet ended
    private final Animator.AnimatorListener mListener = new AnimatorListenerAdapter() {
        @Override
        public void onAnimationEnd(Animator animation) {
            if (mPending > 0 && --mPending == 0) {
                invalidateSelf();
                // posted: 4.2.2's ValueAnimator loses a start() made from inside its own end notification
                if (mCallbacks != null) new Handler().post(new Runnable() {
                    public void run() {
                        notifyCallbacks(false);
                    }
                });
            }
        }
    };

    public AnimatedVectorDrawable() {
    }

    @Override
    public void inflate(Resources r, XmlPullParser parser, AttributeSet attrs) throws XmlPullParserException, IOException {
        inflate(r, parser, attrs, null);
    }

    @Override
    public void inflate(Resources r, XmlPullParser parser, AttributeSet attrs, Resources.Theme theme)
            throws XmlPullParserException, IOException {
        TypedArray a = obtainAttributes(r, theme, attrs, R.styleable.AnimatedVectorDrawable);
        int id = a.getResourceId(R.styleable.AnimatedVectorDrawable_drawable, 0);
        a.recycle();
        if (id != 0) {
            mDrawable = r.getDrawable(id, theme);
            if (mDrawable != null) mDrawable = mDrawable.mutate();
        }
        int depth = parser.getDepth();
        int type;
        while ((type = parser.next()) != XmlPullParser.END_DOCUMENT && (type != XmlPullParser.END_TAG || parser.getDepth() > depth)) {
            if (type == XmlPullParser.START_TAG && "target".equals(parser.getName())) {
                addTarget(r, theme, attrs.getAttributeValue(ANDROID_NS, "name"),
                        attrs.getAttributeResourceValue(ANDROID_NS, "animation", 0));
            }
        }
    }

    private static final String ANDROID_NS = "http://schemas.android.com/apk/res/android";

    private void addTarget(final Resources r, final Resources.Theme theme, String name, int animationId) {
        if (!(mDrawable instanceof VectorDrawable) || name == null || animationId == 0) return;
        VectorDrawable vector = (VectorDrawable) mDrawable;
        Object target = vector.getTargetByName(name);
        if (target == null) return;
        // AnimatorInflater and AnimationUtils only need the Context for its resources and theme.
        Context context = new ContextWrapper(null) {
            private Resources.Theme mTheme = theme;

            @Override
            public Resources getResources() {
                return r;
            }

            @Override
            public Resources.Theme getTheme() {
                if (mTheme == null) mTheme = r.newTheme();
                return mTheme;
            }
        };
        try {
            Animator animator = AnimatorInflater.loadAnimator(context, animationId);
            animator.setTarget(target);
            animator.addListener(mListener);
            mAnimators.add(animator);
            vector.setAllowCaching(false);
        } catch (RuntimeException e) {
            // an animator this platform cannot read leaves its target static, as before
            Log.w("AnimatedVectorDrawable", "cannot animate target " + name, e);
        }
    }

    private void notifyCallbacks(boolean start) {
        if (mCallbacks == null) return;
        for (Animatable2.AnimationCallback callback : new ArrayList<Animatable2.AnimationCallback>(mCallbacks)) {
            if (start) callback.onAnimationStart(this);
            else callback.onAnimationEnd(this);
        }
    }

    @Override
    public void draw(Canvas canvas) {
        if (mDrawable != null) mDrawable.draw(canvas);
        if (mPending > 0) invalidateSelf();
    }

    @Override
    protected void onBoundsChange(Rect bounds) {
        if (mDrawable != null) mDrawable.setBounds(bounds);
    }

    @Override
    public void setAlpha(int alpha) {
        mAlpha = alpha;
        if (mDrawable != null) mDrawable.setAlpha(alpha);
    }

    @Override
    public int getAlpha() {
        return mAlpha;
    }

    @Override
    public void setColorFilter(ColorFilter cf) {
        mColorFilter = cf;
        if (mDrawable != null) mDrawable.setColorFilter(cf);
    }

    @Override
    public ColorFilter getColorFilter() {
        return mColorFilter;
    }

    @Override
    public int getOpacity() {
        return mDrawable != null ? mDrawable.getOpacity() : PixelFormat.TRANSLUCENT;
    }

    @Override
    public int getIntrinsicWidth() {
        return mDrawable != null ? mDrawable.getIntrinsicWidth() : -1;
    }

    @Override
    public int getIntrinsicHeight() {
        return mDrawable != null ? mDrawable.getIntrinsicHeight() : -1;
    }

    @Override
    public boolean isStateful() {
        return mDrawable != null && mDrawable.isStateful();
    }

    @Override
    protected boolean onStateChange(int[] state) {
        return mDrawable != null && mDrawable.setState(state);
    }

    @Override
    public void start() {
        if (mPending > 0 || mAnimators.isEmpty()) return;
        mPending = mAnimators.size();
        notifyCallbacks(true);
        for (Animator animator : mAnimators) animator.start();
        invalidateSelf();
    }

    @Override
    public void stop() {
        if (mPending == 0) return;
        for (Animator animator : mAnimators) animator.end();
        invalidateSelf();
    }

    @Override
    public boolean isRunning() {
        return mPending > 0;
    }

    // jbr [compat API 23]: stop and rewind, last animator first so a property animated twice ends at its first value
    public void reset() {
        stop();
        for (int i = mAnimators.size() - 1; i >= 0; i--) rewind(mAnimators.get(i));
        invalidateSelf();
    }

    private static void rewind(Animator animator) {
        if (animator instanceof ObjectAnimator) {
            ((ObjectAnimator) animator).setCurrentPlayTime(0);
            ((ObjectAnimator) animator).cancel();   // setCurrentPlayTime leaves a stopped animator seeking
        } else if (animator instanceof AnimatorSet) {
            ArrayList<Animator> children = ((AnimatorSet) animator).getChildAnimations();
            for (int i = children.size() - 1; i >= 0; i--) rewind(children.get(i));
        }
    }

    // jbr [compat API 23] (Animatable2 is not implemented on purpose: an interface from framework-compat.jar cannot be a
    // superinterface of a framework.jar class)
    public void registerAnimationCallback(Animatable2.AnimationCallback callback) {
        if (callback == null) return;
        if (mCallbacks == null) mCallbacks = new ArrayList<Animatable2.AnimationCallback>();
        if (!mCallbacks.contains(callback)) mCallbacks.add(callback);
    }

    public boolean unregisterAnimationCallback(Animatable2.AnimationCallback callback) {
        return mCallbacks != null && mCallbacks.remove(callback);
    }

    public void clearAnimationCallbacks() {
        mCallbacks = null;
    }
}
