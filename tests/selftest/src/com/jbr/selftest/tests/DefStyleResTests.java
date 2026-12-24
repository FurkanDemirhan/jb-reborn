package com.jbr.selftest.tests;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.widget.TextView;

import static com.jbr.selftest.JbrCheck.*;

/** jbr [API 21]: the four-argument View constructors apply defStyleRes. */
public class DefStyleResTests {
    private static Context sContext;

    private static Context ctx() throws Exception {
        if (sContext == null) {
            if (android.os.Looper.getMainLooper() == null) android.os.Looper.prepareMainLooper();
            Class<?> at = Class.forName("android.app.ActivityThread");
            sContext = (Context) at.getMethod("getSystemContext").invoke(at.getMethod("systemMain").invoke(null));
        }
        return sContext;
    }

    private static <T> T make(Class<T> c, int defStyleRes) throws Exception {
        return c.getConstructor(Context.class, AttributeSet.class, int.class, int.class).newInstance(ctx(), null, 0, defStyleRes);
    }

    public void testViewTakesClickableFromDefStyleRes() throws Exception {
        assertFalse("no style", new View(ctx()).isClickable());
        assertTrue("Widget.Button style", make(View.class, android.R.style.Widget_Button).isClickable());
    }

    public void testTextViewTakesTextSizeFromDefStyleRes() throws Exception {
        float plain = make(TextView.class, 0).getTextSize();
        float large = make(TextView.class, android.R.style.TextAppearance_Large).getTextSize();
        assertTrue("large " + large + " vs plain " + plain, large > plain);
    }

    public void testThreeAndFourArgumentFormsAgreeWithoutAStyle() throws Exception {
        TextView three = TextView.class.getConstructor(Context.class, AttributeSet.class, int.class).newInstance(ctx(), null, 0);
        assertEquals("size", Float.valueOf(three.getTextSize()), Float.valueOf(make(TextView.class, 0).getTextSize()));
    }
}
