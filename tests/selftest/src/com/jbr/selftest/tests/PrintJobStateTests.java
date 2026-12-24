package com.jbr.selftest.tests;

import android.os.Parcel;
import android.print.PrintAttributes;
import android.print.PrintJobId;
import android.print.PrintJobInfo;
import android.print.PrinterCapabilitiesInfo;
import android.print.PrinterId;
import android.content.ComponentName;
import android.printservice.PrintJob;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertTrue;
import static com.jbr.selftest.JbrCheck.skip;

/** jbr [AC195]: the states of a job in a print service, and what crosses to it. */
public class PrintJobStateTests {
    private static final PrinterId PRINTER = new PrinterId(new ComponentName("com.example", "com.example.Service"), "p1");

    private static PrintJobInfo info() {
        try {
            Method create = PrintJobInfo.class.getMethod("jbrCreate", PrintJobId.class, String.class, PrinterId.class,
                    PrintAttributes.class);
            return (PrintJobInfo) create.invoke(null, new PrintJobId(), "doc", PRINTER,
                    new PrintAttributes.Builder().setMediaSize(PrintAttributes.MediaSize.ISO_A4).build());
        } catch (NoSuchMethodException e) {
            skip("no print service support");
            return null;
        } catch (Exception e) {
            throw new AssertionError(e.toString());
        }
    }

    /** A queued job with no service, document or host behind it. */
    private static PrintJob job() throws Exception {
        PrintJobInfo info = info();
        for (Constructor<?> c : PrintJob.class.getDeclaredConstructors()) {
            if (c.getParameterTypes().length == 4) {
                c.setAccessible(true);
                return (PrintJob) c.newInstance(null, info, null, null);
            }
        }
        skip("no print service support");
        return null;
    }

    public void testNormalRun() throws Exception {
        PrintJob job = job();
        assertTrue("queued", job.isQueued());
        assertFalse("cannot complete before start", job.complete());
        assertFalse("cannot block before start", job.block("x"));
        assertTrue("start", job.start());
        assertFalse("started twice", job.start());
        assertTrue("block", job.block("out of paper"));
        assertTrue("isBlocked", job.isBlocked());
        assertFalse("cannot complete while blocked", job.complete());
        assertTrue("resume", job.start());
        assertTrue("tag", job.setTag("t"));
        assertTrue("complete", job.complete());
        assertEquals(PrintJobInfo.STATE_COMPLETED, job.getInfo().getState());
    }

    public void testFinishedJobStaysFinished() throws Exception {
        PrintJob job = job();
        assertTrue("cancel while queued", job.cancel());
        assertFalse("job state", job.start());
        assertFalse("job state", job.fail("x"));
        assertFalse("job state", job.complete());
        assertFalse("job state", job.setTag("t"));
        assertTrue("job state", job.isCancelled());
        job = job();
        assertTrue("fail while queued", job.fail("x"));
        assertFalse("job state", job.cancel());
        assertTrue("job state", job.isFailed());
    }

    public void testJobInfoCrossesProcesses() {
        PrintJobInfo info = info();
        Parcel p = Parcel.obtain();
        info.writeToParcel(p, 0);
        p.setDataPosition(0);
        PrintJobInfo copy = PrintJobInfo.CREATOR.createFromParcel(p);
        p.recycle();
        assertEquals(info.getId(), copy.getId());
        assertEquals(PRINTER, copy.getPrinterId());
        assertEquals(info.getAttributes(), copy.getAttributes());
        assertEquals(1, copy.getPages().length);
    }

    public void testCapabilitiesKeepPaperSizes() {
        info(); // skips on a ROM without the support
        PrinterCapabilitiesInfo caps = new PrinterCapabilitiesInfo.Builder(PRINTER)
                .addMediaSize(PrintAttributes.MediaSize.ISO_A4, true)
                .addResolution(new PrintAttributes.Resolution("r", "300", 300, 300), true)
                .setColorModes(PrintAttributes.COLOR_MODE_MONOCHROME, PrintAttributes.COLOR_MODE_MONOCHROME)
                .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
                .build();
        Parcel p = Parcel.obtain();
        caps.writeToParcel(p, 0);
        p.setDataPosition(0);
        PrinterCapabilitiesInfo copy = PrinterCapabilitiesInfo.CREATOR.createFromParcel(p);
        p.recycle();
        assertEquals(caps.getMediaSizes(), copy.getMediaSizes());
        assertEquals(caps.getResolutions(), copy.getResolutions());
        assertEquals(caps.getMinMargins(), copy.getMinMargins());
        assertEquals(caps.getDefaults(), copy.getDefaults());
    }
}
