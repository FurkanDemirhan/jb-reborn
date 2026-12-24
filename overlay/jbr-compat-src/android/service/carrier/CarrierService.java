/*
 * Copyright (C) 2015 The Android Open Source Project. Licensed under the Apache License, Version 2.0.
 * jbr [compat API 23]: the app-side class; telephony on this ROM never binds it (no carrier privileges).
 */
package android.service.carrier;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;
import android.os.PersistableBundle;

/** @hide */
public abstract class CarrierService extends Service {
    public static final String CARRIER_SERVICE_INTERFACE = "android.service.carrier.CarrierService";

    public CarrierService() { }

    public abstract PersistableBundle onLoadConfig(CarrierIdentifier id);

    /** As for any app without carrier privileges. */
    public final void notifyCarrierNetworkChange(boolean active) {
        throw new SecurityException("notifyCarrierNetworkChange requires carrier privileges");
    }

    public IBinder onBind(Intent intent) { return null; }
}
