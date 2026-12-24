/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package com.android.org.conscrypt;

import javax.net.ssl.SSLEngine;

/**
 * jbr [sTLS]: the switch between Conscrypt (default) and the 4.2 TLS stack, and the few things framework code needs.
 * Kill switch: "setprop persist.sys.jbr.tls legacy" and reboot (read once; app processes inherit zygote's value).
 *
 * @hide
 */
public final class JbrTls {
    // read at first use, not in a static initialiser, which dex2oat could run and freeze into the boot image
    private static Boolean enabled;

    private JbrTls() {
    }

    public static synchronized boolean isEnabled() {
        if (enabled == null) {
            enabled = !"legacy".equals(property("persist.sys.jbr.tls"));
        }
        return enabled;
    }

    private static Object property(String name) {
        try {   // libcore cannot see android.os at compile time
            return Class.forName("android.os.SystemProperties").getMethod("get", String.class).invoke(null, name);
        } catch (Throwable noAndroidRuntime) {
            return null;
        }
    }

    public static boolean isConscryptEngine(SSLEngine engine) {
        return Platform.unwrapEngine(engine) instanceof ConscryptEngine;
    }

    public static void setUseSessionTickets(SSLEngine engine, boolean useSessionTickets) {
        SSLEngine delegate = Platform.unwrapEngine(engine);
        if (delegate instanceof ConscryptEngine) {
            ((ConscryptEngine) delegate).setUseSessionTickets(useSessionTickets);
        }
    }
}
