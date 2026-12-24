package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;
import static com.jbr.selftest.tests.RoundSDevice.ctx;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.LauncherApps;
import android.content.pm.ResolveInfo;
import android.content.pm.ShortcutInfo;
import android.content.pm.ShortcutManager;
import android.os.Process;
import android.os.ServiceManager;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * The shortcut service. It refuses root, which owns no package: run the class under 'su 1000' (own package: Settings).
 * The create/update/remove tests run only when the package has no shortcuts of its own, and remove what they add.
 */
public class RoundSShortcutTests {
    private static final String PREFIX = "jbrselftest-";

    private static Context packageContext(String pkg) throws Exception {
        return ctx().createPackageContext(pkg, 0);
    }

    private static ShortcutManager manager(Context c) {
        return (ShortcutManager) c.getSystemService("shortcut");
    }

    /** A package that does not belong to the caller. */
    private static String foreignPackage() throws Exception {
        for (String p : new String[] { "com.android.phone", "com.android.mms", "com.android.settings" }) {
            try {
                if (ctx().getPackageManager().getApplicationInfo(p, 0).uid != Process.myUid()) return p;
            } catch (android.content.pm.PackageManager.NameNotFoundException e) { }
        }
        skip("no foreign package");
        return null;
    }

    private static Context publisher() throws Exception {
        String pkg = RoundSDevice.ownPackage();
        if (!RoundSDevice.hasLauncherActivity(pkg)) skip(pkg + " has no launcher activity: run under 'su 1000'");
        Context c = packageContext(pkg);
        ShortcutManager sm = manager(c);
        if (!sm.getDynamicShortcuts().isEmpty() || !sm.getManifestShortcuts().isEmpty()) {
            skip(pkg + " already has shortcuts, not touching them");
        }
        return c;
    }

    private static ShortcutInfo shortcut(Context c, int n, String label) {
        return new ShortcutInfo.Builder(c, PREFIX + n).setShortLabel(label)
                .setIntent(new Intent(Intent.ACTION_VIEW)).setRank(n).build();
    }

    private static List<ShortcutInfo> shortcuts(Context c, int from, int to) {
        List<ShortcutInfo> list = new ArrayList<>();
        for (int i = from; i < to; i++) list.add(shortcut(c, i, "s" + i));
        return list;
    }

    private static List<String> ids(ShortcutManager sm) {
        List<String> ids = new ArrayList<>();
        for (ShortcutInfo s : sm.getDynamicShortcuts()) ids.add(s.getId().substring(PREFIX.length()));
        return ids;
    }

    private static void cleanUp(ShortcutManager sm) {
        List<String> ids = new ArrayList<>();
        for (int i = 0; i < 101; i++) ids.add(PREFIX + i);
        sm.removeDynamicShortcuts(ids);
    }

    public void testServiceIsRegistered() {
        // without it ShortcutManager silently keeps shortcuts in the calling process
        assertNotNull("shortcut service", ServiceManager.getService("shortcut"));
    }

    public void testAnotherPackagesNameIsRefused() throws Exception {
        ShortcutManager sm = manager(packageContext(foreignPackage()));
        assertThrows("read as another package", SecurityException.class, () -> sm.getDynamicShortcuts());
    }

    public void testShortcutOfAnotherPackageIsRefused() throws Exception {
        Context c = publisher();
        ShortcutInfo foreign = shortcut(packageContext(foreignPackage()), 0, "x");
        try {
            assertThrows("package mismatch", SecurityException.class,
                    () -> manager(c).addDynamicShortcuts(Arrays.asList(foreign)));
            assertEquals("nothing stored", 0, ids(manager(c)).size());
        } finally {
            cleanUp(manager(c));
        }
    }

    public void testBadArgumentsAreRefusedAndStoreNothing() throws Exception {
        Context c = publisher();
        ShortcutManager sm = manager(c);
        String other = foreignPackage();
        Intent view = new Intent(Intent.ACTION_VIEW);
        try {
            assertThrows("foreign activity", IllegalStateException.class, () -> sm.addDynamicShortcuts(Arrays.asList(
                    new ShortcutInfo.Builder(c, PREFIX + 0).setShortLabel("x").setIntent(view)
                            .setActivity(new ComponentName(other, other + ".Main")).build())));
            assertThrows("no label", IllegalArgumentException.class, () -> sm.addDynamicShortcuts(Arrays.asList(
                    new ShortcutInfo.Builder(c, PREFIX + 0).setIntent(view).build())));
            assertThrows("no intent", IllegalArgumentException.class, () -> sm.addDynamicShortcuts(Arrays.asList(
                    new ShortcutInfo.Builder(c, PREFIX + 0).setShortLabel("x").build())));
            assertThrows("101 in one call", IllegalArgumentException.class,
                    () -> sm.setDynamicShortcuts(shortcuts(c, 0, 101)));
            assertEquals("nothing stored", 0, ids(sm).size());
        } finally {
            cleanUp(sm);
        }
    }

    public void testSetAddUpdateRemove() throws Exception {
        Context c = publisher();
        ShortcutManager sm = manager(c);
        try {
            assertTrue("set", sm.setDynamicShortcuts(shortcuts(c, 0, 2)));
            assertEquals("after set", Arrays.asList("0", "1"), ids(sm));
            assertTrue("add", sm.addDynamicShortcuts(shortcuts(c, 2, 3)));
            assertEquals("after add", Arrays.asList("0", "1", "2"), ids(sm));
            // update changes the label only of what exists and keeps the intent
            assertTrue("update", sm.updateShortcuts(Arrays.asList(
                    new ShortcutInfo.Builder(c, PREFIX + 1).setShortLabel("new").build(), shortcut(c, 9, "ghost"))));
            assertEquals("update adds nothing", Arrays.asList("0", "1", "2"), ids(sm));
            assertEquals("label", "new", sm.getDynamicShortcuts().get(1).getShortLabel().toString());
            sm.removeDynamicShortcuts(Arrays.asList(PREFIX + 1));
            assertEquals("after remove", Arrays.asList("0", "2"), ids(sm));
            assertTrue("set replaces", sm.setDynamicShortcuts(shortcuts(c, 3, 4)));
            assertEquals("after second set", Arrays.asList("3"), ids(sm));
            sm.removeAllDynamicShortcuts();
            assertEquals("after remove all", 0, ids(sm).size());
        } finally {
            cleanUp(sm);
        }
    }

    public void testDisableDropsAnUnpinnedShortcut() throws Exception {
        Context c = publisher();
        ShortcutManager sm = manager(c);
        try {
            assertTrue("set", sm.setDynamicShortcuts(shortcuts(c, 0, 2)));
            sm.disableShortcuts(Arrays.asList(PREFIX + 0), "gone");
            assertEquals("disabled one left", Arrays.asList("1"), ids(sm));
        } finally {
            cleanUp(sm);
        }
    }

    public void testLimitPerActivityRefusesTheWholeCall() throws Exception {
        Context c = publisher();
        ShortcutManager sm = manager(c);
        try {
            int max = sm.getMaxShortcutCountPerActivity();
            assertTrue("full set", sm.setDynamicShortcuts(shortcuts(c, 0, max)));
            assertThrows("one too many", IllegalArgumentException.class,
                    () -> sm.addDynamicShortcuts(shortcuts(c, max, max + 1)));
            assertEquals("unchanged", max, ids(sm).size());
        } finally {
            cleanUp(sm);
        }
    }

    public void testLauncherAppsIsClosedToANonLauncher() throws Exception {
        String pkg = RoundSDevice.ownPackage();
        ResolveInfo home = ctx().getPackageManager().resolveActivity(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME), 0x00010000 /* MATCH_DEFAULT_ONLY */);
        if (home != null && pkg.equals(home.activityInfo.packageName)) skip(pkg + " is the launcher");
        LauncherApps apps = (LauncherApps) packageContext(pkg).getSystemService("launcherapps");
        assertFalse("host permission", apps.hasShortcutHostPermission());
        assertThrows("query", SecurityException.class, () -> apps.getShortcuts(
                new LauncherApps.ShortcutQuery().setPackage(pkg).setQueryFlags(1), Process.myUserHandle()));
        // a package that does not exist, so that a missing check cannot unpin anything
        assertThrows("pin", SecurityException.class, () -> apps.pinShortcuts(
                "com.jbr.selftest.absent", new ArrayList<String>(), Process.myUserHandle()));
    }
}
