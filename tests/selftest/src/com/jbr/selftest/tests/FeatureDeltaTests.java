package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import android.media.RemoteControlClient;
import android.provider.ContactsContract;
import android.view.accessibility.CaptioningManager;

/** Contacts delta queries, caption presets, lock screen playback position (batch sFEAT). */
public class FeatureDeltaTests {
    public void testDeletedContactsUri() {
        assertEquals("content://com.android.contacts/deleted_contacts",
                String.valueOf(ContactsContract.DeletedContacts.CONTENT_URI));
        assertEquals("contact_last_updated_timestamp", ContactsContract.Contacts.CONTACT_LAST_UPDATED_TIMESTAMP);
    }

    public void testCaptionPresets() {
        CaptioningManager.CaptionStyle yellow = CaptioningManager.jbrStyle(2);
        assertEquals("foreground", 0xFFFFFF00L & 0xFFFFFFFFL, yellow.foregroundColor & 0xFFFFFFFFL);
        assertTrue("has foreground", yellow.hasForegroundColor());
        CaptioningManager.CaptionStyle app = CaptioningManager.jbrStyle(4);
        assertFalse("app default has no foreground", app.hasForegroundColor());
        assertFalse("app default has no background", app.hasBackgroundColor());
        assertFalse("app default has no edge type", app.hasEdgeType());
        assertEquals("unknown preset is white on black", (long) CaptioningManager.CaptionStyle.DEFAULT.foregroundColor,
                (long) CaptioningManager.jbrStyle(99).foregroundColor);
    }

    public void testCaptionLocale() {
        assertNull("none", CaptioningManager.jbrLocale(""));
        assertEquals("tr", CaptioningManager.jbrLocale("tr").getLanguage());
        assertEquals("US", CaptioningManager.jbrLocale("en_US").getCountry());
        assertEquals("GB", CaptioningManager.jbrLocale("en-GB").getCountry());
    }

    public void testPlaybackPosition() {
        assertEquals("playing", 12000, RemoteControlClient.jbrPosition(10000, 2000, 1f, true, 60000));
        assertEquals("paused", 10000, RemoteControlClient.jbrPosition(10000, 2000, 1f, false, 60000));
        assertEquals("double speed", 14000, RemoteControlClient.jbrPosition(10000, 2000, 2f, true, 60000));
        assertEquals("end", 60000, RemoteControlClient.jbrPosition(59000, 5000, 1f, true, 60000));
        assertEquals("rewind stops at 0", 0, RemoteControlClient.jbrPosition(1000, 5000, -2f, true, 60000));
    }
}
