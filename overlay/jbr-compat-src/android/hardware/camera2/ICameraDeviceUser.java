/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.hardware.camera2;

import android.hardware.camera2.impl.CameraMetadataNative;
import android.hardware.camera2.utils.LongParcelable;
import android.os.RemoteException;
import android.view.Surface;

import java.util.List;

/** jbr [C74]: plain-Java form of 5.1's ICameraDeviceUser.aidl; only the in-process LEGACY shim implements it (no Binder marshalling).
 * @hide
 */
public interface ICameraDeviceUser extends android.os.IInterface {
    void disconnect() throws RemoteException;
    int submitRequest(CaptureRequest request, boolean streaming, LongParcelable lastFrameNumber) throws RemoteException;
    int submitRequestList(List<CaptureRequest> requestList, boolean streaming, LongParcelable lastFrameNumber) throws RemoteException;
    int cancelRequest(int requestId, LongParcelable lastFrameNumber) throws RemoteException;
    int beginConfigure() throws RemoteException;
    int endConfigure() throws RemoteException;
    int deleteStream(int streamId) throws RemoteException;
    int createStream(int width, int height, int format, Surface surface) throws RemoteException;
    int createDefaultRequest(int templateId, CameraMetadataNative request) throws RemoteException;
    int getCameraInfo(CameraMetadataNative info) throws RemoteException;
    int waitUntilIdle() throws RemoteException;
    int flush(LongParcelable lastFrameNumber) throws RemoteException;
}
