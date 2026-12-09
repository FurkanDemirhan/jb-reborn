#!/usr/bin/env python3
"""C36: generate the camera2 API skeleton (types + key constants) for 4.2: CameraManager reports no cameras, so these classes
only have to LINK (CameraX subclasses CameraDevice.StateCallback etc. and reads key constants)."""
import re, os
R = "/Volumes/Android-Source"; A10 = R + "/ref/android-10/frameworks/base/core/java/android/hardware/camera2/"
OUT = R + "/overlay/jbr-compat-src/android/hardware/camera2/"
HDR = '''/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
'''
def keys(cls, owner):
    s = open(A10 + cls + ".java").read()
    names = re.findall(r"public static final (?:android\.hardware\.camera2\.\w+\.)?Key<[^=]*?>\s+(\w+)\s*=\s*new (?:android\.hardware\.camera2\.\w+\.)?Key<[^(]*\(\s*\"([^\"]+)\"", s, re.S)
    out = []
    for n, k in names:
        out.append('    /** @hide */ public static final Key<Object> %s = new Key<Object>("%s", Object.class);' % (n, k))
    return "\n".join(out), len(names)
key_cls = '''    /** @hide */
    public static final class Key<T> {
        private final String mName;
        public Key(String name, Class<T> type) { mName = name; }
        public String getName() { return mName; }
        @Override public String toString() { return "%s.Key(" + mName + ")"; }
        @Override public boolean equals(Object o) { return o instanceof Key && ((Key<?>) o).mName.equals(mName); }
        @Override public int hashCode() { return mName.hashCode(); }
    }
'''
req_keys, n1 = keys("CaptureRequest", "CaptureRequest")
res_keys, n2 = keys("CaptureResult", "CaptureResult")
files = {}
files["CaptureRequest.java"] = HDR + '''package android.hardware.camera2;

import android.view.Surface;
import java.util.HashMap;
import java.util.HashSet;

/**
 * jbr [compat API 21], C36: camera2 request type. This platform has no camera2 HAL (CameraManager lists no cameras); the class
 * exists so camera libraries (CameraX) link. Keys generated from the Android 10 source (artifacts/scratch/c36/gen_camera2.py).
 * @hide
 */
public final class CaptureRequest {
''' + key_cls % "CaptureRequest" + req_keys + '''

    private final HashMap<Key<?>, Object> mValues;
    private final HashSet<Surface> mTargets;
    private final Object mTag;

    private CaptureRequest(HashMap<Key<?>, Object> values, HashSet<Surface> targets, Object tag) { mValues = values; mTargets = targets; mTag = tag; }

    @SuppressWarnings("unchecked")
    public <T> T get(Key<T> key) { return (T) mValues.get(key); }
    public Object getTag() { return mTag; }
    public boolean isReprocess() { return false; }

    /** @hide */
    public static final class Builder {
        private final HashMap<Key<?>, Object> mValues = new HashMap<Key<?>, Object>();
        private final HashSet<Surface> mTargets = new HashSet<Surface>();
        private Object mTag;
        /** @hide */ public Builder() { }
        public void addTarget(Surface outputTarget) { mTargets.add(outputTarget); }
        public void removeTarget(Surface outputTarget) { mTargets.remove(outputTarget); }
        public <T> void set(Key<T> key, T value) { mValues.put(key, value); }
        @SuppressWarnings("unchecked")
        public <T> T get(Key<T> key) { return (T) mValues.get(key); }
        public void setTag(Object tag) { mTag = tag; }
        public CaptureRequest build() { return new CaptureRequest(new HashMap<Key<?>, Object>(mValues), new HashSet<Surface>(mTargets), mTag); }
    }
}
'''
files["CaptureResult.java"] = HDR + '''package android.hardware.camera2;

/**
 * jbr [compat API 21], C36: camera2 result type (link-only, see CaptureRequest).
 * @hide
 */
public class CaptureResult {
''' + key_cls % "CaptureResult" + res_keys + '''

    /** @hide */ protected CaptureResult() { }
    public <T> T get(Key<T> key) { return null; }
    public CaptureRequest getRequest() { return null; }
    public long getFrameNumber() { return 0; }
    public int getSequenceId() { return 0; }
}
'''
files["TotalCaptureResult.java"] = HDR + '''package android.hardware.camera2;

/** jbr [compat API 21], C36 (link-only). @hide */
public final class TotalCaptureResult extends CaptureResult {
    private TotalCaptureResult() { }
    public java.util.List<CaptureResult> getPartialResults() { return java.util.Collections.emptyList(); }
}
'''
files["CaptureFailure.java"] = HDR + '''package android.hardware.camera2;

/** jbr [compat API 21], C36 (link-only). @hide */
public class CaptureFailure {
    public static final int REASON_ERROR = 0;
    public static final int REASON_FLUSHED = 1;
    /** @hide */ protected CaptureFailure() { }
    public CaptureRequest getRequest() { return null; }
    public long getFrameNumber() { return 0; }
    public int getReason() { return REASON_ERROR; }
    public boolean wasImageCaptured() { return false; }
    public int getSequenceId() { return 0; }
}
'''
files["CameraDevice.java"] = HDR + '''package android.hardware.camera2;

import android.os.Handler;
import android.view.Surface;
import java.util.List;

/**
 * jbr [compat API 21], C36: camera2 device type. CameraManager on this platform lists no cameras, so no instance is ever handed
 * out; the abstract class and its StateCallback exist so camera libraries (CameraX subclasses StateCallback) link.
 * @hide
 */
public abstract class CameraDevice implements AutoCloseable {
    public static final int TEMPLATE_PREVIEW = 1;
    public static final int TEMPLATE_STILL_CAPTURE = 2;
    public static final int TEMPLATE_RECORD = 3;
    public static final int TEMPLATE_VIDEO_SNAPSHOT = 4;
    public static final int TEMPLATE_ZERO_SHUTTER_LAG = 5;
    public static final int TEMPLATE_MANUAL = 6;

    /** @hide */ public CameraDevice() { }
    public abstract String getId();
    public abstract CaptureRequest.Builder createCaptureRequest(int templateType) throws CameraAccessException;
    public abstract void createCaptureSession(List<Surface> outputs, CameraCaptureSession.StateCallback callback, Handler handler)
            throws CameraAccessException;
    public abstract void close();

    /** @hide */
    public static abstract class StateCallback {
        public static final int ERROR_CAMERA_IN_USE = 1;
        public static final int ERROR_MAX_CAMERAS_IN_USE = 2;
        public static final int ERROR_CAMERA_DISABLED = 3;
        public static final int ERROR_CAMERA_DEVICE = 4;
        public static final int ERROR_CAMERA_SERVICE = 5;
        public StateCallback() { }
        public abstract void onOpened(CameraDevice camera);
        public void onClosed(CameraDevice camera) { }
        public abstract void onDisconnected(CameraDevice camera);
        public abstract void onError(CameraDevice camera, int error);
    }
}
'''
files["CameraCaptureSession.java"] = HDR + '''package android.hardware.camera2;

import android.os.Handler;
import android.view.Surface;
import java.util.List;

/**
 * jbr [compat API 21], C36: camera2 session type (link-only, see CameraDevice).
 * @hide
 */
public abstract class CameraCaptureSession implements AutoCloseable {
    /** @hide */ public CameraCaptureSession() { }
    public abstract CameraDevice getDevice();
    public abstract int capture(CaptureRequest request, CaptureCallback listener, Handler handler) throws CameraAccessException;
    public abstract int captureBurst(List<CaptureRequest> requests, CaptureCallback listener, Handler handler) throws CameraAccessException;
    public abstract int setRepeatingRequest(CaptureRequest request, CaptureCallback listener, Handler handler) throws CameraAccessException;
    public abstract int setRepeatingBurst(List<CaptureRequest> requests, CaptureCallback listener, Handler handler) throws CameraAccessException;
    public abstract void stopRepeating() throws CameraAccessException;
    public abstract void abortCaptures() throws CameraAccessException;
    public abstract void close();

    /** @hide */
    public static abstract class StateCallback {
        public StateCallback() { }
        public abstract void onConfigured(CameraCaptureSession session);
        public abstract void onConfigureFailed(CameraCaptureSession session);
        public void onReady(CameraCaptureSession session) { }
        public void onActive(CameraCaptureSession session) { }
        public void onCaptureQueueEmpty(CameraCaptureSession session) { }
        public void onClosed(CameraCaptureSession session) { }
        public void onSurfacePrepared(CameraCaptureSession session, Surface surface) { }
    }

    /** @hide */
    public static abstract class CaptureCallback {
        public CaptureCallback() { }
        public void onCaptureStarted(CameraCaptureSession session, CaptureRequest request, long timestamp, long frameNumber) { }
        public void onCaptureProgressed(CameraCaptureSession session, CaptureRequest request, CaptureResult partialResult) { }
        public void onCaptureCompleted(CameraCaptureSession session, CaptureRequest request, TotalCaptureResult result) { }
        public void onCaptureFailed(CameraCaptureSession session, CaptureRequest request, CaptureFailure failure) { }
        public void onCaptureSequenceCompleted(CameraCaptureSession session, int sequenceId, long frameNumber) { }
        public void onCaptureSequenceAborted(CameraCaptureSession session, int sequenceId) { }
        public void onCaptureBufferLost(CameraCaptureSession session, CaptureRequest request, Surface target, long frameNumber) { }
    }
}
'''
os.makedirs(OUT + "params", exist_ok=True)
files["params/StreamConfigurationMap.java"] = HDR + '''package android.hardware.camera2.params;

import android.util.Size;

/** jbr [compat API 21], C36: stream configurations of a camera (link-only; no cameras on this platform). @hide */
public final class StreamConfigurationMap {
    private StreamConfigurationMap() { }
    public int[] getOutputFormats() { return new int[0]; }
    public int[] getInputFormats() { return new int[0]; }
    public Size[] getOutputSizes(int format) { return new Size[0]; }
    public <T> Size[] getOutputSizes(Class<T> klass) { return new Size[0]; }
    public Size[] getInputSizes(int format) { return new Size[0]; }
    public Size[] getHighResolutionOutputSizes(int format) { return null; }
    public boolean isOutputSupportedFor(int format) { return false; }
    public boolean isOutputSupportedFor(android.view.Surface surface) { return false; }
    public static <T> boolean isOutputSupportedFor(Class<T> klass) { return false; }
    public long getOutputMinFrameDuration(int format, Size size) { return 0; }
    public long getOutputStallDuration(int format, Size size) { return 0; }
}
'''
for rel, txt in files.items():
    p = OUT + rel
    if os.path.exists(p) and "C36" not in open(p).read(): print("SKIP existing hand-written", rel); continue
    open(p, "w").write(txt)
print("generated: CaptureRequest keys %d, CaptureResult keys %d, %d files" % (n1, n2, len(files)))
