/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package android.security;

/**
 * jbr [compat API 23], hand-written. This platform has no network security config: cleartext traffic is permitted, as it
 * was for every app before API 28. OkHttp & co. call getInstance() reflectively, so it must never return null.
 */
public class NetworkSecurityPolicy {
    private static final NetworkSecurityPolicy INSTANCE = new NetworkSecurityPolicy();
    private NetworkSecurityPolicy() { }
    public static NetworkSecurityPolicy getInstance() { return INSTANCE; }
    public boolean isCleartextTrafficPermitted() { return true; }
    public boolean isCleartextTrafficPermitted(String hostname) { return true; }
}
