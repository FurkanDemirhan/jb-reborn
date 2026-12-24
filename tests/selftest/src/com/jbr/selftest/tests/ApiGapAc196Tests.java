package com.jbr.selftest.tests;

import android.telephony.SubscriptionManager;

import java.io.File;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.NotLinkException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.EnumSet;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertThrows;
import static com.jbr.selftest.JbrCheck.assertTrue;

/** jbr [AC196]: file-system provider links and channels, SmsManager's default subscription. */
public class ApiGapAc196Tests {

    private static Path dir() throws Exception {
        File d = new File("/data/local/tmp", "jbrtest-ac196-" + System.nanoTime());
        assertTrue("mkdir", d.mkdir());
        return Paths.get(d.getAbsolutePath());
    }

    public void testSymbolicAndHardLinks() throws Exception {
        final Path d = dir();
        final Path sub = Paths.get(d.toString(), "sub");
        final Path file = Paths.get(sub.toString(), "file");
        final Path sym = Paths.get(d.toString(), "sym");
        final Path hard = Paths.get(d.toString(), "hard");
        try {
            Files.createDirectory(sub);
            Files.createFile(file);
            Files.createSymbolicLink(sym, sub);
            assertEquals("target", sub.toString(), Files.readSymbolicLink(sym).toString());
            assertThrows("exists", FileAlreadyExistsException.class, () -> Files.createSymbolicLink(sym, sub));
            assertThrows("not a link", NotLinkException.class, () -> Files.readSymbolicLink(file));
            Files.createLink(hard, file);
            assertTrue("hard link", Files.exists(hard));
            Files.delete(sym);   // the link, although the directory behind it is not empty
            assertTrue("target kept", Files.exists(file));
        } finally {
            new File(sym.toString()).delete();
            new File(hard.toString()).delete();
            new File(file.toString()).delete();
            new File(sub.toString()).delete();
            new File(d.toString()).delete();
        }
    }

    public void testProviderFileChannel() throws Exception {
        Path d = dir();
        Path file = Paths.get(d.toString(), "channel");
        try {
            FileChannel c = FileSystems.getDefault().provider().newFileChannel(file,
                    EnumSet.of(StandardOpenOption.CREATE, StandardOpenOption.WRITE));
            try {
                assertEquals("written", 3, c.write(ByteBuffer.wrap(new byte[] { 1, 2, 3 })));
            } finally {
                c.close();
            }
            assertEquals("size", 3L, new File(file.toString()).length());
        } finally {
            new File(file.toString()).delete();
            new File(d.toString()).delete();
        }
    }

    public void testSmsDefaultSubscription() throws Exception {
        Class<?> sms = Class.forName("android.telephony.SmsManager"); // not in the jars the tests compile against
        int id = (Integer) sms.getMethod("getDefaultSmsSubscriptionId").invoke(null);
        assertEquals("same as SubscriptionManager", SubscriptionManager.getDefaultSmsSubscriptionId(), id);
        assertEquals("default instance", id, ((Integer) sms.getMethod("getSubscriptionId").invoke(sms.getMethod("getDefault").invoke(null))).intValue());
        assertFalse("never another id", id > 0);
    }
}
