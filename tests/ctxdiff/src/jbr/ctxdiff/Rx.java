package jbr.ctxdiff;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import java.util.concurrent.CountDownLatch;

public class Rx extends BroadcastReceiver {
    static volatile String got;
    static volatile CountDownLatch latch;
    @Override public void onReceive(Context c, Intent i) {
        StringBuilder b = new StringBuilder("ctx=" + c.getClass().getSimpleName() + " appCtx=" + c.getApplicationContext().getClass().getSimpleName() + " ordered=" + isOrderedBroadcast() + " sticky=" + isInitialStickyBroadcast() + " x=" + i.getStringExtra("x") + " data=" + i.getDataString());
        try { c.bindService(new Intent(c, Svc.class), new android.content.ServiceConnection() {
            public void onServiceConnected(android.content.ComponentName n, android.os.IBinder s) { }
            public void onServiceDisconnected(android.content.ComponentName n) { }
        }, 0); b.append(" bind=ok"); } catch (Throwable e) { b.append(" bind=!" + e.getClass().getSimpleName()); }
        try { c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED)); b.append(" regNull=ok"); } catch (Throwable e) { b.append(" regNull=!" + e.getClass().getSimpleName()); }
        try { PendingResult p = goAsync(); b.append(" goAsync=" + (p != null)); p.finish(); } catch (Throwable e) { b.append(" goAsync=!" + e.getClass().getSimpleName()); }
        got = b.toString();
        if (latch != null) latch.countDown();
    }
}
