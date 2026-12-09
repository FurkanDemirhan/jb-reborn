/* jbr [compat API 26], hand-written: adaptive icons (background + foreground layer, clipped by an icon mask). The layers are 108dp-style canvases of which the inner 2/3 are visible: the layer
 * bounds are the drawable bounds inflated by 1/4 on each side (as in Android 8+). The mask is a circle-ish rounded square (config_icon_mask is not read on this platform). */
package android.graphics.drawable;

import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.Outline;
import android.graphics.Path;
import android.graphics.PixelFormat;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.graphics.RectF;

/**
 * jbr [compat API 26]: adaptive icon drawable.
 * @hide
 */
public class AdaptiveIconDrawable extends Drawable implements Drawable.Callback {
    private static final float EXTRA_INSET_PERCENTAGE = 1 / 4f;
    private static final float DEFAULT_VIEW_PORT_SCALE = 1f / (1 + 2 * EXTRA_INSET_PERCENTAGE);
    private Drawable mBackground, mForeground;
    private final Path mMask = new Path();
    private final Path mMaskScaled = new Path();
    private final Rect mTmp = new Rect();
    private int mAlpha = 255;

    public AdaptiveIconDrawable(Drawable backgroundDrawable, Drawable foregroundDrawable) {
        mBackground = backgroundDrawable;
        mForeground = foregroundDrawable;
        if (mBackground != null) mBackground.setCallback(this);
        if (mForeground != null) mForeground.setCallback(this);
        mMask.addRoundRect(new RectF(0, 0, 100, 100), 38, 38, Path.Direction.CW);   // 100x100 unit mask, scaled to the bounds in onBoundsChange
    }

    public Drawable getForeground() { return mForeground; }
    public Drawable getBackground() { return mBackground; }
    public static float getExtraInsetFraction() { return EXTRA_INSET_PERCENTAGE; }
    public Path getIconMask() { return mMaskScaled; }

    @Override
    protected void onBoundsChange(Rect bounds) {
        if (bounds.isEmpty()) return;
        int w = bounds.width(), h = bounds.height();
        int dx = (int) (w * EXTRA_INSET_PERCENTAGE), dy = (int) (h * EXTRA_INSET_PERCENTAGE);
        mTmp.set(bounds.left - dx, bounds.top - dy, bounds.right + dx, bounds.bottom + dy);
        if (mBackground != null) mBackground.setBounds(mTmp);
        if (mForeground != null) mForeground.setBounds(mTmp);
        android.graphics.Matrix m = new android.graphics.Matrix();
        m.setScale(w / 100f, h / 100f); m.postTranslate(bounds.left, bounds.top);
        mMask.transform(m, mMaskScaled);
    }

    @Override
    public void draw(Canvas canvas) {
        if (getBounds().isEmpty()) return;
        int save = canvas.save();
        canvas.clipPath(mMaskScaled);
        if (mBackground != null) mBackground.draw(canvas);
        if (mForeground != null) mForeground.draw(canvas);
        canvas.restoreToCount(save);
    }

    @Override public void invalidateSelf() { super.invalidateSelf(); }
    @Override public void setAlpha(int alpha) { mAlpha = alpha; if (mBackground != null) mBackground.setAlpha(alpha); if (mForeground != null) mForeground.setAlpha(alpha); }
    @Override public int getAlpha() { return mAlpha; }
    @Override public void setColorFilter(ColorFilter cf) { if (mBackground != null) mBackground.setColorFilter(cf); if (mForeground != null) mForeground.setColorFilter(cf); }
    @Override public int getOpacity() { return PixelFormat.TRANSLUCENT; }
    @Override public void setTint(int tintColor) { if (mBackground != null) mBackground.setColorFilter(tintColor, PorterDuff.Mode.SRC_ATOP); if (mForeground != null) mForeground.setColorFilter(tintColor, PorterDuff.Mode.SRC_ATOP); }
    @Override public int getIntrinsicWidth() { return (int) (Math.max(layerWidth(mBackground), layerWidth(mForeground)) * DEFAULT_VIEW_PORT_SCALE); }
    @Override public int getIntrinsicHeight() { return (int) (Math.max(layerHeight(mBackground), layerHeight(mForeground)) * DEFAULT_VIEW_PORT_SCALE); }
    private static int layerWidth(Drawable d) { return d == null ? 0 : Math.max(d.getIntrinsicWidth(), 0); }
    private static int layerHeight(Drawable d) { return d == null ? 0 : Math.max(d.getIntrinsicHeight(), 0); }
    @Override public boolean isStateful() { return (mBackground != null && mBackground.isStateful()) || (mForeground != null && mForeground.isStateful()); }
    @Override protected boolean onStateChange(int[] state) {
        boolean c = false;
        if (mBackground != null) c |= mBackground.setState(state);
        if (mForeground != null) c |= mForeground.setState(state);
        return c;
    }
    @Override public Drawable mutate() {
        if (mBackground != null) mBackground.mutate();
        if (mForeground != null) mForeground.mutate();
        return this;
    }
    @Override public ConstantState getConstantState() {
        final Drawable.ConstantState bg = mBackground != null ? mBackground.getConstantState() : null;
        final Drawable.ConstantState fg = mForeground != null ? mForeground.getConstantState() : null;
        if ((mBackground != null && bg == null) || (mForeground != null && fg == null)) return null;
        return new ConstantState() {
            @Override public Drawable newDrawable() { return new AdaptiveIconDrawable(bg != null ? bg.newDrawable() : null, fg != null ? fg.newDrawable() : null); }
            @Override public int getChangingConfigurations() { return 0; }
        };
    }
    @Override public void invalidateDrawable(Drawable who) { invalidateSelf(); }
    @Override public void scheduleDrawable(Drawable who, Runnable what, long when) { scheduleSelf(what, when); }
    @Override public void unscheduleDrawable(Drawable who, Runnable what) { unscheduleSelf(what); }
}
