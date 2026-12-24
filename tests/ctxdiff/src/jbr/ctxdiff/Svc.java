package jbr.ctxdiff;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.os.Binder;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Message;
import android.os.Messenger;

public class Svc extends Service {
    public static class Remote extends Svc { }
    public static class Isolated extends Svc { }

    private final Messenger messenger = new Messenger(new Handler() {
        @Override public void handleMessage(Message m) {
            Bundle in = m.getData(), out = new Bundle();
            out.putString("caller", "sendingUidIsMine=" + (m.sendingUid == android.os.Process.myUid()) + " what=" + m.what);
            try { out.putString("custom-without-loader", String.valueOf(in.get("p"))); } catch (Throwable e) { out.putString("custom-without-loader", "!" + e.getClass().getSimpleName()); }
            try { in.setClassLoader(getClassLoader()); out.putString("custom", String.valueOf(in.get("p"))); } catch (Throwable e) { out.putString("custom", "!" + e.getClass().getSimpleName()); }
            out.putInt("size", in.size());
            out.putString("process", android.app.Application.getProcessName().replace(getPackageName(), ""));
            try { Message r = Message.obtain(null, m.what + 1); r.setData(out); m.replyTo.send(r); } catch (Exception e) { throw new RuntimeException(e); }
        }
    });

    @Override public void onCreate() { super.onCreate(); Ev.add("S.onCreate"); }
    @Override public int onStartCommand(Intent i, int flags, int id) {
        Ev.add("S.onStartCommand(flags=" + flags + ",id=" + id + ",extra=" + (i == null ? null : i.getStringExtra("x")) + ")");
        if (i != null && "fg".equals(i.getAction())) {
            NotificationManager nm = getSystemService(NotificationManager.class);
            nm.createNotificationChannel(new NotificationChannel("fg", "fg", NotificationManager.IMPORTANCE_LOW));
            startForeground(11, new Notification.Builder(this, "fg").setSmallIcon(android.R.drawable.stat_notify_more).setContentTitle("fg").build());
            Ev.add("S.fg(type=" + getForegroundServiceType() + ")");
            stopForeground(true);
        }
        return START_NOT_STICKY;
    }
    @Override public IBinder onBind(Intent i) {
        Ev.add("S.onBind");
        return "local".equals(i.getAction()) ? new Binder() : messenger.getBinder();
    }
    @Override public boolean onUnbind(Intent i) { Ev.add("S.onUnbind"); return true; }
    @Override public void onRebind(Intent i) { Ev.add("S.onRebind"); }
    @Override public void onDestroy() { Ev.add("S.onDestroy"); }
}
