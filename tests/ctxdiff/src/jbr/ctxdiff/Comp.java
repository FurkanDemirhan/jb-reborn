package jbr.ctxdiff;

import android.app.*;
import android.app.job.*;
import android.content.*;
import android.net.Uri;
import android.os.*;
import android.service.notification.StatusBarNotification;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

final class Comp {
    static void sleep(int ms) { SystemClock.sleep(ms); }

    static final class Conn implements ServiceConnection {
        final CountDownLatch l = new CountDownLatch(1);
        final StringBuilder b = new StringBuilder();
        IBinder binder;
        public void onServiceConnected(ComponentName n, IBinder s) { binder = s; b.append("connected(" + n.getClassName().replace("jbr.ctxdiff", "") + "," + (s instanceof android.os.Binder ? "local" : "proxy") + ",main=" + (Looper.myLooper() == Looper.getMainLooper()) + ") "); l.countDown(); }
        public void onServiceDisconnected(ComponentName n) { b.append("disconnected "); }
        public void onNullBinding(ComponentName n) { b.append("nullBinding "); l.countDown(); }
    }

    static String bind(Main c, Intent i, int flags) throws Exception {
        Conn x = new Conn();
        boolean ok = c.bindService(i, x, flags);
        if (ok) x.l.await(5, TimeUnit.SECONDS);
        String r = ok + " " + x.b;
        c.unbindService(x);
        return r;
    }

    static void all(final Main c) throws Throwable {
        Ev.on = true; Ev.take();
        L.t("startService", new L.C() { public Object get() { ComponentName n = c.startService(new Intent(c, Svc.class).putExtra("x", "1")); sleep(500); return L.s(n, 0) + " | " + Ev.take(); } });
        L.t("startService again", new L.C() { public Object get() { c.startService(new Intent(c, Svc.class).putExtra("x", "2")); sleep(300); return Ev.take(); } });
        L.t("stopService", new L.C() { public Object get() { boolean r = c.stopService(new Intent(c, Svc.class)); sleep(500); return r + " | " + Ev.take(); } });
        L.t("bind local+rebind", new L.C() { public Object get() throws Exception { Intent i = new Intent(c, Svc.class).setAction("local"); String a = bind(c, i, Context.BIND_AUTO_CREATE); sleep(300); String b = bind(c, i, Context.BIND_AUTO_CREATE); sleep(500); return a + "/" + b + " | " + Ev.take(); } });
        L.t("startService+bind+unbind+rebind", new L.C() { public Object get() throws Exception { Intent i = new Intent(c, Svc.class).setAction("local"); c.startService(i); String a = bind(c, i, 0); sleep(300); String b = bind(c, i, 0); sleep(300); c.stopService(i); sleep(300); return a + "/" + b + " | " + Ev.take(); } });
        L.t("bind remote", new L.C() { public Object get() throws Exception { return bind(c, new Intent(c, Svc.Remote.class), Context.BIND_AUTO_CREATE); } });
        L.t("bind isolated", new L.C() { public Object get() throws Exception { return bind(c, new Intent(c, Svc.Isolated.class), Context.BIND_AUTO_CREATE); } });
        L.t("bindService(executor)", new L.C() { public Object get() throws Exception { Conn x = new Conn(); boolean ok = c.bindService(new Intent(c, Svc.class).setAction("local"), Context.BIND_AUTO_CREATE, new java.util.concurrent.Executor() { public void execute(Runnable r) { new Thread(r, "ex").start(); } }, x); x.l.await(5, TimeUnit.SECONDS); c.unbindService(x); return ok + " " + x.b; } });
        L.t("bind(flags=0, not running)", new L.C() { public Object get() { Conn x = new Conn(); boolean ok = c.bindService(new Intent(c, Svc.class), x, 0); sleep(300); c.unbindService(x); return ok + " " + x.b; } });
        L.t("bind(nope)", new L.C() { public Object get() { Conn x = new Conn(); boolean ok = c.bindService(new Intent().setClassName(c, "x.Nope"), x, 1); try { c.unbindService(x); return ok + " unbound"; } catch (Exception e) { return ok + " !" + e.getClass().getSimpleName(); } } });
        L.t("unbind unknown", new L.C() { public Object get() { c.unbindService(new Conn()); return "ok"; } });
        L.t("startService(nope)", new L.C() { public Object get() { return c.startService(new Intent().setClassName(c, "x.Nope")); } });
        L.t("startService(implicit)", new L.C() { public Object get() { return c.startService(new Intent("jbr.ctxdiff.SVC")); } });
        L.t("bindService(implicit)", new L.C() { public Object get() { Conn x = new Conn(); boolean r = c.bindService(new Intent("jbr.ctxdiff.SVC"), x, 1); c.unbindService(x); return r; } });
        L.t("startService(implicit+package)", new L.C() { public Object get() { Intent i = new Intent("jbr.ctxdiff.SVC").setPackage(c.getPackageName()); ComponentName n = c.startService(i); sleep(300); c.stopService(i); sleep(300); return L.s(n, 0); } });
        Ev.take();
        L.t("startForegroundService", new L.C() { public Object get() { ComponentName n = c.startForegroundService(new Intent(c, Svc.class).setAction("fg")); sleep(700); c.stopService(new Intent(c, Svc.class)); sleep(300); return L.s(n, 0) + " | " + Ev.take(); } });
        Ev.on = false; Ev.take();

        // --- broadcasts
        L.t("registerReceiver(null,BATTERY)", new L.C() { public Object get() { Intent i = c.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED)); return (i != null) + " level=" + (i != null && i.getIntExtra("level", -1) >= 0); } });
        L.t("registerReceiver(null,none)", new L.C() { public Object get() { return c.registerReceiver(null, new IntentFilter("jbr.ctxdiff.NOSUCH")); } });
        L.v("unregisterReceiver(unknown)", new L.V() { public void run() { c.unregisterReceiver(new Rx()); } });
        L.t("dynamic receiver", new L.C() { public Object get() throws Exception { Rx r = new Rx(); Rx.latch = new CountDownLatch(1); Rx.got = null; c.registerReceiver(r, new IntentFilter("jbr.ctxdiff.DYN")); c.sendBroadcast(new Intent("jbr.ctxdiff.DYN").putExtra("x", "1")); Rx.latch.await(5, TimeUnit.SECONDS); c.unregisterReceiver(r); return Rx.got; } });
        L.t("dynamic receiver, permission", new L.C() { public Object get() throws Exception { Rx r = new Rx(); Rx.latch = new CountDownLatch(1); Rx.got = null; c.registerReceiver(r, new IntentFilter("jbr.ctxdiff.DYN2"), "jbr.ctxdiff.PERM", null); c.sendBroadcast(new Intent("jbr.ctxdiff.DYN2"), "jbr.ctxdiff.PERM"); Rx.latch.await(5, TimeUnit.SECONDS); c.unregisterReceiver(r); return Rx.got != null; } });
        L.t("registerReceiver(flags)", new L.C() { public Object get() { Rx r = new Rx(); c.registerReceiver(r, new IntentFilter("jbr.ctxdiff.DYN3"), 0); c.unregisterReceiver(r); return "ok"; } });
        L.t("static receiver explicit", new L.C() { public Object get() throws Exception { Rx.latch = new CountDownLatch(1); Rx.got = null; c.sendBroadcast(new Intent(c, Rx.class).putExtra("x", "s")); Rx.latch.await(5, TimeUnit.SECONDS); return Rx.got; } });
        L.t("static receiver setPackage", new L.C() { public Object get() throws Exception { Rx.latch = new CountDownLatch(1); Rx.got = null; c.sendBroadcast(new Intent("jbr.ctxdiff.STATIC").setPackage(c.getPackageName())); Rx.latch.await(5, TimeUnit.SECONDS); return Rx.got != null; } });
        L.t("static receiver implicit", new L.C() { public Object get() throws Exception { Rx.latch = new CountDownLatch(1); Rx.got = null; c.sendBroadcast(new Intent("jbr.ctxdiff.STATIC")); Rx.latch.await(2, TimeUnit.SECONDS); return Rx.got != null; } });
        L.t("ordered result", new L.C() { public Object get() throws Exception { final CountDownLatch l = new CountDownLatch(1); final StringBuilder b = new StringBuilder();
            c.sendOrderedBroadcast(new Intent(c, Rx.class), null, new BroadcastReceiver() { @Override public void onReceive(Context x, Intent i) { b.append(getResultCode() + " " + getResultData()); l.countDown(); } }, null, 5, "d", null); l.await(5, TimeUnit.SECONDS); return b; } });
        L.v("sendBroadcast(protected)", new L.V() { public void run() { c.sendBroadcast(new Intent(Intent.ACTION_BOOT_COMPLETED).setPackage(c.getPackageName())); } });
        L.v("sendStickyBroadcast", new L.V() { public void run() { c.sendStickyBroadcast(new Intent("jbr.ctxdiff.STICKY")); } });

        // --- pending intents
        final Intent base = new Intent(c, Rx.class).setAction("pi");
        L.t("NO_CREATE none", new L.C() { public Object get() { return PendingIntent.getBroadcast(c, 77, base, PendingIntent.FLAG_NO_CREATE); } });
        L.t("same code equals", new L.C() { public Object get() { PendingIntent a = PendingIntent.getBroadcast(c, 1, base, 0), b = PendingIntent.getBroadcast(c, 1, base, 0), d = PendingIntent.getBroadcast(c, 2, base, 0); return a.equals(b) + " " + a.equals(d) + " " + a.getCreatorPackage() + " " + (a.getCreatorUid() == android.os.Process.myUid()) + " " + (a.getIntentSender() != null); } });
        L.t("NO_CREATE after", new L.C() { public Object get() { return PendingIntent.getBroadcast(c, 1, base, PendingIntent.FLAG_NO_CREATE) != null; } });
        for (final int[] f : new int[][] { { 10, 0 }, { 11, 0x04000000 } }) L.t("send fill-in flags=" + Integer.toHexString(f[1]), new L.C() { public Object get() throws Exception { Rx.latch = new CountDownLatch(1); Rx.got = null; PendingIntent.getBroadcast(c, f[0], base, f[1]).send(c, 0, new Intent().putExtra("x", "filled").setData(Uri.parse("fill:in"))); Rx.latch.await(5, TimeUnit.SECONDS); return Rx.got; } });
        L.t("ONE_SHOT twice", new L.C() { public Object get() throws Exception { PendingIntent p = PendingIntent.getBroadcast(c, 12, base, PendingIntent.FLAG_ONE_SHOT); p.send(); p.send(); return "sent twice"; } });
        L.t("cancel then send", new L.C() { public Object get() throws Exception { PendingIntent p = PendingIntent.getBroadcast(c, 13, base, 0); p.cancel(); p.send(); return "sent"; } });
        L.t("getActivity/getService/getForegroundService", new L.C() { public Object get() { return (PendingIntent.getActivity(c, 1, new Intent(c, Child.class), PendingIntent.FLAG_UPDATE_CURRENT) != null) + " " + (PendingIntent.getService(c, 1, new Intent(c, Svc.class), PendingIntent.FLAG_CANCEL_CURRENT) != null) + " " + (PendingIntent.getForegroundService(c, 1, new Intent(c, Svc.class), 0) != null) + " " + (PendingIntent.getActivities(c, 2, new Intent[] { new Intent(c, Main.class), new Intent(c, Child.class) }, 0) != null); } });
        L.t("getIntentSender.getCreatorPackage", new L.C() { public Object get() { return PendingIntent.getBroadcast(c, 1, base, 0).getIntentSender().getCreatorPackage(); } });

        // --- alarms
        final AlarmManager am = (AlarmManager) c.getSystemService(Context.ALARM_SERVICE);
        L.t("alarm PendingIntent exact", new L.C() { public Object get() throws Exception { Rx.latch = new CountDownLatch(1); Rx.got = null; am.setExact(AlarmManager.ELAPSED_REALTIME_WAKEUP, SystemClock.elapsedRealtime() + 300, PendingIntent.getBroadcast(c, 20, base, 0)); return Rx.latch.await(20, TimeUnit.SECONDS); } });
        L.t("alarm listener", new L.C() { public Object get() throws Exception { final CountDownLatch l = new CountDownLatch(1); am.setExact(AlarmManager.ELAPSED_REALTIME, SystemClock.elapsedRealtime() + 300, "t", new AlarmManager.OnAlarmListener() { public void onAlarm() { l.countDown(); } }, L.main); return l.await(20, TimeUnit.SECONDS); } });
        L.t("set variants", new L.C() { public Object get() { PendingIntent p = PendingIntent.getBroadcast(c, 21, base, 0); long w = SystemClock.elapsedRealtime() + 600000; am.set(3, w, p); am.setWindow(3, w, 1000, p); am.setAndAllowWhileIdle(2, w, p); am.setExactAndAllowWhileIdle(2, w, p); am.setRepeating(3, w, 900000, p); am.setInexactRepeating(3, w, AlarmManager.INTERVAL_DAY, p); am.cancel(p); return "ok"; } });
        L.t("alarm clock", new L.C() { public Object get() { PendingIntent p = PendingIntent.getBroadcast(c, 22, base, 0); long w = System.currentTimeMillis() + 3600000; am.setAlarmClock(new AlarmManager.AlarmClockInfo(w, p), p); AlarmManager.AlarmClockInfo n = am.getNextAlarmClock(); am.cancel(p); return n != null; } });

        // --- jobs
        final JobScheduler js = (JobScheduler) c.getSystemService(Context.JOB_SCHEDULER_SERVICE);
        final ComponentName job = new ComponentName(c, Job.class);
        L.t("job run", new L.C() { public Object get() throws Exception { js.cancelAll(); Job.latch = new CountDownLatch(1); Job.got = null; PersistableBundle e = new PersistableBundle(); e.putString("k", "v"); int r = js.schedule(new JobInfo.Builder(1, job).setExtras(e).setMinimumLatency(1).setOverrideDeadline(1000).build()); boolean ok = Job.latch.await(30, TimeUnit.SECONDS); return r + " " + ok + " " + Job.got; } });
        L.t("job pending", new L.C() { public Object get() { js.schedule(new JobInfo.Builder(2, job).setMinimumLatency(600000).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).build()); JobInfo i = js.getPendingJob(2); String s = js.getAllPendingJobs().size() + " " + (i != null ? i.getId() + " " + i.getNetworkType() + " " + i.getMinLatencyMillis() : "null") + " " + js.getPendingJob(99); js.cancel(2); return s + " " + js.getPendingJob(2); } });
        L.t("job periodic", new L.C() { public Object get() { int r = js.schedule(new JobInfo.Builder(3, job).setPeriodic(1000).build()); JobInfo i = js.getPendingJob(3); js.cancel(3); return r + " " + (i == null ? "null" : i.getIntervalMillis() + " " + i.getFlexMillis() + " periodic=" + i.isPeriodic()); } });
        L.t("job build no constraint", new L.C() { public Object get() { return new JobInfo.Builder(4, job).build().getId(); } });
        L.t("job persisted", new L.C() { public Object get() { int r = js.schedule(new JobInfo.Builder(5, job).setPersisted(true).setMinimumLatency(600000).build()); js.cancel(5); return r; } });
        L.t("job bad service", new L.C() { public Object get() { return js.schedule(new JobInfo.Builder(6, new ComponentName(c, "x.Nope")).setMinimumLatency(600000).build()); } });
        L.t("job enqueue", new L.C() { public Object get() throws Exception { Job.latch = new CountDownLatch(1); Job.got = null; int r = js.enqueue(new JobInfo.Builder(7, job).setOverrideDeadline(0).build(), new JobWorkItem(new Intent().putExtra("x", "w1"))); boolean ok = Job.latch.await(30, TimeUnit.SECONDS); return r + " " + ok + " " + Job.got; } });

        // --- notifications
        final NotificationManager nm = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        L.t("channel", new L.C() { public Object get() { NotificationChannelGroup g = new NotificationChannelGroup("g", "G"); nm.createNotificationChannelGroup(g); NotificationChannel h = new NotificationChannel("c", "C", NotificationManager.IMPORTANCE_DEFAULT); h.setGroup("g"); h.setDescription("d"); h.enableVibration(true); nm.createNotificationChannel(h); NotificationChannel x = nm.getNotificationChannel("c"); return x.getId() + " " + x.getName() + " " + x.getImportance() + " " + x.getDescription() + " " + x.getGroup() + " vib=" + x.shouldVibrate() + " sound=" + (x.getSound() != null) + " badge=" + x.canShowBadge() + " n=" + nm.getNotificationChannels().size() + " g=" + nm.getNotificationChannelGroups().size() + " missing=" + nm.getNotificationChannel("zz"); } });
        L.t("enabled/importance/policy", new L.C() { public Object get() { return nm.areNotificationsEnabled() + " " + nm.getImportance() + " " + nm.isNotificationPolicyAccessGranted() + " " + nm.getCurrentInterruptionFilter() + " bubbles=" + nm.areBubblesAllowed(); } });
        L.t("notify+active", new L.C() { public Object get() { nm.cancelAll(); nm.notify("tg", 5, new Notification.Builder(c, "c").setSmallIcon(android.R.drawable.stat_notify_more).setContentTitle("t").setGroup("grp").build()); sleep(700); StatusBarNotification[] a = nm.getActiveNotifications(); String s = a.length + (a.length > 0 ? " id=" + a[0].getId() + " tag=" + a[0].getTag() + " pkg=" + a[0].getPackageName() + " group=" + a[0].isGroup() + " ch=" + a[0].getNotification().getChannelId() + " title=" + a[0].getNotification().extras.getCharSequence(Notification.EXTRA_TITLE) + " ongoing=" + a[0].isOngoing() : ""); nm.cancel("tg", 5); sleep(500); return s + " after=" + nm.getActiveNotifications().length; } });
        L.t("notify without channel", new L.C() { public Object get() { nm.notify(6, new Notification.Builder(c).setSmallIcon(android.R.drawable.stat_notify_more).setContentTitle("t").build()); sleep(500); int n = nm.getActiveNotifications().length; nm.cancelAll(); return n; } });
        L.t("notify without icon", new L.C() { public Object get() { nm.notify(7, new Notification.Builder(c, "c").setContentTitle("t").build()); sleep(300); nm.cancelAll(); return "ok"; } });
        L.t("delete channel", new L.C() { public Object get() { nm.createNotificationChannel(new NotificationChannel("d", "D", 2)); nm.deleteNotificationChannel("d"); nm.deleteNotificationChannelGroup("g"); return nm.getNotificationChannel("d") + " " + nm.getNotificationChannel("c"); } });
    }


    static void activity(final Main c) throws Throwable {
                L.res("main.appOrder", App.order);
        L.t("requestPermissions(granted+undeclared)", new L.C() { public Object get() throws Throwable { Ev.on = true; Ev.take(); L.onMain(new L.C() { public Object get() { c.requestPermissions(new String[] { "android.permission.INTERNET", "android.permission.READ_CONTACTS" }, 9); return null; } }); sleep(2500); return Ev.take(); } });
        L.t("shouldShowRationale", new L.C() { public Object get() { return c.shouldShowRequestPermissionRationale("android.permission.CAMERA"); } });
        L.t("startForResult", new L.C() { public Object get() throws Throwable { Ev.take(); start(c, new Intent(c, Child.class).putExtra("x", 1), 42); sleep(2500); return Ev.take(); } });
        L.t("child.info", new L.C() { public Object get() { return Child.info; } });
        L.t("child.recreate", new L.C() { public Object get() throws Throwable { final Child k = Child.last; L.onMain(new L.C() { public Object get() { k.recreate(); return null; } }); sleep(2000); return (Child.last != k) + " | " + Ev.take(); } });
        L.t("singleTop again", new L.C() { public Object get() throws Throwable { L.onMain(new L.C() { public Object get() { Child.last.startActivity(new Intent(Child.last, Child.class)); return null; } }); sleep(1500); return Ev.take(); } });
        L.t("child.finish(result)", new L.C() { public Object get() throws Throwable { L.onMain(new L.C() { public Object get() { Child.last.setResult(Activity.RESULT_OK, new Intent().putExtra("p", new P(7, "res"))); Child.last.finish(); return null; } }); sleep(2500); return Ev.take(); } });
        L.t("finishInOnCreate", new L.C() { public Object get() throws Throwable { start(c, new Intent(c, Child.class).putExtra("finishNow", true), 43); sleep(2000); return Ev.take(); } });
        L.t("forResult+NEW_TASK", new L.C() { public Object get() throws Throwable { start(c, new Intent(c, Child.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), 44); sleep(2000); String s = Ev.take(); L.onMain(new L.C() { public Object get() { if (Child.last != null) Child.last.finish(); return null; } }); sleep(1500); Ev.take(); return s; } });
        L.m("startActivity(unknown)", new L.C() { public Object get() { c.startActivity(new Intent("jbr.ctxdiff.NONE")); return "ok"; } });
        L.m("startActivity(unknown class)", new L.C() { public Object get() { c.startActivity(new Intent().setClassName(c, "x.Nope")); return "ok"; } });
        L.m("startActivityForResult(unknown)", new L.C() { public Object get() { c.startActivityForResult(new Intent("jbr.ctxdiff.NONE"), 1); return "ok"; } });
        L.t("appContext.startActivity(no NEW_TASK)", new L.C() { public Object get() { c.getApplicationContext().startActivity(new Intent(c, Child.class)); sleep(1500); return "started"; } });
        L.t("cleanup", new L.C() { public Object get() throws Throwable { L.onMain(new L.C() { public Object get() { if (Child.last != null) Child.last.finish(); return null; } }); sleep(1000); Ev.take(); return "ok"; } });
        L.t("main.recreate", new L.C() { public Object get() throws Throwable { Ev.on = true; final Main old = Main.self; L.onMain(new L.C() { public Object get() { old.recreate(); return null; } }); sleep(2500); String s = Ev.take(); return (Main.self != old) + " | " + s; } });
        Ev.on = false;
        final Main m = Main.self;
        L.m("activity.basics", new L.C() { public Object get() { return m.isFinishing() + " " + m.isDestroyed() + " " + m.isChangingConfigurations() + " " + m.isTaskRoot() + " " + m.getLocalClassName() + " " + m.getTitle() + " " + (m.getWindow().getDecorView() != null) + " " + m.getReferrer() + " pip=" + m.isInPictureInPictureMode() + " mw=" + m.isInMultiWindowMode() + " voice=" + m.isVoiceInteraction() + " lastNonConfig=" + m.getLastNonConfigurationInstance(); } });
        L.m("setTaskDescription/pipParams", new L.C() { public Object get() { m.setTaskDescription(new ActivityManager.TaskDescription("x")); m.setShowWhenLocked(false); m.setTurnScreenOn(false); m.reportFullyDrawn(); m.setInheritShowWhenLocked(false); return "ok"; } });
        L.m("enterPictureInPicture(unsupported)", new L.C() { public Object get() { return m.enterPictureInPictureMode(new PictureInPictureParams.Builder().build()); } });
        L.m("window.colors", new L.C() { public Object get() { android.view.Window w = m.getWindow(); w.setStatusBarColor(0xff123456); w.setNavigationBarColor(0xff654321); return Integer.toHexString(w.getStatusBarColor()) + " " + Integer.toHexString(w.getNavigationBarColor()) + " contrast=" + w.isStatusBarContrastEnforced(); } });
        L.m("actionBar", new L.C() { public Object get() { ActionBar a = m.getActionBar(); return a == null ? "null" : a.getTitle() + " " + (a.getThemedContext() != null) + " h>0=" + (a.getHeight() >= 0); } });
    }

    private static void start(final Main c, final Intent i, final int req) throws Throwable {
        L.onMain(new L.C() { public Object get() { Main.self.startActivityForResult(i, req); return null; } });
    }
}
