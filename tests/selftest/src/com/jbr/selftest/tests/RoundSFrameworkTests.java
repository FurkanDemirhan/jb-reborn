package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;
import static com.jbr.selftest.tests.RoundSDevice.ctx;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.accessibilityservice.GestureDescription;
import android.app.Activity;
import android.app.Dialog;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.PermissionInfo;
import android.graphics.Path;
import android.os.Parcel;
import android.os.Process;
import android.preference.PreferenceActivity;
import android.telecom.TelecomManager;
import android.view.Window;
import android.view.accessibility.AccessibilityEvent;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.List;

/** Framework and phone additions. Nothing is started, bound, sent or changed. */
public class RoundSFrameworkTests {

    // ---- PreferenceActivity fragment injection ----

    /**
     * In a system-uid process a fragment named by a caller that is not system is dropped (an activity without a token
     * has no known caller); app processes keep it. Run under 'su 1000' for the first half.
     */
    public void testForeignFragmentExtra() throws Exception {
        ctx();
        Method drop = PreferenceActivity.class.getDeclaredMethod("jbrDropForeignFragment", Intent.class);
        drop.setAccessible(true);
        Intent i = new Intent().putExtra(PreferenceActivity.EXTRA_SHOW_FRAGMENT, "com.android.settings.Anything");
        drop.invoke(new PreferenceActivity() { }, i);
        assertEquals("extra kept", Process.myUid() != Process.SYSTEM_UID,
                i.hasExtra(PreferenceActivity.EXTRA_SHOW_FRAGMENT));
    }

    // ---- accessibility ----

    private static GestureDescription.StrokeDescription stroke(long start, long duration) {
        Path p = new Path();
        p.moveTo(10, 20);
        p.lineTo(110, 220);
        return new GestureDescription.StrokeDescription(p, start, duration);
    }

    public void testGestureBuilderLimits() {
        assertThrows("empty gesture", IllegalStateException.class, () -> new GestureDescription.Builder().build());
        assertThrows("zero duration", IllegalArgumentException.class, () -> stroke(0, 0));
        assertThrows("negative start", IllegalArgumentException.class, () -> stroke(-1, 10));
        assertThrows("over 60 s", IllegalStateException.class,
                () -> new GestureDescription.Builder().addStroke(stroke(0, 60001)));
        GestureDescription.Builder b = new GestureDescription.Builder();
        for (int i = 0; i < GestureDescription.getMaxStrokeCount(); i++) b.addStroke(stroke(i, 1));
        assertThrows("one stroke too many", IllegalStateException.class, () -> b.addStroke(stroke(0, 1)));
        assertEquals("strokes kept", GestureDescription.getMaxStrokeCount(), b.build().getStrokeCount());
    }

    public void testGestureStepsFollowThePath() {
        GestureDescription g = new GestureDescription.Builder().addStroke(stroke(0, 300)).build();
        List<GestureDescription.GestureStep> steps =
                GestureDescription.MotionEventGenerator.getGestureStepsFromGestureDescription(g, 100);
        assertTrue("several steps", steps.size() >= 3);
        GestureDescription.TouchPoint first = steps.get(0).touchPoints[0];
        GestureDescription.GestureStep end = steps.get(steps.size() - 1);
        GestureDescription.TouchPoint last = end.touchPoints[0];
        assertTrue("starts the stroke", first.mIsStartOfPath);
        assertEquals("start x", 10, first.mX, 0.01);
        assertEquals("start y", 20, first.mY, 0.01);
        assertTrue("ends the stroke", last.mIsEndOfPath);
        assertEquals("end x", 110, last.mX, 0.01);
        assertEquals("end y", 220, last.mY, 0.01);
        assertEquals("end time", 300L, end.timeSinceGestureStart);
    }

    public void testDispatchGestureOfAnUnboundServiceReturnsFalse() throws Exception {
        ctx();
        AccessibilityService s = new AccessibilityService() {
            @Override public void onAccessibilityEvent(AccessibilityEvent event) { }
            @Override public void onInterrupt() { }
        };
        GestureDescription g = new GestureDescription.Builder().addStroke(stroke(0, 10)).build();
        assertFalse("not connected", s.dispatchGesture(g, null, null));
    }

    public void testCapabilitiesSurviveParcelling() throws Exception {
        AccessibilityServiceInfo info = new AccessibilityServiceInfo();
        info.notificationTimeout = 1234;
        Field f = AccessibilityServiceInfo.class.getDeclaredField("mJbrCapabilities");
        f.setAccessible(true);
        int caps = AccessibilityServiceInfo.CAPABILITY_CAN_PERFORM_GESTURES
                | AccessibilityServiceInfo.CAPABILITY_CAN_REQUEST_FILTER_KEY_EVENTS;
        f.setInt(info, caps);
        Parcel p = Parcel.obtain();
        try {
            info.writeToParcel(p, 0);
            p.setDataPosition(0);
            AccessibilityServiceInfo back = AccessibilityServiceInfo.CREATOR.createFromParcel(p);
            assertEquals("capabilities", caps, back.getCapabilities());
            assertEquals("timeout", 1234L, back.notificationTimeout);
            assertEquals("whole parcel read", 0, p.dataAvail());
        } finally {
            p.recycle();
        }
    }

    // ---- permissions ----

    private static int level(String permission) throws Exception {
        try {
            return ctx().getPackageManager().getPermissionInfo(permission, 0).protectionLevel;
        } catch (PackageManager.NameNotFoundException e) {
            fail("not declared: " + permission);
            return 0;
        }
    }

    public void testChooserTargetBindPermissionIsSignatureOnly() throws Exception {
        assertEquals("level", PermissionInfo.PROTECTION_SIGNATURE,
                level("android.permission.BIND_CHOOSER_TARGET_SERVICE"));
    }

    public void testRespondViaMessageIsProtectedAndHeldByPhone() throws Exception {
        String permission = "android.permission.SEND_RESPOND_VIA_MESSAGE";
        assertEquals("level", PermissionInfo.PROTECTION_SIGNATURE | PermissionInfo.PROTECTION_FLAG_SYSTEM,
                level(permission));
        PackageManager pm = ctx().getPackageManager();
        List<android.content.pm.ResolveInfo> services = pm.queryIntentServices(new Intent(
                "android.intent.action.RESPOND_VIA_MESSAGE", android.net.Uri.parse("smsto:")).setPackage("com.android.mms"), 0);
        assertFalse("Mms has the quick response service", services.isEmpty());
        assertEquals("service permission", permission, services.get(0).serviceInfo.permission);
        assertEquals("Phone may send", PackageManager.PERMISSION_GRANTED,
                pm.checkPermission(permission, "com.android.phone"));
    }

    // ---- API points ----

    /** A missing implementation is an AbstractMethodError in any wrapper that forwards the call. */
    public void testActivityAndDialogImplementAllOfWindowCallback() throws Exception {
        for (Method m : Window.Callback.class.getMethods()) {
            for (Class<?> c : new Class<?>[] { Activity.class, Dialog.class }) {
                Method impl = c.getMethod(m.getName(), m.getParameterTypes());
                assertFalse(c.getSimpleName() + "." + m.getName() + " is abstract",
                        Modifier.isAbstract(impl.getModifiers()));
            }
        }
        Window.Callback.class.getMethod("onPointerCaptureChanged", boolean.class);
        Window.Callback.class.getMethod("onProvideKeyboardShortcuts", List.class, android.view.Menu.class, int.class);
    }

    public void testManageBlockedNumbersIntentResolves() throws Exception {
        TelecomManager telecom = (TelecomManager) ctx().getSystemService("telecom");
        Intent i = telecom.createManageBlockedNumbersIntent();
        assertNotNull("activity", ctx().getPackageManager().resolveActivity(i, 0));
    }

    public void testPinWidgetSupportQueryDoesNotThrow() throws Exception {
        // the service checks the package name against the caller, so this needs a package of this uid
        AppWidgetManager.getInstance(ctx().createPackageContext(RoundSDevice.ownPackage(), 0))
                .isRequestPinAppWidgetSupported();
    }
}
