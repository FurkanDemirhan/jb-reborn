/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package android.printservice;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.IBinder;
import android.os.Message;
import android.os.Messenger;
import android.print.PrintDocumentInfo;
import android.print.PrintJobId;
import android.print.PrintJobInfo;
import android.print.PrinterId;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * jbr [AC195]: a print service. The print dialog of Settings binds it (it must require BIND_PRINT_SERVICE) only while
 * the user prints; callbacks run on the main thread as on Android.
 *
 * @hide
 */
public abstract class PrintService extends android.app.Service {
    public static final String EXTRA_CAN_SELECT_PRINTER = "android.printservice.extra.CAN_SELECT_PRINTER";
    public static final String EXTRA_PRINTER_INFO = "android.intent.extra.print.EXTRA_PRINTER_INFO";
    public static final String EXTRA_PRINT_DOCUMENT_INFO = "android.printservice.extra.PRINT_DOCUMENT_INFO";
    public static final String EXTRA_PRINT_JOB_INFO = "android.intent.extra.print.PRINT_JOB_INFO";
    public static final String EXTRA_SELECT_PRINTER = "android.printservice.extra.SELECT_PRINTER";
    public static final String SERVICE_INTERFACE = "android.printservice.PrintService";
    public static final String SERVICE_META_DATA = "android.printservice";

    private final Map<PrintJobId, PrintJob> mJobs = new LinkedHashMap<PrintJobId, PrintJob>();
    private PrinterDiscoverySession mSession;
    private Messenger mMessenger;
    private boolean mConnected;

    public PrintService() { }

    protected void attachBaseContext(Context base) {
        super.attachBaseContext(base);
        mMessenger = new Messenger(new Handler(base.getMainLooper()) {
            @Override
            public void handleMessage(Message msg) {
                jbrHandle(msg);
            }
        });
    }

    public IBinder onBind(Intent intent) {
        return mMessenger.getBinder();
    }

    @Override
    public boolean onUnbind(Intent intent) {
        jbrStopDiscovery();
        if (mConnected) {
            mConnected = false;
            onDisconnected();
        }
        return false;
    }

    private void jbrHandle(Message msg) {
        if (!mConnected) {
            mConnected = true;
            onConnected();
        }
        Bundle data = msg.getData();
        switch (msg.what) {
            case JbrPrintProtocol.START_DISCOVERY:
                if (mSession == null) mSession = onCreatePrinterDiscoverySession();
                if (mSession != null) mSession.jbrStart(msg.replyTo);
                break;
            case JbrPrintProtocol.TRACK_PRINTER:
            case JbrPrintProtocol.UNTRACK_PRINTER:
                if (mSession != null) {
                    mSession.jbrTrack((PrinterId) data.getParcelable(JbrPrintProtocol.PRINTER_ID),
                            msg.what == JbrPrintProtocol.TRACK_PRINTER);
                }
                break;
            case JbrPrintProtocol.STOP_DISCOVERY:
                jbrStopDiscovery();
                break;
            case JbrPrintProtocol.QUEUE_JOB: {
                PrintJobInfo info = (PrintJobInfo) data.getParcelable(JbrPrintProtocol.JOB);
                android.os.ParcelFileDescriptor fd =
                        (android.os.ParcelFileDescriptor) data.getParcelable(JbrPrintProtocol.DOCUMENT);
                if (info == null || info.getId() == null || fd == null) break;
                PrintJob job = new PrintJob(this, info, new PrintDocument(fd,
                        (PrintDocumentInfo) data.getParcelable(JbrPrintProtocol.DOCUMENT_INFO)), msg.replyTo);
                mJobs.put(info.getId(), job);
                onPrintJobQueued(job);
                break;
            }
            case JbrPrintProtocol.CANCEL_JOB: {
                PrintJob job = mJobs.get(data.getParcelable(JbrPrintProtocol.JOB_ID));
                if (job != null) onRequestCancelPrintJob(job);
                break;
            }
            default:
                break;
        }
    }

    private void jbrStopDiscovery() {
        if (mSession == null) return;
        PrinterDiscoverySession session = mSession;
        mSession = null;
        session.jbrDestroy();
    }

    void jbrFinished(PrintJob job) {
        mJobs.remove(job.getId());
    }

    protected void onConnected() { }
    protected void onDisconnected() { }
    protected abstract PrinterDiscoverySession onCreatePrinterDiscoverySession();
    protected abstract void onRequestCancelPrintJob(PrintJob printJob);
    protected abstract void onPrintJobQueued(PrintJob printJob);

    public final List<PrintJob> getActivePrintJobs() {
        return new ArrayList<PrintJob>(mJobs.values());
    }

    public final PrinterId generatePrinterId(String localId) {
        return new PrinterId(new ComponentName(getPackageName(), getClass().getName()), localId);
    }
}
