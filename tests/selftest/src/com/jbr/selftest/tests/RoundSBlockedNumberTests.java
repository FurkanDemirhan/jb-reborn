package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;
import static com.jbr.selftest.tests.RoundSDevice.providerContext;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.os.Process;
import android.os.UserHandle;
import android.provider.BlockedNumberContract;
import android.provider.BlockedNumberContract.BlockedNumbers;

/**
 * The blocked number list. Only rows inserted here are deleted (by their own URI, or after a check that the number was
 * not blocked before). Numbers are from the fictional 555-01xx range.
 */
public class RoundSBlockedNumberTests {
    private static boolean privileged() {
        return UserHandle.getAppId(Process.myUid()) < Process.FIRST_APPLICATION_UID;
    }

    private static int rows(Context c) {
        Cursor cursor = c.getContentResolver().query(BlockedNumbers.CONTENT_URI, null, null, null, null);
        assertNotNull("blocked number provider", cursor);
        try {
            return cursor.getCount();
        } finally {
            cursor.close();
        }
    }

    private static Uri block(Context c, String number) {
        ContentValues v = new ContentValues();
        v.put(BlockedNumbers.COLUMN_ORIGINAL_NUMBER, number);
        return c.getContentResolver().insert(BlockedNumbers.CONTENT_URI, v);
    }

    private static void remove(Context c, Uri row) {
        if (row != null) c.getContentResolver().delete(row, null, null);
    }

    public void testOwnerCanBlockNumbers() throws Exception {
        if (UserHandle.myUserId() != 0) skip("not the owner");
        assertTrue("provider answers for the owner",
                BlockedNumberContract.canCurrentUserBlockNumbers(providerContext()));
    }

    public void testAccessFollowsTheCaller() throws Exception {
        Context c = providerContext();
        if (privileged()) {
            rows(c);
        } else {
            assertThrows("ordinary app", SecurityException.class, () -> rows(c));
        }
    }

    public void testBlockMatchAndUnblock() throws Exception {
        if (!privileged()) skip("needs a system caller");
        Context c = providerContext();
        String number = "+15550100147";
        if (BlockedNumberContract.isBlocked(c, number)) skip(number + " is already in the user's list");
        int before = rows(c);
        Uri row = null;
        try {
            row = block(c, "+1 555-010-0147");
            assertNotNull("inserted", row);
            assertTrue("same number without separators", BlockedNumberContract.isBlocked(c, number));
            assertFalse("a neighbour is not blocked", BlockedNumberContract.isBlocked(c, "+15550100148"));
            assertEquals("unblocked rows", 1, BlockedNumberContract.unblock(c, number));
            assertFalse("after unblock", BlockedNumberContract.isBlocked(c, number));
        } finally {
            remove(c, row);
        }
        assertEquals("the list is as before", before, rows(c));
    }

    public void testSenderNameIgnoresCase() throws Exception {
        if (!privileged()) skip("needs a system caller");
        Context c = providerContext();
        if (BlockedNumberContract.isBlocked(c, "JbrSelfTestSender")) skip("already in the list");
        Uri row = null;
        try {
            row = block(c, "JbrSelfTestSender");
            assertNotNull("inserted", row);
            assertTrue("other case", BlockedNumberContract.isBlocked(c, "jbrselftestSENDER"));
        } finally {
            remove(c, row);
        }
    }

    public void testEmergencyNumberCannotBeBlocked() throws Exception {
        if (!privileged()) skip("needs a system caller");
        Context c = providerContext();
        Uri row = null;
        try {
            row = block(c, "112");
            assertNull("not stored", row);
            assertFalse("not blocked", BlockedNumberContract.isBlocked(c, "112"));
        } finally {
            remove(c, row);
        }
    }
}
