/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package java.time.zone;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.NavigableMap;
import java.util.Set;
import java.util.TimeZone;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * jbr [J1b]: zone rules for java.time built from this platform's java.util.TimeZone (the ICU4J provider of Android 10 does not
 * exist here).  shortcut: transitions are sampled from TimeZone.getOffset() (weekly steps, bisected to the second) for
 * 1900-2100; the standard offset is the zone's current raw offset (historical standard-offset changes are not modelled) and no
 * "last rules" are produced (offsets are constant after 2100).  Upgrade path: read the tzdata binary directly.
 */
public class IcuZoneRulesProvider extends ZoneRulesProvider {
    private static final long START = -2208988800L;     // 1900-01-01T00:00:00Z
    private static final long END = 4102444800L;        // 2100-01-01T00:00:00Z
    private static final long STEP = 7L * 24 * 3600;

    private final ConcurrentHashMap<String, ZoneRules> cache = new ConcurrentHashMap<String, ZoneRules>();

    public IcuZoneRulesProvider() { }

    @Override
    protected Set<String> provideZoneIds() {
        return new HashSet<String>(Arrays.asList(TimeZone.getAvailableIDs()));
    }

    @Override
    protected ZoneRules provideRules(String zoneId, boolean forCaching) {
        ZoneRules r = cache.get(zoneId);
        if (r != null) return r;
        if (!provideZoneIds().contains(zoneId)) throw new ZoneRulesException("Unknown time-zone ID: " + zoneId);
        r = build(TimeZone.getTimeZone(zoneId));
        ZoneRules prev = cache.putIfAbsent(zoneId, r);
        return prev != null ? prev : r;
    }

    @Override
    protected NavigableMap<String, ZoneRules> provideVersions(String zoneId) {
        TreeMap<String, ZoneRules> m = new TreeMap<String, ZoneRules>();
        m.put("jbr", provideRules(zoneId, false));
        return m;
    }

    private static int offsetAt(TimeZone tz, long epochSecond) {
        return tz.getOffset(epochSecond * 1000L) / 1000;
    }

    private static ZoneRules build(TimeZone tz) {
        ZoneOffset standard = ZoneOffset.ofTotalSeconds(tz.getRawOffset() / 1000);
        int cur = offsetAt(tz, START);
        ZoneOffset base = ZoneOffset.ofTotalSeconds(cur);
        List<ZoneOffsetTransition> transitions = new ArrayList<ZoneOffsetTransition>();
        for (long t = START; t < END; t += STEP) {
            int next = offsetAt(tz, t + STEP);
            if (next != cur) {
                long lo = t, hi = t + STEP;                     // offsetAt(lo) == cur, offsetAt(hi) == next
                while (hi - lo > 1) {
                    long mid = lo + (hi - lo) / 2;   // not (lo+hi)>>>1: epoch seconds before 1970 are negative
                    if (offsetAt(tz, mid) == cur) lo = mid; else hi = mid;
                }
                ZoneOffset before = ZoneOffset.ofTotalSeconds(cur);
                ZoneOffset after = ZoneOffset.ofTotalSeconds(offsetAt(tz, hi));
                if (!before.equals(after)) {
                    transitions.add(new ZoneOffsetTransition(hi, before, after));
                    cur = after.getTotalSeconds();
                }
            }
        }
        return ZoneRules.of(standard, base,
                Collections.<ZoneOffsetTransition>emptyList(), transitions, Collections.<ZoneOffsetTransitionRule>emptyList());
    }
}
