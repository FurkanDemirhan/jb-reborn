package com.jbr.selftest.tests;

import android.media.RemoteControlClient;

import com.android.internal.util.JbrAvrcp;

import java.util.Arrays;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertNull;
import static com.jbr.selftest.JbrCheck.assertTrue;

/** jbr [AC202]: AVRCP 1.3 values and frames. */
public class AvrcpTests {
    public void testPlayStatusAndTimes() {
        assertEquals(JbrAvrcp.PLAYING, JbrAvrcp.playStatus(RemoteControlClient.PLAYSTATE_PLAYING));
        assertEquals(JbrAvrcp.PAUSED, JbrAvrcp.playStatus(RemoteControlClient.PLAYSTATE_PAUSED));
        assertEquals(JbrAvrcp.STOPPED, JbrAvrcp.playStatus(RemoteControlClient.PLAYSTATE_STOPPED));
        assertEquals(JbrAvrcp.SEEK_FORWARD, JbrAvrcp.playStatus(RemoteControlClient.PLAYSTATE_FAST_FORWARDING));
        assertEquals(JbrAvrcp.STOPPED, JbrAvrcp.playStatus(1234));
        assertEquals(-1, JbrAvrcp.millis(-5));
        assertEquals(1000, JbrAvrcp.millis(1000));
        assertEquals(0xFFFFFFFE, JbrAvrcp.millis(Long.MAX_VALUE));
        assertEquals(new byte[] { 0x30, 0, 0, 9, 0, 0, 0x10, 0, -1, -1, -1, -1, 1 },
                JbrAvrcp.playStatusResponse(4096, -1, JbrAvrcp.PLAYING));
    }

    public void testMalformedCommands() {
        assertNull("short", JbrAvrcp.parameters(new byte[] { 0x30, 0, 0 }));
        assertNull("length too big", JbrAvrcp.parameters(new byte[] { 0x30, 0, 0, 5, 1 }));
        assertNull("fragment", JbrAvrcp.parameters(new byte[] { 0x30, 1, 0, 0 }));
        assertEquals(new byte[0], JbrAvrcp.parameters(new byte[] { 0x30, 0, 0, 0 }));
        byte[] p = new byte[9];
        p[8] = (byte) 255;
        assertNull("count without ids", JbrAvrcp.requestedAttributes(p));
        assertEquals(7, JbrAvrcp.requestedAttributes(new byte[9]).length);
    }

    public void testElementAttributes() {
        String[] values = new String[8];
        values[JbrAvrcp.ATTRIBUTE_TITLE] = "A\u015F";
        assertEquals(new byte[] { 0x20, 0, 0, 12, 1, 0, 0, 0, 1, 0, 0x6A, 0, 3, 'A', (byte) 0xC5, (byte) 0x9F },
                JbrAvrcp.elementAttributes(new int[] { 1 }, values));
        char[] chars = new char[5000];
        Arrays.fill(chars, '\u015F');
        for (int i = 1; i <= 7; i++) values[i] = new String(chars);
        byte[] all = JbrAvrcp.elementAttributes(new int[] { 1, 2, 3, 4, 5, 6, 7 }, values);
        assertTrue("one frame: " + all.length, all.length <= JbrAvrcp.MAX_PDU);
        assertEquals(all.length - 4, ((all[2] & 0xFF) << 8) | (all[3] & 0xFF));
    }
}
