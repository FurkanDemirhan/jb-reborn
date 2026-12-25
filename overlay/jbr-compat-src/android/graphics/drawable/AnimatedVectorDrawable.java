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
import android.animation.ValueAnimator;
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
    // jbr [AC209]: what a constant state needs to build an equal copy
    private Resources mRes;
    private Resources.Theme mTheme;
    private int mDrawableId;
    private State mState;
    private final ArrayList<String> mTargetNames = new ArrayList<String>();
    private final ArrayList<Integer> mTargetAnimations = new ArrayList<Integer>();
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
        mRes = r;
        mTheme = theme;
        mDrawableId = id;
        loadDrawable();
        int depth = parser.getDepth();
        int type;
        while ((type = parser.next()) != XmlPullParser.END_DOCUMENT && (type != XmlPullParser.END_TAG || parser.getDepth() > depth)) {
            if (type == XmlPullParser.START_TAG && "target".equals(parser.getName())) {
                String name = attrs.getAttributeValue(ANDROID_NS, "name");
                int animation = attrs.getAttributeResourceValue(ANDROID_NS, "animation", 0);
                mTargetNames.add(name);
                mTargetAnimations.add(animation);
                addTarget(r, theme, name, animation);
            }
        }
    }

    private void loadDrawable() {
        if (mDrawableId == 0) return;
        mDrawable = mRes.getDrawable(mDrawableId, mTheme);
        if (mDrawable != null) mDrawable = mDrawable.mutate();
    }

    // jbr [AC209]: Android 10 has a constant state; callers do getConstantState().newDrawable()
    @Override
    public ConstantState getConstantState() {
        if (mRes == null) return null;
        if (mState == null) mState = new State(this);   // kept: Resources holds constant states weakly
        return mState;
    }

    private static final class State extends ConstantState {
        private final AnimatedVectorDrawable mFirst;

        State(AnimatedVectorDrawable first) {
            mFirst = first;
        }

        @Override
        public Drawable newDrawable() {
            return newDrawable(mFirst.mRes);
        }

        @Override
        public Drawable newDrawable(Resources res) {
            AnimatedVectorDrawable copy = new AnimatedVectorDrawable();
            copy.mRes = res;
            copy.mTheme = res == mFirst.mRes ? mFirst.mTheme : null;
            copy.mDrawableId = mFirst.mDrawableId;
            copy.loadDrawable();
            for (int i = 0; i < mFirst.mTargetNames.size(); i++) {
                String name = mFirst.mTargetNames.get(i);
                int animation = mFirst.mTargetAnimations.get(i);
                copy.mTargetNames.add(name);
                copy.mTargetAnimations.add(animation);
                copy.addTarget(res, copy.mTheme, name, animation);
            }
            return copy;
        }

        @Override
        public int getChangingConfigurations() {
            return 0;
        }
    }

    /**
     * jbr [AC209]: hidden in Android too.
     * @hide
     */
    public boolean canReverse() {
        for (Animator animator : mAnimators) {
            if (animator instanceof AnimatorSet) {
                if (((AnimatorSet) animator).getTotalDuration() == -1) return false;
            } else if (!(animator instanceof ValueAnimator)) {
                return false;
            }
        }
        return !mAnimators.isEmpty();
    }

    /**
     * jbr [AC209]: play backwards from the end, or turn a running animation around.
     * @hide
     */
    public void reverse() {
        if (!canReverse()) return;
        boolean running = mPending > 0;
        mPending = 0;   // AnimatorSet.reverse() cancels first; those end notifications do not count
        for (Animator animator : mAnimators) {
            if (animator instanceof AnimatorSet) ((AnimatorSet) animator).reverse();
            else {
                ValueAnimator value = (ValueAnimator) animator;
                if (value.isStarted() && value.getCurrentPlayTime() == 0) value.cancel();   // no first frame yet
                value.reverse();
            }
        }
        mPending = mAnimators.size();
        if (!running) notifyCallbacks(true);
        invalidateSelf();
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
            ((ObjectAnimator) animator).start();   // jbr [AC209]: forget a reverse() direction, else 0 is the end value
            ((ObjectAnimator) animator).cancel();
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
