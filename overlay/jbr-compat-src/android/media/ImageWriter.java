/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package android.media;

import android.graphics.ImageFormat;
import android.graphics.Rect;
import android.os.Handler;
import android.os.Looper;
import android.view.Surface;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;

/**
 * jbr [AC199]: ImageWriter (API 23) on the 4.2.2 BufferQueue: a CPU producer for any Surface.
 * Deviations: BufferQueue has no producer release callback here, so onImageReleased is posted once per queued image
 * as soon as it is queued (the next dequeueInputImage is what waits for the consumer); an Image of another
 * producer is copied, not moved. Hand-written (keep in scripts/api-stubgen-classes.skip).
 * @hide
 */
public class ImageWriter implements AutoCloseable {
    private static final long TIMESTAMP_AUTO = Long.MIN_VALUE;   // NATIVE_WINDOW_TIMESTAMP_AUTO
    private static final int HAL_BLOB = 0x21;

    private final int mMaxImages;
    private final int mFormat;
    private long mContext;
    private final ArrayList<WriterImage> mDequeued = new ArrayList<WriterImage>();
    private OnImageReleasedListener mListener;
    private Handler mHandler;

    public interface OnImageReleasedListener {
        void onImageReleased(ImageWriter writer);
    }

    public static ImageWriter newInstance(Surface surface, int maxImages) {
        return new ImageWriter(surface, maxImages, 0);
    }

    public static ImageWriter newInstance(Surface surface, int maxImages, int format) {
        if (format == 0) {
            throw new IllegalArgumentException("Invalid format is specified: " + format);
        }
        return new ImageWriter(surface, maxImages, format);
    }

    private ImageWriter(Surface surface, int maxImages, int format) {
        if (surface == null || maxImages < 1 || maxImages > 30) {
            throw new IllegalArgumentException("Illegal input argument: surface " + surface
                    + ", maxImages: " + maxImages);
        }
        int[] info = new int[1];
        mMaxImages = maxImages;
        mContext = nativeInit(surface, maxImages, format, info);
        mFormat = format != 0 ? format : info[0] == HAL_BLOB ? ImageFormat.JPEG : info[0];
    }

    public int getMaxImages() {
        return mMaxImages;
    }

    public int getFormat() {
        return mFormat;
    }

    public synchronized Image dequeueInputImage() {
        checkOpen();
        if (mDequeued.size() >= mMaxImages) {
            throw new IllegalStateException("Already dequeued max number of Images " + mMaxImages);
        }
        WriterImage image = dequeue();
        mDequeued.add(image);
        return image;
    }

    private WriterImage dequeue() {
        int[] info = new int[3];
        ByteBuffer[] buffers = new ByteBuffer[3];
        int[] rows = new int[3];
        int[] pixels = new int[3];
        long handle = nativeDequeue(mContext, info, buffers, rows, pixels);
        WriterPlane[] planes = new WriterPlane[info[2]];
        for (int i = 0; i < planes.length; i++) {
            planes[i] = new WriterPlane(buffers[i].order(ByteOrder.nativeOrder()), rows[i], pixels[i]);
        }
        return new WriterImage(handle, info[0], info[1], planes);
    }

    public synchronized void queueInputImage(Image image) {
        checkOpen();
        if (image == null) {
            throw new IllegalArgumentException("image shouldn't be null");
        }
        WriterImage target;
        if (image instanceof WriterImage) {
            target = (WriterImage) image;
            if (target.owner() != this || !mDequeued.remove(target)) {
                throw new IllegalStateException("Image was not dequeued from this writer or was already queued");
            }
        } else {
            target = copyOf(image);
        }
        Rect crop = target.getCropRect();
        long timestamp = target.mTimestamp;
        boolean locked = target.mPlanes.length != 0;
        target.invalidate();
        nativeQueue(mContext, target.mHandle, locked, timestamp, crop.left, crop.top, crop.right, crop.bottom);
        if (image != target) {
            image.close();
        }
        postReleased();
    }

    /** Images of an ImageReader and the like: 4.2.2 cannot move a buffer between queues, so copy the planes. */
    private WriterImage copyOf(Image source) {
        Image.Plane[] from = source.getPlanes();
        WriterImage target = dequeue();
        boolean ok = false;
        try {
            if (from.length == 0 || from.length != target.mPlanes.length
                    || source.getWidth() != target.getWidth() || source.getHeight() != target.getHeight()
                    || (from.length == 1 && (source.getFormat() != mFormat))) {
                throw new IllegalArgumentException("Only an image of the writer's size and layout can be queued");
            }
            for (int i = 0; i < from.length; i++) {
                int sub = i == 0 ? 1 : 2;
                copyPlane(from[i], target.mPlanes[i], target.getWidth() / sub, target.getHeight() / sub);
            }
            target.setCropRect(source.getCropRect());
            target.mTimestamp = source.getTimestamp();
            ok = true;
        } finally {
            if (!ok) {
                cancel(target);
            }
        }
        return target;
    }

    private static void copyPlane(Image.Plane from, Image.Plane to, int width, int height) {
        ByteBuffer src = from.getBuffer().duplicate();
        ByteBuffer dst = to.getBuffer().duplicate();
        if (from.getPixelStride() == 0) {   // JPEG blob
            src.clear();
            dst.clear();
            src.limit(Math.min(src.capacity(), dst.capacity()));
            dst.put(src);
            return;
        }
        int srcStep = from.getPixelStride();
        int dstStep = to.getPixelStride();
        for (int y = 0; y < height; y++) {
            int s = y * from.getRowStride();
            int d = y * to.getRowStride();
            if (srcStep == dstStep) {   // bulk row; the last interleaved chroma row is one byte short
                int n = Math.min(width * srcStep, Math.min(src.capacity() - s, dst.capacity() - d));
                src.limit(s + n).position(s);
                dst.limit(d + n).position(d);
                dst.put(src);
            } else {   // semi-planar <-> planar: one byte per sample
                for (int x = 0; x < width; x++) {
                    dst.put(d + x * dstStep, src.get(s + x * srcStep));
                }
            }
        }
    }

    public synchronized void setOnImageReleasedListener(OnImageReleasedListener listener, Handler handler) {
        if (listener != null) {
            Looper looper = handler != null ? handler.getLooper() : Looper.myLooper();
            if (looper == null) {
                throw new IllegalArgumentException("handler is null but the current thread is not a looper");
            }
            mHandler = new Handler(looper);
        } else {
            mHandler = null;
        }
        mListener = listener;
    }

    private void postReleased() {
        final OnImageReleasedListener listener = mListener;
        if (listener != null) {
            mHandler.post(new Runnable() {
                public void run() {
                    listener.onImageReleased(ImageWriter.this);
                }
            });
        }
    }

    public synchronized void close() {
        if (mContext == 0) {
            return;
        }
        setOnImageReleasedListener(null, null);
        while (!mDequeued.isEmpty()) {
            cancel(mDequeued.remove(mDequeued.size() - 1));
        }
        nativeClose(mContext);
        mContext = 0;
    }

    @Override
    protected void finalize() throws Throwable {
        try {
            close();
        } finally {
            super.finalize();
        }
    }

    private void checkOpen() {
        if (mContext == 0) {
            throw new IllegalStateException("ImageWriter is closed");
        }
    }

    private void cancel(WriterImage image) {
        boolean locked = image.mPlanes.length != 0;
        image.invalidate();
        nativeCancel(mContext, image.mHandle, locked);
    }

    private synchronized void discard(WriterImage image) {
        if (mDequeued.remove(image)) {
            cancel(image);
        }
    }

    private static final class WriterPlane extends Image.Plane {
        private ByteBuffer mBuffer;
        private final int mRowStride;
        private final int mPixelStride;

        WriterPlane(ByteBuffer buffer, int rowStride, int pixelStride) {
            mBuffer = buffer;
            mRowStride = rowStride;
            mPixelStride = pixelStride;
        }

        public ByteBuffer getBuffer() {
            if (mBuffer == null) {
                throw new IllegalStateException("Image is already released");
            }
            return mBuffer;
        }

        public int getRowStride() {
            getBuffer();
            return mRowStride;
        }

        public int getPixelStride() {
            getBuffer();
            return mPixelStride;
        }
    }

    private final class WriterImage extends Image {
        final long mHandle;
        final WriterPlane[] mPlanes;
        private final int mWidth;
        private final int mHeight;
        long mTimestamp = TIMESTAMP_AUTO;
        private boolean mValid = true;

        WriterImage(long handle, int width, int height, WriterPlane[] planes) {
            mHandle = handle;
            mWidth = width;
            mHeight = height;
            mPlanes = planes;
        }

        ImageWriter owner() {
            return ImageWriter.this;
        }

        /** The memory is unmapped after queue or cancel: drop the buffers so later access throws. */
        void invalidate() {
            mValid = false;
            for (int i = 0; i < mPlanes.length; i++) {
                ByteBuffer buffer = mPlanes[i].mBuffer;
                if (buffer != null) {
                    java.nio.NioUtils.freeDirectBuffer(buffer);
                    mPlanes[i].mBuffer = null;
                }
            }
        }

        private void checkValid() {
            if (!mValid) {
                throw new IllegalStateException("Image is already released");
            }
        }

        public int getFormat() {
            checkValid();
            return mFormat;
        }

        public int getWidth() {
            checkValid();
            return mWidth;
        }

        public int getHeight() {
            checkValid();
            return mHeight;
        }

        public long getTimestamp() {
            checkValid();
            return mTimestamp;
        }

        @Override
        public void setTimestamp(long timestamp) {
            checkValid();
            mTimestamp = timestamp;
        }

        public Plane[] getPlanes() {
            checkValid();
            return mPlanes.clone();
        }

        public void close() {
            discard(this);
        }
    }

    private static native long nativeInit(Surface surface, int maxImages, int format, int[] info);
    private static native long nativeDequeue(long context, int[] info, ByteBuffer[] planes, int[] rowStrides,
            int[] pixelStrides);
    private static native void nativeQueue(long context, long image, boolean locked, long timestamp,
            int left, int top, int right, int bottom);
    private static native void nativeCancel(long context, long image, boolean locked);
    private static native void nativeClose(long context);

    static {
        System.loadLibrary("media_jni");
    }
}
