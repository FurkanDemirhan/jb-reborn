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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

/**
 * JobScheduler for a platform that has none (jbr [compat API 21], hand-written).
 * shortcut: jobs are timed with AlarmManager and run by starting the JobService in the app's own process; constraints
 * (network, charging, idle, battery) are recorded but not enforced, and the pending-job table is process-local (a job
 * whose process died still fires, with empty parameters).  Upgrade path: a system-side scheduler in system_server.
 * @hide
 */
public final class JbrJobScheduler extends JobScheduler {
    static final String EXTRA_JOB_ID = "jbr_job_id";
    private static final HashMap<Integer, JobInfo> sPending = new HashMap<Integer, JobInfo>();
    private static final HashMap<Integer, Integer> sFailures = new HashMap<Integer, Integer>();

    private final Context mContext;

    public JbrJobScheduler(Context context) {
        Context app = context.getApplicationContext();
        mContext = app != null ? app : context;
    }

    @Override
    public int schedule(JobInfo job) {
        synchronized (sPending) {
            sPending.put(job.getId(), job);
            sFailures.remove(job.getId());
        }
        arm(job, firstDelay(job));
        return RESULT_SUCCESS;
    }

    @Override
    public int enqueue(JobInfo job, JobWorkItem work) {
        return schedule(job);
    }

    @Override
    public void cancel(int jobId) {
        JobInfo job;
        synchronized (sPending) {
            job = sPending.remove(jobId);
            sFailures.remove(jobId);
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

    static JobParameters paramsFor(int jobId) {
        JobInfo job;
        synchronized (sPending) {
            job = sPending.get(jobId);
        }
        return new JobParameters(jobId, job != null ? job.getExtras() : null, job != null ? job.getTransientExtras() : null, false);
    }

    static void jobFinished(Context context, int jobId, boolean wantsReschedule) {
        JobInfo job;
        long delay = -1;
        synchronized (sPending) {
            job = sPending.get(jobId);
            if (job == null) return;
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
            }
        }
        if (delay >= 0) new JbrJobScheduler(context).arm(job, delay);
    }

    // ---- internals

    private static long firstDelay(JobInfo job) {
        return job.isPeriodic() ? job.getIntervalMillis() : Math.max(0L, job.getMinLatencyMillis());
    }

    private AlarmManager alarm() {
        return (AlarmManager) mContext.getSystemService(Context.ALARM_SERVICE);
    }

    private PendingIntent pendingIntent(JobInfo job) {
        Intent i = new Intent().setComponent(job.getService()).putExtra(EXTRA_JOB_ID, job.getId());
        return PendingIntent.getService(mContext, job.getId(), i, PendingIntent.FLAG_UPDATE_CURRENT);
    }

    private void arm(JobInfo job, long delayMillis) {
        alarm().set(AlarmManager.RTC, System.currentTimeMillis() + delayMillis, pendingIntent(job));
    }
}
