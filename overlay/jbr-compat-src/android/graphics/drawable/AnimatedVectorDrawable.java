/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.graphics.drawable;

import android.content.res.Resources;
import android.content.res.TypedArray;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.util.AttributeSet;

import com.android.internal.R;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

import java.io.IOException;

/**
 * jbr [compat API 21], hand-written: an &lt;animated-vector&gt; shows its static vector drawable; the property animations of the
 * &lt;target&gt; children are parsed away and never run (start() is a no-op).  Upgrade path: drive VectorDrawable groups/paths with
 * ObjectAnimators as the original does.
 * @hide
 */
public class AnimatedVectorDrawable extends Drawable implements Animatable {
    private Drawable mDrawable;
    private int mAlpha = 255;
    private ColorFilter mColorFilter;   // shortcut: alpha/filter set before inflate() are not pushed to mDrawable, upgrade by applying them after mutate()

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
            // <target> children: not animated here
        }
    }

    @Override
    public void draw(Canvas canvas) {
        if (mDrawable != null) mDrawable.draw(canvas);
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
    }

    @Override
    public void stop() {
    }

    @Override
    public boolean isRunning() {
        return false;
    }

    // jbr [compat API 23]: nothing is animated, so there is no animation state to rewind
    public void reset() {
    }

    // jbr [compat API 23]: animation callbacks never fire because nothing is animated (Animatable2 is not implemented on purpose:
    // an interface from framework-compat.jar cannot be a superinterface of a framework.jar class)
    public void registerAnimationCallback(Animatable2.AnimationCallback callback) {
    }

    public boolean unregisterAnimationCallback(Animatable2.AnimationCallback callback) {
        return false;
    }

    public void clearAnimationCallbacks() {
    }
}
