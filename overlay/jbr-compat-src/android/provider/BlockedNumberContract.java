/* Licensed under the Apache License, Version 2.0 (the "License"). */

package android.provider;

import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;

/**
 * jbr [compat API 24]: client side of the blocked number list; the store is BlockedNumberProvider in TelephonyProvider.
 * @hide
 */
public class BlockedNumberContract {
    private static final String TAG = "BlockedNumberContract";

    private BlockedNumberContract() { }

    public static final String AUTHORITY = "com.android.blockednumber";
    public static final Uri AUTHORITY_URI = Uri.parse("content://" + AUTHORITY);

    public static boolean canCurrentUserBlockNumbers(Context context) {
        try {
            final Bundle result = context.getContentResolver().call(
                    AUTHORITY_URI, "can_current_user_block_numbers", null, null);
            return result != null && result.getBoolean("can_block", false);
        } catch (NullPointerException e) {
            Log.w(TAG, "canCurrentUserBlockNumbers: provider not ready.");
        } catch (IllegalArgumentException e) {
            Log.w(TAG, "canCurrentUserBlockNumbers: provider not ready.");
        }
        return false;
    }

    public static boolean isBlocked(Context context, String phoneNumber) {
        try {
            final Bundle result = context.getContentResolver().call(
                    AUTHORITY_URI, "is_blocked", phoneNumber, null);
            return result != null && result.getBoolean("blocked", false);
        } catch (NullPointerException e) {
            Log.w(TAG, "isBlocked: provider not ready.");
        } catch (IllegalArgumentException e) {
            Log.w(TAG, "isBlocked: provider not ready.");
        }
        return false;
    }

    public static int unblock(Context context, String phoneNumber) {
        return context.getContentResolver().call(AUTHORITY_URI, "unblock", phoneNumber, null)
                .getInt("num_deleted", 0);
    }

    /**
     * @hide
     */
    public static class BlockedNumbers {
        private BlockedNumbers() { }

        public static final String COLUMN_E164_NUMBER = "e164_number";
        public static final String COLUMN_ID = "_id";
        public static final String COLUMN_ORIGINAL_NUMBER = "original_number";
        public static final String CONTENT_ITEM_TYPE = "vnd.android.cursor.item/blocked_number";
        public static final String CONTENT_TYPE = "vnd.android.cursor.dir/blocked_number";
        public static final Uri CONTENT_URI = Uri.withAppendedPath(AUTHORITY_URI, "blocked");
    }
}
