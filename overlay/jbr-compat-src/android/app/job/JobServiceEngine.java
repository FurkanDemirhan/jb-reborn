/* Licensed under the Apache License, Version 2.0. */

package android.app.job;

import android.app.Service;
import android.content.Intent;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.HashSet;
import java.util.WeakHashMap;

/**
 * jbr [compat API 26]: hand-written (was a generated stub). There is no system-side binder, so ActivityThread hands
 * {@link JbrJobScheduler}'s start intent to the engine of the service (JobIntentService).
 * @hide
 */
public abstract class JobServiceEngine {
    private static final WeakHashMap<Service, WeakReference<JobServiceEngine>> sEngines =
            new WeakHashMap<Service, WeakReference<JobServiceEngine>>();
    private final Service mService;
    private final HashSet<Integer> mRunning = new HashSet<Integer>();
    // jbr [compat API 26]: the pending time limit of each running job, guarded by mRunning
    private final HashMap<Integer, Runnable> mLimits = new HashMap<Integer, Runnable>();
    private Handler mJbrMain;

    public JobServiceEngine(Service service) {
        mService = service;
        synchronized (sEngines) {
            sEngines.put(service, new WeakReference<JobServiceEngine>(this));
        }
    }

    public android.os.IBinder getBinder() { return null; }

    public void jobFinished(JobParameters params, boolean wantsReschedule) {
        if (params == null) return;
        // jbr [AC214]: once per run; the old run of a replaced or cancelled job must not end the run that is there now
        if (params.isOver()) return;
        params.setOver();
        JbrJobScheduler.jobFinished(mService, params.getJobId(), params.getSerial(), wantsReschedule);
        done(params.getJobId());
    }

    public abstract boolean onStartJob(JobParameters params);

    public abstract boolean onStopJob(JobParameters params);

    /** @return false when the service has no engine and should get onStartCommand as usual. @hide */
    public static boolean jbrStart(Service service, Intent intent) {
        WeakReference<JobServiceEngine> ref;
        synchronized (sEngines) {
            ref = sEngines.get(service);
        }
        JobServiceEngine engine = ref == null ? null : ref.get();
        if (engine == null) return false;
        engine.run(intent.getIntExtra(JbrJobScheduler.EXTRA_JOB_ID, -1),
                intent.getBooleanExtra(JbrJobScheduler.EXTRA_RESTRICTED, false));
        return true;
    }

    private void run(int jobId, boolean restricted) {
        final boolean running;
        synchronized (mRunning) {
            running = mRunning.contains(jobId);
        }
        if (running) {
            if (!JbrJobScheduler.hasWork(jobId)) JbrJobScheduler.stillRunning(mService, jobId);
            return;
        }
        final JobParameters params = JbrJobScheduler.start(mService, jobId, restricted);
        if (params == null) {
            done(jobId);
            return;
        }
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
            Log.e("JobServiceEngine", "onStartJob failed for job " + jobId, e);
            stillRunning = false;
        }
        if (!stillRunning) {
            jobFinished(params, false);
        } else {
            limit(jobId, params);
        }
    }

    /** jbr [compat API 26]: a job that never calls jobFinished() is stopped after 10 minutes, as on Android. */
    private void limit(final int jobId, final JobParameters params) {
        final Runnable started;
        synchronized (mRunning) {
            if (!mRunning.contains(jobId)) return;   // already finished inside onStartJob()
            if (mJbrMain == null) mJbrMain = new Handler(Looper.getMainLooper());
            final Runnable stop = new Runnable() {
                public void run() {
                    synchronized (mRunning) {
                        if (mLimits.get(jobId) != this) return;
                    }
                    params.setStopReason(JbrJobScheduler.isPending(params)
                            ? JobParameters.REASON_TIMEOUT : JobParameters.REASON_CANCELED);
                    boolean again = false;
                    try {
                        again = onStopJob(params);
                    } catch (RuntimeException e) {
                        Log.e("JobServiceEngine", "onStopJob failed for job " + jobId, e);
                    }
                    jobFinished(params, again);
                }
            };
            final Runnable old = mLimits.put(jobId, stop);
            if (old != null) mJbrMain.removeCallbacks(old);
            mJbrMain.postDelayed(stop, JbrJobScheduler.MAX_RUN_MILLIS);
            started = stop;
        }
        JbrJobScheduler.running(jobId, started);
    }

    private void done(int jobId) {
        JbrJobScheduler.stopped(jobId);
        boolean empty;
        synchronized (mRunning) {
            mRunning.remove(jobId);
            final Runnable limit = mLimits.remove(jobId);
            if (limit != null) mJbrMain.removeCallbacks(limit);
            empty = mRunning.isEmpty();
        }
        if (empty) mService.stopSelf();
    }
}
