/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.bluetooth;

import android.content.Context;

import java.util.ArrayList;
import java.util.List;

/**
 * High level manager used to obtain an instance of a BluetoothAdapter (jbr [compat API 18], hand-written).
 * Only the classic adapter is available on this platform; GATT (BLE) servers are not supported.
 * @hide
 */
public final class BluetoothManager {
    private final BluetoothAdapter mAdapter;

    /** @hide */
    public BluetoothManager(Context context) {
        mAdapter = BluetoothAdapter.getDefaultAdapter();
    }

    public BluetoothAdapter getAdapter() {
        return mAdapter;
    }

    /**
     * jbr [compat API 18]: GATT (BLE) servers are not supported on this platform, so this returns null.
     */
    public BluetoothGattServer openGattServer(Context context, BluetoothGattServerCallback callback) {
        return null;
    }

    public int getConnectionState(BluetoothDevice device, int profile) {
        return BluetoothProfile.STATE_DISCONNECTED;
    }

    public List<BluetoothDevice> getConnectedDevices(int profile) {
        return new ArrayList<BluetoothDevice>();
    }

    public List<BluetoothDevice> getDevicesMatchingConnectionStates(int profile, int[] states) {
        return new ArrayList<BluetoothDevice>();
    }
}
