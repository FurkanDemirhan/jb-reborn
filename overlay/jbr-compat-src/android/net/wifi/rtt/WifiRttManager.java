/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.net.wifi.rtt;

/** jbr [compat API 28], hand-written: Wi-Fi RTT is not supported on this platform. */
public class WifiRttManager {
    public static final String ACTION_WIFI_RTT_STATE_CHANGED = "android.net.wifi.rtt.action.WIFI_RTT_STATE_CHANGED";
    /** @hide */
    public WifiRttManager() { }
    public boolean isAvailable() { return false; }
}
