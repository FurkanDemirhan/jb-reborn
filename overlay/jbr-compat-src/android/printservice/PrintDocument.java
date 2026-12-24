/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package android.printservice;

/**
 * jbr [AC195]: the document of a queued job, an already written PDF file.
 *
 * @hide
 */
public final class PrintDocument {
    private final android.print.PrintDocumentInfo mInfo;
    private android.os.ParcelFileDescriptor mData;

    PrintDocument(android.os.ParcelFileDescriptor data, android.print.PrintDocumentInfo info) {
        mData = data;
        mInfo = info;
    }

    /** A descriptor of its own, at the start of the document; the service closes it. */
    public android.os.ParcelFileDescriptor getData() {
        if (mData == null) return null;
        try {
            new java.io.FileInputStream(mData.getFileDescriptor()).getChannel().position(0);
            return mData.dup();
        } catch (java.io.IOException e) {
            android.util.Log.w("PrintDocument", "cannot open the document", e);
            return null;
        }
    }

    public android.print.PrintDocumentInfo getInfo() { return mInfo; }

    void jbrClose() {
        if (mData == null) return;
        try {
            mData.close();
        } catch (java.io.IOException e) {
            // nothing left to do with it
        }
        mData = null;
    }
}
