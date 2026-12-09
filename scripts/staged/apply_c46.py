#!/usr/bin/env python3
"""C46: fix for C35 — ColorStateList <item android:alpha> read with getAttributeFloatValue(), which throws "not a float!" when the
value is a reference (Material 3: android:alpha="@dimen/..." float dimen) or a theme attribute (?android:disabledAlpha)
-> LibreTube and microG (m3_default_color_secondary_text.xml) crashed. Now: @ref -> Resources.getValue float, ?attr -> inflating
theme (Resources.sJbrTheme), literal float -> as before; anything unresolvable -> 1.0 (never throws).
Apply when no build uses the tree; commit on jbr-dev in frameworks/base."""
import os
p = os.environ.get("JBR_ROOT", "/Volumes/Android-Source") + "/aosp-4.2.2/frameworks/base/core/java/android/content/res/ColorStateList.java"
s = open(p).read()
if "jbrAlpha(" in s: raise SystemExit("already applied")
old = "                    alphaMod = attrs.getAttributeFloatValue(i, 1.0f);   // jbr [compat API 23]"
assert old in s
s = s.replace(old, "                    alphaMod = jbrAlpha(r, attrs, i);   // jbr [compat API 23] (C46: refs and ?attr allowed)", 1)
helper = '''    /** jbr [C46]: android:alpha of an <item>: literal float, @dimen/@fraction float reference or ?attr theme attribute; 1.0 if unresolvable. */
    private static float jbrAlpha(Resources r, AttributeSet attrs, int i) {
        try {
            final TypedValue tv = new TypedValue();
            final int resId = attrs.getAttributeResourceValue(i, 0);
            if (resId != 0) {
                r.getValue(resId, tv, true);
                return tv.type == TypedValue.TYPE_FLOAT ? tv.getFloat() : 1.0f;
            }
            final String sv = attrs.getAttributeValue(i);
            if (sv != null && sv.startsWith("?")) {
                final Resources.Theme theme = Resources.sJbrTheme.get();
                if (theme != null && theme.resolveAttribute(Integer.parseInt(sv.substring(1)), tv, true)
                        && tv.type == TypedValue.TYPE_FLOAT) {
                    return tv.getFloat();
                }
                return 1.0f;
            }
            return attrs.getAttributeFloatValue(i, 1.0f);
        } catch (RuntimeException e) {
            return 1.0f;   // never fail inflation over an alpha modifier
        }
    }

    /** jbr [compat API 23]: "?<attr id>" '''
anchor = '    /** jbr [compat API 23]: "?<attr id>" '
assert anchor in s
s = s.replace(anchor, helper, 1)
open(p, "w").write(s); print("C46 applied")
