/*
 * jbr [compat API 26]: hand-written overlay (overlay wins over scripts/api-stubgen-classes.py output).
 * Licensed under the Apache License, Version 2.0.
 */

package android.service.autofill;

import android.app.Service;
import android.content.Intent;
import android.os.CancellationSignal;
import android.os.IBinder;

/**
 * jbr [compat API 26]: API shape only. This ROM has no autofill framework, so no client binds this
 * service and no request is delivered; onBind() returns null.
 * @hide
 */
public abstract class AutofillService extends Service {
    public static final String SERVICE_INTERFACE = "android.service.autofill.AutofillService";
    public static final String SERVICE_META_DATA = "android.autofill";

    public void onConnected() {
    }

    public void onDisconnected() {
    }

    public abstract void onFillRequest(FillRequest request, CancellationSignal cancellationSignal,
            FillCallback callback);

    public abstract void onSaveRequest(SaveRequest request, SaveCallback callback);

    @Override
    public final IBinder onBind(Intent intent) {
        return null;
    }
}
