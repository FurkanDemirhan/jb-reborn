/* Hand-edited copy of the generated stub: concrete like the Android 10 class (apps instantiate it); overlay/jbr-compat-src wins. Licensed under the Apache License, Version 2.0. */

package android.telephony;

/**
 * jbr [compat stub]: Android API class added after 4.2.2, default behaviour only (see scripts/api-stubgen-classes.py).
 * @hide
 */
public class CellSignalStrengthNr extends android.telephony.CellSignalStrength implements android.os.Parcelable {
    public static final android.os.Parcelable.Creator<android.telephony.CellSignalStrengthNr> CREATOR =
            new android.os.Parcelable.Creator<android.telephony.CellSignalStrengthNr>() {
        public android.telephony.CellSignalStrengthNr createFromParcel(android.os.Parcel in) { return new CellSignalStrengthNr(); }
        public android.telephony.CellSignalStrengthNr[] newArray(int size) { return new android.telephony.CellSignalStrengthNr[size]; }
    };
    public int describeContents() { return 0; }
    public int getAsuLevel() { return 0; }
    public int getCsiRsrp() { return 0; }
    public int getCsiRsrq() { return 0; }
    public int getCsiSinr() { return 0; }
    public int getDbm() { return 0; }
    public int getLevel() { return 0; }
    public int getSsRsrp() { return 0; }
    public int getSsRsrq() { return 0; }
    public int getSsSinr() { return 0; }
    public void writeToParcel(android.os.Parcel p0, int p1) {  }
    @Override public void setDefaultValues() { }
    @Override public android.telephony.CellSignalStrength copy() { return this; }
    @Override public boolean equals(Object o) { return this == o; }
    @Override public int hashCode() { return System.identityHashCode(this); }
}
