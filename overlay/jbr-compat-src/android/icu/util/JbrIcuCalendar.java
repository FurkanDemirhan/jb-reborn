/* jbr [compat API 24], hand-written: a java.util.Calendar computed by ICU4C ucal (Hebrew, Islamic, Chinese...). */
package android.icu.util;

import android.icu.impl.IcuNative;
import java.util.ArrayList;
import java.util.Locale;

/**
 * java.util.Calendar.clear() is final, so a cleared field is seen through isSet: between operations every java field is
 * marked set.
 *
 */
public final class JbrIcuCalendar extends java.util.Calendar {
    private static final long serialVersionUID = 1L;
    // UCalendarLimitType
    private static final int MIN = 0, MAX = 1, GREATEST_MIN = 2, LEAST_MAX = 3, ACTUAL_MIN = 4, ACTUAL_MAX = 5;

    private String mType;
    private final Locale mLocale;
    private ArrayList<int[]> mPending = new ArrayList<int[]>();
    private transient long mCal;

    JbrIcuCalendar(String type, java.util.TimeZone zone, Locale locale) {
        super(zone, locale);
        mType = type;
        mLocale = locale;
        setTimeInMillis(System.currentTimeMillis());
    }

    /** The CLDR calendar type. */
    public String type() { return mType; }

    void setType(String type) {
        sync();
        mType = type;
        close();
    }

    private void close() {
        if (mCal != 0) IcuNative.calClose(mCal);
        mCal = 0;
    }

    @Override protected void finalize() throws Throwable {
        try {
            close();
        } finally {
            super.finalize();
        }
    }

    private long handle() {
        if (mCal == 0) mCal = IcuNative.calOpen(getTimeZone().getID(), mLocale.toString() + "@calendar=" + mType);
        IcuNative.calAttributes(mCal, isLenient(), getFirstDayOfWeek(), getMinimalDaysInFirstWeek());
        return mCal;
    }

    private void markSet() {
        for (int i = 0; i < FIELD_COUNT; i++) isSet[i] = true;
        mPending.clear();
        isTimeSet = true;
    }

    /** Resolves fields that were set or cleared since the last read, and leaves the handle at the current time. */
    private long sync() {
        long cal = handle();
        IcuNative.calSetMillis(cal, time);
        boolean changed = !mPending.isEmpty();
        ArrayList<int[]> sets = new ArrayList<int[]>();
        boolean[] pending = new boolean[FIELD_COUNT];
        for (int[] p : mPending) {
            if (p[0] >= FIELD_COUNT) {
                sets.add(p);
            } else if (isSet[p[0]]) {
                sets.add(p);
                pending[p[0]] = true;
            }
        }
        boolean all = true;
        for (int i = 0; i < FIELD_COUNT; i++) {
            if (!pending[i] && isSet[i]) all = false;
        }
        boolean cleared = false;
        for (int i = 0; i < FIELD_COUNT; i++) cleared |= !isSet[i];
        if (cleared) {
            changed = true;
            if (all) {
                IcuNative.calClear(cal, -1);
            } else {
                for (int i = 0; i < FIELD_COUNT; i++) {
                    if (!isSet[i]) IcuNative.calClear(cal, i);
                }
            }
        }
        if (changed) {
            for (int[] p : sets) IcuNative.calSet(cal, p[0], p[1]);
            time = (long) IcuNative.calGetMillis(cal);
            markSet();
            IcuNative.calSetMillis(cal, time);
        }
        return cal;
    }

    @Override public int get(int field) { return IcuNative.calGet(sync(), field); }

    @Override public void set(int field, int value) {
        if (field < FIELD_COUNT) super.set(field, value);
        mPending.add(new int[] { field, value });
    }

    @Override public long getTimeInMillis() {
        sync();
        return time;
    }

    @Override public void setTimeInMillis(long millis) {
        time = millis;
        markSet();
    }

    @Override public void setTimeZone(java.util.TimeZone zone) {
        if (mPending != null) {     // null while the superclass constructor runs
            sync();
            close();
        }
        super.setTimeZone(zone);
    }

    @Override protected void computeTime() { sync(); }
    @Override protected void computeFields() { }

    private void change(int field, int amount, boolean roll) {
        long cal = sync();
        IcuNative.calAdd(cal, field, amount, roll);
        time = (long) IcuNative.calGetMillis(cal);
        markSet();
    }
    @Override public void add(int field, int amount) { change(field, amount, false); }
    @Override public void roll(int field, int amount) { change(field, amount, true); }
    @Override public void roll(int field, boolean up) { change(field, up ? 1 : -1, true); }

    private int limit(int field, int type) { return IcuNative.calLimit(sync(), field, type); }
    @Override public int getMinimum(int field) { return limit(field, MIN); }
    @Override public int getMaximum(int field) { return limit(field, MAX); }
    @Override public int getGreatestMinimum(int field) { return limit(field, GREATEST_MIN); }
    @Override public int getLeastMaximum(int field) { return limit(field, LEAST_MAX); }
    @Override public int getActualMinimum(int field) { return limit(field, ACTUAL_MIN); }
    @Override public int getActualMaximum(int field) { return limit(field, ACTUAL_MAX); }

    @Override public Object clone() {
        sync();
        JbrIcuCalendar c = (JbrIcuCalendar) super.clone();
        c.mPending = new ArrayList<int[]>();
        c.mCal = 0;
        return c;
    }
}
