package jbr.ctxdiff;

import android.os.Parcel;
import android.os.Parcelable;

public class P implements Parcelable {
    final int a; final String b;
    P(int a, String b) { this.a = a; this.b = b; }
    public int describeContents() { return 0; }
    public void writeToParcel(Parcel d, int f) { d.writeInt(a); d.writeString(b); }
    public static final Creator<P> CREATOR = new Creator<P>() {
        public P createFromParcel(Parcel s) { return new P(s.readInt(), s.readString()); }
        public P[] newArray(int n) { return new P[n]; }
    };
    @Override public String toString() { return "P(" + a + "," + b + ")"; }
}
