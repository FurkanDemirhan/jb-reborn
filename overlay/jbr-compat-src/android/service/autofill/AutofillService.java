/*
 * jbr [compat API 26]: hand-written overlay (overlay wins over scripts/api-stubgen-classes.py output).
 * Licensed under the Apache License, Version 2.0.
 */

package android.service.autofill;

import android.app.Service;
import android.content.Intent;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;

/**
 * jbr [compat API 26]: base class of autofill services. The system binds it (BIND_AUTOFILL_SERVICE) only while the
 * user has chosen it; requests arrive on the main thread.
 * shortcut: the CancellationSignal is never cancelled; a late answer is dropped by the system instead.
 * @hide
 */
public abstract class AutofillService extends Service {
    public static final String SERVICE_INTERFACE = "android.service.autofill.AutofillService";
    public static final String SERVICE_META_DATA = "android.autofill";

    private final Handler mHandler = new Handler(Looper.getMainLooper());

    private final IAutoFillService.Stub mInterface = new IAutoFillService.Stub() {
        public void onConnectedStateChanged(final boolean connected) {
            mHandler.post(new Runnable() {
                public void run() {
                    if (connected) {
                        onConnected();
                    } else {
                        onDisconnected();
                    }
                }
            });
        }

        public void onFillRequest(final FillRequest request, final IFillCallback callback) {
            mHandler.post(new Runnable() {
                public void run() {
                    AutofillService.this.onFillRequest(request, new CancellationSignal(),
                            new FillCallback(callback, request.getId()));
                }
            });
        }

        public void onSaveRequest(final SaveRequest request, final ISaveCallback callback) {
            mHandler.post(new Runnable() {
                public void run() {
                    AutofillService.this.onSaveRequest(request, new SaveCallback(callback));
                }
            });
        }
    };

    /** The system keeps no event history. @hide */
    public final FillEventHistory getFillEventHistory() {
        return null;
    }

    public void onConnected() {
    }

    public void onDisconnected() {
    }

    public abstract void onFillRequest(FillRequest request, CancellationSignal cancellationSignal,
            FillCallback callback);

    public abstract void onSaveRequest(SaveRequest request, SaveCallback callback);

    @Override
    public final IBinder onBind(Intent intent) {
        return intent != null && SERVICE_INTERFACE.equals(intent.getAction()) ? mInterface : null;
    }
}
