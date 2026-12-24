/* Hand-edited copy of the generated stub (overlay/jbr-compat-src wins). Licensed under the Apache License, Version 2.0. */

package android.print;

/**
 * jbr [compat API 19]: one print job of this app. Settings shows the dialog (save as PDF, or a print service's printer)
 * and opens the file; the adapter then lays out and writes all pages into it, on the app's main thread as on Android.
 * @hide
 */
public final class PrintJob {
    private static final String ACTION = "android.print.action.JBR_SAVE_PDF";
    private static final int GO = 1;       // from Settings: the file is open
    private static final int CANCEL = 2;   // from Settings: the user said no
    private static final int SAVED = 1;    // to Settings
    private static final int FAILED = 2;

    private final PrintJobId mId = new PrintJobId();
    private final long mCreated = System.currentTimeMillis();
    private final String mLabel;
    private final PrintDocumentAdapter mAdapter;
    private PrintAttributes mAttributes; // jbr [AC195]: the dialog may replace it with the chosen printer's
    private PrintDocumentInfo mDocumentInfo;
    private final android.os.CancellationSignal mSignal = new android.os.CancellationSignal();
    private volatile int mState = PrintJobInfo.STATE_CREATED;
    // main thread only
    private android.os.ParcelFileDescriptor mOut;
    private android.os.Messenger mSettings;
    private android.os.Handler mMain;
    private boolean mFinished;

    PrintJob(String label, PrintDocumentAdapter adapter, PrintAttributes attributes) {
        mLabel = label;
        mAdapter = adapter;
        mAttributes = attributes;
    }

    /** False when nothing can show the confirmation. */
    boolean jbrStart(android.content.Context context) {
        mMain = new android.os.Handler(android.os.Looper.getMainLooper()) {
            @Override
            public void handleMessage(android.os.Message msg) {
                if (mFinished || mOut != null) return;
                if (msg.what == GO) {
                    mOut = (android.os.ParcelFileDescriptor) msg.getData().getParcelable("fd");
                    mSettings = msg.replyTo;
                    PrintAttributes chosen = (PrintAttributes) msg.getData().getParcelable("attributes"); // jbr [AC195]
                    if (chosen != null) mAttributes = chosen;
                    if (mOut == null || mState == PrintJobInfo.STATE_CANCELED) {
                        finish(PrintJobInfo.STATE_FAILED);
                    } else {
                        layout();
                    }
                } else if (msg.what == CANCEL) {
                    finish(PrintJobInfo.STATE_CANCELED);
                }
            }
        };
        android.content.Intent intent = new android.content.Intent(ACTION).setPackage("com.android.settings")
                .putExtra("name", mLabel)
                .putExtra("messenger", new android.os.Messenger(mMain));
        if (!(context instanceof android.app.Activity)) intent.addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            context.startActivity(intent);
        } catch (android.content.ActivityNotFoundException e) {
            android.util.Log.w("PrintManager", "no save-as-PDF screen", e);
            return false;
        }
        mState = PrintJobInfo.STATE_QUEUED;
        mMain.post(new Runnable() {
            public void run() {
                mAdapter.onStart();
            }
        });
        return true;
    }

    private void layout() {
        mState = PrintJobInfo.STATE_STARTED;
        mAdapter.onLayout(new PrintAttributes.Builder().build(), mAttributes, mSignal,
                new PrintDocumentAdapter.LayoutResultCallback() {
                    @Override
                    public void onLayoutFinished(PrintDocumentInfo info, boolean changed) {
                        mDocumentInfo = info; // jbr [AC195]: a print service is given it
                        mMain.post(new Runnable() {
                            public void run() {
                                write();
                            }
                        });
                    }
                    @Override
                    public void onLayoutFailed(CharSequence error) {
                        end(PrintJobInfo.STATE_FAILED);
                    }
                    @Override
                    public void onLayoutCancelled() {
                        end(PrintJobInfo.STATE_CANCELED);
                    }
                }, new android.os.Bundle());
    }

    private void write() {
        if (mFinished) return;
        mAdapter.onWrite(new PageRange[] { PageRange.ALL_PAGES }, mOut, mSignal,
                new PrintDocumentAdapter.WriteResultCallback() {
                    @Override
                    public void onWriteFinished(PageRange[] pages) {
                        end(PrintJobInfo.STATE_COMPLETED);
                    }
                    @Override
                    public void onWriteFailed(CharSequence error) {
                        end(PrintJobInfo.STATE_FAILED);
                    }
                    @Override
                    public void onWriteCancelled() {
                        end(PrintJobInfo.STATE_CANCELED);
                    }
                });
    }

    /** Result callbacks may come from any thread. */
    private void end(final int state) {
        mMain.post(new Runnable() {
            public void run() {
                finish(state);
            }
        });
    }

    private void finish(int state) {
        if (mFinished) return;
        mFinished = true;
        mState = state;
        if (mOut != null) {
            try {
                mOut.close();
            } catch (java.io.IOException e) {
                mState = PrintJobInfo.STATE_FAILED;
            }
        }
        if (mSettings != null) {
            try {
                android.os.Message result = android.os.Message.obtain(
                        null, mState == PrintJobInfo.STATE_COMPLETED ? SAVED : FAILED);
                if (mDocumentInfo != null) {
                    android.os.Bundle data = new android.os.Bundle(); // jbr [AC195]
                    data.putParcelable("info", mDocumentInfo);
                    result.setData(data);
                }
                mSettings.send(result);
            } catch (android.os.RemoteException e) {
                // Settings is gone: no confirmation message, the file is there
            }
        }
        mAdapter.onFinish();
    }

    public void cancel() {
        mSignal.cancel();
        mState = PrintJobInfo.STATE_CANCELED;
    }
    public android.print.PrintJobId getId() { return mId; }
    public android.print.PrintJobInfo getInfo() { return new PrintJobInfo(mId, mLabel, mState, mCreated, mAttributes); }
    public boolean isBlocked() { return false; }
    public boolean isCancelled() { return mState == PrintJobInfo.STATE_CANCELED; }
    public boolean isCompleted() { return mState == PrintJobInfo.STATE_COMPLETED; }
    public boolean isFailed() { return mState == PrintJobInfo.STATE_FAILED; }
    public boolean isQueued() { return mState == PrintJobInfo.STATE_QUEUED; }
    public boolean isStarted() { return mState == PrintJobInfo.STATE_STARTED; }
    public void restart() {  }
}
