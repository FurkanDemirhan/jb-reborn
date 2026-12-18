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
    public android.net.Uri[] getTriggeredContentUris() { return null; }
    public String[] getTriggeredContentAuthorities() { return null; }
    public android.net.Network getNetwork() { return null; }
    public int getStopReason() { return REASON_CANCELED; }
    public JobWorkItem dequeueWork() { return null; }
    public void completeWork(JobWorkItem work) { }
    public boolean isExpeditedJob() { return false; }
    public android.content.ClipData getClipData() { return null; }
    public int getClipGrantFlags() { return 0; }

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
