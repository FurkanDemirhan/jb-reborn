package jbr.ctxdiff;

import android.app.job.JobParameters;
import android.app.job.JobService;
import android.app.job.JobWorkItem;
import java.util.concurrent.CountDownLatch;

public class Job extends JobService {
    static volatile String got;
    static volatile CountDownLatch latch;
    @Override public boolean onStartJob(JobParameters p) {
        StringBuilder b = new StringBuilder("id=" + p.getJobId() + " extras=" + p.getExtras().getString("k") + " deadline=" + p.isOverrideDeadlineExpired());
        try {
            JobWorkItem w;
            int n = 0;
            while ((w = p.dequeueWork()) != null) { b.append(" work=" + w.getIntent().getStringExtra("x") + "/" + w.getDeliveryCount()); n++; p.completeWork(w); }
            b.append(" items=" + n);
        } catch (Throwable e) { b.append(" work=!" + e.getClass().getSimpleName()); }
        b.append(" network=" + (p.getNetwork() != null));
        got = b.toString();
        if (latch != null) latch.countDown();
        return false;
    }
    @Override public boolean onStopJob(JobParameters p) { return false; }
}
