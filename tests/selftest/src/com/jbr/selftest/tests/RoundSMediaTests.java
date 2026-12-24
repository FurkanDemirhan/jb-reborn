package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;
import static com.jbr.selftest.tests.RoundSDevice.providerContext;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;
import android.os.Environment;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;

/** Android 10 pending media and RELATIVE_PATH. One small file in Pictures/jbrselftest, removed afterwards. */
public class RoundSMediaTests {
    private static final Uri IMAGES = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;

    private static ContentResolver resolver() throws Exception {
        if (!Environment.MEDIA_MOUNTED.equals(Environment.getExternalStorageState())) skip("no external storage");
        return providerContext().getContentResolver();
    }

    private static ContentValues values(String relativePath) {
        ContentValues v = new ContentValues();
        v.put("_display_name", "jbrselftest-" + System.nanoTime() + ".jpg");
        v.put("mime_type", "image/jpeg");
        v.put("relative_path", relativePath);
        v.put("is_pending", 1);
        return v;
    }

    /** The first row's columns as strings, or null if the query finds nothing. */
    private static String[] row(ContentResolver r, Uri uri, String where, String... columns) {
        Cursor c = r.query(uri, columns, where, null, null);
        assertNotNull("cursor", c);
        try {
            if (!c.moveToFirst()) return null;
            String[] out = new String[columns.length];
            for (int i = 0; i < out.length; i++) out[i] = c.getString(i);
            return out;
        } finally {
            c.close();
        }
    }

    /** The path as this process sees it (the provider's /storage/emulated/0 may not be mounted here). */
    private static File local(String data) {
        return new File(data.replace("/storage/emulated/0", Environment.getExternalStorageDirectory().getPath()));
    }

    private static void remove(ContentResolver r, Uri item, String data) {
        if (item != null) r.delete(item, null, null);
        if (data != null) {
            local(data).delete();
            // the provider also indexed the folder it created: drop that row once the folder is gone
            if (local(data).getParentFile().delete()) {   // only succeeds when empty
                r.delete(MediaStore.Files.getContentUri("external"), "_data=?",
                        new String[] { new File(data).getParent() });
            }
        }
    }

    public void testPendingImageIsHiddenUntilPublished() throws Exception {
        ContentResolver r = resolver();
        Uri item = null;
        String data = null;
        try {
            item = r.insert(IMAGES, values("Pictures/jbrselftest"));
            assertNotNull("inserted", item);
            String byId = "_id=" + ContentUris.parseId(item);
            String[] got = row(r, item, null, "relative_path", "is_pending", "_data");
            assertNotNull("visible by its own URI", got);
            data = got[2];
            assertEquals("relative_path", "Pictures/jbrselftest/", got[0]);
            assertEquals("is_pending", "1", got[1]);
            assertNull("hidden from the collection", row(r, IMAGES, byId, "_id"));
            assertNotNull("shown with includePending=1",
                    row(r, IMAGES.buildUpon().appendQueryParameter("includePending", "1").build(), byId, "_id"));

            byte[] bytes = { 1, 2, 3, 4 };
            try (ParcelFileDescriptor fd = r.openFileDescriptor(item, "w");
                    FileOutputStream out = new FileOutputStream(fd.getFileDescriptor())) {
                out.write(bytes);
            }

            ContentValues publish = new ContentValues();
            publish.put("is_pending", 0);
            assertEquals("rows published", 1, r.update(item, publish, null, null));
            assertNotNull("in the collection after publishing", row(r, IMAGES, byId, "_id"));
            assertEquals("is_pending", "0", row(r, item, null, "is_pending")[0]);
            byte[] back = new byte[4];
            try (ParcelFileDescriptor fd = r.openFileDescriptor(item, "r");
                    FileInputStream in = new FileInputStream(fd.getFileDescriptor())) {
                assertEquals("length read", 4, in.read(back));
            }
            assertEquals("content", bytes, back);
            Thread.sleep(2000);   // publishing asks the scanner for this file: let it finish before the delete
            assertEquals("rows deleted", 1, r.delete(item, null, null));
            assertNull("row gone", row(r, item, null, "_id"));
            item = null;
        } finally {
            remove(r, item, data);
        }
    }

    public void testDotDotInRelativePathIsRejected() throws Exception {
        ContentResolver r = resolver();
        ContentValues v = values("Pictures/../../jbrselftest");
        Uri item = null;
        try {
            item = r.insert(IMAGES, v);
            fail("accepted, row " + item);
        } catch (IllegalArgumentException expected) {
            // not any IllegalArgumentException: a missing provider throws one too
            assertTrue(expected.getMessage(), expected.getMessage().contains("relative_path"));
        } finally {
            if (item != null) remove(r, item, row(r, item, null, "_data")[0]);
        }
    }
}
