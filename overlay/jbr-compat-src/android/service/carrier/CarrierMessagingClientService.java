/*
 * Copyright (C) 2017 The Android Open Source Project. Licensed under the Apache License, Version 2.0.
 * jbr [compat API 28]: a binder with no calls, as in Android 10 (the platform binds it only to keep the app alive).
 */
package android.service.carrier;

import android.app.Service;
import android.content.Intent;
import android.os.Binder;
import android.os.IBinder;

/** @hide */
public class CarrierMessagingClientService extends Service {
    private final IBinder mBinder = new Binder();

    public CarrierMessagingClientService() { }

    public final IBinder onBind(Intent intent) { return mBinder; }
}
