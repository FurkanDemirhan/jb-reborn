package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import android.os.IBinder;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

/** [AC197]: accessibility button callbacks and the keyboard switching binder call. */
public class SmallGapsTests {
    public void testAccessibilityButtonCallbacks() throws Exception {
        Class<?> type = Class.forName("android.accessibilityservice.AccessibilityButtonController");
        Class<?> callbackType = Class.forName(type.getName() + "$AccessibilityButtonCallback");
        Constructor<?> make = type.getDeclaredConstructor();
        make.setAccessible(true);
        Object controller = make.newInstance();
        final Method available = type.getMethod("isAccessibilityButtonAvailable");
        final Method event = type.getDeclaredMethod("jbrEvent", int.class);
        event.setAccessible(true);
        assertTrue("starts unavailable", !(Boolean) available.invoke(controller));
        event.invoke(controller, 1);
        assertTrue("available", (Boolean) available.invoke(controller));
        event.invoke(controller, 2);
        assertTrue("a click keeps it available", (Boolean) available.invoke(controller));
        event.invoke(controller, 0);
        assertTrue("unavailable again", !(Boolean) available.invoke(controller));
        // jbr [AC207]: the one-argument form needs the main looper, which app_process has none of
        type.getMethod("registerAccessibilityButtonCallback", callbackType, android.os.Handler.class)
                .invoke(controller, new Object[] { null, null });
        event.invoke(controller, 2);   // a null callback was not stored
    }

    public void testKeyboardSwitchingOfferAnswers() throws Exception {
        Object binder = Class.forName("android.os.ServiceManager").getMethod("getService", String.class)
                .invoke(null, "input_method");
        if (binder == null) return;
        Object service = Class.forName("com.android.internal.view.IInputMethodManager$Stub")
                .getMethod("asInterface", IBinder.class).invoke(null, binder);
        Object answer = Class.forName("com.android.internal.view.IInputMethodManager")
                .getMethod("jbrShouldOfferSwitching", IBinder.class).invoke(service, new Object[] { null });
        assertTrue("answers", answer instanceof Boolean);
    }
}
