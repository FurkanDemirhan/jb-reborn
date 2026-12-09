/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package android.graphics.drawable;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.Rect;

/**
 * Base class of drawables that wrap another drawable (jbr [compat API 23], hand-written). Forwards drawing, bounds, state, level,
 * alpha, color filter and sizes to the wrapped drawable like the API 23 class, so app subclasses (Material components, minSdk 23+
 * apps) work. InsetDrawable, ScaleDrawable, ClipDrawable and RotateDrawable extend it but keep their 4.2 implementations (they
 * override every method below and keep the child in their own state). C34.
 * shortcut: no ConstantState / theme support for the wrapper itself (mutate() mutates the child only).
 */
public abstract class DrawableWrapper extends Drawable implements Drawable.Callback {
    private Drawable mDrawable;

    protected DrawableWrapper() {
    }

    public DrawableWrapper(Drawable dr) {
        setDrawable(dr);
    }

    /** The wrapped drawable (4.2's Inset/Scale/Clip/RotateDrawable override this with their own accessor). */
    public Drawable getDrawable() {
        return mDrawable;
    }

    /** Replaces the wrapped drawable. */
    public void setDrawable(Drawable dr) {
        if (mDrawable != null) mDrawable.setCallback(null);
        mDrawable = dr;
        if (dr != null) {
            dr.setCallback(this);
            dr.setVisible(isVisible(), true);
            dr.setState(getState());
            dr.setLevel(getLevel());
            dr.setBounds(getBounds());
        }
        invalidateSelf();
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
    public int getChangingConfigurations() {
        return super.getChangingConfigurations() | (mDrawable != null ? mDrawable.getChangingConfigurations() : 0);
    }

    @Override
    public boolean getPadding(Rect padding) {
        if (mDrawable == null) { padding.set(0, 0, 0, 0); return false; }
        return mDrawable.getPadding(padding);
    }

    @Override
    public boolean setVisible(boolean visible, boolean restart) {
        final boolean superChanged = super.setVisible(visible, restart);
        final boolean changed = mDrawable != null && mDrawable.setVisible(visible, restart);
        return superChanged | changed;
    }

    @Override
    public void setAlpha(int alpha) {
        if (mDrawable != null) mDrawable.setAlpha(alpha);
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
        if (mDrawable != null) mDrawable.setColorFilter(colorFilter);
    }

    @Override
    public int getOpacity() {
        return mDrawable != null ? mDrawable.getOpacity() : PixelFormat.TRANSPARENT;
    }

    @Override
    public boolean isStateful() {
        return mDrawable != null && mDrawable.isStateful();
    }

    @Override
    protected boolean onStateChange(int[] state) {
        if (mDrawable != null && mDrawable.isStateful()) {
            final boolean changed = mDrawable.setState(state);
            if (changed) onBoundsChange(getBounds());
            return changed;
        }
        return false;
    }

    @Override
    protected boolean onLevelChange(int level) {
        return mDrawable != null && mDrawable.setLevel(level);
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
    public Drawable mutate() {
        if (mDrawable != null) mDrawable.mutate();
        return this;
    }

    // Drawable.Callback: forward the child's requests to our own callback
    public void invalidateDrawable(Drawable who) {
        final Callback callback = getCallback();
        if (callback != null) callback.invalidateDrawable(this);
    }

    public void scheduleDrawable(Drawable who, Runnable what, long when) {
        final Callback callback = getCallback();
        if (callback != null) callback.scheduleDrawable(this, what, when);
    }

    public void unscheduleDrawable(Drawable who, Runnable what) {
        final Callback callback = getCallback();
        if (callback != null) callback.unscheduleDrawable(this, what);
    }
}
