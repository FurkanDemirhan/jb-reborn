/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package java.time.format;

import java.util.Locale;

/** jbr [J1b]: replacement for the ICU-based ZoneName helper; zone ids are used as they are (no metazone mapping). */
class ZoneName {
    private ZoneName() { }

    public static String toZid(String zid, Locale locale) {
        return zid;
    }

    public static String toZid(String zid) {
        return zid;
    }
}
