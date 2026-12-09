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
import android.os.IBinder;
import android.util.Log;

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
        final JobParameters params = JbrJobScheduler.paramsFor(jobId);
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
        }
        return START_NOT_STICKY;
    }
}
