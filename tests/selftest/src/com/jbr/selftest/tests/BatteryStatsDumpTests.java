package com.jbr.selftest.tests;

import android.os.IBinder;
import android.os.ParcelFileDescriptor;

import com.jbr.selftest.JbrCheck;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;

import static com.jbr.selftest.JbrCheck.assertNotNull;
import static com.jbr.selftest.JbrCheck.assertTrue;

/** jbr [AC208]: the checkin format of "dumpsys batterystats -c". Needs DUMP (shell or root), else skipped. */
public class BatteryStatsDumpTests {

    public void testCheckinLines() throws Exception {
        List<String> lines = dump("-c", "--charged");
        assertTrue("some output", !lines.isEmpty());
        if (lines.get(0).startsWith("Permission Denial")) JbrCheck.skip("no DUMP permission");
        assertTrue("vers line first: " + lines.get(0), lines.get(0).startsWith("9,0,i,vers,34,"));
        boolean battery = false;
        long history = 0;
        for (String line : lines) {
            assertTrue("checkin line: " + line, line.startsWith("9,"));
            String[] f = line.split(",");
            if (f[1].equals("h")) {
                history++;
                if (history == 1) assertTrue("history starts with the time: " + line, f[2].startsWith("0:RESET:TIME:"));
                continue;
            }
            assertTrue("uid: " + line, Integer.parseInt(f[1]) >= 0);
            assertTrue("no other section with --charged: " + line, f[2].equals("i") || f[2].equals("l"));
            battery |= f[2].equals("l") && f[3].equals("bt");
        }
        assertTrue("battery line", battery);
    }

    private static List<String> dump(final String... args) throws Exception {
        final IBinder service = (IBinder) Class.forName("android.os.ServiceManager")
                .getMethod("getService", String.class).invoke(null, "batterystats");
        assertNotNull("batterystats service", service);
        final ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createPipe();
        Thread writer = new Thread(() -> {
            try {
                service.dump(pipe[1].getFileDescriptor(), args);
                pipe[1].close();
            } catch (Exception e) {
                throw new RuntimeException(e);
            }
        });
        writer.start();
        List<String> lines = new ArrayList<String>();
        try (BufferedReader in = new BufferedReader(new InputStreamReader(new FileInputStream(pipe[0].getFileDescriptor())))) {
            String line;
            while ((line = in.readLine()) != null) lines.add(line);
        } finally {
            writer.join();
            pipe[0].close();
        }
        return lines;
    }
}
