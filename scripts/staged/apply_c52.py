#!/usr/bin/env python3
"""C52 (device report 2026-12-05, LibreTube v32.1 / Material 1.13): frameworks/base only.
1. View.isLayoutDirectionResolved() public (API 19; Material ShapeableImageView.onMeasure -> IllegalAccessError).
2. View.setFlags: dispatchVisibilityChanged only when attached (as Android 10) -- 4.2 called it from View.<init>, before the subclass
   constructor ran (Material LoadingIndicator.onVisibilityChanged NPE while inflating the Subscriptions tab).
3. AnimatorSet.playTogether(...) skips null animators (androidx ChangeBounds passes null -> NPE at AnimatorSet.java:134).
4. NEW android.icu.text.RelativeDateTimeFormatter (API 24), English-only, the subset apps use: getInstance(), format(double,
   Direction, RelativeUnit), format(Direction, AbsoluteUnit) (LibreTube SearchResultsAdapter NoClassDefFoundError).
5. Colour state lists whose items use ?attr colours/alphas (resolved through the inflating theme, compat API 23) are no longer kept in
   Resources' per-id cache: the first theme's colours were reused for every other theme (Material 3 text white-on-white in LibreTube
   Settings, blank BottomNavigation labels / chips). Cost: such lists are re-inflated per use (small XML; no measurable boot change).
6. AccessibilityNodeInfo.getExtras() (API 19) returns a real Bundle instead of null (androidx setPaneTitle NPE -> uiautomator dump /
   TalkBack crash in LibreTube). shortcut: extras are not parcelled to the accessibility service; parcel them if a service needs them.
Apply when no build runs; commit on jbr-dev in frameworks/base."""
import os
B = os.environ.get("JBR_ROOT", "/Volumes/Android-Source") + "/aosp-4.2.2/frameworks/base/"
J = B + "core/java/android/"
def patch(rel, pairs, tag):
    p = J + rel; s = open(p).read()
    if tag in s: print("already:", rel); return
    for old, new in pairs:
        assert s.count(old) == 1, (rel, old[:50], s.count(old)); s = s.replace(old, new)
    open(p, "w").write(s); print("patched:", rel)
patch("view/View.java", [
("""    private boolean isLayoutDirectionResolved() {""",
 """    public boolean isLayoutDirectionResolved() {   // jbr [C52]: public since API 19"""),
("""                mParent.invalidateChild(this, null);
            }
            dispatchVisibilityChanged(this, (flags & VISIBILITY_MASK));""",
 """                mParent.invalidateChild(this, null);
            }
            if (mAttachInfo != null) {   // jbr [C52]: as Android 10 -- never from View.<init> (subclass fields not set yet)
                dispatchVisibilityChanged(this, (flags & VISIBILITY_MASK));
            }""")], "jbr [C52]")
patch("animation/AnimatorSet.java", [
("""        if (items != null) {
            mNeedsSort = true;
            Builder builder = play(items[0]);
            for (int i = 1; i < items.length; ++i) {
                builder.with(items[i]);
            }
        }""",
 """        if (items != null) {
            mNeedsSort = true;
            Builder builder = null;
            for (Animator anim : items) {   // jbr [C52]: null entries are skipped (Android 10 tolerates them)
                if (anim == null) continue;
                if (builder == null) builder = play(anim); else builder.with(anim);
            }
        }"""),
("""            for (Animator anim : items) {
                if (builder == null) {""",
 """            for (Animator anim : items) {
                if (anim == null) continue;   // jbr [C52]
                if (builder == null) {""")], "jbr [C52]")
patch("content/res/ColorStateList.java", [
("""    private int mDefaultColor = 0xffff0000;""",
 """    private int mDefaultColor = 0xffff0000;
    /** jbr [C52]: some item used a ?attr colour/alpha -> theme dependent, Resources must not cache it per resource id. */
    boolean mJbrThemed;"""),
("""                        if (sv != null && sv.startsWith("?")) {""",
 """                        if (sv != null && sv.startsWith("?")) {
                            mJbrThemed = true;   // jbr [C52]"""),
("""                    alphaMod = jbrAlpha(r, attrs, i);""",
 """                    final String av = attrs.getAttributeValue(i);   // jbr [C52]
                    if (av != null && av.startsWith("?")) mJbrThemed = true;
                    alphaMod = jbrAlpha(r, attrs, i);""")], "jbr [C52]")
patch("content/res/Resources.java", [
("""        if (csl != null) {
            if (mPreloading) {
                if (verifyPreloadConfig(value, "color")) {""",
 """        if (csl != null && !csl.mJbrThemed) {   // jbr [C52]: theme-dependent lists are not cached per id
            if (mPreloading) {
                if (verifyPreloadConfig(value, "color")) {""")], "jbr [C52]")
patch("view/accessibility/AccessibilityNodeInfo.java", [
("""    public android.os.Bundle getExtras() { return null; }""",
 """    private android.os.Bundle mJbrExtras;   // jbr [C52]
    public android.os.Bundle getExtras() {
        if (mJbrExtras == null) mJbrExtras = new android.os.Bundle();
        return mJbrExtras;
    }"""),
("""    private void clear() {
""", """    private void clear() {
        mJbrExtras = null;   // jbr [C52]
""")], "jbr [C52]")
p = J + "icu/text/RelativeDateTimeFormatter.java"
if os.path.exists(p): print("already: RelativeDateTimeFormatter")
else:
    open(p, "w").write('''/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.icu.text;

import android.icu.util.ULocale;

import java.util.Locale;

/**
 * jbr [C52, compat API 24], hand-written subset: "in 3 days" / "3 days ago" / "yesterday".
 * shortcut: English only (any locale); use the ICU data in external/icu4c via JNI if apps need translated output.
 */
public final class RelativeDateTimeFormatter {
    public enum Style { LONG, SHORT, NARROW }
    public enum Direction { LAST_2, LAST, THIS, NEXT, NEXT_2, PLAIN }
    public enum RelativeUnit { SECONDS, MINUTES, HOURS, DAYS, WEEKS, MONTHS, YEARS }
    public enum AbsoluteUnit { SUNDAY, MONDAY, TUESDAY, WEDNESDAY, THURSDAY, FRIDAY, SATURDAY, DAY, WEEK, MONTH, YEAR, NOW }

    private RelativeDateTimeFormatter() { }

    public static RelativeDateTimeFormatter getInstance() { return new RelativeDateTimeFormatter(); }
    public static RelativeDateTimeFormatter getInstance(Locale locale) { return new RelativeDateTimeFormatter(); }
    public static RelativeDateTimeFormatter getInstance(ULocale locale) { return new RelativeDateTimeFormatter(); }

    public String format(double quantity, Direction direction, RelativeUnit unit) {
        if (direction != Direction.LAST && direction != Direction.NEXT) {
            throw new IllegalArgumentException("direction must be LAST or NEXT");
        }
        String n = quantity == Math.rint(quantity) && !Double.isInfinite(quantity)
                ? java.text.NumberFormat.getInstance(Locale.US).format((long) quantity) : java.text.NumberFormat.getInstance(Locale.US).format(quantity);
        String u = unit.name().toLowerCase(Locale.US);
        if (quantity == 1) u = u.substring(0, u.length() - 1);
        return direction == Direction.NEXT ? "in " + n + " " + u : n + " " + u + " ago";
    }

    public String format(Direction direction, AbsoluteUnit unit) {
        if (unit == AbsoluteUnit.NOW) return "now";
        if (unit == AbsoluteUnit.DAY) {
            switch (direction) {
                case LAST_2: return "2 days ago";
                case LAST: return "yesterday";
                case THIS: return "today";
                case NEXT: return "tomorrow";
                case NEXT_2: return "in 2 days";
                default: return "day";
            }
        }
        String u = unit.name().substring(0, 1) + unit.name().substring(1).toLowerCase(Locale.US);
        if (unit.ordinal() > AbsoluteUnit.SATURDAY.ordinal()) u = u.toLowerCase(Locale.US);
        switch (direction) {
            case LAST: return "last " + u;
            case THIS: return "this " + u;
            case NEXT: return "next " + u;
            default: return u;
        }
    }
}
'''); print("new: RelativeDateTimeFormatter")
