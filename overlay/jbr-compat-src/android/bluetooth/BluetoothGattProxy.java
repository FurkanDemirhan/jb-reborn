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

import android.app.AppGlobals;
import android.app.Application;
import android.content.ComponentName;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.IBinder;
import android.os.RemoteException;
import android.util.Log;

import java.util.ArrayList;

/**
 * jbr: this process's connection to GattService in the Bluetooth app. Android 4.3 gets the binder
 * from the system server; binding it here leaves BluetoothManagerService untouched.
 * @hide
 */
public final class BluetoothGattProxy {
    private static final String TAG = "BluetoothGattProxy";

    /** A call on the service, run when it is bound. @hide */
    public interface Action {
        void run(IBluetoothGatt gatt) throws RemoteException;
    }

    private static final ArrayList<Action> sPending = new ArrayList<Action>();
    private static IBluetoothGatt sService;
    private static boolean sBound;

    /** TRUE where the device config declares LE; everything LE answers as before elsewhere. @hide */
    public static boolean isLeSupported() {
        try {
            return AppGlobals.getPackageManager().hasSystemFeature("android.hardware.bluetooth_le");
        } catch (RemoteException e) {
            return false;
        }
    }

    /** LE supported, Bluetooth on and a process that can bind services. @hide */
    public static boolean isUsable() {
        if (!isLeSupported() || AppGlobals.getInitialApplication() == null) return false;
        BluetoothAdapter adapter = BluetoothAdapter.getDefaultAdapter();
        return adapter != null && adapter.isEnabled();
    }

    /** @hide */
    public static void call(Action action) {
        IBluetoothGatt service;
        synchronized (sPending) {
            service = sService;
            if (service == null) {
                sPending.add(action);
                if (!sBound) {
                    Application app = AppGlobals.getInitialApplication();
                    sBound = app != null && app.bindService(
                            new Intent(IBluetoothGatt.class.getName()), sConnection, 0);
                    if (!sBound) Log.e(TAG, "Cannot bind GattService");
                }
                return;
            }
        }
        run(service, action);
    }

    private static void run(IBluetoothGatt service, Action action) {
        try {
            action.run(service);
        } catch (RemoteException e) {
            Log.e(TAG, "GattService call failed", e);
        }
    }

    private static final ServiceConnection sConnection = new ServiceConnection() {
        public void onServiceConnected(ComponentName name, IBinder binder) {
            IBluetoothGatt service = IBluetoothGatt.Stub.asInterface(binder);
            ArrayList<Action> pending;
            synchronized (sPending) {
                sService = service;
                pending = new ArrayList<Action>(sPending);
                sPending.clear();
            }
            for (Action action : pending) run(service, action);
        }

        public void onServiceDisconnected(ComponentName name) {
            // Bluetooth off destroys GattService, and the system forgets a binding without AUTO_CREATE:
            // drop it, so that the next call binds again
            synchronized (sPending) {
                sService = null;
                sBound = false;
                AppGlobals.getInitialApplication().unbindService(this);
            }
        }
    };
}
