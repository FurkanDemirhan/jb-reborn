/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.view.autofill;

/** jbr [compat API 26], hand-written: value container for autofill (no autofill service exists on this platform). */
public final class AutofillValue {
    private final int mType;   // 1 text, 2 toggle, 3 list, 4 date
    private final Object mValue;
    private AutofillValue(int type, Object v) { mType = type; mValue = v; }

    public boolean isText() { return mType == 1; }
    public boolean isToggle() { return mType == 2; }
    public boolean isList() { return mType == 3; }
    public boolean isDate() { return mType == 4; }
    public CharSequence getTextValue() { if (!isText()) throw new IllegalStateException("value must be a text value, not type=" + mType); return (CharSequence) mValue; }
    public boolean getToggleValue() { if (!isToggle()) throw new IllegalStateException("value must be a toggle value, not type=" + mType); return (Boolean) mValue; }
    public int getListValue() { if (!isList()) throw new IllegalStateException("value must be a list value, not type=" + mType); return (Integer) mValue; }
    public long getDateValue() { if (!isDate()) throw new IllegalStateException("value must be a date value, not type=" + mType); return (Long) mValue; }

    public static AutofillValue forText(CharSequence text) { return text == null ? null : new AutofillValue(1, text); }
    public static AutofillValue forToggle(boolean toggle) { return new AutofillValue(2, Boolean.valueOf(toggle)); }
    public static AutofillValue forList(int index) { return new AutofillValue(3, Integer.valueOf(index)); }
    public static AutofillValue forDate(long date) { return new AutofillValue(4, Long.valueOf(date)); }

    @Override public int hashCode() { return mType + (mValue == null ? 0 : mValue.hashCode()); }
    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof AutofillValue)) return false;
        AutofillValue v = (AutofillValue) o;
        return mType == v.mType && (mValue == null ? v.mValue == null : mValue.toString().equals(String.valueOf(v.mValue)));
    }
    @Override public String toString() { return "[type=" + mType + ", value=" + mValue + "]"; }
}
