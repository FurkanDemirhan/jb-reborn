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
import android.print.PrinterId;
import android.print.PrinterInfo;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * jbr [AC195]: printers found by a print service, reported to the print dialog while it is open.
 *
 * @hide
 */
public abstract class PrinterDiscoverySession {
    private final Map<PrinterId, PrinterInfo> mPrinters = new LinkedHashMap<PrinterId, PrinterInfo>();
    private final List<PrinterId> mTracked = new ArrayList<PrinterId>();
    private Messenger mHost;
    private boolean mStarted;
    private boolean mDestroyed;

    public PrinterDiscoverySession() { }

    public final List<PrinterInfo> getPrinters() { return new ArrayList<PrinterInfo>(mPrinters.values()); }
    public final List<PrinterId> getTrackedPrinters() { return new ArrayList<PrinterId>(mTracked); }
    public final boolean isDestroyed() { return mDestroyed; }
    public final boolean isPrinterDiscoveryStarted() { return mStarted; }

    public final void addPrinters(List<PrinterInfo> printers) {
        if (mDestroyed || printers == null) return;
        ArrayList<PrinterInfo> added = new ArrayList<PrinterInfo>();
        for (PrinterInfo printer : printers) {
            if (printer == null || printer.getId() == null) continue;
            mPrinters.put(printer.getId(), printer);
            added.add(printer);
        }
        report(JbrPrintProtocol.PRINTERS_ADDED, added);
    }

    public final void removePrinters(List<PrinterId> ids) {
        if (mDestroyed || ids == null) return;
        ArrayList<PrinterId> removed = new ArrayList<PrinterId>();
        for (PrinterId id : ids) {
            if (mPrinters.remove(id) != null) removed.add(id);
        }
        report(JbrPrintProtocol.PRINTERS_REMOVED, removed);
    }

    private void report(int what, ArrayList<? extends android.os.Parcelable> list) {
        if (mHost == null || list.isEmpty()) return;
        Message m = Message.obtain(null, what);
        Bundle data = new Bundle();
        data.putParcelableArrayList(JbrPrintProtocol.PRINTERS, list);
        m.setData(data);
        try {
            mHost.send(m);
        } catch (RemoteException e) {
            mHost = null;
        }
    }

    void jbrStart(Messenger host) {
        mHost = host;
        if (!mStarted) {
            mStarted = true;
            onStartPrinterDiscovery(new ArrayList<PrinterId>());
        } else {
            report(JbrPrintProtocol.PRINTERS_ADDED, new ArrayList<PrinterInfo>(mPrinters.values()));
        }
    }

    void jbrTrack(PrinterId id, boolean track) {
        if (id == null) return;
        if (track && !mTracked.contains(id)) {
            mTracked.add(id);
            onStartPrinterStateTracking(id);
        } else if (!track && mTracked.remove(id)) {
            onStopPrinterStateTracking(id);
        }
    }

    void jbrDestroy() {
        for (PrinterId id : getTrackedPrinters()) jbrTrack(id, false);
        if (mStarted) {
            mStarted = false;
            onStopPrinterDiscovery();
        }
        mDestroyed = true;
        mHost = null;
        onDestroy();
    }

    public abstract void onStartPrinterDiscovery(List<PrinterId> priorityList);
    public abstract void onStopPrinterDiscovery();
    public abstract void onValidatePrinters(List<PrinterId> printerIds);
    public abstract void onStartPrinterStateTracking(PrinterId printerId);
    public void onRequestCustomPrinterIcon(PrinterId printerId, android.os.CancellationSignal cancellationSignal,
            CustomPrinterIconCallback callback) { }
    public abstract void onStopPrinterStateTracking(PrinterId printerId);
    public abstract void onDestroy();
}
