/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.net.wifi.aware;

/** jbr [compat API 26], hand-written: Wi-Fi Aware is not supported on this platform. */
public class WifiAwareManager {
    public static final String ACTION_WIFI_AWARE_STATE_CHANGED = "android.net.wifi.aware.action.WIFI_AWARE_STATE_CHANGED";
    /** @hide */
    public WifiAwareManager() { }
    public boolean isAvailable() { return false; }
}
