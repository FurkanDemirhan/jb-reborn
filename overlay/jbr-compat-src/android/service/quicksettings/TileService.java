/* Licensed under the Apache License, Version 2.0 (the "License"). */

package android.service.quicksettings;

import android.app.Dialog;
import android.app.KeyguardManager;
import android.app.PendingIntent;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Message;
import android.os.Messenger;
import android.os.RemoteException;
import android.view.WindowManager;

/**
 * jbr [compat API 24]: third party Quick Settings tile. The host is SystemUI; the two ends talk through Messengers
 * (no AIDL): the service only accepts binds from the holder of BIND_QUICK_SETTINGS_TILE, and only that host
 * learns this Messenger.
 * @hide
 */
public class TileService extends android.app.Service {
    public static final String ACTION_QS_TILE = "android.service.quicksettings.action.QS_TILE";
    public static final String ACTION_QS_TILE_PREFERENCES = "android.service.quicksettings.action.QS_TILE_PREFERENCES";
    public static final String META_DATA_ACTIVE_TILE = "android.service.quicksettings.ACTIVE_TILE";

    /** @hide */
    public static final String JBR_ACTION_REQUEST_LISTENING = "android.service.quicksettings.action.REQUEST_LISTENING";
    /** @hide */
    public static final String JBR_EXTRA_COMPONENT = "android.intent.extra.COMPONENT_NAME";
    /** @hide */
    public static final String JBR_EXTRA_CALLER = "android.jbr.caller";

    // host to service
    /** @hide obj = Tile, replyTo = host */
    public static final int JBR_MSG_CONNECT = 1;
    /** @hide */
    public static final int JBR_MSG_ADDED = 2;
    /** @hide */
    public static final int JBR_MSG_REMOVED = 3;
    /** @hide */
    public static final int JBR_MSG_START = 4;
    /** @hide */
    public static final int JBR_MSG_STOP = 5;
    /** @hide */
    public static final int JBR_MSG_CLICK = 6;
    // service to host
    /** @hide obj = Tile */
    public static final int JBR_MSG_UPDATE = 1;
    /** @hide */
    public static final int JBR_MSG_COLLAPSE = 2;

    private boolean mListening;
    private Tile mTile;
    private Messenger mHost;
    private final Messenger mMessenger = new Messenger(new Handler(Looper.getMainLooper()) {
        @Override
        public void handleMessage(Message msg) {
            switch (msg.what) {
                case JBR_MSG_CONNECT:
                    if (msg.obj instanceof Tile) {
                        mHost = msg.replyTo;
                        mTile = (Tile) msg.obj;
                        mTile.jbrSetHost(mHost);
                    }
                    break;
                case JBR_MSG_ADDED:
                    onTileAdded();
                    break;
                case JBR_MSG_REMOVED:
                    stopListening();
                    onTileRemoved();
                    break;
                case JBR_MSG_START:
                    if (!mListening) {
                        mListening = true;
                        onStartListening();
                    }
                    break;
                case JBR_MSG_STOP:
                    stopListening();
                    break;
                case JBR_MSG_CLICK:
                    onClick();
                    break;
            }
        }
    });

    public TileService() { }

    private void stopListening() {
        if (mListening) {
            mListening = false;
            onStopListening();
        }
    }

    public android.service.quicksettings.Tile getQsTile() { return mTile; }

    public boolean isLocked() {
        return keyguard().isKeyguardLocked();
    }

    public boolean isSecure() {
        return keyguard().isKeyguardSecure();
    }

    private KeyguardManager keyguard() {
        return (KeyguardManager) getSystemService(Context.KEYGUARD_SERVICE);
    }

    public android.os.IBinder onBind(android.content.Intent p0) { return mMessenger.getBinder(); }

    @Override
    public void onDestroy() {
        stopListening();
        super.onDestroy();
    }

    public void onClick() {  }
    public void onStartListening() {  }
    public void onStopListening() {  }
    public void onTileAdded() {  }
    public void onTileRemoved() {  }

    public static void requestListeningState(android.content.Context p0, android.content.ComponentName p1) {
        if (p0 == null || p1 == null) return;
        Intent intent = new Intent(JBR_ACTION_REQUEST_LISTENING).setPackage("com.android.systemui");
        intent.putExtra(JBR_EXTRA_COMPONENT, p1);
        // lets the host see which package asked
        intent.putExtra(JBR_EXTRA_CALLER, PendingIntent.getBroadcast(p0, 0, new Intent(), 0));
        p0.sendBroadcast(intent);
    }

    /** A toast-type window: apps may add one without a permission on 4.2, and it shows over the closed panel. */
    public void showDialog(android.app.Dialog p0) {
        p0.getWindow().setType(WindowManager.LayoutParams.TYPE_TOAST);
        p0.show();
        send(JBR_MSG_COLLAPSE);
    }

    public void startActivityAndCollapse(android.content.Intent p0) {
        startActivity(new Intent(p0).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
        send(JBR_MSG_COLLAPSE);
    }

    /** Runs now when unlocked, else once the user has unlocked. */
    public void unlockAndRun(final Runnable p0) {
        if (p0 == null) return;
        if (!keyguard().inKeyguardRestrictedInputMode()) {
            p0.run();
            return;
        }
        registerReceiver(new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                context.unregisterReceiver(this);
                p0.run();
            }
        }, new IntentFilter(Intent.ACTION_USER_PRESENT));
        send(JBR_MSG_COLLAPSE);
    }

    private void send(int what) {
        if (mHost == null) return;
        try {
            mHost.send(Message.obtain(null, what));
        } catch (RemoteException e) {
        }
    }
}
