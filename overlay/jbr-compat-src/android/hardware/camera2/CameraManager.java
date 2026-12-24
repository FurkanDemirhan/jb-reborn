/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.hardware.camera2;

import android.content.Context;
import android.content.pm.PackageManager;
import android.database.ContentObserver;
import android.net.Uri;
import android.os.Bundle;
import android.provider.Settings;
import android.hardware.Camera;
import android.hardware.CameraInfo;
import android.hardware.camera2.impl.CameraDeviceImpl;
import android.hardware.camera2.legacy.CameraDeviceUserShim;
import android.hardware.camera2.legacy.LegacyMetadataMapper;
import android.hardware.camera2.utils.CameraRuntimeException;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.util.ArrayList;
import java.util.HashMap;

/**
 * jbr [C74], hand-written on top of Android 5.1's camera2: there is no camera service with a camera2 binder on this platform, so
 * every camera is a camera HAL1 device driven through the 5.1 LEGACY shim ({@link CameraDeviceUserShim}, plain Java, in-process):
 * ids = 0..Camera.getNumberOfCameras()-1, characteristics = LegacyMetadataMapper over the camera's Parameters (read once, cached).
 * Torch methods keep the C36 behaviour (no torch units are exposed).
 * @hide
 */
public final class CameraManager {
    private static final String TAG = "CameraManager";

    private static final HashMap<String, CameraCharacteristics> sCharacteristics = new HashMap<String, CameraCharacteristics>();

    private final Context mContext;

    /** @hide */
    public CameraManager(Context context) {
        mContext = context;
    }

    /** persist.jbr.camera2=1 turns the LEGACY camera2 layer on; off = zero cameras (link-only behaviour, C36) until it is verified. */
    private static boolean enabled() {
        return android.os.SystemProperties.getBoolean("persist.jbr.camera2", false);
    }

    private static int cameraCount() {
        if (!enabled()) return 0;
        try {
            return Camera.getNumberOfCameras();
        } catch (RuntimeException e) {
            Log.w(TAG, "Camera.getNumberOfCameras failed", e);
            return 0;
        }
    }

    public String[] getCameraIdList() throws CameraAccessException {
        int n = cameraCount();
        String[] ids = new String[n];
        for (int i = 0; i < n; i++) ids[i] = Integer.toString(i);
        return ids;
    }

    /** All cameras are always reported available (legacy HAL1 has no availability signal); fired once, as the real API does. */
    public void registerAvailabilityCallback(final AvailabilityCallback callback, Handler handler) {
        if (callback == null) throw new IllegalArgumentException("callback was null");
        if (handler == null) {
            Looper looper = Looper.myLooper();
            if (looper == null) throw new IllegalArgumentException("No handler given, and current thread has no looper!");
            handler = new Handler(looper);
        }
        final int n = cameraCount();
        handler.post(new Runnable() {
            public void run() {
                for (int i = 0; i < n; i++) callback.onCameraAvailable(Integer.toString(i));
            }
        });
    }

    public void unregisterAvailabilityCallback(AvailabilityCallback callback) { }
    // jbr: torch for apps without the CAMERA permission is held by SystemUI (HAL1 has no torch call); state is in Settings.Global.
    // Works whether or not the camera2 layer is on (persist.jbr.camera2), since it only needs the legacy flash mode.
    private static final Uri TORCH_URI = Uri.parse("content://com.android.systemui.jbrtorch");
    private static final String TORCH_STATE = "jbr_torch_on";
    private final HashMap<TorchCallback, ContentObserver> mTorchObservers = new HashMap<TorchCallback, ContentObserver>();

    public void registerTorchCallback(final TorchCallback callback, Handler handler) {
        if (callback == null) throw new IllegalArgumentException("callback was null");
        if (handler == null) {
            Looper looper = Looper.myLooper();
            if (looper == null) throw new IllegalArgumentException("No handler given, and current thread has no looper!");
            handler = new Handler(looper);
        }
        if (!mContext.getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)) return;
        ContentObserver observer = new ContentObserver(handler) {
            @Override public void onChange(boolean selfChange) {
                callback.onTorchModeChanged("0", Settings.Global.getInt(mContext.getContentResolver(), TORCH_STATE, 0) == 1);
            }
        };
        synchronized (mTorchObservers) {
            unregisterTorchCallback(callback);
            mTorchObservers.put(callback, observer);
            mContext.getContentResolver().registerContentObserver(Settings.Global.getUriFor(TORCH_STATE), false, observer);
        }
        observer.dispatchChange(false);   // current state, as the real API does
    }

    public void unregisterTorchCallback(TorchCallback callback) {
        synchronized (mTorchObservers) {
            ContentObserver observer = mTorchObservers.remove(callback);
            if (observer != null) mContext.getContentResolver().unregisterContentObserver(observer);
        }
    }

    public void setTorchMode(String cameraId, boolean enabled) throws CameraAccessException {
        if (cameraId == null) throw new IllegalArgumentException("cameraId was null");
        CameraInfo info = new CameraInfo();
        int id;
        try {
            id = Integer.parseInt(cameraId);
        } catch (NumberFormatException e) {
            id = -1;
        }
        if (id < 0 || id >= Camera.getNumberOfCameras()) {
            throw new IllegalArgumentException("Camera ID '" + cameraId + "' not found");
        }
        Camera.getCameraInfo(id, info.info);
        Bundle result = null;
        if (info.info.facing == Camera.CameraInfo.CAMERA_FACING_BACK) {
            result = mContext.getContentResolver().call(TORCH_URI, enabled ? "on" : "off", null, null);
        }
        if (result == null || !result.getBoolean("flash", true)) {
            throw new IllegalArgumentException("No flash unit for camera " + cameraId);
        }
        if (!result.getBoolean("ok")) {
            throw new CameraAccessException(CameraAccessException.CAMERA_IN_USE, "Camera " + cameraId + " is in use");
        }
    }

    private static int parseId(String cameraId) {
        int id;
        try {
            id = Integer.parseInt(cameraId);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Expected cameraId to be numeric, but it was: " + cameraId);
        }
        if (id < 0 || id >= cameraCount()) {
            throw new IllegalArgumentException(String.format("Camera id %s does not match any currently connected camera device", cameraId));
        }
        return id;
    }

    public CameraCharacteristics getCameraCharacteristics(String cameraId) throws CameraAccessException {
        if (cameraId == null) throw new IllegalArgumentException("cameraId was null");
        int id = parseId(cameraId);
        synchronized (sCharacteristics) {
            CameraCharacteristics c = sCharacteristics.get(cameraId);
            if (c != null) return c;
            String parameters;
            Camera cam = null;
            try {
                cam = Camera.open(id);
                parameters = cam.getParameters().flatten();
            } catch (RuntimeException e) {
                throw new CameraAccessException(CameraAccessException.CAMERA_IN_USE, "Camera " + cameraId + " cannot be opened", e);
            } finally {
                if (cam != null) cam.release();
            }
            CameraInfo info = new CameraInfo();
            Camera.getCameraInfo(id, info.info);
            c = LegacyMetadataMapper.createCharacteristics(parameters, info);
            sCharacteristics.put(cameraId, c);
            return c;
        }
    }

    public void openCamera(String cameraId, final CameraDevice.StateCallback callback, Handler handler)
            throws CameraAccessException {
        if (cameraId == null) {
            throw new IllegalArgumentException("cameraId was null");
        } else if (callback == null) {
            throw new IllegalArgumentException("callback was null");
        } else if (handler == null) {
            if (Looper.myLooper() != null) {
                handler = new Handler();
            } else {
                throw new IllegalArgumentException("Looper doesn't exist in the calling thread");
            }
        }
        int id = parseId(cameraId);
        CameraCharacteristics characteristics = getCameraCharacteristics(cameraId);
        try {
            synchronized (this) {
                CameraDeviceImpl deviceImpl = new CameraDeviceImpl(cameraId, callback, handler, characteristics);
                android.hardware.camera2.ICameraDeviceUser cameraUser = null;
                try {
                    cameraUser = CameraDeviceUserShim.connectBinderShim(deviceImpl.getCallbacks(), id);
                } catch (CameraRuntimeException e) {
                    if (e.getReason() == CameraAccessException.CAMERA_IN_USE ||
                            e.getReason() == CameraAccessException.MAX_CAMERAS_IN_USE ||
                            e.getReason() == CameraAccessException.CAMERA_DISABLED ||
                            e.getReason() == CameraAccessException.CAMERA_DISCONNECTED ||
                            e.getReason() == CameraAccessException.CAMERA_ERROR) {
                        deviceImpl.setRemoteFailure(e);
                        if (e.getReason() == CameraAccessException.CAMERA_DISABLED ||
                                e.getReason() == CameraAccessException.CAMERA_DISCONNECTED) {
                            throw e.asChecked();
                        }
                    } else {
                        throw e;
                    }
                }
                deviceImpl.setRemoteDevice(cameraUser);
            }
        } catch (CameraRuntimeException e) {
            throw e.asChecked();
        }
    }

    public static abstract class AvailabilityCallback {
        public void onCameraAccessPrioritiesChanged() { }

        public void onCameraAvailable(String cameraId) { }
        public void onCameraUnavailable(String cameraId) { }
    }

    public static abstract class TorchCallback {
        public void onTorchModeUnavailable(String cameraId) { }
        public void onTorchModeChanged(String cameraId, boolean enabled) { }
    }
}
