/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.icu.text;

import android.icu.impl.IcuNative;
import android.icu.util.ULocale;

import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** jbr [compat API 24]: skeletons and patterns from the device ICU4C udatpg. */
public class DateTimePatternGenerator implements android.icu.util.Freezable<DateTimePatternGenerator> {
    public static final int ERA = 0, YEAR = 1, QUARTER = 2, MONTH = 3, WEEK_OF_YEAR = 4, WEEK_OF_MONTH = 5,
            WEEKDAY = 6, DAY_OF_YEAR = 7, DAY_OF_WEEK_IN_MONTH = 8, DAY = 9, DAYPERIOD = 10, HOUR = 11,
            MINUTE = 12, SECOND = 13, FRACTIONAL_SECOND = 14, ZONE = 15;

    public static final class PatternInfo {
        public static final int OK = 0, BASE_CONFLICT = 1, CONFLICT = 2;
        public int status;
        public String conflictingPattern;
        public PatternInfo() {}
    }

    private final Locale mLocale;     // null for an empty generator
    private long mHandle;             // opened on first use
    private boolean mFrozen;

    private DateTimePatternGenerator(Locale l) { mLocale = l; }
    public static DateTimePatternGenerator getInstance() { return new DateTimePatternGenerator(Locale.getDefault()); }
    public static DateTimePatternGenerator getInstance(Locale l) { return new DateTimePatternGenerator(l); }
    public static DateTimePatternGenerator getInstance(ULocale l) { return new DateTimePatternGenerator(l.toLocale()); }
    public static DateTimePatternGenerator getEmptyInstance() { return new DateTimePatternGenerator((Locale) null); }

    private synchronized long handle() {
        if (mHandle == 0) mHandle = IcuNative.dtpgOpen(mLocale == null ? null : mLocale.toString());
        return mHandle;
    }

    private long modify() {
        if (mFrozen) throw new UnsupportedOperationException("Attempt to modify frozen object");
        return handle();
    }

    @Override
    protected void finalize() throws Throwable {
        try {
            if (mHandle != 0) IcuNative.dtpgClose(mHandle);
            mHandle = 0;
        } finally {
            super.finalize();
        }
    }

    public boolean isFrozen() { return mFrozen; }
    public DateTimePatternGenerator freeze() {
        mFrozen = true;
        return this;
    }
    public DateTimePatternGenerator cloneAsThawed() {
        DateTimePatternGenerator copy = new DateTimePatternGenerator(mLocale);
        copy.mHandle = IcuNative.dtpgClone(handle());
        return copy;
    }
    @Override
    public Object clone() { return mFrozen ? this : cloneAsThawed(); }

    public String getBestPattern(String skeleton) {
        synchronized (this) {
            // the platform helper until this generator needs its own state
            if (mHandle == 0 && mLocale != null) return libcore.icu.ICU.getBestDateTimePattern(skeleton, mLocale);
        }
        return IcuNative.dtpgBestPattern(handle(), skeleton);
    }

    public String getSkeleton(String pattern) { return IcuNative.dtpgSkeleton(handle(), pattern, false); }
    public String getBaseSkeleton(String pattern) { return IcuNative.dtpgSkeleton(handle(), pattern, true); }

    public DateTimePatternGenerator addPattern(String pattern, boolean override, PatternInfo returnInfo) {
        int[] status = new int[1];
        String conflicting = IcuNative.dtpgAddPattern(modify(), pattern, override, status);
        returnInfo.status = status[0];
        returnInfo.conflictingPattern = conflicting;
        return this;
    }

    public String replaceFieldTypes(String pattern, String skeleton) {
        return IcuNative.dtpgReplaceFieldTypes(handle(), pattern, skeleton);
    }

    public Map<String, String> getSkeletons(Map<String, String> result) {
        if (result == null) result = new LinkedHashMap<String, String>();
        for (String skeleton : IcuNative.dtpgSkeletons(handle(), false)) {
            String pattern = IcuNative.dtpgPatternForSkeleton(handle(), skeleton);
            if (pattern != null) result.put(skeleton, pattern);
        }
        return result;
    }

    public Set<String> getBaseSkeletons(Set<String> result) {
        if (result == null) result = new LinkedHashSet<String>();
        result.addAll(Arrays.asList(IcuNative.dtpgSkeletons(handle(), true)));
        return result;
    }

    private static int field(int field) {
        if (field < ERA || field > ZONE) throw new IllegalArgumentException("Invalid field " + field);
        return field;
    }

    public void setAppendItemFormat(int field, String value) { IcuNative.dtpgSet(modify(), IcuNative.APPEND_FORMAT, field(field), value); }
    public String getAppendItemFormat(int field) { return IcuNative.dtpgGet(handle(), IcuNative.APPEND_FORMAT, field(field)); }
    public void setAppendItemName(int field, String value) { IcuNative.dtpgSet(modify(), IcuNative.APPEND_NAME, field(field), value); }
    public String getAppendItemName(int field) { return IcuNative.dtpgGet(handle(), IcuNative.APPEND_NAME, field(field)); }
    public void setDateTimeFormat(String dateTimeFormat) { IcuNative.dtpgSet(modify(), IcuNative.DATE_TIME_FORMAT, 0, dateTimeFormat); }
    public String getDateTimeFormat() { return IcuNative.dtpgGet(handle(), IcuNative.DATE_TIME_FORMAT, 0); }
    public void setDecimal(String decimal) { IcuNative.dtpgSet(modify(), IcuNative.DECIMAL, 0, decimal); }
    public String getDecimal() { return IcuNative.dtpgGet(handle(), IcuNative.DECIMAL, 0); }

    public DateFormat.HourCycle getDefaultHourCycle() {
        return android.text.format.DateFormat.is24HourFormat(android.app.ActivityThread.currentApplication())
                ? DateFormat.HourCycle.HOUR_CYCLE_23 : DateFormat.HourCycle.HOUR_CYCLE_12;
    }
}
