/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package java.util.stream;

/**
 * jbr [J1]: replacement for the OpenJDK/ojluni Tripwire (which logs through sun.util.logging.PlatformLogger).
 * Boxing-in-primitive-streams diagnostics are disabled on this platform.
 */
final class Tripwire {
    /** Always false: the tripwire is a debugging aid. */
    static final boolean ENABLED = false;

    private Tripwire() { }

    static void trip(Class<?> trippingClass, String msg) {
        System.err.println(trippingClass.getName() + ": " + msg);
    }
}
