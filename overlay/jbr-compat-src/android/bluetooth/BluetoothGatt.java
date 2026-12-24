/*
 * Copyright (C) 2013 The Android Open Source Project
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

package android.bluetooth;

import android.os.Handler;
import android.os.ParcelUuid;
import android.os.RemoteException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/**
 * jbr [compat API 18]: GATT client, after Android 4.3. One operation at a time, as on Android.
 * Not in this stack: pairing, MTU, connection priority, PHY.
 * Only BluetoothDevice.connectGatt() creates one, and only on LE devices.
 * @hide
 */
public final class BluetoothGatt implements BluetoothProfile {
    public static final int CONNECTION_PRIORITY_BALANCED = 0;
    public static final int CONNECTION_PRIORITY_HIGH = 1;
    public static final int CONNECTION_PRIORITY_LOW_POWER = 2;
    public static final int GATT_CONNECTION_CONGESTED = 143;
    public static final int GATT_FAILURE = 257;
    public static final int GATT_INSUFFICIENT_AUTHENTICATION = 5;
    public static final int GATT_INSUFFICIENT_ENCRYPTION = 15;
    public static final int GATT_INVALID_ATTRIBUTE_LENGTH = 13;
    public static final int GATT_INVALID_OFFSET = 7;
    public static final int GATT_READ_NOT_PERMITTED = 2;
    public static final int GATT_REQUEST_NOT_SUPPORTED = 6;
    public static final int GATT_SUCCESS = 0;
    public static final int GATT_WRITE_NOT_PERMITTED = 3;

    private final BluetoothDevice mDevice;
    private final BluetoothGattCallback mCallback;
    private final Handler mHandler;    // null: callbacks on the binder thread
    private final List<BluetoothGattService> mServices = new ArrayList<BluetoothGattService>();
    private IBluetoothGatt mService;
    private int mClientIf;
    private boolean mAutoConnect;
    private boolean mClosed;
    private boolean mBusy;

    /** @hide */
    BluetoothGatt(BluetoothDevice device, BluetoothGattCallback callback, Handler handler) {
        mDevice = device;
        mCallback = callback;
        mHandler = handler;
    }

    /** Registers with GattService; the connection starts when that is answered. */
    void open(boolean autoConnect) {
        mAutoConnect = autoConnect;
        BluetoothGattProxy.call(new BluetoothGattProxy.Action() {
            public void run(IBluetoothGatt gatt) throws RemoteException {
                synchronized (BluetoothGatt.this) {
                    if (mClosed) return;
                    mService = gatt;
                }
                gatt.registerClient(new ParcelUuid(UUID.randomUUID()), mBinderCallback);
            }
        });
    }

    public BluetoothDevice getDevice() {
        return mDevice;
    }

    public boolean connect() {
        if (!ready()) return false;
        try {
            mService.clientConnect(mClientIf, mDevice.getAddress(), false);
        } catch (RemoteException e) {
            return false;
        }
        return true;
    }

    public void disconnect() {
        if (!ready()) return;
        try {
            mService.clientDisconnect(mClientIf, mDevice.getAddress());
        } catch (RemoteException e) {
        }
    }

    public synchronized void close() {
        mClosed = true;
        if (mClientIf == 0) return;    // not registered yet: onClientRegistered() releases
        try {
            mService.unregisterClient(mClientIf);
        } catch (RemoteException e) {
        }
        mClientIf = 0;
    }

    public boolean discoverServices() {
        if (!begin()) return false;
        mServices.clear();
        try {
            mService.discoverServices(mClientIf, mDevice.getAddress());
        } catch (RemoteException e) {
            return end(false);
        }
        return true;
    }

    public List<BluetoothGattService> getServices() {
        return new ArrayList<BluetoothGattService>(mServices);
    }

    public BluetoothGattService getService(UUID uuid) {
        for (BluetoothGattService service : mServices) {
            if (service.getUuid().equals(uuid)) return service;
        }
        return null;
    }

    public boolean readCharacteristic(BluetoothGattCharacteristic c) {
        if (c == null || c.getService() == null
                || (c.getProperties() & BluetoothGattCharacteristic.PROPERTY_READ) == 0 || !begin()) {
            return false;
        }
        BluetoothGattService s = c.getService();
        try {
            mService.readCharacteristic(mClientIf, mDevice.getAddress(), s.getType(), s.getInstanceId(),
                    new ParcelUuid(s.getUuid()), c.getInstanceId(), new ParcelUuid(c.getUuid()), 0);
        } catch (RemoteException e) {
            return end(false);
        }
        return true;
    }

    public boolean writeCharacteristic(BluetoothGattCharacteristic c) {
        final int writable = BluetoothGattCharacteristic.PROPERTY_WRITE
                | BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE
                | BluetoothGattCharacteristic.PROPERTY_SIGNED_WRITE;
        if (c == null || c.getService() == null || c.getValue() == null
                || (c.getProperties() & writable) == 0 || !begin()) {
            return false;
        }
        BluetoothGattService s = c.getService();
        try {
            mService.writeCharacteristic(mClientIf, mDevice.getAddress(), s.getType(), s.getInstanceId(),
                    new ParcelUuid(s.getUuid()), c.getInstanceId(), new ParcelUuid(c.getUuid()),
                    c.getWriteType(), 0, c.getValue());
        } catch (RemoteException e) {
            return end(false);
        }
        return true;
    }

    public boolean readDescriptor(BluetoothGattDescriptor d) {
        BluetoothGattCharacteristic c = d == null ? null : d.getCharacteristic();
        if (c == null || c.getService() == null || !begin()) return false;
        BluetoothGattService s = c.getService();
        try {
            mService.readDescriptor(mClientIf, mDevice.getAddress(), s.getType(), s.getInstanceId(),
                    new ParcelUuid(s.getUuid()), c.getInstanceId(), new ParcelUuid(c.getUuid()),
                    new ParcelUuid(d.getUuid()), 0);
        } catch (RemoteException e) {
            return end(false);
        }
        return true;
    }

    public boolean writeDescriptor(BluetoothGattDescriptor d) {
        BluetoothGattCharacteristic c = d == null ? null : d.getCharacteristic();
        if (c == null || c.getService() == null || d.getValue() == null || !begin()) return false;
        BluetoothGattService s = c.getService();
        try {
            mService.writeDescriptor(mClientIf, mDevice.getAddress(), s.getType(), s.getInstanceId(),
                    new ParcelUuid(s.getUuid()), c.getInstanceId(), new ParcelUuid(c.getUuid()),
                    new ParcelUuid(d.getUuid()), c.getWriteType(), 0, d.getValue());
        } catch (RemoteException e) {
            return end(false);
        }
        return true;
    }

    public boolean setCharacteristicNotification(BluetoothGattCharacteristic c, boolean enable) {
        if (c == null || c.getService() == null || !ready()) return false;
        BluetoothGattService s = c.getService();
        try {
            mService.registerForNotification(mClientIf, mDevice.getAddress(), s.getType(), s.getInstanceId(),
                    new ParcelUuid(s.getUuid()), c.getInstanceId(), new ParcelUuid(c.getUuid()), enable);
        } catch (RemoteException e) {
            return false;
        }
        return true;
    }

    public boolean beginReliableWrite() {
        if (!ready()) return false;
        try {
            mService.beginReliableWrite(mClientIf, mDevice.getAddress());
        } catch (RemoteException e) {
            return false;
        }
        return true;
    }

    public boolean executeReliableWrite() {
        if (!begin()) return false;
        try {
            mService.endReliableWrite(mClientIf, mDevice.getAddress(), true);
        } catch (RemoteException e) {
            return end(false);
        }
        return true;
    }

    public void abortReliableWrite() {
        if (!ready()) return;
        try {
            mService.endReliableWrite(mClientIf, mDevice.getAddress(), false);
        } catch (RemoteException e) {
        }
    }

    public void abortReliableWrite(BluetoothDevice device) {
        abortReliableWrite();
    }

    public boolean readRemoteRssi() {
        if (!ready()) return false;
        try {
            mService.readRemoteRssi(mClientIf, mDevice.getAddress());
        } catch (RemoteException e) {
            return false;
        }
        return true;
    }

    public boolean requestConnectionPriority(int connectionPriority) { return false; }
    public boolean requestMtu(int mtu) { return false; }
    public void readPhy() { }
    public void setPreferredPhy(int txPhy, int rxPhy, int phyOptions) { }

    public int getConnectionState(BluetoothDevice device) { return 0; }
    public List<BluetoothDevice> getConnectedDevices() { return Collections.emptyList(); }
    public List<BluetoothDevice> getDevicesMatchingConnectionStates(int[] states) { return Collections.emptyList(); }

    private synchronized boolean ready() {
        return !mClosed && mClientIf != 0;
    }

    private synchronized boolean begin() {
        if (!ready() || mBusy) return false;
        mBusy = true;
        return true;
    }

    private synchronized boolean end(boolean result) {
        mBusy = false;
        return result;
    }

    private void deliver(Runnable r) {
        if (mHandler != null) mHandler.post(r);
        else r.run();
    }

    private BluetoothGattService findService(int type, int instanceId, ParcelUuid uuid) {
        for (BluetoothGattService s : mServices) {
            if (s.getType() == type && s.getInstanceId() == instanceId && s.getUuid().equals(uuid.getUuid())) {
                return s;
            }
        }
        return null;
    }

    private BluetoothGattCharacteristic findCharacteristic(int type, int srvcInstanceId, ParcelUuid srvcUuid,
            int instanceId, ParcelUuid uuid) {
        BluetoothGattService s = findService(type, srvcInstanceId, srvcUuid);
        if (s == null) return null;
        for (BluetoothGattCharacteristic c : s.getCharacteristics()) {
            if (c.getInstanceId() == instanceId && c.getUuid().equals(uuid.getUuid())) return c;
        }
        return null;
    }

    private final IBluetoothGattCallback.Stub mBinderCallback = new IBluetoothGattCallback.Stub() {
        public void onClientRegistered(int status, int clientIf) {
            synchronized (BluetoothGatt.this) {
                mClientIf = clientIf;
                if (mClosed) {
                    close();
                    return;
                }
                if (status == GATT_SUCCESS) {
                    try {
                        mService.clientConnect(clientIf, mDevice.getAddress(), !mAutoConnect);
                        return;
                    } catch (RemoteException e) {
                    }
                }
            }
            onClientConnectionState(GATT_FAILURE, clientIf, false, mDevice.getAddress());
        }

        public void onClientConnectionState(final int status, int clientIf, boolean connected, String address) {
            if (!address.equals(mDevice.getAddress())) return;
            // the service says "connected" for a failed open too
            final int newState = connected && status == GATT_SUCCESS ? STATE_CONNECTED : STATE_DISCONNECTED;
            if (newState == STATE_DISCONNECTED) end(false);
            deliver(new Runnable() { public void run() {
                mCallback.onConnectionStateChange(BluetoothGatt.this, status, newState);
            } });
        }

        public void onScanResult(String address, int rssi, byte[] advData) { }

        public void onGetService(String address, int srvcType, int srvcInstId, ParcelUuid srvcUuid) {
            mServices.add(new BluetoothGattService(mDevice, srvcUuid.getUuid(), srvcInstId, srvcType));
        }

        public void onGetIncludedService(String address, int srvcType, int srvcInstId, ParcelUuid srvcUuid,
                int inclSrvcType, int inclSrvcInstId, ParcelUuid inclSrvcUuid) {
            BluetoothGattService s = findService(srvcType, srvcInstId, srvcUuid);
            BluetoothGattService included = findService(inclSrvcType, inclSrvcInstId, inclSrvcUuid);
            if (s != null && included != null) s.addIncludedService(included);
        }

        public void onGetCharacteristic(String address, int srvcType, int srvcInstId, ParcelUuid srvcUuid,
                int charInstId, ParcelUuid charUuid, int charProps) {
            BluetoothGattService s = findService(srvcType, srvcInstId, srvcUuid);
            if (s != null) {
                s.addCharacteristic(new BluetoothGattCharacteristic(s, charUuid.getUuid(), charInstId, charProps, 0));
            }
        }

        public void onGetDescriptor(String address, int srvcType, int srvcInstId, ParcelUuid srvcUuid,
                int charInstId, ParcelUuid charUuid, ParcelUuid descrUuid) {
            BluetoothGattCharacteristic c = findCharacteristic(srvcType, srvcInstId, srvcUuid, charInstId, charUuid);
            if (c != null) c.addDescriptor(new BluetoothGattDescriptor(c, descrUuid.getUuid(), 0, 0));
        }

        public void onSearchComplete(String address, final int status) {
            end(false);
            deliver(new Runnable() { public void run() {
                mCallback.onServicesDiscovered(BluetoothGatt.this, status);
            } });
        }

        public void onCharacteristicRead(String address, final int status, int srvcType, int srvcInstId,
                ParcelUuid srvcUuid, int charInstId, ParcelUuid charUuid, final byte[] value) {
            final BluetoothGattCharacteristic c =
                    findCharacteristic(srvcType, srvcInstId, srvcUuid, charInstId, charUuid);
            end(false);
            if (c == null) return;
            deliver(new Runnable() { public void run() {
                if (status == GATT_SUCCESS) c.setValue(value);
                mCallback.onCharacteristicRead(BluetoothGatt.this, c, status);
            } });
        }

        public void onCharacteristicWrite(String address, final int status, int srvcType, int srvcInstId,
                ParcelUuid srvcUuid, int charInstId, ParcelUuid charUuid) {
            final BluetoothGattCharacteristic c =
                    findCharacteristic(srvcType, srvcInstId, srvcUuid, charInstId, charUuid);
            end(false);
            if (c == null) return;
            deliver(new Runnable() { public void run() {
                mCallback.onCharacteristicWrite(BluetoothGatt.this, c, status);
            } });
        }

        public void onExecuteWrite(String address, final int status) {
            end(false);
            deliver(new Runnable() { public void run() {
                mCallback.onReliableWriteCompleted(BluetoothGatt.this, status);
            } });
        }

        public void onDescriptorRead(String address, final int status, int srvcType, int srvcInstId,
                ParcelUuid srvcUuid, int charInstId, ParcelUuid charUuid, final ParcelUuid descrUuid,
                final byte[] value) {
            BluetoothGattCharacteristic c =
                    findCharacteristic(srvcType, srvcInstId, srvcUuid, charInstId, charUuid);
            final BluetoothGattDescriptor d = c == null ? null : c.getDescriptor(descrUuid.getUuid());
            end(false);
            if (d == null) return;
            deliver(new Runnable() { public void run() {
                if (status == GATT_SUCCESS) d.setValue(value);
                mCallback.onDescriptorRead(BluetoothGatt.this, d, status);
            } });
        }

        public void onDescriptorWrite(String address, final int status, int srvcType, int srvcInstId,
                ParcelUuid srvcUuid, int charInstId, ParcelUuid charUuid, ParcelUuid descrUuid) {
            BluetoothGattCharacteristic c =
                    findCharacteristic(srvcType, srvcInstId, srvcUuid, charInstId, charUuid);
            final BluetoothGattDescriptor d = c == null ? null : c.getDescriptor(descrUuid.getUuid());
            end(false);
            if (d == null) return;
            deliver(new Runnable() { public void run() {
                mCallback.onDescriptorWrite(BluetoothGatt.this, d, status);
            } });
        }

        public void onNotify(String address, int srvcType, int srvcInstId, ParcelUuid srvcUuid,
                int charInstId, ParcelUuid charUuid, final byte[] value) {
            final BluetoothGattCharacteristic c =
                    findCharacteristic(srvcType, srvcInstId, srvcUuid, charInstId, charUuid);
            if (c == null) return;
            deliver(new Runnable() { public void run() {
                c.setValue(value);
                mCallback.onCharacteristicChanged(BluetoothGatt.this, c);
            } });
        }

        public void onReadRemoteRssi(String address, final int rssi, final int status) {
            deliver(new Runnable() { public void run() {
                mCallback.onReadRemoteRssi(BluetoothGatt.this, rssi, status);
            } });
        }
    };
}
