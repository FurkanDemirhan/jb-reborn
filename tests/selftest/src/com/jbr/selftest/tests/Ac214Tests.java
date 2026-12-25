package com.jbr.selftest.tests;

import android.app.AutomaticZenRule;
import android.app.job.JbrJobScheduler;
import android.app.job.JobInfo;
import android.app.usage.UsageStatsManager;
import android.content.ComponentName;
import android.net.Uri;
import android.os.Parcel;
import android.os.PersistableBundle;

import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.TimeZone;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertTrue;

/** [AC214] backoff, periodic windows, standby buckets, Do not disturb schedules, the stored form of a job. */
public class Ac214Tests {
    public void testBackoff() throws Exception {
        assertEquals("linear", 90000L, JbrJobScheduler.backoff(30000, JobInfo.BACKOFF_POLICY_LINEAR, 3));
        assertEquals("exponential", 120000L, JbrJobScheduler.backoff(30000, JobInfo.BACKOFF_POLICY_EXPONENTIAL, 3));
        assertEquals("floor", 10000L, JbrJobScheduler.backoff(1, JobInfo.BACKOFF_POLICY_EXPONENTIAL, 1));
        assertEquals("ceiling", JobInfo.MAX_BACKOFF_DELAY_MILLIS,
                JbrJobScheduler.backoff(30000, JobInfo.BACKOFF_POLICY_EXPONENTIAL, 200));
    }

    public void testPeriodicWindows() throws Exception {
        final long hour = 3600000, min = 60000;
        long[] n = JbrJobScheduler.nextPeriod(0, hour, 10 * min, 55 * min);
        assertEquals("next period", hour, n[0]);
        assertEquals("due at the flex window", 2 * hour - 10 * min, n[1]);
        n = JbrJobScheduler.nextPeriod(0, hour, hour, 10 * hour);
        assertEquals("after a long sleep the period starts now", 10 * hour, n[0]);
        assertEquals("no flex: due at once", 10 * hour, n[1]);
    }

    public void testBuckets() throws Exception {
        final long hour = 3600000;
        assertEquals(UsageStatsManager.STANDBY_BUCKET_ACTIVE, UsageStatsManager.jbrBucket(11 * hour));
        assertEquals(UsageStatsManager.STANDBY_BUCKET_WORKING_SET, UsageStatsManager.jbrBucket(12 * hour));
        assertEquals(UsageStatsManager.STANDBY_BUCKET_FREQUENT, UsageStatsManager.jbrBucket(24 * hour));
        assertEquals(UsageStatsManager.STANDBY_BUCKET_RARE, UsageStatsManager.jbrBucket(48 * hour));
        assertEquals("job window", 8 * hour, JbrJobScheduler.bucketWindow(UsageStatsManager.STANDBY_BUCKET_FREQUENT));
    }

    private static Calendar at(String zone, int y, int m, int d, int h, int min) {
        final Calendar c = new GregorianCalendar(TimeZone.getTimeZone(zone));
        c.clear();
        c.set(y, m - 1, d, h, min);
        return c;
    }

    private static boolean active(Uri rule, int day, int h, int min) {   // December 2026; the 25th is a Friday
        return AutomaticZenRule.jbrScheduleActive(rule, at("GMT", 2026, 12, day, h, min));
    }

    public void testScheduleOverMidnight() throws Exception {
        final Uri friday = Uri.parse("condition://android/schedule?days=6&start=22.0&end=7.0");
        assertTrue("is a schedule", AutomaticZenRule.jbrIsSchedule(friday));
        assertFalse("before", active(friday, 25, 21, 59));
        assertTrue("start", active(friday, 25, 22, 0));
        assertTrue("saturday morning belongs to friday", active(friday, 26, 6, 59));
        assertFalse("end", active(friday, 26, 7, 0));
        assertFalse("saturday evening", active(friday, 26, 23, 0));
        assertFalse("friday morning", active(friday, 25, 6, 0));
        assertFalse("broken", active(Uri.parse("condition://android/schedule?days=6&start=x&end=7.0"), 25, 23, 0));
    }

    public void testScheduleOverDaylightSaving() throws Exception {
        final Uri night = Uri.parse("condition://android/schedule?days=1.2.3.4.5.6.7&start=2.30&end=7.0");
        final String zone = "Europe/Berlin";   // 29 March 2026: 02:00 jumps to 03:00
        final Calendar before = at(zone, 2026, 3, 29, 1, 0);
        final long next = AutomaticZenRule.jbrNextBoundary(night, before);
        assertTrue("a boundary that does not exist still comes, within two hours",
                next > before.getTimeInMillis() && next - before.getTimeInMillis() <= 2 * 3600000L);
        final Calendar then = (Calendar) before.clone();
        then.setTimeInMillis(next);
        assertTrue("active there", AutomaticZenRule.jbrScheduleActive(night, then));
        final Uri evening = Uri.parse("condition://android/schedule?days=1.2.3.4.5.6.7&start=22.0&end=7.0");
        final Calendar late = at(zone, 2026, 3, 28, 23, 0);
        assertEquals("7:00 stays 7:00 by the wall clock: the night is an hour short", 7 * 3600000L,
                AutomaticZenRule.jbrNextBoundary(evening, late) - late.getTimeInMillis());
    }

    public void testJobKeepsEverythingInItsStoredForm() throws Exception {
        final PersistableBundle extras = new PersistableBundle();
        extras.putString("k", "v");
        final JobInfo job = new JobInfo.Builder(7, new ComponentName("a.b", "a.b.C")).setExtras(extras)
                .setRequiresCharging(true).setRequiresStorageNotLow(true).setPersisted(true)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_UNMETERED).build();
        final Parcel p = Parcel.obtain();
        job.writeToParcel(p, 0);
        p.setDataPosition(0);
        final JobInfo back = JobInfo.CREATOR.createFromParcel(p);
        p.recycle();
        assertEquals("v", back.getExtras().getString("k"));
        assertTrue("charging", back.isRequireCharging() && back.isRequireStorageNotLow() && back.isPersisted());
        assertFalse("idle", back.isRequireDeviceIdle());
        assertEquals(JobInfo.NETWORK_TYPE_UNMETERED, back.getNetworkType());
    }
}
