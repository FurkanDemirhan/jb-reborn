/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.app.job;

import android.app.Service;
import android.content.Intent;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;

import java.util.HashMap;
import java.util.HashSet;

/**
 * Entry point for the callback from the JobScheduler (jbr [compat API 21], hand-written): the platform's
 * {@link JbrJobScheduler} starts this service with an alarm and it runs the job on the main thread as on Android 5+.
 * @hide
 */
public abstract class JobService extends Service {
    public static final String PERMISSION_BIND = "android.permission.BIND_JOB_SERVICE";
    private static final String TAG = "JobService";

    private final HashSet<Integer> mRunning = new HashSet<Integer>();
    // jbr [compat API 21]: the pending time limit of each running job, guarded by mRunning
    private final HashMap<Integer, Runnable> mLimits = new HashMap<Integer, Runnable>();
    private Handler mJbrMain;

    public abstract boolean onStartJob(JobParameters params);

    public abstract boolean onStopJob(JobParameters params);

    public final void jobFinished(JobParameters params, boolean wantsReschedule) {
        JbrJobScheduler.jobFinished(this, params.getJobId(), wantsReschedule);
        finish(params.getJobId());
    }

    private void finish(int jobId) {
        boolean empty;
        synchronized (mRunning) {
            mRunning.remove(jobId);
            final Runnable limit = mLimits.remove(jobId);
            if (limit != null) mJbrMain.removeCallbacks(limit);
            empty = mRunning.isEmpty();
        }
        if (empty) stopSelf();
    }

    @Override
    public final IBinder onBind(Intent intent) {
        return null;   // the system-side JobScheduler binder does not exist on this platform
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (intent == null || !intent.hasExtra(JbrJobScheduler.EXTRA_JOB_ID)) {
            stopSelf(startId);
            return START_NOT_STICKY;
        }
        final int jobId = intent.getIntExtra(JbrJobScheduler.EXTRA_JOB_ID, -1);
        if (!JbrJobScheduler.readyOrRetry(this, jobId)) {
            finish(jobId);
            return START_NOT_STICKY;
        }
        // jbr [compat API 26]: a running job takes newly queued work through dequeueWork(), not a second start
        final boolean running;
        synchronized (mRunning) {
            running = mRunning.contains(jobId);
        }
        if (running && JbrJobScheduler.hasWork(jobId)) return START_NOT_STICKY;
        final JobParameters params = JbrJobScheduler.paramsFor(this, jobId);
        params.setFinisher(new Runnable() {
            public void run() {
                jobFinished(params, false);
            }
        });
        synchronized (mRunning) {
            mRunning.add(jobId);
        }
        boolean stillRunning;
        try {
            stillRunning = onStartJob(params);
        } catch (RuntimeException e) {
            Log.e(TAG, "onStartJob failed for job " + jobId, e);
            stillRunning = false;
        }
        if (!stillRunning) {
            JbrJobScheduler.jobFinished(this, jobId, false);
            finish(jobId);
        } else {
            limit(jobId, params);
        }
        return START_NOT_STICKY;
    }

    /** jbr [compat API 21]: a job that never calls jobFinished() is stopped after 10 minutes, as on Android. */
    private void limit(final int jobId, final JobParameters params) {
        synchronized (mRunning) {
            if (!mRunning.contains(jobId)) return;   // already finished inside onStartJob()
            if (mJbrMain == null) mJbrMain = new Handler(Looper.getMainLooper());
            final Runnable stop = new Runnable() {
                public void run() {
                    synchronized (mRunning) {
                        if (mLimits.get(jobId) != this) return;
                    }
                    boolean again = false;
                    try {
                        again = onStopJob(params);
                    } catch (RuntimeException e) {
                        Log.e(TAG, "onStopJob failed for job " + jobId, e);
                    }
                    JbrJobScheduler.jobFinished(JobService.this, jobId, again);
                    finish(jobId);
                }
            };
            final Runnable old = mLimits.put(jobId, stop);
            if (old != null) mJbrMain.removeCallbacks(old);
            mJbrMain.postDelayed(stop, JbrJobScheduler.MAX_RUN_MILLIS);
        }
    }
}
