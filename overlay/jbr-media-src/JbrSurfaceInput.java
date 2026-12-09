/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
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
import android.os.Looper;
import android.os.Message;
import android.util.Log;
import android.view.Surface;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/**
 * jbr [C82]: MediaCodec.createInputSurface() (API 18) for a 4.2.2 codec that only has byte-buffer input.
 * A Surface backed by a SurfaceTexture; every frame is converted on the GPU to the encoder's YUV layout (I420 / NV12 / NV21; two or three
 * tiny render passes + glReadPixels of exactly w*h*1.5 bytes, no CPU colour conversion) and queued into the codec's input buffers.
 * While the screen does not change (SurfaceControl mirrors only produce frames on change) the last frame is re-queued every repeatUs,
 * like the real Surface input's "repeat-previous-frame-after". Used by scrcpy (SurfaceEncoder) and any other API-18+ screen/camera recorder.
 * @hide
 */
final class JbrSurfaceInput {
    private static final String TAG = "JbrSurfaceInput";
    static final int COLOR_FormatSurface = 0x7F000789;
    private static final int MSG_REPEAT = 1;

    static final int FMT_I420 = 0, FMT_NV12 = 1, FMT_NV21 = 2;

    private final MediaCodec mCodec;
    private final int mW, mH, mFmt;
    private final long mRepeatUs;
    private final Object mLock = new Object();
    private volatile Surface mSurface;
    private volatile boolean mQuit;
    private volatile boolean mEos;
    private Handler mHandler;
    private Thread mThread;

    // GL
    private EGLDisplay mDpy = EGL14.EGL_NO_DISPLAY;
    private EGLContext mCtx = EGL14.EGL_NO_CONTEXT;
    private EGLSurface mPb = EGL14.EGL_NO_SURFACE;
    private SurfaceTexture mTex;
    private int mTexId, mProg, mLocST, mLocSize, mLocMode, mLocTex;
    private final float[] mST = new float[16];
    private FloatBuffer mQuad;
    private ByteBuffer mFrame;          // w*h*3/2 YUV, direct
    private ByteBuffer[] mInBufs;
    private long mFirstTsUs = -1, mLastPtsUs = -1, mLastRealUs;
    private boolean mHaveFrame, mCodecSeen;
    private int mCodecErrors;

    JbrSurfaceInput(MediaCodec codec, int w, int h, int fmt, long repeatUs) {
        mCodec = codec; mW = w; mH = h; mFmt = fmt; mRepeatUs = repeatUs > 0 ? repeatUs : 0;
        mFrame = ByteBuffer.allocateDirect(w * h * 3 / 2).order(ByteOrder.nativeOrder());
        mThread = new Thread("JbrSurfaceInput") {
            @Override public void run() { loop(); }
        };
        synchronized (mLock) {
            mThread.start();
            try { while (mSurface == null && !mQuit) mLock.wait(2000); } catch (InterruptedException e) { }
        }
    }

    Surface getSurface() { return mSurface; }

    void signalEndOfInputStream() {
        mEos = true;
        Handler h = mHandler;
        if (h != null) h.post(new Runnable() { public void run() { sendEos(); quit(); } });
    }

    void quit() {
        mQuit = true;
        Handler h = mHandler;
        if (h != null) h.getLooper().quit();
    }

    // ---- GL thread
    private void loop() {
        try {
            Looper.prepare();
            mHandler = new Handler() {
                @Override public void handleMessage(Message m) {
                    if (m.what == MSG_REPEAT) repeat();
                }
            };
            initGl();
            synchronized (mLock) { mLock.notifyAll(); }
            Looper.loop();
        } catch (Throwable t) {
            Log.e(TAG, "input surface failed", t);
            mQuit = true;
            synchronized (mLock) { mLock.notifyAll(); }
        } finally {
            releaseGl();
        }
    }

    private static final String VS = "attribute vec4 aPos;\nvoid main() { gl_Position = aPos; }\n";
    private static final String FS =
            "#extension GL_OES_EGL_image_external : require\n"
            + "precision highp float;\n"
            + "uniform samplerExternalOES sTex;\nuniform mat4 uST;\nuniform vec2 uSize;\nuniform float uMode;\n"
            + "vec3 rgb(float px, float py) {\n"
            + "  vec2 uv = vec2(px / uSize.x, 1.0 - py / uSize.y);\n"
            + "  return texture2D(sTex, (uST * vec4(uv, 0.0, 1.0)).xy).rgb;\n}\n"
            + "float Y(vec3 c) { return 0.257 * c.r + 0.504 * c.g + 0.098 * c.b + 0.0627; }\n"
            + "float U(vec3 c) { return -0.148 * c.r - 0.291 * c.g + 0.439 * c.b + 0.5; }\n"
            + "float V(vec3 c) { return 0.439 * c.r - 0.368 * c.g - 0.071 * c.b + 0.5; }\n"
            + "void main() {\n"
            + "  float x = floor(gl_FragCoord.x); float y = floor(gl_FragCoord.y);\n"
            + "  if (uMode < 0.5) {\n"
            + "    float px = 4.0 * x; float py = y + 0.5;\n"
            + "    gl_FragColor = vec4(Y(rgb(px + 0.5, py)), Y(rgb(px + 1.5, py)), Y(rgb(px + 2.5, py)), Y(rgb(px + 3.5, py)));\n"
            + "  } else if (uMode < 2.5) {\n"
            + "    float px = 4.0 * x; float py = 2.0 * y + 1.0;\n"
            + "    vec3 a = rgb(px + 1.0, py); vec3 b = rgb(px + 3.0, py);\n"
            + "    if (uMode < 1.5) gl_FragColor = vec4(U(a), V(a), U(b), V(b)); else gl_FragColor = vec4(V(a), U(a), V(b), U(b));\n"
            + "  } else {\n"
            + "    float px = 8.0 * x; float py = 2.0 * y + 1.0;\n"
            + "    vec3 a = rgb(px + 1.0, py); vec3 b = rgb(px + 3.0, py); vec3 c = rgb(px + 5.0, py); vec3 d = rgb(px + 7.0, py);\n"
            + "    if (uMode < 3.5) gl_FragColor = vec4(U(a), U(b), U(c), U(d)); else gl_FragColor = vec4(V(a), V(b), V(c), V(d));\n"
            + "  }\n}\n";

    private static int compile(int type, String src) {
        int s = GLES20.glCreateShader(type);
        GLES20.glShaderSource(s, src);
        GLES20.glCompileShader(s);
        int[] ok = new int[1];
        GLES20.glGetShaderiv(s, GLES20.GL_COMPILE_STATUS, ok, 0);
        if (ok[0] == 0) throw new RuntimeException("shader: " + GLES20.glGetShaderInfoLog(s));
        return s;
    }

    private void initGl() {
        mDpy = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY);
        int[] ver = new int[2];
        if (!EGL14.eglInitialize(mDpy, ver, 0, ver, 1)) throw new RuntimeException("eglInitialize");
        int[] cfgAttr = { EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT, EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT,
                EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8, EGL14.EGL_NONE };
        EGLConfig[] cfg = new EGLConfig[1];
        int[] n = new int[1];
        if (!EGL14.eglChooseConfig(mDpy, cfgAttr, 0, cfg, 0, 1, n, 0) || n[0] < 1) throw new RuntimeException("eglChooseConfig");
        mCtx = EGL14.eglCreateContext(mDpy, cfg[0], EGL14.EGL_NO_CONTEXT, new int[] { EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE }, 0);
        int pw = Math.max(mW / 4, 8), ph = mH;
        mPb = EGL14.eglCreatePbufferSurface(mDpy, cfg[0], new int[] { EGL14.EGL_WIDTH, pw, EGL14.EGL_HEIGHT, ph, EGL14.EGL_NONE }, 0);
        if (mCtx == EGL14.EGL_NO_CONTEXT || mPb == EGL14.EGL_NO_SURFACE || !EGL14.eglMakeCurrent(mDpy, mPb, mPb, mCtx)) {
            throw new RuntimeException("EGL context");
        }
        int vs = compile(GLES20.GL_VERTEX_SHADER, VS), fs = compile(GLES20.GL_FRAGMENT_SHADER, FS);
        mProg = GLES20.glCreateProgram();
        GLES20.glAttachShader(mProg, vs); GLES20.glAttachShader(mProg, fs);
        GLES20.glBindAttribLocation(mProg, 0, "aPos");
        GLES20.glLinkProgram(mProg);
        int[] ok = new int[1];
        GLES20.glGetProgramiv(mProg, GLES20.GL_LINK_STATUS, ok, 0);
        if (ok[0] == 0) throw new RuntimeException("link: " + GLES20.glGetProgramInfoLog(mProg));
        mLocST = GLES20.glGetUniformLocation(mProg, "uST");
        mLocSize = GLES20.glGetUniformLocation(mProg, "uSize");
        mLocMode = GLES20.glGetUniformLocation(mProg, "uMode");
        mLocTex = GLES20.glGetUniformLocation(mProg, "sTex");
        mQuad = ByteBuffer.allocateDirect(8 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        mQuad.put(new float[] { -1, -1, 1, -1, -1, 1, 1, 1 }).position(0);
        int[] t = new int[1];
        GLES20.glGenTextures(1, t, 0);
        mTexId = t[0];
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, mTexId);
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
        mTex = new SurfaceTexture(mTexId);
        mTex.setDefaultBufferSize(mW, mH);
        mTex.setOnFrameAvailableListener(new SurfaceTexture.OnFrameAvailableListener() {
            public void onFrameAvailable(SurfaceTexture st) { onFrame(); }
        });
        mSurface = new Surface(mTex);
    }

    private void releaseGl() {
        try {
            if (mSurface != null) mSurface.release();
            if (mTex != null) mTex.release();
            if (mDpy != EGL14.EGL_NO_DISPLAY) {
                EGL14.eglMakeCurrent(mDpy, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT);
                if (mPb != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(mDpy, mPb);
                if (mCtx != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(mDpy, mCtx);
                EGL14.eglTerminate(mDpy);
            }
        } catch (Throwable t) {
            Log.w(TAG, "release", t);
        }
        mDpy = EGL14.EGL_NO_DISPLAY;
    }

    private void onFrame() {
        if (mQuit) return;
        try {
            mTex.updateTexImage();
            mTex.getTransformMatrix(mST);
            long ts = mTex.getTimestamp() / 1000;
            if (mFirstTsUs < 0) mFirstTsUs = ts;
            long pts = ts - mFirstTsUs;
            if (pts <= mLastPtsUs) pts = mLastPtsUs + 1;
            convert();
            mHaveFrame = true;
            queue(pts);
        } catch (Throwable t) {
            Log.w(TAG, "frame", t);
        }
    }

    private void draw(float mode, int ow, int oh, int off) {
        GLES20.glViewport(0, 0, ow, oh);
        GLES20.glUniform1f(mLocMode, mode);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
        mFrame.position(off);
        ByteBuffer s = mFrame.slice();
        GLES20.glReadPixels(0, 0, ow, oh, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, s);
    }

    private void convert() {
        GLES20.glUseProgram(mProg);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, mTexId);
        GLES20.glUniform1i(mLocTex, 0);
        GLES20.glUniformMatrix4fv(mLocST, 1, false, mST, 0);
        GLES20.glUniform2f(mLocSize, mW, mH);
        GLES20.glEnableVertexAttribArray(0);
        GLES20.glVertexAttribPointer(0, 2, GLES20.GL_FLOAT, false, 8, mQuad);
        GLES20.glDisable(GLES20.GL_BLEND);
        int yBytes = mW * mH;
        draw(0f, mW / 4, mH, 0);
        if (mFmt == FMT_I420) {
            draw(3f, mW / 8, mH / 2, yBytes);
            draw(4f, mW / 8, mH / 2, yBytes + yBytes / 4);
        } else {
            draw(mFmt == FMT_NV12 ? 1f : 2f, mW / 4, mH / 2, yBytes);
        }
        mFrame.position(0);
    }

    private void queue(long ptsUs) {
        try {
            if (mInBufs == null) mInBufs = mCodec.getInputBuffers();
            int idx = mCodec.dequeueInputBuffer(20000);
            if (idx < 0) return;
            ByteBuffer in = mInBufs[idx];
            in.clear();
            mFrame.position(0);
            mFrame.limit(mW * mH * 3 / 2);
            in.put(mFrame);
            mFrame.clear();
            mCodec.queueInputBuffer(idx, 0, mW * mH * 3 / 2, ptsUs, 0);
            mLastPtsUs = ptsUs;
            mLastRealUs = System.nanoTime() / 1000;
            mCodecSeen = true;
            mCodecErrors = 0;
            scheduleRepeat();
        } catch (IllegalStateException e) {
            // codec not started yet, or stopped/released
            mInBufs = null;
            if (mCodecSeen && ++mCodecErrors > 3) quit();
            else if (!mQuit) scheduleRepeat();
        }
    }

    private void scheduleRepeat() {
        Handler h = mHandler;
        if (h == null || mQuit) return;
        h.removeMessages(MSG_REPEAT);
        h.sendEmptyMessageDelayed(MSG_REPEAT, Math.max(30, (mRepeatUs > 0 ? mRepeatUs : 100000) / 1000));
    }

    private void repeat() {
        if (mQuit || !mHaveFrame || mEos) return;
        long now = System.nanoTime() / 1000;
        long pts = mLastPtsUs + Math.max(1, now - mLastRealUs);
        queue(pts);
    }

    private void sendEos() {
        try {
            int idx = mCodec.dequeueInputBuffer(100000);
            if (idx >= 0) mCodec.queueInputBuffer(idx, 0, 0, mLastPtsUs + 1, MediaCodec.BUFFER_FLAG_END_OF_STREAM);
        } catch (IllegalStateException e) {
            Log.w(TAG, "eos", e);
        }
    }
}
