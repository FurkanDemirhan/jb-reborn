package com.jbr.bcrsim;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.RemoteException;
import android.util.Log;

import com.android.internal.telecom.IInCallAdapter;
import com.android.internal.telecom.IInCallService;

/** Sends BCR's InCallService the snapshots JbrTelecom sends: dialing, active for 10 s, disconnected. Number: fictional. */
public class SimActivity extends Activity {
    private static final String TAG = "JbrBcrSim";
    private final Handler mHandler = new Handler();
    private IInCallService mService;

    private final ServiceConnection mConnection = new ServiceConnection() {
        public void onServiceConnected(ComponentName name, IBinder binder) {
            Log.i(TAG, "connected");
            mService = IInCallService.Stub.asInterface(binder);
            try {
                // InCallService drops calls until it has an adapter; this one ignores every command
                Binder adapter = new Binder();
                adapter.attachInterface(null, "");
                mService.setInCallAdapter(IInCallAdapter.Stub.asInterface(adapter));
            } catch (RemoteException e) {
                Log.e(TAG, "adapter", e);
            }
            state(1, 0);        // DIALING
            state(4, 2000);     // ACTIVE
            state(7, 12000);    // DISCONNECTED
            mHandler.postDelayed(new Runnable() {
                public void run() {
                    unbindService(mConnection);
                    finish();
                }
            }, 20000);
        }

        public void onServiceDisconnected(ComponentName name) {
            Log.e(TAG, "the recorder died");
        }
    };

    private void state(final int state, long delay) {
        mHandler.postDelayed(new Runnable() {
            public void run() {
                Bundle b = new Bundle();
                b.putString("id", "sim1");
                b.putInt("state", state);
                b.putParcelable("handle", Uri.fromParts("tel", "+12025550123", null));
                b.putInt("presentation", 1);
                b.putBoolean("incoming", false);
                b.putLong("creationTime", System.currentTimeMillis());
                b.putLong("connectTime", System.currentTimeMillis());
                b.putInt("cause", state == 7 ? 2 : 0);
                b.putInt("capabilities", 67);
                try {
                    mService.updateCall(b);
                    Log.i(TAG, "sent state " + state);
                } catch (RemoteException e) {
                    Log.e(TAG, "state " + state, e);
                }
            }
        }, delay);
    }

    @Override
    protected void onCreate(Bundle saved) {
        super.onCreate(saved);
        boolean ok = bindService(new Intent("android.telecom.InCallService").setClassName("com.chiller3.bcr",
                "com.chiller3.bcr.RecorderInCallService"), mConnection, Context.BIND_AUTO_CREATE);
        Log.i(TAG, "bind " + ok);
        if (!ok) finish();
    }
}
