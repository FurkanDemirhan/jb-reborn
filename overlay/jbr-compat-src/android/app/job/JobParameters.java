/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.app.job;

import android.os.Bundle;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.PersistableBundle;

/**
 * Contains the parameters used to configure/identify a job (jbr [compat API 21], hand-written).
 * @hide
 */
public class JobParameters implements Parcelable {
    public static final int REASON_CANCELED = 0;
    public static final int REASON_CONSTRAINTS_NOT_SATISFIED = 1;
    public static final int REASON_PREEMPT = 2;
    public static final int REASON_TIMEOUT = 3;
    public static final int REASON_DEVICE_IDLE = 4;

    private final int jobId;
    private final PersistableBundle extras;
    private final Bundle transientExtras;
    private final boolean overrideDeadlineExpired;

    /** @hide */
    public JobParameters(int jobId, PersistableBundle extras, Bundle transientExtras, boolean overrideDeadlineExpired) {
        this.jobId = jobId;
        this.extras = extras != null ? extras : PersistableBundle.EMPTY;
        this.transientExtras = transientExtras != null ? transientExtras : Bundle.EMPTY;
        this.overrideDeadlineExpired = overrideDeadlineExpired;
    }

    public int getJobId() { return jobId; }
    public PersistableBundle getExtras() { return extras; }
    public Bundle getTransientExtras() { return transientExtras; }
    public boolean isOverrideDeadlineExpired() { return overrideDeadlineExpired; }
    private android.net.Uri[] mTriggeredUris;
    private String[] mTriggeredAuthorities;
    void setTriggered(android.net.Uri[] uris, String[] authorities) {
        mTriggeredUris = uris;
        mTriggeredAuthorities = authorities;
    }
    public android.net.Uri[] getTriggeredContentUris() { return mTriggeredUris; }
    public String[] getTriggeredContentAuthorities() { return mTriggeredAuthorities; }
    private android.net.Network mNetwork;
    void setNetwork(android.net.Network network) { mNetwork = network; }
    public android.net.Network getNetwork() { return mNetwork; }
    // jbr [AC214]: the run of the scheduler
    private int mStopReason = REASON_CANCELED;
    private int mSerial;
    private boolean mOver;
    private android.content.Context mContext;
    void setRun(android.content.Context context, int serial) { mContext = context; mSerial = serial; }
    int getSerial() { return mSerial; }
    void setStopReason(int reason) { mStopReason = reason; }
    boolean isOver() { return mOver; }
    void setOver() { mOver = true; }
    public int getStopReason() { return mStopReason; }
    private Runnable mFinisher;   // jbr [compat API 26]: ends the job once its work queue is drained
    void setFinisher(Runnable finisher) { mFinisher = finisher; }
    public JobWorkItem dequeueWork() {
        final Runnable finisher = mFinisher;
        return JbrJobScheduler.dequeue(mContext, jobId, finisher == null ? null : new Runnable() {
            public void run() {
                mFinisher = null;
                finisher.run();
            }
        });
    }
    public void completeWork(JobWorkItem work) { JbrJobScheduler.complete(mContext, jobId, work); }
    public boolean isExpeditedJob() { return false; }
    private android.content.ClipData clipData;
    private int clipGrantFlags;
    void setClip(android.content.ClipData clip, int grantFlags) {
        clipData = clip;
        clipGrantFlags = grantFlags;
    }
    public android.content.ClipData getClipData() { return clipData; }
    public int getClipGrantFlags() { return clipGrantFlags; }

    @Override
    public int describeContents() { return 0; }

    @Override
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeInt(jobId);
        dest.writeInt(overrideDeadlineExpired ? 1 : 0);
    }

    public static final Parcelable.Creator<JobParameters> CREATOR = new Parcelable.Creator<JobParameters>() {
        @Override
        public JobParameters createFromParcel(Parcel in) {
            int id = in.readInt();
            return new JobParameters(id, null, null, in.readInt() == 1);
        }

        @Override
        public JobParameters[] newArray(int size) { return new JobParameters[size]; }
    };
}
