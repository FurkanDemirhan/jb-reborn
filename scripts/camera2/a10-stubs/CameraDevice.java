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
