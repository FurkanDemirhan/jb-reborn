/* Copyright (C) The Android Open Source Project. Licensed under the Apache License, Version 2.0.
 * http://www.apache.org/licenses/LICENSE-2.0 */

package android.media;

import android.graphics.SurfaceTexture;
import android.opengl.EGL14;
import android.opengl.EGLConfig;
import android.opengl.EGLContext;
import android.opengl.EGLDisplay;
import android.opengl.EGLSurface;
import android.opengl.GLES11Ext;
import android.opengl.GLES20;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.util.Log;
import android.view.Surface;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.LinkedList;
import java.util.concurrent.CountDownLatch;

/**
 * jbr [AC203]: Android 10 MediaSync in Java. Video: frames released to the input surface are latched one at a time by
 * a SurfaceTexture and drawn to the output surface with GLES when the clock reaches their timestamp. The clock follows
 * the audio track's playback head; without a track it is the system clock.
 * shortcut: the VSYNC source is the system clock, a track cannot follow another clock, and the clock stops when the
 * audio runs dry (also at the end of an audio stream that is shorter than the video).
 * @hide
 */
public final class MediaSync {
    public static final int MEDIASYNC_ERROR_AUDIOTRACK_FAIL = 1;
    public static final int MEDIASYNC_ERROR_SURFACE_FAIL = 2;
    private static final String TAG = "MediaSync";
    private static final long NO_TIME = Long.MIN_VALUE;

    private static final class AudioBuffer {
        final ByteBuffer data;
        final int id;
        long timeUs;

        AudioBuffer(ByteBuffer data, int id, long timeUs) {
            this.data = data;
            this.id = id;
            this.timeUs = timeUs;
        }
    }

    private final Object mLock = new Object();
    private final LinkedList<AudioBuffer> mAudio = new LinkedList<AudioBuffer>();
    private HandlerThread mVideoThread;
    private HandlerThread mAudioThread;
    private Handler mVideoHandler;
    private Handler mAudioHandler;
    private Surface mOutput;
    private Surface mInput;
    private AudioTrack mTrack;
    private float mRate;   // 0: paused, the initial state as on Android 10
    private PlaybackParams mParams;
    private SyncParams mSync = new SyncParams();

    // clock: media time mAnchorUs was at track frame mAnchorFrame, or at mAnchorNanos without a track
    private long mAnchorUs = NO_TIME;
    private long mAnchorFrame;
    private long mAnchorNanos;
    private long mFramesWritten;

    private Callback mCallback;
    private Handler mCallbackHandler;
    private OnErrorListener mErrorListener;
    private Handler mErrorHandler;

    // video thread only
    private SurfaceTexture mTexture;
    private EGLDisplay mDisplay;
    private EGLContext mContext;
    private EGLSurface mWindow;
    private EGLConfig mConfig;
    private int mProgram;
    private int mTextureName;
    private int mAvailable;
    private boolean mHaveFrame;
    private boolean mPrerolled;
    private boolean mFailed;
    private long mFrameUs;
    private final float[] mMatrix = new float[16];
    private FloatBuffer mQuad;

    public MediaSync() { }

    protected void finalize() { }

    // ---- configuration

    public void setSurface(Surface surface) {
        synchronized (mLock) {
            if (mInput != null) {
                throw new IllegalStateException("the output surface cannot change after createInputSurface()");
            }
            if (surface != null && !surface.isValid()) {
                throw new IllegalArgumentException("invalid surface");
            }
            mOutput = surface;
        }
    }

    public Surface createInputSurface() {
        synchronized (mLock) {
            if (mOutput == null || mInput != null) {
                throw new IllegalStateException("needs an output surface, and only one input surface");
            }
        }
        final CountDownLatch done = new CountDownLatch(1);
        final boolean[] ok = new boolean[1];
        videoHandler().post(new Runnable() {
            public void run() {
                try {
                    initVideo();
                    ok[0] = true;
                } catch (RuntimeException e) {
                    Log.e(TAG, "cannot set up the video path", e);
                    releaseVideo();
                } finally {
                    done.countDown();
                }
            }
        });
        try {
            done.await();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        synchronized (mLock) {
            if (!ok[0]) {
                throw new IllegalStateException("cannot create the input surface");
            }
            mInput = new Surface(mTexture);
            return mInput;
        }
    }

    public void setAudioTrack(AudioTrack audioTrack) {
        synchronized (mLock) {
            if (!mAudio.isEmpty()) {
                throw new IllegalStateException("audio is queued; flush() first");
            }
            if (audioTrack != null && audioTrack.getState() != AudioTrack.STATE_INITIALIZED) {
                throw new IllegalArgumentException("audio track is not initialized");
            }
            mTrack = audioTrack;
            mAnchorUs = NO_TIME;
            if (audioTrack != null) {
                mFramesWritten = head(audioTrack);
                if (mAudioThread == null) {
                    mAudioThread = new HandlerThread("MediaSyncAudio", android.os.Process.THREAD_PRIORITY_AUDIO);
                    mAudioThread.start();
                    mAudioHandler = new Handler(mAudioThread.getLooper());
                }
            }
        }
    }

    public void setPlaybackParams(PlaybackParams params) {
        if (params == null) {
            throw new IllegalArgumentException("params is null");
        }
        synchronized (mLock) {
            float speed = params.jbrSpeed();
            if (!(speed >= 0)) {
                throw new IllegalArgumentException("unsupported speed " + speed);
            }
            long now = mediaTimeLocked();
            mParams = params;
            mRate = speed;
            if (mTrack == null) {
                anchorSystemLocked(now);
            } else if (speed == 0) {
                if (mTrack.getPlayState() == AudioTrack.PLAYSTATE_PLAYING) {
                    mTrack.pause();
                }
            } else {
                mTrack.setPlaybackParams(params);
                if (mAnchorUs != NO_TIME || !mAudio.isEmpty()) {
                    mTrack.play();
                }
            }
        }
        kick();
    }

    public PlaybackParams getPlaybackParams() {
        synchronized (mLock) {
            PlaybackParams p = mParams != null ? mParams : new PlaybackParams().allowDefaults();
            return p.setSpeed(mRate);
        }
    }

    public void setSyncParams(SyncParams params) {
        if (params == null) {
            throw new IllegalArgumentException("params is null");
        }
        synchronized (mLock) {
            int source = params.getSyncSource();
            if (mTrack != null && (source == SyncParams.SYNC_SOURCE_SYSTEM_CLOCK
                    || source == SyncParams.SYNC_SOURCE_VSYNC)) {
                throw new IllegalArgumentException("audio cannot follow sync source " + source);
            }
            if (mTrack == null && source == SyncParams.SYNC_SOURCE_AUDIO) {
                throw new IllegalArgumentException("no audio track to sync to");
            }
            mSync = params;
        }
    }

    public SyncParams getSyncParams() {
        synchronized (mLock) {
            return mSync;
        }
    }

    public MediaTimestamp getTimestamp() {
        synchronized (mLock) {
            long now = mediaTimeLocked();
            return now == NO_TIME ? null : new MediaTimestamp(now, System.nanoTime(), mRate);
        }
    }

    public void setCallback(Callback cb, Handler handler) {
        synchronized (mLock) {
            mCallback = cb;
            mCallbackHandler = handler != null ? handler : defaultHandler();
        }
    }

    public void setOnErrorListener(OnErrorListener listener, Handler handler) {
        synchronized (mLock) {
            mErrorListener = listener;
            mErrorHandler = handler != null ? handler : defaultHandler();
        }
    }

    private static Handler defaultHandler() {
        Looper looper = Looper.myLooper();
        return new Handler(looper != null ? looper : Looper.getMainLooper());
    }

    // ---- audio

    public void queueAudio(ByteBuffer audioData, int bufferId, long presentationTimeUs) {
        synchronized (mLock) {
            if (mTrack == null) {
                throw new IllegalStateException("AudioTrack is NOT set or audio thread is not created");
            }
            mAudio.add(new AudioBuffer(audioData, bufferId, presentationTimeUs));
        }
        kick();
    }

    private final Runnable mWriteAudio = new Runnable() {
        public void run() {
            final AudioBuffer buffer;
            final AudioTrack track;
            synchronized (mLock) {
                if (mTrack == null || mRate == 0 || mAudio.isEmpty()) {
                    return;
                }
                track = mTrack;
                buffer = mAudio.getFirst();
                if (buffer.data.hasRemaining() && track.getPlayState() != AudioTrack.PLAYSTATE_PLAYING) {
                    track.play();
                }
                if (mAnchorUs == NO_TIME) {
                    mAnchorUs = buffer.timeUs;
                    mAnchorFrame = mFramesWritten;
                }
            }
            int format = track.getAudioFormat();
            int frameSize = track.getChannelCount()
                    * (format == AudioFormat.ENCODING_PCM_8BIT ? 1 : format == 4 /* ENCODING_PCM_FLOAT */ ? 4 : 2);
            // about 20 ms, so that a blocking write returns soon enough for pause and flush
            int chunk = Math.min(buffer.data.remaining(), Math.max(1, track.getSampleRate() / 50) * frameSize);
            int written = chunk == 0 ? 0 : track.write(buffer.data, chunk, 0 /* WRITE_BLOCKING */);
            synchronized (mLock) {
                if (mTrack != track || mAudio.isEmpty() || mAudio.getFirst() != buffer) {
                    return;   // flushed meanwhile
                }
                if (written < 0) {
                    reportError(MEDIASYNC_ERROR_AUDIOTRACK_FAIL, written);
                    return;
                }
                mFramesWritten += written / frameSize;
                if (!buffer.data.hasRemaining()) {
                    mAudio.removeFirst();
                    returnBuffer(buffer);
                }
                if (!mAudio.isEmpty()) {
                    mAudioHandler.removeCallbacks(this);
                    mAudioHandler.postDelayed(this, written == 0 ? 10 : 0);
                }
            }
        }
    };

    private void returnBuffer(final AudioBuffer buffer) {
        if (mCallbackHandler == null) {
            return;
        }
        final Callback callback = mCallback;
        mCallbackHandler.post(new Runnable() {
            public void run() {
                if (callback != null) {
                    callback.onAudioBufferConsumed(MediaSync.this, buffer.data, buffer.id);
                }
            }
        });
    }

    private void reportError(final int what, final int extra) {
        synchronized (mLock) {
            final OnErrorListener listener = mErrorListener;
            if (listener == null) {
                Log.e(TAG, "error " + what + "/" + extra);
                return;
            }
            mErrorHandler.post(new Runnable() {
                public void run() {
                    listener.onError(MediaSync.this, what, extra);
                }
            });
        }
    }

    // ---- clock

    private static long head(AudioTrack track) {
        return track.getPlaybackHeadPosition() & 0xffffffffL;
    }

    private void anchorSystemLocked(long mediaUs) {
        mAnchorUs = mediaUs;
        mAnchorNanos = System.nanoTime();
    }

    private long mediaTimeLocked() {
        if (mAnchorUs == NO_TIME) {
            return NO_TIME;
        }
        if (mTrack == null) {
            return mAnchorUs + (long) ((System.nanoTime() - mAnchorNanos) / 1000 * (double) mRate);
        }
        return mAnchorUs + Math.max(0, head(mTrack) - mAnchorFrame) * 1000000L / mTrack.getSampleRate();
    }

    // ---- video

    private Handler videoHandler() {
        synchronized (mLock) {
            if (mVideoThread == null) {
                mVideoThread = new HandlerThread("MediaSyncVideo", android.os.Process.THREAD_PRIORITY_DISPLAY);
                mVideoThread.start();
                mVideoHandler = new Handler(mVideoThread.getLooper());
            }
            return mVideoHandler;
        }
    }

    private void kick() {
        synchronized (mLock) {
            if (mAudioHandler != null) {
                mAudioHandler.removeCallbacks(mWriteAudio);
                mAudioHandler.post(mWriteAudio);
            }
            if (mVideoHandler != null) {
                mVideoHandler.removeCallbacks(mRender);
                mVideoHandler.post(mRender);
            }
        }
    }

    private final Runnable mRender = new Runnable() {
        public void run() {
            while (mTexture != null && !mFailed) {
                if (!mHaveFrame) {
                    if (mAvailable == 0) {
                        return;
                    }
                    mTexture.updateTexImage();
                    mAvailable--;
                    mHaveFrame = true;
                    mFrameUs = mTexture.getTimestamp() / 1000;
                }
                long waitUs = 0;
                if (mPrerolled) {
                    synchronized (mLock) {
                        if (mRate == 0) {
                            return;
                        }
                        long now = mediaTimeLocked();
                        if (now == NO_TIME && mTrack == null) {
                            anchorSystemLocked(mFrameUs);
                            now = mFrameUs;
                        }
                        waitUs = now == NO_TIME ? 10000 : (long) ((mFrameUs - now) / mRate);
                    }
                }
                if (waitUs > 5000) {
                    mVideoHandler.removeCallbacks(this);
                    mVideoHandler.postDelayed(this, Math.min(waitUs / 1000, 100));
                    return;
                }
                if (waitUs >= -40000 || mAvailable == 0) {
                    draw();   // a late frame is dropped only when a newer one is waiting
                }
                mPrerolled = true;
                mHaveFrame = false;
            }
        }
    };

    private void initVideo() {
        mDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);
        int[] version = new int[2];
        check(EGL14.eglInitialize(mDisplay, version, 0, version, 1), "eglInitialize");
        int[] attribs = {
            EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT, EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT,
            EGL14.EGL_NONE };
        EGLConfig[] configs = new EGLConfig[1];
        int[] count = new int[1];
        check(EGL14.eglChooseConfig(mDisplay, attribs, 0, configs, 0, 1, count, 0) && count[0] > 0, "eglChooseConfig");
        mConfig = configs[0];
        mContext = EGL14.eglCreateContext(mDisplay, mConfig, EGL14.EGL_NO_CONTEXT,
                new int[] { EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE }, 0);
        check(mContext != EGL14.EGL_NO_CONTEXT, "eglCreateContext");
        Surface output;
        synchronized (mLock) {
            output = mOutput;
        }
        mWindow = EGL14.eglCreateWindowSurface(mDisplay, mConfig, output, new int[] { EGL14.EGL_NONE }, 0);
        check(mWindow != null && mWindow != EGL14.EGL_NO_SURFACE, "eglCreateWindowSurface");
        check(EGL14.eglMakeCurrent(mDisplay, mWindow, mWindow, mContext), "eglMakeCurrent");

        mProgram = GLES20.glCreateProgram();
        attach(GLES20.GL_VERTEX_SHADER, "attribute vec4 p; uniform mat4 m; varying vec2 t;"
                + "void main() { gl_Position = p; t = (m * vec4(p.xy * 0.5 + 0.5, 0.0, 1.0)).xy; }");
        attach(GLES20.GL_FRAGMENT_SHADER, "#extension GL_OES_EGL_image_external : require\n"
                + "precision mediump float; uniform samplerExternalOES s; varying vec2 t;"
                + "void main() { gl_FragColor = texture2D(s, t); }");
        GLES20.glLinkProgram(mProgram);
        int[] linked = new int[1];
        GLES20.glGetProgramiv(mProgram, GLES20.GL_LINK_STATUS, linked, 0);
        check(linked[0] != 0, "glLinkProgram");
        mQuad = ByteBuffer.allocateDirect(32).order(ByteOrder.nativeOrder()).asFloatBuffer();
        mQuad.put(new float[] { -1, -1, 1, -1, -1, 1, 1, 1 }).position(0);

        int[] names = new int[1];
        GLES20.glGenTextures(1, names, 0);
        mTextureName = names[0];
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, mTextureName);
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
        mTexture = new SurfaceTexture(mTextureName, true);
        mTexture.jbrSetSynchronousMode();
        mTexture.setOnFrameAvailableListener(new SurfaceTexture.OnFrameAvailableListener() {
            public void onFrameAvailable(SurfaceTexture st) {
                // delivered on the creating (video) thread
                mAvailable++;
                mRender.run();
            }
        });
    }

    private void attach(int type, String source) {
        int shader = GLES20.glCreateShader(type);
        GLES20.glShaderSource(shader, source);
        GLES20.glCompileShader(shader);
        GLES20.glAttachShader(mProgram, shader);
        GLES20.glDeleteShader(shader);
    }

    private static void check(boolean ok, String what) {
        if (!ok) {
            throw new RuntimeException(what + " failed: 0x" + Integer.toHexString(EGL14.eglGetError()));
        }
    }

    private void draw() {
        int[] size = new int[2];
        EGL14.eglQuerySurface(mDisplay, mWindow, EGL14.EGL_WIDTH, size, 0);
        EGL14.eglQuerySurface(mDisplay, mWindow, EGL14.EGL_HEIGHT, size, 1);
        GLES20.glViewport(0, 0, size[0], size[1]);
        GLES20.glUseProgram(mProgram);
        mTexture.getTransformMatrix(mMatrix);
        GLES20.glUniformMatrix4fv(GLES20.glGetUniformLocation(mProgram, "m"), 1, false, mMatrix, 0);
        int position = GLES20.glGetAttribLocation(mProgram, "p");
        GLES20.glVertexAttribPointer(position, 2, GLES20.GL_FLOAT, false, 0, mQuad);
        GLES20.glEnableVertexAttribArray(position);
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, mTextureName);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
        if (!EGL14.eglSwapBuffers(mDisplay, mWindow)) {
            mFailed = true;
            reportError(MEDIASYNC_ERROR_SURFACE_FAIL, EGL14.eglGetError());
        }
    }

    private void releaseVideo() {
        if (mTexture != null) {
            mTexture.release();
            mTexture = null;
        }
        if (mDisplay != null) {
            EGL14.eglMakeCurrent(mDisplay, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT);
            if (mWindow != null) {
                EGL14.eglDestroySurface(mDisplay, mWindow);
            }
            if (mContext != null) {
                EGL14.eglDestroyContext(mDisplay, mContext);
            }
            mDisplay = null;   // the default display is shared with the app: no eglTerminate
        }
    }

    // ---- teardown

    public void flush() {
        synchronized (mLock) {
            mAudio.clear();
            mAnchorUs = NO_TIME;
            if (mTrack != null) {
                mTrack.pause();
                mTrack.flush();
                mTrack.stop();
                mFramesWritten = head(mTrack);
            }
            if (mVideoHandler != null) {
                mVideoHandler.post(new Runnable() {
                    public void run() {
                        while (mTexture != null && mAvailable > 0) {   // pending frames are discarded
                            mTexture.updateTexImage();
                            mAvailable--;
                        }
                        mHaveFrame = false;
                        mPrerolled = false;
                    }
                });
            }
        }
    }

    public void release() {
        synchronized (mLock) {
            mRate = 0;
            for (AudioBuffer buffer : mAudio) {
                returnBuffer(buffer);
            }
            mAudio.clear();
            mCallback = null;
            if (mAudioThread != null) {
                mAudioHandler.removeCallbacks(mWriteAudio);
                mAudioThread.quit();
                mAudioThread = null;
                mAudioHandler = null;
            }
            if (mVideoThread != null) {
                final HandlerThread thread = mVideoThread;
                mVideoHandler.post(new Runnable() {
                    public void run() {
                        releaseVideo();
                        thread.quit();
                    }
                });
                mVideoThread = null;
                mVideoHandler = null;
            }
            if (mInput != null) {
                mInput.release();
                mInput = null;
            }
            mOutput = null;
            mTrack = null;
            mAnchorUs = NO_TIME;
        }
    }

    /**
     * jbr [AC203]. @hide
     */
    public static abstract class Callback {
        public Callback() { }
        public abstract void onAudioBufferConsumed(MediaSync sync, ByteBuffer audioBuffer, int bufferId);
    }

    /**
     * jbr [AC203]. @hide
     */
    public interface OnErrorListener {
        void onError(MediaSync sync, int what, int extra);
    }
}
