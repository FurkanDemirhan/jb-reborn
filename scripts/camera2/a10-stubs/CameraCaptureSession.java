/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package android.hardware.camera2;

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
