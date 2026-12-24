/* Hand-edited copy of the generated stub (overlay/jbr-compat-src wins). Licensed under the Apache License, Version 2.0. */

package android.print;

/**
 * jbr [compat API 19]: "printing" here is saving as a PDF file in Downloads: the Settings app asks the user, the
 * app's PrintDocumentAdapter writes the file. No printers and no print services.
 * @hide
 */
public final class PrintManager {
    private static final java.util.List<PrintJob> sJobs = new java.util.ArrayList<PrintJob>();   // of this app
    private final android.content.Context mContext;

    /** @hide */
    public PrintManager(android.content.Context context) {
        mContext = context;
    }

    public java.util.List<android.print.PrintJob> getPrintJobs() {
        synchronized (sJobs) {
            return new java.util.ArrayList<PrintJob>(sJobs);
        }
    }

    public android.print.PrintJob print(String p0, android.print.PrintDocumentAdapter p1, android.print.PrintAttributes p2) {
        if (p1 == null) return null;
        String name = p0 == null || p0.length() == 0 ? "document" : p0;
        PrintJob job = new PrintJob(name, p1, complete(p2));
        if (!job.jbrStart(mContext)) return null;
        synchronized (sJobs) {
            sJobs.add(job);
        }
        return job;
    }

    /** Adapters expect a paper size, resolution, margins and colour mode: fill in what the app left open. */
    private static PrintAttributes complete(PrintAttributes a) {
        PrintAttributes.Builder b = new PrintAttributes.Builder()
                .setMediaSize(a != null && a.getMediaSize() != null ? a.getMediaSize() : PrintAttributes.MediaSize.ISO_A4)
                .setResolution(a != null && a.getResolution() != null ? a.getResolution()
                        : new PrintAttributes.Resolution("pdf", "PDF", 300, 300))
                .setMinMargins(a != null && a.getMinMargins() != null ? a.getMinMargins()
                        : PrintAttributes.Margins.NO_MARGINS)
                .setColorMode(a != null && a.getColorMode() != 0 ? a.getColorMode() : PrintAttributes.COLOR_MODE_COLOR);
        return b.build();
    }
}
