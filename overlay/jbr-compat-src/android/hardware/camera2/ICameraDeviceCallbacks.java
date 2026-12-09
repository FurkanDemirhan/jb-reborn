/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.hardware.camera2;

import android.hardware.camera2.impl.CameraMetadataNative;
import android.hardware.camera2.impl.CaptureResultExtras;
import android.os.RemoteException;

/** jbr [C74]: plain-Java form of 5.1's ICameraDeviceCallbacks.aidl (in-process only).
 * @hide
 */
public interface ICameraDeviceCallbacks extends android.os.IInterface {
    void onDeviceError(int errorCode, CaptureResultExtras resultExtras) throws RemoteException;
    void onDeviceIdle() throws RemoteException;
    void onCaptureStarted(CaptureResultExtras resultExtras, long timestamp) throws RemoteException;
    void onResultReceived(CameraMetadataNative result, CaptureResultExtras resultExtras) throws RemoteException;

    public static abstract class Stub extends android.os.Binder implements ICameraDeviceCallbacks {
        public Stub() { }
        public android.os.IBinder asBinder() { return this; }
        public static ICameraDeviceCallbacks asInterface(android.os.IBinder obj) {
            return obj instanceof ICameraDeviceCallbacks ? (ICameraDeviceCallbacks) obj : null;
        }
    }
}
