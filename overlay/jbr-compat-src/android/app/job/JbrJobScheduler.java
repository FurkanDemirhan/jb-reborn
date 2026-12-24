/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.app.job;

import android.app.AlarmManager;
import android.app.PendingIntent;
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
import android.os.PowerManager;
import android.os.SystemClock;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * JobScheduler for a platform that has none (jbr [compat API 21], hand-written).
 * shortcut: jobs are timed with AlarmManager and run by starting the JobService in the app's own process; constraints
 * (network, charging, idle, battery, storage) are checked when the alarm fires and retried every few minutes, content
 * triggers are observers in this process, and the pending-job table is process-local (a job whose process died still
 * fires, with empty parameters).  Upgrade path: a system-side scheduler in system_server.
 * @hide
 */
public final class JbrJobScheduler extends JobScheduler {
    static final String EXTRA_JOB_ID = "jbr_job_id";
    static final String ACTION_JOB = "jbr.intent.action.RUN_JOB";
    // jbr [compat API 26]: work items by job id, waiting and handed out. shortcut: lost if the process dies
    private static final HashMap<Integer, ArrayList<JobWorkItem>> sWork = new HashMap<Integer, ArrayList<JobWorkItem>>();
    private static final HashMap<Integer, ArrayList<JobWorkItem>> sExecuting = new HashMap<Integer, ArrayList<JobWorkItem>>();
    private static int sNextWorkId = 1;
    private static final HashMap<Integer, JobInfo> sPending = new HashMap<Integer, JobInfo>();
    private static final HashMap<Integer, Integer> sFailures = new HashMap<Integer, Integer>();
    private static final HashMap<Integer, Long> sDeadlines = new HashMap<Integer, Long>();
    private static final HashMap<Integer, Trigger> sTriggers = new HashMap<Integer, Trigger>();
    private static final long CONSTRAINT_RETRY_MILLIS = 5 * 60 * 1000;
    static final long MAX_RUN_MILLIS = 10 * 60 * 1000;   // jbr [compat API 21]: Android's limit for one run

    private final Context mContext;

    public JbrJobScheduler(Context context) {
        Context app = context.getApplicationContext();
        mContext = app != null ? app : context;
    }

    @Override
    public int schedule(JobInfo job) {
        synchronized (sPending) {
            sWork.remove(job.getId());   // a plain schedule() replaces the job and its queued work
            sExecuting.remove(job.getId());
        }
        return submit(job);
    }

    private int submit(JobInfo job) {
        synchronized (sPending) {
            sPending.put(job.getId(), job);
            sFailures.remove(job.getId());
            dropTrigger(job.getId());
            if (job.getMaxExecutionDelayMillis() > 0) {
                sDeadlines.put(job.getId(), SystemClock.elapsedRealtime() + job.getMaxExecutionDelayMillis());
            } else {
                sDeadlines.remove(job.getId());
            }
        }
        if (job.getTriggerContentUris() != null) {
            watch(job);   // runs when the content changes, not now
        } else {
            arm(job, firstDelay(job));
        }
        return RESULT_SUCCESS;
    }

    @Override
    public int enqueue(JobInfo job, JobWorkItem work) {
        if (work == null) throw new NullPointerException("work is null");
        synchronized (sPending) {
            ArrayList<JobWorkItem> queue = sWork.get(job.getId());
            if (queue == null) {
                queue = new ArrayList<JobWorkItem>();
                sWork.put(job.getId(), queue);
            }
            work.setWorkId(sNextWorkId++);
            queue.add(work);
        }
        return submit(job);
    }

    @Override
    public void cancel(int jobId) {
        JobInfo job;
        synchronized (sPending) {
            job = sPending.remove(jobId);
            sFailures.remove(jobId);
            sDeadlines.remove(jobId);
            sWork.remove(jobId);
            sExecuting.remove(jobId);
            dropTrigger(jobId);
        }
        if (job != null) alarm().cancel(pendingIntent(job));
    }

    @Override
    public void cancelAll() {
        List<JobInfo> all;
        synchronized (sPending) {
            all = new ArrayList<JobInfo>(sPending.values());
            sPending.clear();
            sFailures.clear();
            sDeadlines.clear();
            sWork.clear();
            sExecuting.clear();
            for (JobInfo job : all) dropTrigger(job.getId());
        }
        for (JobInfo job : all) alarm().cancel(pendingIntent(job));
    }

    @Override
    public List<JobInfo> getAllPendingJobs() {
        synchronized (sPending) {
            return new ArrayList<JobInfo>(sPending.values());
        }
    }

    @Override
    public JobInfo getPendingJob(int jobId) {
        synchronized (sPending) {
            return sPending.get(jobId);
        }
    }

    // ---- used by JobService

    static boolean hasWork(int jobId) {
        synchronized (sPending) {
            return sWork.containsKey(jobId) || sExecuting.containsKey(jobId);
        }
    }

    /** Next work item; when nothing is queued or handed out, runs {@code finisher} (Android ends the job then). */
    static JobWorkItem dequeue(int jobId, Runnable finisher) {
        synchronized (sPending) {
            ArrayList<JobWorkItem> queue = sWork.get(jobId);
            ArrayList<JobWorkItem> out = sExecuting.get(jobId);
            if (queue != null && !queue.isEmpty()) {
                if (out == null) {
                    out = new ArrayList<JobWorkItem>();
                    sExecuting.put(jobId, out);
                }
                JobWorkItem work = queue.remove(0);
                work.bumpDeliveryCount();
                out.add(work);
                return work;
            }
            // under the lock, so a concurrent enqueue() submits a new run
            if ((out == null || out.isEmpty()) && finisher != null) finisher.run();
            return null;
        }
    }

    static void complete(int jobId, JobWorkItem work) {
        synchronized (sPending) {
            ArrayList<JobWorkItem> out = sExecuting.get(jobId);
            if (out != null) out.remove(work);
        }
    }

    static JobParameters paramsFor(Context context, int jobId) {
        JobInfo job;
        boolean expired;
        synchronized (sPending) {
            // jbr [compat API 26]: a new run; redeliver what a destroyed service never completed
            ArrayList<JobWorkItem> stale = sExecuting.remove(jobId);
            if (stale != null) {
                ArrayList<JobWorkItem> queue = sWork.get(jobId);
                if (queue != null) stale.addAll(queue);
                if (!stale.isEmpty()) sWork.put(jobId, stale);
            }
            job = sPending.get(jobId);
            Long deadline = sDeadlines.get(jobId);
            expired = deadline != null && SystemClock.elapsedRealtime() >= deadline;
        }
        JobParameters params = new JobParameters(jobId, job != null ? job.getExtras() : null, job != null ? job.getTransientExtras() : null, expired);
        if (job != null) params.setClip(job.getClipData(), job.getClipGrantFlags());
        if (job != null && job.getNetworkType() != JobInfo.NETWORK_TYPE_NONE) {   // jbr [compat API 28]
            try {
                params.setNetwork(((ConnectivityManager) context.getSystemService(Context.CONNECTIVITY_SERVICE))
                        .getActiveNetwork());
            } catch (SecurityException e) {
                // no ACCESS_NETWORK_STATE
            }
        }
        synchronized (sPending) {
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

    static void jobFinished(Context context, int jobId, boolean wantsReschedule) {
        JobInfo job;
        long delay = -1;
        synchronized (sPending) {
            job = sPending.get(jobId);
            if (job == null) return;
            ArrayList<JobWorkItem> out = sExecuting.remove(jobId);
            if (!wantsReschedule) {
                sWork.remove(jobId);
            } else if (out != null) {   // redeliver what was not completed, first
                ArrayList<JobWorkItem> queue = sWork.get(jobId);
                if (queue != null) out.addAll(queue);
                sWork.put(jobId, out);
            }
            if (wantsReschedule) {
                Integer n = sFailures.get(jobId);
                int fails = (n == null ? 0 : n) + 1;
                sFailures.put(jobId, fails);
                long base = job.getInitialBackoffMillis();
                delay = job.getBackoffPolicy() == JobInfo.BACKOFF_POLICY_LINEAR ? base * fails : base << Math.min(fails - 1, 20);
                if (delay > JobInfo.MAX_BACKOFF_DELAY_MILLIS) delay = JobInfo.MAX_BACKOFF_DELAY_MILLIS;
            } else if (job.isPeriodic()) {
                sFailures.remove(jobId);
                delay = job.getIntervalMillis();
            } else {
                sPending.remove(jobId);
                sFailures.remove(jobId);
                sDeadlines.remove(jobId);
                new JbrJobScheduler(context).dropTrigger(jobId);
            }
        }
        if (delay >= 0) new JbrJobScheduler(context).arm(job, delay);
    }

    /** True to run now; otherwise the job has been put back for a later try. */
    static boolean readyOrRetry(Context context, int jobId) {
        JobInfo job;
        Long deadline;
        synchronized (sPending) {
            job = sPending.get(jobId);
            deadline = sDeadlines.get(jobId);
        }
        if (job == null || (deadline != null && SystemClock.elapsedRealtime() >= deadline)
                || constraintsMet(context, job)) {
            return true;
        }
        long delay = CONSTRAINT_RETRY_MILLIS;
        if (deadline != null) delay = Math.min(delay, deadline - SystemClock.elapsedRealtime());
        new JbrJobScheduler(context).arm(job, Math.max(0L, delay));
        return false;
    }

    // ---- internals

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
        synchronized (sPending) {
            sTriggers.put(job.getId(), trigger);
        }
        for (JobInfo.TriggerContentUri uri : job.getTriggerContentUris()) {
            mContext.getContentResolver().registerContentObserver(uri.getUri(),
                    (uri.getFlags() & JobInfo.TriggerContentUri.FLAG_NOTIFY_FOR_DESCENDANTS) != 0,
                    trigger.observer(uri.getUri()));
        }
    }

    /** Caller holds sPending. */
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
                    synchronized (sPending) {
                        mChanged.add(changed != null ? changed : uri);
                    }
                    arm(mJob, Math.max(1000L, mJob.getTriggerContentUpdateDelay()));
                }
            };
            mObservers.add(observer);
            return observer;
        }
    }

    private static long firstDelay(JobInfo job) {
        return job.isPeriodic() ? job.getIntervalMillis() : Math.max(0L, job.getMinLatencyMillis());
    }

    private AlarmManager alarm() {
        return (AlarmManager) mContext.getSystemService(Context.ALARM_SERVICE);
    }

    private PendingIntent pendingIntent(JobInfo job) {
        Intent i = new Intent(ACTION_JOB).setComponent(job.getService()).putExtra(EXTRA_JOB_ID, job.getId());
        return PendingIntent.getService(mContext, job.getId(), i, PendingIntent.FLAG_UPDATE_CURRENT);
    }

    private void arm(JobInfo job, long delayMillis) {
        alarm().set(AlarmManager.RTC, System.currentTimeMillis() + delayMillis, pendingIntent(job));
    }
}
