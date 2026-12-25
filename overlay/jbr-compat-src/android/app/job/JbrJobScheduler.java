/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.app.job;

import android.app.AlarmManager;
import android.app.IAlarmManager;
import android.app.PendingIntent;
import android.app.usage.UsageStatsManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Handler;
import android.os.Looper;
import android.os.Parcel;
import android.os.PowerManager;
import android.os.Process;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.os.SystemClock;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;

/**
 * JobScheduler for a platform that has none (jbr [compat API 21], hand-written).
 * jbr [AC214]: the job table lives in a file in the app's data directory, so it survives the process (and, for persisted
 * jobs, a reboot: AlarmManagerService starts the job service once after boot and the alarms are set again).
 * shortcut: jobs are timed with AlarmManager and run by starting the JobService in the app's own process; constraints are
 * checked when the alarm fires and retried every few minutes; content triggers are observers in this process, so changes
 * made while the app is dead are missed.  Upgrade path: a system-side scheduler in system_server.
 * @hide
 */
public final class JbrJobScheduler extends JobScheduler {
    static final String EXTRA_JOB_ID = "jbr_job_id";
    static final String ACTION_JOB = "jbr.intent.action.RUN_JOB";
    /** Set by the activity manager on a job start of a background restricted app that is not in the foreground. */
    static final String EXTRA_RESTRICTED = "jbr_restricted";
    private static final String TAG = "JbrJobScheduler";
    private static final String FILE = "jbr-jobs";
    private static final int FILE_VERSION = 1;
    private static final long CONSTRAINT_RETRY_MILLIS = 5 * 60 * 1000;
    static final long MAX_RUN_MILLIS = 10 * 60 * 1000;   // jbr [compat API 21]: Android's limit for one run
    private static final int MAX_JOBS = 100;   // Android 10 MAX_JOBS_PER_APP
    private static final long MIN_BACKOFF_MILLIS = 10 * 1000;
    private static final long EARLY_SLACK_MILLIS = 5 * 1000;
    private static final long BATCH_MILLIS = 10 * 60 * 1000;

    private static final class Entry {
        JobInfo job;
        long due;           // wall clock; Long.MAX_VALUE: waits for a content change
        long deadline;      // wall clock, 0 for none
        long periodStart;
        int failures;
        int serial;         // changes when the job is scheduled anew: an older run may no longer touch it
        ArrayList<JobWorkItem> work = new ArrayList<JobWorkItem>();        // jbr [compat API 26]
        ArrayList<JobWorkItem> executing = new ArrayList<JobWorkItem>();
    }

    private static final Object LOCK = new Object();
    // all guarded by LOCK
    private static LinkedHashMap<Integer, Entry> sJobs = new LinkedHashMap<Integer, Entry>();
    private static int sNextSerial = 1;
    private static int sNextWorkId = 1;
    private static long sLastRun;
    private static boolean sSynced;
    private static boolean sUnsaved;   // the last write failed: memory is newer than the file
    private static final HashMap<Integer, Trigger> sTriggers = new HashMap<Integer, Trigger>();
    private static final HashMap<Integer, Runnable> sStoppers = new HashMap<Integer, Runnable>();

    private final Context mContext;

    public JbrJobScheduler(Context context) {
        Context app = context.getApplicationContext();
        mContext = app != null ? app : context;
    }

    @Override
    public int schedule(JobInfo job) {
        Runnable stopper;
        synchronized (LOCK) {
            load();
            if (!sJobs.containsKey(job.getId()) && sJobs.size() >= MAX_JOBS) return RESULT_FAILURE;
            stopper = sStoppers.remove(job.getId());
            submit(job, null);
        }
        if (stopper != null) post(stopper);   // Android stops a running job that is replaced
        return RESULT_SUCCESS;
    }

    @Override
    public int enqueue(JobInfo job, JobWorkItem work) {
        if (work == null) throw new NullPointerException("work is null");
        synchronized (LOCK) {
            load();
            Entry e = sJobs.get(job.getId());
            if (e == null && sJobs.size() >= MAX_JOBS) return RESULT_FAILURE;
            work.setWorkId(sNextWorkId++);
            if (e != null && (sStoppers.containsKey(job.getId()) || !(e.work.isEmpty() && e.executing.isEmpty()))) {
                // more work for the same job: a running one takes it through dequeueWork()
                e.job = job;
                e.work.add(work);
                e.due = System.currentTimeMillis() + Math.max(0L, job.getMinLatencyMillis());
                save();
                arm(e);
            } else {
                submit(job, work);
            }
        }
        return RESULT_SUCCESS;
    }

    /** Caller holds LOCK and has loaded. */
    private void submit(JobInfo job, JobWorkItem work) {
        final long now = System.currentTimeMillis();
        final Entry old = sJobs.get(job.getId());
        final Entry e = new Entry();
        e.job = job;
        e.serial = sNextSerial++;
        e.periodStart = now;
        if (work != null) e.work.add(work);
        dropTrigger(job.getId());
        if (job.getTriggerContentUris() != null) {
            e.due = Long.MAX_VALUE;   // runs when the content changes, not now
        } else if (job.isPeriodic()) {
            e.due = now + job.getIntervalMillis() - flex(job.getIntervalMillis(), job.getFlexMillis());
        } else {
            e.due = now + Math.max(0L, job.getMinLatencyMillis());
            if (job.getMaxExecutionDelayMillis() > 0) e.deadline = now + job.getMaxExecutionDelayMillis();
        }
        sJobs.put(job.getId(), e);
        save();
        if (job.getTriggerContentUris() != null) {
            alarm().cancel(pendingIntent(e));
            watch(job);
        } else {
            arm(e);
        }
        if (job.isPersisted() || (old != null && old.job.isPersisted())) keepBoot(job.getService());
    }

    @Override
    public void cancel(int jobId) {
        Runnable stopper;
        synchronized (LOCK) {
            load();
            Entry e = sJobs.remove(jobId);
            stopper = sStoppers.remove(jobId);
            if (e != null) {
                save();
                forget(e);
            }
        }
        if (stopper != null) post(stopper);
    }

    @Override
    public void cancelAll() {
        final ArrayList<Runnable> stoppers;
        synchronized (LOCK) {
            load();
            final ArrayList<Entry> all = new ArrayList<Entry>(sJobs.values());
            sJobs.clear();
            stoppers = new ArrayList<Runnable>(sStoppers.values());
            sStoppers.clear();
            save();
            for (Entry e : all) forget(e);
        }
        for (Runnable stopper : stoppers) post(stopper);
    }

    @Override
    public List<JobInfo> getAllPendingJobs() {
        synchronized (LOCK) {
            load();
            ArrayList<JobInfo> jobs = new ArrayList<JobInfo>(sJobs.size());
            for (Entry e : sJobs.values()) jobs.add(e.job);
            return jobs;
        }
    }

    @Override
    public JobInfo getPendingJob(int jobId) {
        synchronized (LOCK) {
            load();
            Entry e = sJobs.get(jobId);
            return e == null ? null : e.job;
        }
    }

    // ---- used by JobService and JobServiceEngine

    static boolean hasWork(int jobId) {
        synchronized (LOCK) {
            Entry e = sJobs.get(jobId);
            return e != null && !(e.work.isEmpty() && e.executing.isEmpty());
        }
    }

    /** Next work item; when nothing is queued or handed out, runs {@code finisher} (Android ends the job then). */
    static JobWorkItem dequeue(Context context, int jobId, Runnable finisher) {
        synchronized (LOCK) {
            new JbrJobScheduler(context).load();
            Entry e = sJobs.get(jobId);
            if (e != null && !e.work.isEmpty()) {
                JobWorkItem work = e.work.remove(0);
                work.bumpDeliveryCount();
                e.executing.add(work);
                new JbrJobScheduler(context).save();
                return work;
            }
            // under the lock, so a concurrent enqueue() submits a new run
            if ((e == null || e.executing.isEmpty()) && finisher != null) finisher.run();
            return null;
        }
    }

    static void complete(Context context, int jobId, JobWorkItem work) {
        synchronized (LOCK) {
            new JbrJobScheduler(context).load();
            Entry e = sJobs.get(jobId);
            if (e == null) return;
            for (int i = e.executing.size() - 1; i >= 0; i--) {
                if (e.executing.get(i).getWorkId() == work.getWorkId()) e.executing.remove(i);
            }
            new JbrJobScheduler(context).save();
        }
    }

    /** The job's service is running it already: look again later, unless the run finishes first. */
    static void stillRunning(Context context, int jobId) {
        synchronized (LOCK) {
            JbrJobScheduler s = new JbrJobScheduler(context);
            s.load();
            Entry e = sJobs.get(jobId);
            if (e != null && e.due <= System.currentTimeMillis()) {
                e.due = System.currentTimeMillis() + 60 * 1000;
                s.save();
                s.arm(e);
            }
        }
    }

    /** The parameters of a run starting now, or null: no such job, not due, or put back for a later try. */
    static JobParameters start(Context context, int jobId, boolean restricted) {
        final JbrJobScheduler s = new JbrJobScheduler(context);
        final JobInfo job;
        final int serial;
        final boolean expired;
        synchronized (LOCK) {
            s.load();
            final Entry e = sJobs.get(jobId);
            if (e == null) return null;
            job = e.job;
            serial = e.serial;
            final long now = System.currentTimeMillis();
            if (e.due > now + EARLY_SLACK_MILLIS) {
                if (e.due != Long.MAX_VALUE) s.arm(e);
                return null;
            }
            expired = e.deadline != 0 && now >= e.deadline;
            long wait = restricted ? 12 * CONSTRAINT_RETRY_MILLIS : s.bucketDelay(now);   // restricted: hourly
            if (wait == 0 && !expired && !constraintsMet(context, job)) {
                wait = CONSTRAINT_RETRY_MILLIS;
                if (e.deadline != 0) wait = Math.min(wait, e.deadline - now);
            }
            if (wait > 0) {
                e.due = now + wait;
                s.save();
                s.arm(e);
                return null;
            }
            // counted now and the alarm set beyond the time limit: a run that dies with its process comes back, later each time
            e.failures++;
            e.due = now + MAX_RUN_MILLIS + Math.max(60 * 1000, backoff(job.getInitialBackoffMillis(),
                    job.getBackoffPolicy(), e.failures));
            if (!e.executing.isEmpty()) {   // redeliver what a destroyed service never completed, first
                e.executing.addAll(e.work);
                e.work = e.executing;
                e.executing = new ArrayList<JobWorkItem>();
            }
            if (now - sLastRun >= BATCH_MILLIS) sLastRun = now;
            s.save();
            s.arm(e);
        }
        final JobParameters params = new JobParameters(jobId, job.getExtras(), job.getTransientExtras(), expired);
        params.setRun(context, serial);
        params.setClip(job.getClipData(), job.getClipGrantFlags());
        if (job.getNetworkType() != JobInfo.NETWORK_TYPE_NONE) {   // jbr [compat API 28]
            try {
                params.setNetwork(((ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE))
                        .getActiveNetwork());
            } catch (SecurityException e) {
                // no ACCESS_NETWORK_STATE
            }
        }
        synchronized (LOCK) {
            Trigger trigger = sTriggers.get(jobId);
            if (trigger != null && !trigger.mChanged.isEmpty()) {
                Uri[] uris = trigger.mChanged.toArray(new Uri[trigger.mChanged.size()]);
                String[] authorities = new String[uris.length];
                for (int i = 0; i < uris.length; i++) authorities[i] = uris[i].getAuthority();
                params.setTriggered(uris, authorities);
                trigger.mChanged.clear();
            }
        }
        return params;
    }

    /** Still the scheduled job this run belongs to (not cancelled, not replaced). */
    static boolean isPending(JobParameters params) {
        synchronized (LOCK) {
            Entry e = sJobs.get(params.getJobId());
            return e != null && e.serial == params.getSerial();
        }
    }

    static void running(int jobId, Runnable stopper) {
        synchronized (LOCK) {
            sStoppers.put(jobId, stopper);
        }
    }

    static void stopped(int jobId) {
        synchronized (LOCK) {
            sStoppers.remove(jobId);
        }
    }

    /** serial 0: whatever is there now. */
    static void jobFinished(Context context, int jobId, int serial, boolean wantsReschedule) {
        final JbrJobScheduler s = new JbrJobScheduler(context);
        synchronized (LOCK) {
            s.load();
            final Entry e = sJobs.get(jobId);
            if (e == null || (serial != 0 && e.serial != serial)) return;   // cancelled or scheduled anew meanwhile
            final long now = System.currentTimeMillis();
            final JobInfo job = e.job;
            if (wantsReschedule) {
                e.executing.addAll(e.work);   // redeliver what was not completed, first
                e.work = e.executing;
                e.due = now + backoff(job.getInitialBackoffMillis(), job.getBackoffPolicy(), e.failures);
            } else {
                e.work.clear();
                if (job.isPeriodic()) {
                    final long[] next = nextPeriod(e.periodStart, job.getIntervalMillis(), job.getFlexMillis(), now);
                    e.periodStart = next[0];
                    e.due = next[1];
                    e.failures = 0;
                } else {
                    sJobs.remove(jobId);
                    s.save();
                    s.forget(e);
                    return;
                }
            }
            e.executing = new ArrayList<JobWorkItem>();
            s.save();
            s.arm(e);
        }
    }

    // ---- pure rules (tests/selftest)

    /** Delay after the n-th failed run (n from 1), as Android 10. */
    public static long backoff(long initialMillis, int policy, int failures) {
        final long base = Math.max(initialMillis, MIN_BACKOFF_MILLIS);
        final int n = Math.max(failures, 1);
        final long delay = policy == JobInfo.BACKOFF_POLICY_LINEAR ? base * n : base << Math.min(n - 1, 20);
        return delay <= 0 || delay > JobInfo.MAX_BACKOFF_DELAY_MILLIS ? JobInfo.MAX_BACKOFF_DELAY_MILLIS : delay;
    }

    private static long flex(long interval, long flex) {
        return Math.min(interval, Math.max(flex, Math.max(JobInfo.MIN_FLEX_MILLIS, interval / 20)));
    }

    /** {start of the next period, when the job becomes due in it}. */
    public static long[] nextPeriod(long start, long interval, long flexMillis, long now) {
        long next = start + interval;
        if (next + interval <= now || next > now + interval) next = now;   // long asleep, or the clock was set
        return new long[] { next, next + interval - flex(interval, flexMillis) };
    }

    /** jbr [AC214]: how long the app's standby bucket holds jobs back; 0 = run now. */
    private long bucketDelay(long now) {
        try {
            final UsageStatsManager stats = (UsageStatsManager) mContext.getSystemService("usagestats");
            final long window = stats == null ? 0 : bucketWindow(stats.getAppStandbyBucket());
            final long left = sLastRun + window - now;
            if (window > 0 && left > 0 && left <= window && now - sLastRun >= BATCH_MILLIS && !plugged(mContext)) {
                return left;
            }
        } catch (RuntimeException e) {
            Log.w(TAG, "cannot read the standby bucket", e);
        }
        return 0;
    }

    /** Jobs of an app in this bucket run in one batch per window (Android 9's documented deferrals). */
    public static long bucketWindow(int bucket) {
        if (bucket >= UsageStatsManager.STANDBY_BUCKET_RARE) return 24 * 60 * 60 * 1000L;
        if (bucket >= UsageStatsManager.STANDBY_BUCKET_FREQUENT) return 8 * 60 * 60 * 1000L;
        if (bucket >= UsageStatsManager.STANDBY_BUCKET_WORKING_SET) return 2 * 60 * 60 * 1000L;
        return 0;
    }

    // ---- internals

    private static boolean plugged(Context context) {
        Intent battery = context.getApplicationContext()
                .registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        return battery != null && battery.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
    }

    private static boolean constraintsMet(Context context, JobInfo job) {
        int type = job.getNetworkType();
        if (type != JobInfo.NETWORK_TYPE_NONE) {
            try {
                ConnectivityManager cm =
                        (ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE);
                NetworkInfo net = cm.getActiveNetworkInfo();
                if (net == null || !net.isConnected()) return false;
                if (type == JobInfo.NETWORK_TYPE_UNMETERED && cm.isActiveNetworkMetered()) return false;
                if (type == JobInfo.NETWORK_TYPE_NOT_ROAMING && net.isRoaming()) return false;
                if (type == JobInfo.NETWORK_TYPE_CELLULAR
                        && net.getType() != ConnectivityManager.TYPE_MOBILE) return false;
            } catch (SecurityException e) {
                // no ACCESS_NETWORK_STATE: cannot tell, so do not hold the job back
            }
        }
        if (job.isRequireCharging() || job.isRequireBatteryNotLow()) {
            Intent battery = context.getApplicationContext()
                    .registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
            if (battery != null) {
                boolean plugged = battery.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0;
                int level = battery.getIntExtra(BatteryManager.EXTRA_LEVEL, 100);
                int scale = battery.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                if (job.isRequireCharging() && !plugged) return false;
                if (job.isRequireBatteryNotLow() && !plugged && level * 100 <= scale * 15) return false;
            }
        }
        if (job.isRequireDeviceIdle()
                && ((PowerManager) context.getSystemService(Context.POWER_SERVICE)).isScreenOn()) {
            return false;
        }
        if (job.isRequireStorageNotLow()) {
            java.io.File data = context.getFilesDir();
            if (data != null && data.getUsableSpace()
                    < Math.min(data.getTotalSpace() / 20, 500L * 1024 * 1024)) return false;
        }
        return true;
    }

    private void watch(final JobInfo job) {
        Trigger trigger = new Trigger(job);
        sTriggers.put(job.getId(), trigger);
        for (JobInfo.TriggerContentUri uri : job.getTriggerContentUris()) {
            try {
                mContext.getContentResolver().registerContentObserver(uri.getUri(),
                        (uri.getFlags() & JobInfo.TriggerContentUri.FLAG_NOTIFY_FOR_DESCENDANTS) != 0,
                        trigger.observer(uri.getUri()));
            } catch (SecurityException e) {
                Log.w(TAG, "cannot watch " + uri.getUri(), e);
            }
        }
    }

    /** Caller holds LOCK. */
    private void dropTrigger(int jobId) {
        Trigger trigger = sTriggers.remove(jobId);
        if (trigger == null) return;
        for (ContentObserver observer : trigger.mObservers) {
            mContext.getContentResolver().unregisterContentObserver(observer);
        }
    }

    private final class Trigger {
        final JobInfo mJob;
        final ArrayList<ContentObserver> mObservers = new ArrayList<ContentObserver>();
        final java.util.LinkedHashSet<Uri> mChanged = new java.util.LinkedHashSet<Uri>();

        Trigger(JobInfo job) {
            mJob = job;
        }

        ContentObserver observer(final Uri uri) {
            ContentObserver observer = new ContentObserver(new Handler(Looper.getMainLooper())) {
                @Override
                public void onChange(boolean selfChange, Uri changed) {
                    synchronized (LOCK) {
                        mChanged.add(changed != null ? changed : uri);
                        load();
                        final Entry e = sJobs.get(mJob.getId());
                        if (e == null) return;
                        e.due = System.currentTimeMillis() + Math.max(1000L, mJob.getTriggerContentUpdateDelay());
                        save();
                        arm(e);
                    }
                }
            };
            mObservers.add(observer);
            return observer;
        }
    }

    /** Alarm and observers of a removed entry. Caller holds LOCK. */
    private void forget(Entry e) {
        alarm().cancel(pendingIntent(e));
        dropTrigger(e.job.getId());
        if (e.job.isPersisted()) keepBoot(e.job.getService());
    }

    /** Tells the system whether to start this service once after the next boot. */
    private void keepBoot(ComponentName service) {
        boolean keep = false;
        for (Entry e : sJobs.values()) {
            if (e.job.isPersisted() && service.equals(e.job.getService())) keep = true;
        }
        try {
            IAlarmManager.Stub.asInterface(ServiceManager.getService(Context.ALARM_SERVICE))
                    .jbrKeepBootJob(service, keep);
        } catch (RemoteException e) {
            Log.w(TAG, "cannot keep the job for the next boot", e);
        } catch (SecurityException e) {
            Log.w(TAG, "persisted job without RECEIVE_BOOT_COMPLETED", e);
        }
    }

    private static void post(Runnable r) {
        new Handler(Looper.getMainLooper()).post(r);
    }

    private File file() {
        final String dir = mContext.getApplicationInfo() == null ? null : mContext.getApplicationInfo().dataDir;
        return dir == null ? null : new File(dir, FILE);
    }

    private static String bootId() {
        try {
            final FileInputStream in = new FileInputStream("/proc/sys/kernel/random/boot_id");
            try {
                final byte[] b = new byte[64];
                final int n = in.read(b);
                return n > 0 ? new String(b, 0, n).trim() : "";
            } finally {
                in.close();
            }
        } catch (IOException e) {
            return "";
        }
    }

    /**
     * Caller holds LOCK. Reads the table again (another process of the app may have changed it), keeping the job objects
     * of this process where unchanged, as transient extras and clips are not written. On the first use every alarm is set
     * again: force-stop, an update or a reboot removed them.
     */
    private void load() {
        final File file = file();
        if (file != null && !sUnsaved && file.exists()) {
            final Parcel p = Parcel.obtain();
            try {
                final byte[] data = new byte[(int) file.length()];
                final FileInputStream in = new FileInputStream(file);
                try {
                    int off = 0;
                    for (int n; off < data.length && (n = in.read(data, off, data.length - off)) > 0; ) off += n;
                } finally {
                    in.close();
                }
                p.unmarshall(data, 0, data.length);
                p.setDataPosition(0);
                if (p.readInt() == FILE_VERSION) {
                    final boolean sameBoot = p.readString().equals(bootId());
                    sNextSerial = Math.max(sNextSerial, p.readInt());
                    sNextWorkId = Math.max(sNextWorkId, p.readInt());
                    sLastRun = p.readLong();
                    final LinkedHashMap<Integer, Entry> jobs = new LinkedHashMap<Integer, Entry>();
                    for (int i = p.readInt(); i > 0; i--) {
                        final Entry e = new Entry();
                        e.job = JobInfo.CREATOR.createFromParcel(p);
                        e.due = p.readLong();
                        e.deadline = p.readLong();
                        e.periodStart = p.readLong();
                        e.failures = p.readInt();
                        e.serial = p.readInt();
                        p.readTypedList(e.work, JobWorkItem.CREATOR);
                        p.readTypedList(e.executing, JobWorkItem.CREATOR);
                        if (!sameBoot && !e.job.isPersisted()) continue;   // gone with the reboot, as Android
                        final Entry mine = sJobs.get(e.job.getId());
                        if (mine != null && mine.serial == e.serial) {
                            e.job = mine.job;
                            keepObjects(e.work, mine);
                            keepObjects(e.executing, mine);
                        }
                        jobs.put(e.job.getId(), e);
                    }
                    sJobs = jobs;
                }
            } catch (IOException e) {
                Log.w(TAG, "cannot read the jobs", e);
            } catch (RuntimeException e) {
                Log.w(TAG, "damaged job file", e);
            } finally {
                p.recycle();
            }
        }
        if (!sSynced) {
            sSynced = true;
            for (Entry e : sJobs.values()) {
                if (e.job.getTriggerContentUris() != null) watch(e.job);
                if (e.due != Long.MAX_VALUE) arm(e);
            }
        }
    }

    /** Work intents keep their class loader: the objects of this process replace the copies read back. */
    private static void keepObjects(ArrayList<JobWorkItem> read, Entry mine) {
        for (int i = 0; i < read.size(); i++) {
            for (JobWorkItem w : mine.work) {
                if (w.getWorkId() == read.get(i).getWorkId()) read.set(i, w);
            }
            for (JobWorkItem w : mine.executing) {
                if (w.getWorkId() == read.get(i).getWorkId()) read.set(i, w);
            }
        }
    }

    /** Caller holds LOCK. */
    private void save() {
        final File file = file();
        if (file == null) return;
        byte[] data;
        boolean complete = true;
        try {
            data = marshall(true);
        } catch (RuntimeException e) {   // a work intent with a binder or a file descriptor: keep the jobs at least
            data = marshall(false);
            complete = false;
        }
        final File tmp = new File(file.getPath() + "." + Process.myPid());
        try {
            final FileOutputStream out = new FileOutputStream(tmp);
            try {
                out.write(data);
            } finally {
                out.close();
            }
            sUnsaved = !tmp.renameTo(file) || !complete;   // then memory stays the truth
        } catch (IOException e) {
            Log.w(TAG, "cannot write the jobs", e);
            sUnsaved = true;
            tmp.delete();
        }
    }

    private static byte[] marshall(boolean withWork) {
        final Parcel p = Parcel.obtain();
        try {
            p.writeInt(FILE_VERSION);
            p.writeString(bootId());
            p.writeInt(sNextSerial);
            p.writeInt(sNextWorkId);
            p.writeLong(sLastRun);
            p.writeInt(sJobs.size());
            final ArrayList<JobWorkItem> none = new ArrayList<JobWorkItem>();
            for (Entry e : sJobs.values()) {
                e.job.writeToParcel(p, 0);
                p.writeLong(e.due);
                p.writeLong(e.deadline);
                p.writeLong(e.periodStart);
                p.writeInt(e.failures);
                p.writeInt(e.serial);
                p.writeTypedList(withWork ? e.work : none);
                p.writeTypedList(withWork ? e.executing : none);
            }
            return p.marshall();
        } finally {
            p.recycle();
        }
    }

    private AlarmManager alarm() {
        return (AlarmManager) mContext.getSystemService(Context.ALARM_SERVICE);
    }

    private PendingIntent pendingIntent(Entry e) {
        final int id = e.job.getId();
        Intent i = new Intent(ACTION_JOB).setComponent(e.job.getService()).putExtra(EXTRA_JOB_ID, id);
        return PendingIntent.getService(mContext, id, i, PendingIntent.FLAG_UPDATE_CURRENT);
    }

    private void arm(Entry e) {
        alarm().set(AlarmManager.RTC, Math.max(e.due, System.currentTimeMillis()), pendingIntent(e));
    }
}
