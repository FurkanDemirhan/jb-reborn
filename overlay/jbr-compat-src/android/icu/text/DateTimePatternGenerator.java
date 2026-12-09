/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.icu.text;

import android.icu.util.ULocale;
import java.util.Locale;

/** jbr [compat API 24], hand-written: skeleton -> pattern by inserting separators (no CLDR data on this platform). */
public class DateTimePatternGenerator {
    private final Locale mLocale;
    private DateTimePatternGenerator(Locale l) { mLocale = l; }
    public static DateTimePatternGenerator getInstance() { return new DateTimePatternGenerator(Locale.getDefault()); }
    public static DateTimePatternGenerator getInstance(Locale l) { return new DateTimePatternGenerator(l); }
    public static DateTimePatternGenerator getInstance(ULocale l) { return new DateTimePatternGenerator(l.toLocale()); }
    public String getBestPattern(String skeleton) { return bestPattern(skeleton); }
    public DateFormat.HourCycle getDefaultHourCycle() {
        return android.text.format.DateFormat.is24HourFormat(android.app.ActivityThread.currentApplication())
                ? DateFormat.HourCycle.HOUR_CYCLE_23 : DateFormat.HourCycle.HOUR_CYCLE_12;
    }

    /** "yMMMd" -> "MMM d, y", "Hm" -> "HH:mm", "jm" -> "h:mm a" style: group runs, put date fields first, time fields after. */
    static String bestPattern(String skeleton) {
        StringBuilder date = new StringBuilder(), time = new StringBuilder();
        boolean ampm = false;
        int i = 0;
        while (i < skeleton.length()) {
            char c = skeleton.charAt(i); int j = i; while (j < skeleton.length() && skeleton.charAt(j) == c) j++;
            String run = skeleton.substring(i, j); i = j;
            switch (c) {
                case 'u': run = run.replace('u', 'y'); c = 'y';   // 'u' (extended year) -> 'y'
                case 'y': case 'M': case 'L': case 'd': case 'E': case 'c':
                    if (date.length() > 0) date.append(c == 'y' ? ", " : " ");
                    date.append(c == 'L' ? run.replace('L', 'M') : c == 'c' ? run.replace('c', 'E') : run); break;
                case 'j': case 'h': case 'H': case 'k': case 'K':
                    if (c == 'j') { boolean h24 = false; try { h24 = android.text.format.DateFormat.is24HourFormat(android.app.ActivityThread.currentApplication()); } catch (RuntimeException e) { } run = run.replace('j', h24 ? 'H' : 'h'); c = run.charAt(0); }
                    if (c == 'h' || c == 'K') ampm = true;
                    time.append(c == 'H' && run.length() == 1 ? "HH" : run); break;
                case 'm': case 's':
                    time.append(':').append(run.length() == 1 ? run + run : run); break;
                case 'a': ampm = true; break;
                default: break;
            }
        }
        String t = time.toString(); if (t.startsWith(":")) t = t.substring(1);
        if (ampm && t.length() > 0) t += " a";
        return date.length() > 0 && t.length() > 0 ? date + " " + t : date.length() > 0 ? date.toString() : t;
    }
}
