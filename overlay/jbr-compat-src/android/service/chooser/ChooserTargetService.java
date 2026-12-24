/* Licensed under the Apache License, Version 2.0 (the "License"). */

package android.service.chooser;

import android.app.Service;
import android.content.ComponentName;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Bundle;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Message;
import android.os.Messenger;
import android.os.RemoteException;
import android.util.Log;

import java.util.ArrayList;
import java.util.List;

/**
 * jbr [compat API 23]: direct share targets. The system share menu asks over a Messenger (both ends are this
 * framework, so no AIDL); onGetChooserTargets runs off the main thread as on Android 10.
 * @hide
 */
public abstract class ChooserTargetService extends Service {
    public static final String BIND_PERMISSION = "android.permission.BIND_CHOOSER_TARGET_SERVICE";
    public static final String META_DATA_NAME = "android.service.chooser.chooser_target_service";
    public static final String SERVICE_INTERFACE = "android.service.chooser.ChooserTargetService";

    private HandlerThread mThread;
    private Messenger mMessenger;

    public ChooserTargetService() { }

    public IBinder onBind(Intent intent) {
        if (!SERVICE_INTERFACE.equals(intent.getAction())) {
            return null;
        }
        if (mMessenger == null) {
            mThread = new HandlerThread("ChooserTargetService");
            mThread.start();
            mMessenger = new Messenger(new Handler(mThread.getLooper()) {
                @Override
                public void handleMessage(Message message) {
                    answer(message);
                }
            });
        }
        return mMessenger.getBinder();
    }

    public void onDestroy() {
        if (mThread != null) {
            mThread.quit();
        }
        super.onDestroy();
    }

    private void answer(Message request) {
        if (request.what != 1 || request.replyTo == null) {
            return;
        }
        final Bundle data = request.getData();
        data.setClassLoader(ComponentName.class.getClassLoader());
        final ComponentName activity = (ComponentName) data.getParcelable("activity");
        final IntentFilter filter = (IntentFilter) data.getParcelable("filter");
        final List<ChooserTarget> targets = onGetChooserTargets(activity, filter);
        final Bundle out = new Bundle();
        out.putParcelableArrayList("targets",
                targets == null ? new ArrayList<ChooserTarget>() : new ArrayList<ChooserTarget>(targets));
        final Message reply = Message.obtain();
        reply.setData(out);
        try {
            request.replyTo.send(reply);
        } catch (RemoteException e) {
            Log.w("ChooserTargetService", "Share menu gone", e);
        }
    }

    public abstract List<ChooserTarget> onGetChooserTargets(ComponentName targetActivityName,
            IntentFilter matchedFilter);
}
