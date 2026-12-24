package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import java.util.Scanner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** AC188: the mixer must get an amplitude (0..1, so 0 dB or less), not the volume step. All steps sounded the same. */
public class VolumeStepTests {
    public void testNoStreamAboveFullScale() throws Exception {
        Process p = Runtime.getRuntime().exec("dumpsys media.audio_flinger");
        String dump = new Scanner(p.getInputStream()).useDelimiter("\\A").next();
        Matcher line = Pattern.compile("stream volumes in dB:\\s+(.*)").matcher(dump);
        int streams = 0;
        while (line.find()) {
            Matcher m = Pattern.compile("(\\d+):(-?\\d+|-?[iI]nf)").matcher(line.group(1));
            while (m.find()) {
                streams++;
                if (!m.group(2).toLowerCase().endsWith("inf")) {
                    assertTrue("stream " + m.group(1) + " at " + m.group(2) + " dB", Integer.parseInt(m.group(2)) <= 0);
                }
            }
        }
        assertTrue("streams listed", streams >= 10);
    }
}
