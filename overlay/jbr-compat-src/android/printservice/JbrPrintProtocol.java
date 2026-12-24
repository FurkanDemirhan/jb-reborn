/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package android.printservice;

/**
 * jbr [AC195]: the Messenger protocol between the print host (the Settings app) and a PrintService in another app. Both
 * ends are part of the ROM, so it is private.
 *
 * @hide
 */
public final class JbrPrintProtocol {
    // host to service
    public static final int START_DISCOVERY = 1; // replyTo: where the printers are reported
    public static final int TRACK_PRINTER = 2;   // data PRINTER_ID
    public static final int UNTRACK_PRINTER = 3; // data PRINTER_ID
    public static final int STOP_DISCOVERY = 4;
    public static final int QUEUE_JOB = 5;       // replyTo; data JOB, DOCUMENT_INFO, DOCUMENT
    public static final int CANCEL_JOB = 6;      // data JOB_ID
    // service to host
    public static final int PRINTERS_ADDED = 1;   // data PRINTERS
    public static final int PRINTERS_REMOVED = 2; // data PRINTERS (ids)
    public static final int JOB_STATE = 3;        // data JOB_ID, STATUS; arg1 PrintJobInfo state, arg2 percent or -1

    public static final String PRINTER_ID = "printerId";
    public static final String PRINTERS = "printers";
    public static final String JOB = "job";
    public static final String JOB_ID = "jobId";
    public static final String DOCUMENT_INFO = "documentInfo";
    public static final String DOCUMENT = "document";
    public static final String STATUS = "status";

    private JbrPrintProtocol() { }
}
