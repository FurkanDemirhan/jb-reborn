/* Hand-edited copy of the generated stub: concrete like the Android 10 class (apps instantiate it); overlay/jbr-compat-src wins. Licensed under the Apache License, Version 2.0. */

package android.graphics.drawable;

/**
 * jbr [compat API 28]: animated GIFs played with android.graphics.Movie (4.2.2 has no animated image decoder; WebP stays still).
 * Frames are rendered in software and drawn as a bitmap, so hardware accelerated canvases work.
 */
public class AnimatedImageDrawable extends android.graphics.drawable.Drawable implements android.graphics.drawable.Animatable {
    public static final int REPEAT_INFINITE = -1;

    private final android.graphics.Movie mMovie;
    private final android.graphics.Rect mCrop;
    private final int mWidth;
    private final int mHeight;
    private final android.graphics.PostProcessor mPostProcessor;
    private final android.graphics.Paint mPaint = new android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG);
    private final java.util.ArrayList<android.graphics.drawable.Animatable2.AnimationCallback> mCallbacks =
            new java.util.ArrayList<android.graphics.drawable.Animatable2.AnimationCallback>();
    private android.os.Handler mHandler;
    private android.graphics.Bitmap mFrame;
    private int mRepeatCount;
    private boolean mRunning;
    private long mStart;
    private long mElapsed;

    private final Runnable mInvalidate = new Runnable() {
        public void run() {
            invalidateSelf();
        }
    };

    public AnimatedImageDrawable() { this(null, 0, -1, -1, null, null); }

    /** @hide used by ImageDecoder */
    public AnimatedImageDrawable(android.graphics.Movie movie, int repeatCount, int width, int height,
            android.graphics.Rect crop, android.graphics.PostProcessor postProcessor) {
        mMovie = movie;
        mRepeatCount = repeatCount;
        int w = width > 0 ? width : movie != null ? movie.width() : -1;
        int h = height > 0 ? height : movie != null ? movie.height() : -1;
        mCrop = crop == null ? null : new android.graphics.Rect(crop);
        mWidth = mCrop == null ? w : mCrop.width();
        mHeight = mCrop == null ? h : mCrop.height();
        mPostProcessor = postProcessor;
    }

    @Override
    public void draw(android.graphics.Canvas p0) {
        if (mMovie == null) return;
        int duration = mMovie.duration();
        long elapsed = mElapsed;
        boolean finished = false;
        if (mRunning) {
            elapsed = android.os.SystemClock.uptimeMillis() - mStart;
            if (mRepeatCount != REPEAT_INFINITE && elapsed >= (long) duration * (mRepeatCount + 1)) {
                elapsed = (long) duration * (mRepeatCount + 1);
                finished = true;
            }
            mElapsed = elapsed;
        }
        boolean atEnd = mRepeatCount != REPEAT_INFINITE && elapsed >= (long) duration * (mRepeatCount + 1);
        mMovie.setTime(atEnd ? duration - 1 : (int) (elapsed % duration));
        int scaledWidth = mCrop == null ? mWidth : Math.max(mWidth, mCrop.right);
        int scaledHeight = mCrop == null ? mHeight : Math.max(mHeight, mCrop.bottom);
        if (mFrame == null) {
            mFrame = android.graphics.Bitmap.createBitmap(mMovie.width(), mMovie.height(),
                    android.graphics.Bitmap.Config.ARGB_8888);
        }
        mFrame.eraseColor(0);
        android.graphics.Canvas frame = new android.graphics.Canvas(mFrame);
        mMovie.draw(frame, 0, 0);
        if (mPostProcessor != null) {
            mPostProcessor.onPostProcess(frame);
        }
        android.graphics.Rect bounds = getBounds();
        if (mCrop == null) {
            p0.drawBitmap(mFrame, null, bounds, mPaint);
        } else {
            float sx = (float) mFrame.getWidth() / scaledWidth;
            float sy = (float) mFrame.getHeight() / scaledHeight;
            android.graphics.Rect src = new android.graphics.Rect((int) (mCrop.left * sx), (int) (mCrop.top * sy),
                    (int) (mCrop.right * sx), (int) (mCrop.bottom * sy));
            p0.drawBitmap(mFrame, src, bounds, mPaint);
        }
        if (finished) {
            mRunning = false;
            notifyAnimation(false);
        } else if (mRunning) {
            scheduleSelf(mInvalidate, android.os.SystemClock.uptimeMillis() + 20);
        }
    }

    @Override public int getIntrinsicWidth() { return mWidth; }
    @Override public int getIntrinsicHeight() { return mHeight; }
    @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
    @Override public void setAlpha(int p0) { mPaint.setAlpha(p0); invalidateSelf(); }
    @Override public void setColorFilter(android.graphics.ColorFilter p0) { mPaint.setColorFilter(p0); invalidateSelf(); }

    public int getRepeatCount() { return mRepeatCount; }
    public void setRepeatCount(int p0) { mRepeatCount = p0; }
    public boolean isRunning() { return mRunning; }

    public void start() {
        if (mMovie == null || mRunning) return;
        if (mRepeatCount != REPEAT_INFINITE && mElapsed >= (long) mMovie.duration() * (mRepeatCount + 1)) {
            mElapsed = 0;
        }
        mStart = android.os.SystemClock.uptimeMillis() - mElapsed;
        mRunning = true;
        invalidateSelf();
        notifyAnimation(true);
    }

    public void stop() {
        if (!mRunning) return;
        mElapsed = android.os.SystemClock.uptimeMillis() - mStart;
        mRunning = false;
        unscheduleSelf(mInvalidate);
        notifyAnimation(false);
    }

    private void notifyAnimation(final boolean started) {
        if (mCallbacks.isEmpty()) return;
        mHandler.post(new Runnable() {
            public void run() {
                for (android.graphics.drawable.Animatable2.AnimationCallback c
                        : new java.util.ArrayList<android.graphics.drawable.Animatable2.AnimationCallback>(mCallbacks)) {
                    if (started) {
                        c.onAnimationStart(AnimatedImageDrawable.this);
                    } else {
                        c.onAnimationEnd(AnimatedImageDrawable.this);
                    }
                }
            }
        });
    }

    /** @hide */
    public void registerAnimationCallback(android.graphics.drawable.Animatable2.AnimationCallback p0) {
        if (p0 == null || mCallbacks.contains(p0)) return;
        if (mHandler == null) {
            android.os.Looper looper = android.os.Looper.myLooper();
            mHandler = new android.os.Handler(looper != null ? looper : android.os.Looper.getMainLooper());
        }
        mCallbacks.add(p0);
    }

    /** @hide */
    public boolean unregisterAnimationCallback(android.graphics.drawable.Animatable2.AnimationCallback p0) {
        return mCallbacks.remove(p0);
    }

    public void clearAnimationCallbacks() { mCallbacks.clear(); }
}
