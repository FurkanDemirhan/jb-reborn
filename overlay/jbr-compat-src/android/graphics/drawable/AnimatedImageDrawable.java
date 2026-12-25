/* Hand-edited copy of the generated stub: concrete like the Android 10 class (apps instantiate it); overlay/jbr-compat-src wins. Licensed under the Apache License, Version 2.0. */

package android.graphics.drawable;

/**
 * jbr [compat API 28]: animated GIFs played with android.graphics.Movie (4.2.2 has no animated image decoder); animated WebP
 * with {@link JbrWebp} (AC210). Frames are rendered in software and drawn as a bitmap, so hardware accelerated canvases work.
 * shortcut: WebP frames are decoded in draw(); decode ahead on a thread if large animations stutter.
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
    // jbr [AC210]: WebP playback is by frame, never skipping: each step costs one frame decode
    private JbrWebp mWebp;
    private int mIndex, mLoop;
    private long mNextAt;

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

    /**
     * jbr [AC210]: used by ImageDecoder.
     * @hide
     */
    public AnimatedImageDrawable(JbrWebp webp, int width, int height, android.graphics.Rect crop,
            android.graphics.PostProcessor postProcessor) {
        this(null, webp.repeatCount, width > 0 ? width : webp.width, height > 0 ? height : webp.height, crop, postProcessor);
        mWebp = webp;
    }

    private void drawWebp(android.graphics.Canvas canvas) {
        final long now = android.os.SystemClock.uptimeMillis();
        boolean finished = false;
        if (mRunning && now >= mNextAt) {
            if (mIndex + 1 < mWebp.frameCount()) {
                mIndex++;
            } else if (mRepeatCount == REPEAT_INFINITE || mLoop < mRepeatCount) {
                mLoop++;
                mIndex = 0;
            } else {
                finished = true;
            }
            if (!finished) mNextAt = now + mWebp.duration(mIndex);
        }
        android.graphics.Bitmap image = mWebp.frame(mIndex);
        if (mPostProcessor != null) {   // on a copy: the next frame is composed on the unprocessed one
            if (mFrame == null) {
                mFrame = android.graphics.Bitmap.createBitmap(mWebp.width, mWebp.height,
                        android.graphics.Bitmap.Config.ARGB_8888);
            }
            mFrame.eraseColor(0);
            android.graphics.Canvas copy = new android.graphics.Canvas(mFrame);
            copy.drawBitmap(image, 0, 0, null);
            mPostProcessor.onPostProcess(copy);
            image = mFrame;
        }
        blit(canvas, image);
        if (finished) {
            mRunning = false;
            notifyAnimation(false);
        } else if (mRunning) {
            scheduleSelf(mInvalidate, mNextAt);
        }
    }

    private void blit(android.graphics.Canvas canvas, android.graphics.Bitmap image) {
        if (mCrop == null) {
            canvas.drawBitmap(image, null, getBounds(), mPaint);
            return;
        }
        final float sx = (float) image.getWidth() / Math.max(mWidth, mCrop.right);
        final float sy = (float) image.getHeight() / Math.max(mHeight, mCrop.bottom);
        canvas.drawBitmap(image, new android.graphics.Rect((int) (mCrop.left * sx), (int) (mCrop.top * sy),
                (int) (mCrop.right * sx), (int) (mCrop.bottom * sy)), getBounds(), mPaint);
    }

    @Override
    public void draw(android.graphics.Canvas p0) {
        if (mWebp != null) {
            drawWebp(p0);
            return;
        }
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
        blit(p0, mFrame);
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
        if ((mMovie == null && mWebp == null) || mRunning) return;
        if (mWebp != null) {   // jbr [AC210]
            if (mRepeatCount != REPEAT_INFINITE && mLoop >= mRepeatCount && mIndex == mWebp.frameCount() - 1) {
                mIndex = mLoop = 0;
            }
            mNextAt = android.os.SystemClock.uptimeMillis() + mWebp.duration(mIndex);
        } else if (mRepeatCount != REPEAT_INFINITE && mElapsed >= (long) mMovie.duration() * (mRepeatCount + 1)) {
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

    /**
     * jbr [AC210]: the RIFF container of animated WebP. libwebp 0.2 has no demuxer, so each ANMF frame is wrapped as a still
     * file, decoded by BitmapFactory and composed here. The input is untrusted: every size is checked before use.
     * @hide
     */
    public static final class JbrWebp {
        /** Canvas limit: 8 MB per bitmap, two or three are alive. */
        public static final int MAX_PIXELS = 1 << 21;
        private static final int MAX_FRAMES = 2048;

        private static final class Frame {
            int x, y, width, height, duration, alphaAt, alphaLength, imageAt, imageLength;
            boolean blend, dispose;
        }

        /** Canvas size. */
        public final int width, height;
        /** As Android: 0 plays once, -1 forever. */
        public final int repeatCount;
        private final byte[] mData;
        private final java.util.ArrayList<Frame> mFrames = new java.util.ArrayList<Frame>();
        private android.graphics.Bitmap mCanvas;
        private int mComposed = -1;

        private JbrWebp(byte[] data, int width, int height, int loops) {
            mData = data;
            this.width = width;
            this.height = height;
            repeatCount = loops == 0 ? REPEAT_INFINITE : loops - 1;
        }

        public static boolean isAnimated(byte[] d) {
            return d.length > 30 && tag(d, 0, "RIFF") && tag(d, 8, "WEBP") && tag(d, 12, "VP8X") && (d[20] & 2) != 0;
        }

        /** Null if the data is not a well formed animation within the limits. */
        public static JbrWebp parse(byte[] d) {
            if (!isAnimated(d)) return null;
            final int width = u24(d, 24) + 1;
            final int height = u24(d, 27) + 1;
            if ((long) width * height > MAX_PIXELS) return null;
            JbrWebp webp = null;
            for (int at = 12; at + 8 <= d.length; ) {
                final int length = chunkLength(d, at, d.length);
                if (length < 0) break;   // truncated: play what is complete
                if (tag(d, at, "ANIM") && length >= 6 && webp == null) {
                    webp = new JbrWebp(d, width, height, (d[at + 12] & 0xff) | (d[at + 13] & 0xff) << 8);
                } else if (tag(d, at, "ANMF") && length >= 16 && webp != null && webp.mFrames.size() < MAX_FRAMES) {
                    final Frame f = webp.readFrame(at + 8, length);
                    if (f == null) return null;
                    webp.mFrames.add(f);
                }
                at += 8 + length + (length & 1);
            }
            return webp == null || webp.mFrames.isEmpty() ? null : webp;
        }

        private Frame readFrame(int at, int length) {
            final Frame f = new Frame();
            f.x = 2 * u24(mData, at);
            f.y = 2 * u24(mData, at + 3);
            f.width = u24(mData, at + 6) + 1;
            f.height = u24(mData, at + 9) + 1;
            f.duration = u24(mData, at + 12);
            if (f.duration <= 10) f.duration = 100;   // as browsers
            f.blend = (mData[at + 15] & 2) == 0;
            f.dispose = (mData[at + 15] & 1) != 0;
            if (f.x + (long) f.width > width || f.y + (long) f.height > height) return null;
            final int end = at + length;
            for (int c = at + 16; c + 8 <= end; ) {
                final int size = chunkLength(mData, c, end);
                if (size < 0) return null;
                if (tag(mData, c, "ALPH")) {
                    f.alphaAt = c;
                    f.alphaLength = 8 + size;
                } else if (tag(mData, c, "VP8 ") || tag(mData, c, "VP8L")) {
                    f.imageAt = c;
                    f.imageLength = 8 + size;
                }
                c += 8 + size + (size & 1);
            }
            return f.imageLength == 0 ? null : f;
        }

        public int frameCount() { return mFrames.size(); }

        public int duration(int index) { return mFrames.get(index).duration; }

        /** The canvas as shown during frame index. The bitmap is reused by the next call; do not keep it. */
        public android.graphics.Bitmap frame(int index) {
            if (mCanvas == null) {
                mCanvas = android.graphics.Bitmap.createBitmap(width, height, android.graphics.Bitmap.Config.ARGB_8888);
            }
            if (index < mComposed) {
                mCanvas.eraseColor(0);
                mComposed = -1;
            }
            final android.graphics.Canvas canvas = new android.graphics.Canvas(mCanvas);
            while (mComposed < index) {
                if (mComposed >= 0 && mFrames.get(mComposed).dispose) {
                    final Frame old = mFrames.get(mComposed);
                    final android.graphics.Paint clear = new android.graphics.Paint();
                    clear.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.CLEAR));
                    canvas.drawRect(old.x, old.y, old.x + old.width, old.y + old.height, clear);
                }
                final Frame f = mFrames.get(++mComposed);
                final android.graphics.Bitmap image = decode(f);
                if (image == null) continue;   // a broken frame leaves the last picture
                final android.graphics.Paint paint = new android.graphics.Paint();
                if (!f.blend) {
                    paint.setXfermode(new android.graphics.PorterDuffXfermode(android.graphics.PorterDuff.Mode.SRC));
                }
                canvas.drawBitmap(image, f.x, f.y, paint);
                image.recycle();
            }
            return mCanvas;
        }

        private android.graphics.Bitmap decode(Frame f) {
            final int header = f.alphaLength > 0 ? 30 : 12;
            final int alpha = f.alphaLength + (f.alphaLength & 1);
            final byte[] still = new byte[header + alpha + f.imageLength + (f.imageLength & 1)];
            put(still, 0, "RIFF");
            le32(still, 4, still.length - 8);
            put(still, 8, "WEBP");
            if (f.alphaLength > 0) {
                put(still, 12, "VP8X");
                le32(still, 16, 10);
                still[20] = 0x10;   // has alpha
                le24(still, 24, f.width - 1);
                le24(still, 27, f.height - 1);
                System.arraycopy(mData, f.alphaAt, still, header, f.alphaLength);
            }
            System.arraycopy(mData, f.imageAt, still, header + alpha, f.imageLength);
            // the image's own header may claim another size than the frame: look before allocating
            final android.graphics.BitmapFactory.Options o = new android.graphics.BitmapFactory.Options();
            o.inJustDecodeBounds = true;
            android.graphics.BitmapFactory.decodeByteArray(still, 0, still.length, o);
            if (o.outWidth != f.width || o.outHeight != f.height) return null;
            o.inJustDecodeBounds = false;
            return android.graphics.BitmapFactory.decodeByteArray(still, 0, still.length, o);
        }

        private static int chunkLength(byte[] d, int at, int end) {
            final long length = u24(d, at + 4) | (long) (d[at + 7] & 0xff) << 24;
            return length <= end - at - 8 ? (int) length : -1;
        }

        private static boolean tag(byte[] d, int at, String tag) {
            for (int i = 0; i < 4; i++) {
                if (d[at + i] != (byte) tag.charAt(i)) return false;
            }
            return true;
        }

        private static int u24(byte[] d, int at) {
            return (d[at] & 0xff) | (d[at + 1] & 0xff) << 8 | (d[at + 2] & 0xff) << 16;
        }

        private static void put(byte[] d, int at, String tag) {
            for (int i = 0; i < 4; i++) d[at + i] = (byte) tag.charAt(i);
        }

        private static void le24(byte[] d, int at, int v) {
            d[at] = (byte) v;
            d[at + 1] = (byte) (v >> 8);
            d[at + 2] = (byte) (v >> 16);
        }

        private static void le32(byte[] d, int at, int v) {
            le24(d, at, v);
            d[at + 3] = (byte) (v >>> 24);
        }
    }
}
