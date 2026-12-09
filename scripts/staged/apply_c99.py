#!/usr/bin/env python3
"""C99: center keyguard lockscreen clock/date and fit cleanly inside GT-I8200Q's 112 px small status container (docs/04 AC78).
On 480x800 hdpi (sw320dp x 533dp), KeyguardWidgetFrame small height above KeyguardSecurityContainer (400dp) is only 112 px.
Stock layout_gravity=right + marginEnd=16dp pushed the clock right while "Charging, %" below was centered, and 75dp font
clipped @+id/date completely off the bottom. Centering horizontally, sizing clock=42dp / date=14dp, setting includeFontPadding=false,
and marginTop=-4dp on portrait status area keeps both Clock and Date centered and unclipped above Charging status.
Apply when no build runs; commit on jbr-dev in frameworks/base."""
import os

R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
RES = R + "/aosp-4.2.2/frameworks/base/core/res/res/"


def patch(path, pairs, marker):
    s = open(path).read()
    if marker in s:
        print("already:", os.path.relpath(path, RES))
        return
    for old, new in pairs:
        assert s.count(old) == 1, (os.path.relpath(path, RES), old[:70], s.count(old))
        s = s.replace(old, new)
    open(path, "w").write(s)
    print("patched:", os.path.relpath(path, RES))


patch(RES + "layout/keyguard_status_view.xml", [(
    """            <com.android.internal.policy.impl.keyguard.ClockView
                android:id="@+id/clock_view"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_marginEnd="@dimen/kg_status_line_font_right_margin"
                android:layout_gravity="right">

                <TextView android:id="@+id/clock_text"
                          android:layout_width="wrap_content"
                          android:layout_height="wrap_content"
                          android:singleLine="true"
                          android:ellipsize="none"
                          android:textSize="@dimen/kg_status_clock_font_size\"""",
    """            <com.android.internal.policy.impl.keyguard.ClockView
                android:id="@+id/clock_view"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_gravity="center_horizontal">

                <TextView android:id="@+id/clock_text"
                          android:layout_width="wrap_content"
                          android:layout_height="wrap_content"
                          android:singleLine="true"
                          android:ellipsize="none"
                          android:includeFontPadding="false"
                          android:textSize="@dimen/kg_status_clock_font_size\"""",
)], 'android:includeFontPadding="false"')

patch(RES + "layout-port/keyguard_status_area.xml", [(
    """    android:id="@+id/keyguard_status_area"
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:layout_gravity="right"
    android:orientation="vertical">

    <LinearLayout
        android:orientation="horizontal"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_marginTop="0dp"
        android:layout_gravity="right">
        <TextView
            android:id="@+id/date"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_marginEnd="@dimen/kg_status_line_font_right_margin"
            android:singleLine="true"
            android:ellipsize="marquee"
            android:textAppearance="?android:attr/textAppearanceMedium"
            android:textSize="@dimen/kg_status_date_font_size"
            />

        <TextView
            android:id="@+id/alarm_status"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_marginEnd="@dimen/kg_status_line_font_right_margin"
            android:singleLine="true\"""",
    """    android:id="@+id/keyguard_status_area"
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:layout_marginTop="-4dp"
    android:layout_gravity="center_horizontal"
    android:orientation="vertical">

    <LinearLayout
        android:orientation="horizontal"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_marginTop="0dp"
        android:layout_gravity="center_horizontal">
        <TextView
            android:id="@+id/date"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:includeFontPadding="false"
            android:singleLine="true"
            android:ellipsize="marquee"
            android:textAppearance="?android:attr/textAppearanceMedium"
            android:textSize="@dimen/kg_status_date_font_size"
            />

        <TextView
            android:id="@+id/alarm_status"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:includeFontPadding="false"
            android:layout_marginStart="8dp"
            android:singleLine="true\"""",
)], 'android:layout_marginTop="-4dp"')

patch(RES + "layout-land/keyguard_status_area.xml", [(
    """    android:id="@+id/keyguard_status_area"
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:layout_gravity="end"
    android:layout_marginTop="-16dp"
    android:orientation="vertical">

    <TextView
        android:id="@+id/date"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_gravity="end"
        android:layout_marginEnd="@dimen/kg_status_line_font_right_margin"
        android:singleLine="true"
        android:ellipsize="marquee"
        android:textAppearance="?android:attr/textAppearanceMedium"
        android:textSize="@dimen/kg_status_date_font_size"
        />

    <TextView
        android:id="@+id/alarm_status"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_gravity="end"
        android:layout_marginTop="28dp"
        android:layout_marginEnd="@dimen/kg_status_line_font_right_margin\"""",
    """    android:id="@+id/keyguard_status_area"
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:layout_gravity="center_horizontal"
    android:orientation="vertical">

    <TextView
        android:id="@+id/date"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_gravity="center_horizontal"
        android:singleLine="true"
        android:ellipsize="marquee"
        android:textAppearance="?android:attr/textAppearanceMedium"
        android:textSize="@dimen/kg_status_date_font_size"
        />

    <TextView
        android:id="@+id/alarm_status"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_gravity="center_horizontal"
        android:layout_marginTop="4dp\"""",
)], 'android:layout_gravity="center_horizontal"')

patch(RES + "values/dimens.xml", [(
    """    <!-- Size of the clock font in keyguard's status view -->
    <dimen name="kg_status_clock_font_size">75dp</dimen>

    <!-- Size of the date font in keyguard's status view  -->
    <dimen name="kg_status_date_font_size">15dp</dimen>""",
    """    <!-- Size of the clock font in keyguard's status view -->
    <dimen name="kg_status_clock_font_size">42dp</dimen>

    <!-- Size of the date font in keyguard's status view  -->
    <dimen name="kg_status_date_font_size">14dp</dimen>""",
)], '<dimen name="kg_status_clock_font_size">42dp</dimen>')
