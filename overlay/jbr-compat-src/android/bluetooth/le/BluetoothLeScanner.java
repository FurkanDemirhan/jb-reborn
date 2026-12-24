/*
 * Copyright (C) 2014 The Android Open Source Project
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

package android.bluetooth.le;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothGattProxy;
import android.bluetooth.IBluetoothGatt;
import android.bluetooth.IBluetoothGattCallback;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelUuid;
import android.os.RemoteException;
import android.os.SystemClock;

import java.util.HashMap;
import java.util.List;
import java.util.UUID;

/**
 * jbr [compat API 21]: LE scan over GattService. Filters are applied here; ScanSettings (mode,
 * report delay, callback type) are ignored: every advertisement is reported at once.
 * Without LE the scanner reports "feature unsupported" as before.
 * @hide
 */
public final class BluetoothLeScanner {
    public static final String EXTRA_CALLBACK_TYPE = "android.bluetooth.le.extra.CALLBACK_TYPE";
    public static final String EXTRA_ERROR_CODE = "android.bluetooth.le.extra.ERROR_CODE";
    public static final String EXTRA_LIST_SCAN_RESULT = "android.bluetooth.le.extra.LIST_SCAN_RESULT";

    // static: every getBluetoothLeScanner() call returns a new object
    private static final HashMap<ScanCallback, Client> sClients = new HashMap<ScanCallback, Client>();

    private static void fail(final ScanCallback cb, final int error) {
        if (cb == null) return;
        new Handler(Looper.getMainLooper()).post(new Runnable() { public void run() { cb.onScanFailed(error); } });
    }

    public void flushPendingScanResults(ScanCallback callback) { }

    public void startScan(ScanCallback callback) { startScan(null, null, callback); }

    public void startScan(List<ScanFilter> filters, ScanSettings settings, ScanCallback callback) {
        if (!BluetoothGattProxy.isLeSupported()) {
            fail(callback, ScanCallback.SCAN_FAILED_FEATURE_UNSUPPORTED);
            return;
        }
        if (callback == null) return;
        if (!BluetoothGattProxy.isUsable()) {
            fail(callback, ScanCallback.SCAN_FAILED_INTERNAL_ERROR);
            return;
        }
        final Client client;
        synchronized (sClients) {
            if (sClients.containsKey(callback)) {
                fail(callback, ScanCallback.SCAN_FAILED_ALREADY_STARTED);
                return;
            }
            client = new Client(filters, callback);
            sClients.put(callback, client);
        }
        BluetoothGattProxy.call(new BluetoothGattProxy.Action() {
            public void run(IBluetoothGatt gatt) throws RemoteException {
                if (!client.mStopped) gatt.registerClient(new ParcelUuid(UUID.randomUUID()), client);
            }
        });
    }

    public int startScan(List<ScanFilter> filters, ScanSettings settings, android.app.PendingIntent callbackIntent) {
        return ScanCallback.SCAN_FAILED_FEATURE_UNSUPPORTED;
    }

    public void stopScan(ScanCallback callback) {
        final Client client;
        synchronized (sClients) {
            client = sClients.remove(callback);
        }
        if (client == null) return;
        client.mStopped = true;
        BluetoothGattProxy.call(new BluetoothGattProxy.Action() {
            public void run(IBluetoothGatt gatt) throws RemoteException {
                client.release(gatt);
            }
        });
    }

    public void stopScan(android.app.PendingIntent callbackIntent) { }

    private static final class Client extends IBluetoothGattCallback.Stub {
        private final List<ScanFilter> mFilters;
        private final ScanCallback mCallback;
        private final Handler mHandler = new Handler(Looper.getMainLooper());
        private int mClientIf;
        volatile boolean mStopped;

        Client(List<ScanFilter> filters, ScanCallback callback) {
            mFilters = filters;
            mCallback = callback;
        }

        synchronized void release(IBluetoothGatt gatt) throws RemoteException {
            if (mClientIf == 0) return;    // not registered yet: onClientRegistered() releases
            gatt.stopScan(mClientIf);
            gatt.unregisterClient(mClientIf);
            mClientIf = 0;
        }

        public void onClientRegistered(final int status, final int clientIf) {
            if (status != 0) {
                synchronized (sClients) {
                    sClients.remove(mCallback);
                }
                fail(mCallback, ScanCallback.SCAN_FAILED_APPLICATION_REGISTRATION_FAILED);
                return;
            }
            BluetoothGattProxy.call(new BluetoothGattProxy.Action() {
                public void run(IBluetoothGatt gatt) throws RemoteException {
                    synchronized (Client.this) {
                        mClientIf = clientIf;
                        if (mStopped) release(gatt);
                        else gatt.startScan(clientIf);
                    }
                }
            });
        }

        public void onScanResult(String address, int rssi, byte[] advData) {
            BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
            if (mStopped || adapter == null) return;
            final ScanResult result = new ScanResult(adapter.getRemoteDevice(address),
                    ScanRecord.parseFromBytes(advData), rssi, SystemClock.elapsedRealtimeNanos());
            if (mFilters != null && !mFilters.isEmpty()) {
                boolean match = false;
                for (ScanFilter filter : mFilters) match |= filter.matches(result);
                if (!match) return;
            }
            mHandler.post(new Runnable() {
                public void run() {
                    if (!mStopped) mCallback.onScanResult(ScanSettings.CALLBACK_TYPE_ALL_MATCHES, result);
                }
            });
        }

        public void onClientConnectionState(int status, int clientIf, boolean connected, String address) { }
        public void onGetService(String address, int srvcType, int srvcInstId, ParcelUuid srvcUuid) { }
        public void onGetIncludedService(String address, int srvcType, int srvcInstId, ParcelUuid srvcUuid,
                int inclSrvcType, int inclSrvcInstId, ParcelUuid inclSrvcUuid) { }
        public void onGetCharacteristic(String address, int srvcType, int srvcInstId, ParcelUuid srvcUuid,
                int charInstId, ParcelUuid charUuid, int charProps) { }
        public void onGetDescriptor(String address, int srvcType, int srvcInstId, ParcelUuid srvcUuid,
                int charInstId, ParcelUuid charUuid, ParcelUuid descrUuid) { }
        public void onSearchComplete(String address, int status) { }
        public void onCharacteristicRead(String address, int status, int srvcType, int srvcInstId,
                ParcelUuid srvcUuid, int charInstId, ParcelUuid charUuid, byte[] value) { }
        public void onCharacteristicWrite(String address, int status, int srvcType, int srvcInstId,
                ParcelUuid srvcUuid, int charInstId, ParcelUuid charUuid) { }
        public void onExecuteWrite(String address, int status) { }
        public void onDescriptorRead(String address, int status, int srvcType, int srvcInstId,
                ParcelUuid srvcUuid, int charInstId, ParcelUuid charUuid, ParcelUuid descrUuid, byte[] value) { }
        public void onDescriptorWrite(String address, int status, int srvcType, int srvcInstId,
                ParcelUuid srvcUuid, int charInstId, ParcelUuid charUuid, ParcelUuid descrUuid) { }
        public void onNotify(String address, int srvcType, int srvcInstId, ParcelUuid srvcUuid,
                int charInstId, ParcelUuid charUuid, byte[] value) { }
        public void onReadRemoteRssi(String address, int rssi, int status) { }
    }
}
