/*
 * Copyright (C) 2013 The Android Open Source Project
 * Copyright (C) 2026 JB-Reborn Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package android.media;

import java.io.FileDescriptor;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.util.Map;

/**
 * jbr [C101]: Real API 18 MediaMuxer backed by Stagefright MPEG4Writer JNI.
 * @hide
 */
public final class MediaMuxer {
    static {
        System.loadLibrary("media_jni");
    }

    public static final class OutputFormat {
        public static final int MUXER_OUTPUT_MPEG_4 = 0;
        public static final int MUXER_OUTPUT_WEBM = 1;
        public static final int MUXER_OUTPUT_3GPP = 2;
        public static final int MUXER_OUTPUT_HEIF = 3;
        public static final int MUXER_OUTPUT_OGG = 4;
        private OutputFormat() {}
    }

    private static final int MUXER_STATE_UNINITIALIZED = -1;
    private static final int MUXER_STATE_INITIALIZED = 0;
    private static final int MUXER_STATE_STARTED = 1;
    private static final int MUXER_STATE_STOPPED = 2;

    private long mNativeObject;
    private int mState = MUXER_STATE_UNINITIALIZED;
    private int mLastTrackIndex = -1;

    public MediaMuxer(String path, int format) throws IOException {
        if (path == null) {
            throw new IllegalArgumentException("path must not be null");
        }
        RandomAccessFile file = new RandomAccessFile(path, "rw");
        try {
            FileDescriptor fd = file.getFD();
            mNativeObject = nativeSetup(fd, format);
            mState = MUXER_STATE_INITIALIZED;
        } finally {
            file.close();
        }
    }

    public MediaMuxer(FileDescriptor fd, int format) throws IOException {
        if (fd == null) {
            throw new IllegalArgumentException("fd must not be null");
        }
        mNativeObject = nativeSetup(fd, format);
        mState = MUXER_STATE_INITIALIZED;
    }

    public void setOrientationHint(int degrees) {
        if (degrees != 0 && degrees != 90 && degrees != 180 && degrees != 270) {
            throw new IllegalArgumentException("Unsupported angle: " + degrees);
        }
        if (mState != MUXER_STATE_INITIALIZED) {
            throw new IllegalStateException("Can't set rotation after start");
        }
        nativeSetOrientationHint(mNativeObject, degrees);
    }

    public void setLocation(float latitude, float longitude) {
        int latitudex10000 = (int) (latitude * 10000 + 0.5);
        int longitudex10000 = (int) (longitude * 10000 + 0.5);
        if (latitudex10000 > 900000 || latitudex10000 < -900000) {
            throw new IllegalArgumentException("Latitude out of range");
        }
        if (longitudex10000 > 1800000 || longitudex10000 < -1800000) {
            throw new IllegalArgumentException("Longitude out of range");
        }
        if (mState != MUXER_STATE_INITIALIZED || mNativeObject == 0) {
            throw new IllegalStateException("Can't set location after start");
        }
        nativeSetLocation(mNativeObject, latitudex10000, longitudex10000);
    }

    public int addTrack(MediaFormat format) {
        if (format == null) {
            throw new IllegalArgumentException("format must not be null");
        }
        if (mState != MUXER_STATE_INITIALIZED) {
            throw new IllegalStateException("Muxer is not initialized");
        }
        Map<String, Object> formatMap = format.getMap();
        int mapSize = formatMap.size();
        if (mapSize <= 0) {
            throw new IllegalArgumentException("format map is empty");
        }
        String[] keys = new String[mapSize];
        Object[] values = new Object[mapSize];
        int i = 0;
        for (Map.Entry<String, Object> entry : formatMap.entrySet()) {
            keys[i] = entry.getKey();
            values[i] = entry.getValue();
            i++;
        }
        int trackIndex = nativeAddTrack(mNativeObject, keys, values);
        if (mLastTrackIndex >= trackIndex) {
            throw new IllegalArgumentException("Invalid format");
        }
        mLastTrackIndex = trackIndex;
        return trackIndex;
    }

    public void start() {
        if (mNativeObject == 0) {
            throw new IllegalStateException("Muxer has been released");
        }
        if (mState != MUXER_STATE_INITIALIZED) {
            throw new IllegalStateException("Can't start due to wrong state.");
        }
        nativeStart(mNativeObject);
        mState = MUXER_STATE_STARTED;
    }

    public void writeSampleData(int trackIndex, ByteBuffer byteBuf, MediaCodec.BufferInfo bufferInfo) {
        if (trackIndex < 0 || trackIndex > mLastTrackIndex) {
            throw new IllegalArgumentException("trackIndex is invalid");
        }
        if (byteBuf == null || bufferInfo == null) {
            throw new IllegalArgumentException("byteBuf and bufferInfo must not be null");
        }
        if (bufferInfo.size < 0 || bufferInfo.offset < 0
                || (bufferInfo.offset + bufferInfo.size) > byteBuf.capacity()
                || bufferInfo.presentationTimeUs < 0) {
            throw new IllegalArgumentException("bufferInfo invalid");
        }
        if (mNativeObject == 0) {
            throw new IllegalStateException("Muxer has been released");
        }
        if (mState != MUXER_STATE_STARTED) {
            throw new IllegalStateException("Can't write, muxer is not started");
        }
        nativeWriteSampleData(mNativeObject, trackIndex, byteBuf,
                bufferInfo.offset, bufferInfo.size, bufferInfo.presentationTimeUs, bufferInfo.flags);
    }

    public void stop() {
        if (mState != MUXER_STATE_STARTED) {
            throw new IllegalStateException("Can't stop due to wrong state.");
        }
        nativeStop(mNativeObject);
        mState = MUXER_STATE_STOPPED;
    }

    public void release() {
        if (mState == MUXER_STATE_STARTED) {
            try { stop(); } catch (RuntimeException ignored) { }
        }
        if (mNativeObject != 0) {
            nativeRelease(mNativeObject);
            mNativeObject = 0;
        }
        mState = MUXER_STATE_UNINITIALIZED;
    }

    @Override
    protected void finalize() throws Throwable {
        try {
            if (mNativeObject != 0) {
                nativeRelease(mNativeObject);
                mNativeObject = 0;
            }
        } finally {
            super.finalize();
        }
    }

    private static native long nativeSetup(FileDescriptor fd, int format);
    private static native void nativeRelease(long nativeObject);
    private static native void nativeStart(long nativeObject);
    private static native void nativeStop(long nativeObject);
    private static native int nativeAddTrack(long nativeObject, String[] keys, Object[] values);
    private static native void nativeSetOrientationHint(long nativeObject, int degrees);
    private static native void nativeSetLocation(long nativeObject, int latitude, int longitude);
    private static native void nativeWriteSampleData(long nativeObject, int trackIndex,
            ByteBuffer byteBuf, int offset, int size, long presentationTimeUs, int flags);
}
