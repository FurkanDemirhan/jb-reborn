package com.jbr.selftest.tests;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationChannelGroup;
import android.app.NotificationManager;
import android.net.Uri;

import dalvik.system.PathClassLoader;

import java.io.File;
import java.lang.reflect.Method;
import java.util.List;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertNotNull;
import static com.jbr.selftest.JbrCheck.assertNull;
import static com.jbr.selftest.JbrCheck.assertTrue;
import static com.jbr.selftest.JbrCheck.skip;

/**
 * jbr [AC192]: channel persistence and importance rules of com.android.server.JbrChannelStore, loaded from services.jar and
 * run on a file of the test's own (the running service is not touched).
 */
public class NotificationChannelTests {
    private static final String PKG = "com.example.app";

    private static Class<?> storeClass() {
        try {
            return Class.forName("com.android.server.JbrChannelStore", true,
                    new PathClassLoader("/system/framework/services.jar", ClassLoader.getSystemClassLoader()));
        } catch (ClassNotFoundException e) {
            skip("no JbrChannelStore in services.jar");
            return null;
        }
    }

    private static File newFile() {
        return new File("/data/local/tmp", "jbrtest-channels-" + System.nanoTime() + ".xml");
    }

    private static Object open(File f) throws Exception {
        return storeClass().getConstructor(File.class).newInstance(f);
    }

    private static Object call(Object store, String name, Object... args) throws Exception {
        for (Method m : store.getClass().getMethods()) {
            if (m.getName().equals(name)) return m.invoke(store, args);
        }
        throw new NoSuchMethodException(name);
    }

    private static NotificationChannel get(Object store, String id) throws Exception {
        return (NotificationChannel) call(store, "get", 0, PKG, id);
    }

    private static void create(Object store, String id, String name, int importance) throws Exception {
        call(store, "create", 0, PKG, new NotificationChannel(id, name, importance));
    }

    private static boolean apply(Notification n, int importance) throws Exception {
        return (Boolean) storeClass().getMethod("apply", Notification.class, int.class).invoke(null, n, importance);
    }

    private static Notification loud() {
        Notification n = new Notification();
        n.sound = Uri.parse("content://media/1");
        n.vibrate = new long[] { 0, 100 };
        n.defaults = Notification.DEFAULT_ALL;
        n.flags = Notification.FLAG_SHOW_LIGHTS | Notification.FLAG_INSISTENT;
        n.priority = Notification.PRIORITY_HIGH;
        return n;
    }

    public void testDefaultAndHighLeaveNotificationAlone() throws Exception {
        for (int importance : new int[] { NotificationManager.IMPORTANCE_DEFAULT, NotificationManager.IMPORTANCE_HIGH,
                NotificationManager.IMPORTANCE_UNSPECIFIED }) {
            Notification n = loud();
            assertTrue("shown", apply(n, importance));
            assertNotNull("sound", n.sound);
            assertEquals("priority", Notification.PRIORITY_HIGH, n.priority);
            assertEquals("defaults", Notification.DEFAULT_ALL, n.defaults);
        }
    }

    public void testLowAndMinAreSilent() throws Exception {
        for (int importance : new int[] { NotificationManager.IMPORTANCE_LOW, NotificationManager.IMPORTANCE_MIN }) {
            Notification n = loud();
            assertTrue("shown", apply(n, importance));
            assertNull("sound", n.sound);
            assertNull("vibrate", n.vibrate);
            assertEquals("defaults", 0, n.defaults);
            assertEquals("lights and insistent", 0,
                    n.flags & (Notification.FLAG_SHOW_LIGHTS | Notification.FLAG_INSISTENT));
            assertEquals("priority", importance == NotificationManager.IMPORTANCE_MIN
                    ? Notification.PRIORITY_MIN : Notification.PRIORITY_LOW, n.priority);
        }
    }

    public void testNoneBlocksExceptForegroundService() throws Exception {
        assertFalse("blocked", apply(loud(), NotificationManager.IMPORTANCE_NONE));
        Notification n = loud();
        n.flags |= Notification.FLAG_FOREGROUND_SERVICE;
        assertTrue("service notification stays", apply(n, NotificationManager.IMPORTANCE_NONE));
        assertNull("quietly", n.sound);
    }

    public void testChannelsAndGroupsSurviveReload() throws Exception {
        File f = newFile();
        try {
            Object s = open(f);
            call(s, "createGroup", 0, PKG, new NotificationChannelGroup("g", "Group"));
            NotificationChannel c = new NotificationChannel("a", "Name \u0001 <&\">\ud83d", NotificationManager.IMPORTANCE_LOW);
            c.setDescription("about");
            c.setGroup("g");
            c.setVibrationPattern(new long[] { 1, 2 });
            call(s, "create", 0, PKG, c);
            s = open(f);
            NotificationChannel back = get(s, "a");
            assertNotNull("channel", back);
            assertEquals("name", "Name   <&\">?", back.getName().toString());
            assertEquals("description", "about", back.getDescription());
            assertEquals("group", "g", back.getGroup());
            assertEquals("importance", NotificationManager.IMPORTANCE_LOW, back.getImportance());
            assertTrue("vibration", back.shouldVibrate());
            assertEquals("pattern", 2, back.getVibrationPattern().length);
            assertEquals("groups", 1, ((List<?>) call(s, "groups", 0, PKG)).size());
            assertNull("other user", call(s, "get", 10, PKG, "a"));
        } finally {
            f.delete();
        }
    }

    public void testAppMayOnlyLowerImportance() throws Exception {
        File f = newFile();
        try {
            Object s = open(f);
            create(s, "a", "A", NotificationManager.IMPORTANCE_DEFAULT);
            create(s, "a", "A2", NotificationManager.IMPORTANCE_HIGH);
            assertEquals("not raised", NotificationManager.IMPORTANCE_DEFAULT, get(s, "a").getImportance());
            assertEquals("renamed", "A2", get(s, "a").getName().toString());
            create(s, "a", "A2", NotificationManager.IMPORTANCE_LOW);
            assertEquals("lowered", NotificationManager.IMPORTANCE_LOW, get(s, "a").getImportance());
        } finally {
            f.delete();
        }
    }

    public void testUserChoiceWinsAndSurvivesDeleteAndReload() throws Exception {
        File f = newFile();
        try {
            Object s = open(f);
            create(s, "a", "A", NotificationManager.IMPORTANCE_HIGH);
            assertTrue("set", (Boolean) call(s, "setUserImportance", 0, PKG, "a", NotificationManager.IMPORTANCE_NONE));
            create(s, "a", "A", NotificationManager.IMPORTANCE_HIGH);
            assertEquals("stays blocked", NotificationManager.IMPORTANCE_NONE, get(s, "a").getImportance());
            call(s, "delete", 0, PKG, "a");
            assertNull("deleted", get(s, "a"));
            assertEquals("not listed", 0, ((List<?>) call(s, "list", 0, PKG)).size());
            s = open(f);
            create(s, "a", "A", NotificationManager.IMPORTANCE_HIGH);
            assertEquals("back with the user's choice", NotificationManager.IMPORTANCE_NONE, get(s, "a").getImportance());
            assertTrue("locked", get(s, "a").hasUserSetImportance());
            call(s, "removePackage", 0, PKG);
            assertNull("forgotten after uninstall", get(open(f), "a"));
        } finally {
            f.delete();
        }
    }

    public void testDeleteGroupDeletesItsChannels() throws Exception {
        File f = newFile();
        try {
            Object s = open(f);
            call(s, "createGroup", 0, PKG, new NotificationChannelGroup("g", "Group"));
            NotificationChannel c = new NotificationChannel("a", "A", NotificationManager.IMPORTANCE_DEFAULT);
            c.setGroup("g");
            call(s, "create", 0, PKG, c);
            create(s, "b", "B", NotificationManager.IMPORTANCE_DEFAULT);
            call(s, "deleteGroup", 0, PKG, "g");
            assertNull("in group", get(s, "a"));
            assertNotNull("outside", get(s, "b"));
        } finally {
            f.delete();
        }
    }
}
