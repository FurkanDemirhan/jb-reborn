/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.hardware.camera2;

import android.os.Handler;

/**
 * jbr [compat API 21], hand-written. camera2 is not implemented on this platform: the manager reports zero cameras
 * (apps that probe it for a flashlight/feature check degrade cleanly; android.hardware.Camera stays the real path).
 */
public final class CameraManager {
    /** @hide */
    public CameraManager(android.content.Context ctx) { }

    public String[] getCameraIdList() throws CameraAccessException { return new String[0]; }
    public void registerAvailabilityCallback(AvailabilityCallback callback, Handler handler) { }
    public void unregisterAvailabilityCallback(AvailabilityCallback callback) { }
    public void registerTorchCallback(TorchCallback callback, Handler handler) { }
    public void unregisterTorchCallback(TorchCallback callback) { }
    public CameraCharacteristics getCameraCharacteristics(String cameraId) throws CameraAccessException {
        throw new IllegalArgumentException("Camera ID '" + cameraId + "' not found");
    }
    public void setTorchMode(String cameraId, boolean enabled) throws CameraAccessException {
        throw new IllegalArgumentException("Camera ID '" + cameraId + "' not found");
    }

    public static abstract class AvailabilityCallback {
        public void onCameraAvailable(String cameraId) { }
        public void onCameraUnavailable(String cameraId) { }
    }
    public static abstract class TorchCallback {
        public void onTorchModeUnavailable(String cameraId) { }
        public void onTorchModeChanged(String cameraId, boolean enabled) { }
    }
}
