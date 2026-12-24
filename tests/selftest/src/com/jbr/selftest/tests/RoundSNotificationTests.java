package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;
import static com.jbr.selftest.tests.RoundSDevice.ctx;
import static com.jbr.selftest.tests.RoundSDevice.ownPackage;
import static com.jbr.selftest.tests.RoundSDevice.providerContext;

import android.app.INotificationManager;
import android.app.Notification;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.content.ContentResolver;
import android.os.Process;
import android.os.ServiceManager;
import android.provider.Settings;

import java.util.List;
import java.util.Scanner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Apps silenced from the notification menu (AC141) and daily app usage (AC140). Run under 'su 1000'. */
public class RoundSNotificationTests {
    private static final String KEY = "jbr_silent_packages";
    private static final int SILENT = 0x40000000;    // NotificationManager.JBR_FLAG_SILENT
    private static final int ID = 0x4a4252;

    private static int postedFlags(String pkg) throws Exception {
        INotificationManager nm = INotificationManager.Stub.asInterface(ServiceManager.getService("notification"));
        Notification n = new Notification(android.R.drawable.ic_dialog_info, null, System.currentTimeMillis());
        n.setLatestEventInfo(ctx(), "JB-Reborn self-test", "goes away by itself", null);
        nm.enqueueNotificationWithTag(pkg, null, ID, n, new int[1], 0);
        try {
            String dump = new Scanner(Runtime.getRuntime().exec("dumpsys notification").getInputStream())
                    .useDelimiter("\\A").next();
            Matcher m = Pattern.compile("pkg=" + Pattern.quote(pkg) + " id=" + Integer.toHexString(ID)
                    + " .*?flags=0x([0-9a-f]+)", Pattern.DOTALL).matcher(dump);
            assertTrue("notification is listed", m.find());
            return (int) Long.parseLong(m.group(1), 16);
        } finally {
            nm.cancelNotificationWithTag(pkg, null, ID, 0);
        }
    }

    public void testSilencedAppPostsSilently() throws Exception {
        String pkg = ownPackage();
        if (Process.myUid() != Process.SYSTEM_UID) skip("needs uid 1000");
        ContentResolver r = providerContext().getContentResolver();
        String before = Settings.Secure.getString(r, KEY);
        try {
            Settings.Secure.putString(r, KEY, "");
            Thread.sleep(500);
            assertEquals("not silenced", 0, postedFlags(pkg) & SILENT);
            Settings.Secure.putString(r, KEY, "com.example.other," + pkg);
            Thread.sleep(500);
            assertEquals("silenced", SILENT, postedFlags(pkg) & SILENT);
        } finally {
            Settings.Secure.putString(r, KEY, before == null ? "" : before);
        }
    }

    public void testDailyUsageIsReported() throws Exception {
        ownPackage();
        long now = System.currentTimeMillis();
        List<UsageStats> stats = ((UsageStatsManager) ctx().getSystemService("usagestats"))
                .queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 24 * 3600 * 1000L, now);
        assertTrue("some app was used today", !stats.isEmpty());
        for (UsageStats s : stats) {
            assertTrue(s.getPackageName(), s.getTotalTimeInForeground() >= 0 && s.getLastTimeUsed() <= now + 60000);
        }
    }
}
