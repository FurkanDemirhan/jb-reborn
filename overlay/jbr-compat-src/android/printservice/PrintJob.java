/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package android.printservice;

import android.os.Bundle;
import android.os.Message;
import android.os.Messenger;
import android.os.RemoteException;
import android.print.PrintJobId;
import android.print.PrintJobInfo;

/**
 * jbr [AC195]: a job handed to a print service. The state changes are those of Android 10.
 *
 * @hide
 */
public final class PrintJob {
    private final PrintService mService;
    private final PrintJobInfo mInfo;
    private final PrintDocument mDocument;
    private final Messenger mHost;
    private int mState = PrintJobInfo.STATE_QUEUED;
    private int mPercent = -1;
    private CharSequence mStatus;
    private String mTag;

    PrintJob(PrintService service, PrintJobInfo info, PrintDocument document, Messenger host) {
        mService = service;
        mInfo = info;
        mDocument = document;
        mHost = host;
    }

    public PrintJobId getId() { return mInfo.getId(); }
    public synchronized PrintJobInfo getInfo() { return mInfo.jbrWithState(mState); }
    public PrintDocument getDocument() { return mDocument; }

    public synchronized boolean isQueued() { return mState == PrintJobInfo.STATE_QUEUED; }
    public synchronized boolean isStarted() { return mState == PrintJobInfo.STATE_STARTED; }
    public synchronized boolean isBlocked() { return mState == PrintJobInfo.STATE_BLOCKED; }
    public synchronized boolean isCompleted() { return mState == PrintJobInfo.STATE_COMPLETED; }
    public synchronized boolean isFailed() { return mState == PrintJobInfo.STATE_FAILED; }
    public synchronized boolean isCancelled() { return mState == PrintJobInfo.STATE_CANCELED; }

    public boolean start() { return move(PrintJobInfo.STATE_STARTED, null); }
    public boolean block(String reason) { return move(PrintJobInfo.STATE_BLOCKED, reason); }
    public boolean complete() { return move(PrintJobInfo.STATE_COMPLETED, null); }
    public boolean fail(String error) { return move(PrintJobInfo.STATE_FAILED, error); }
    public boolean cancel() { return move(PrintJobInfo.STATE_CANCELED, null); }

    /** queued -> started <-> blocked; started -> completed; any unfinished job may fail or be cancelled. */
    private static boolean canMove(int from, int to) {
        boolean waiting = from == PrintJobInfo.STATE_QUEUED || from == PrintJobInfo.STATE_BLOCKED;
        boolean started = from == PrintJobInfo.STATE_STARTED;
        switch (to) {
            case PrintJobInfo.STATE_STARTED: return waiting;
            case PrintJobInfo.STATE_BLOCKED: return started || from == PrintJobInfo.STATE_BLOCKED;
            case PrintJobInfo.STATE_COMPLETED: return started;
            case PrintJobInfo.STATE_FAILED:
            case PrintJobInfo.STATE_CANCELED: return waiting || started;
            default: return false;
        }
    }

    private boolean move(int to, CharSequence status) {
        synchronized (this) {
            if (!canMove(mState, to)) return false;
            mState = to;
            mStatus = status;
        }
        report();
        if (to == PrintJobInfo.STATE_COMPLETED || to == PrintJobInfo.STATE_FAILED || to == PrintJobInfo.STATE_CANCELED) {
            if (mDocument != null) mDocument.jbrClose();
            if (mService != null) mService.jbrFinished(this);
        }
        return true;
    }

    private void report() {
        if (mHost == null) return;
        Message m = Message.obtain(null, JbrPrintProtocol.JOB_STATE);
        Bundle data = new Bundle();
        synchronized (this) {
            m.arg1 = mState;
            m.arg2 = mPercent;
            data.putParcelable(JbrPrintProtocol.JOB_ID, mInfo.getId());
            data.putString(JbrPrintProtocol.STATUS, mStatus == null ? null : mStatus.toString());
        }
        m.setData(data);
        try {
            mHost.send(m);
        } catch (RemoteException e) {
            // the host is gone
        }
    }

    public void setProgress(float progress) {
        synchronized (this) {
            int percent = progress >= 0 && progress <= 1 ? (int) (progress * 100) : -1;
            if (percent == mPercent) return;
            mPercent = percent;
        }
        report();
    }

    public void setStatus(CharSequence status) {
        synchronized (this) {
            mStatus = status;
        }
        report();
    }

    public void setStatus(int statusResId) {
        setStatus(statusResId == 0 || mService == null ? null : mService.getString(statusResId));
    }

    public synchronized boolean setTag(String tag) {
        if (mState == PrintJobInfo.STATE_COMPLETED || mState == PrintJobInfo.STATE_FAILED
                || mState == PrintJobInfo.STATE_CANCELED) {
            return false;
        }
        mTag = tag;
        return true;
    }

    public synchronized String getTag() { return mTag; }

    public boolean hasAdvancedOption(String key) { return mInfo.hasAdvancedOption(key); }
    public String getAdvancedStringOption(String key) { return mInfo.getAdvancedStringOption(key); }
    public int getAdvancedIntOption(String key) { return mInfo.getAdvancedIntOption(key); }
}
