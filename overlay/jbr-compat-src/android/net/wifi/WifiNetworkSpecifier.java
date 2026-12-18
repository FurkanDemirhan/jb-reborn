/* Hand-edited copy of the generated stub: concrete like the Android 10 class (apps instantiate it); overlay/jbr-compat-src wins. Licensed under the Apache License, Version 2.0. */

package android.net.wifi;

/**
 * jbr [compat stub]: Android API class added after 4.2.2, default behaviour only (see scripts/api-stubgen-classes.py).
 * @hide
 */
public class WifiNetworkSpecifier extends android.net.NetworkSpecifier implements android.os.Parcelable {
    public static final android.os.Parcelable.Creator<android.net.wifi.WifiNetworkSpecifier> CREATOR =
            new android.os.Parcelable.Creator<android.net.wifi.WifiNetworkSpecifier>() {
        public android.net.wifi.WifiNetworkSpecifier createFromParcel(android.os.Parcel in) { return new WifiNetworkSpecifier(); }
        public android.net.wifi.WifiNetworkSpecifier[] newArray(int size) { return new android.net.wifi.WifiNetworkSpecifier[size]; }
    };
    public int describeContents() { return 0; }
    public void writeToParcel(android.os.Parcel p0, int p1) {  }
    /**
     * jbr [compat stub]. @hide
     */
    public static final class Builder {
        public Builder() { }
        public android.net.wifi.WifiNetworkSpecifier build() { return null; }
        public android.net.wifi.WifiNetworkSpecifier.Builder setBssid(android.net.MacAddress p0) { return this; }
        public android.net.wifi.WifiNetworkSpecifier.Builder setBssidPattern(android.net.MacAddress p0, android.net.MacAddress p1) { return this; }
        public android.net.wifi.WifiNetworkSpecifier.Builder setIsEnhancedOpen(boolean p0) { return this; }
        public android.net.wifi.WifiNetworkSpecifier.Builder setIsHiddenSsid(boolean p0) { return this; }
        public android.net.wifi.WifiNetworkSpecifier.Builder setSsid(String p0) { return this; }
        public android.net.wifi.WifiNetworkSpecifier.Builder setSsidPattern(android.os.PatternMatcher p0) { return this; }
        public android.net.wifi.WifiNetworkSpecifier.Builder setWpa2EnterpriseConfig(android.net.wifi.WifiEnterpriseConfig p0) { return this; }
        public android.net.wifi.WifiNetworkSpecifier.Builder setWpa2Passphrase(String p0) { return this; }
        public android.net.wifi.WifiNetworkSpecifier.Builder setWpa3EnterpriseConfig(android.net.wifi.WifiEnterpriseConfig p0) { return this; }
        public android.net.wifi.WifiNetworkSpecifier.Builder setWpa3Passphrase(String p0) { return this; }
    }
    @Override public boolean satisfiedBy(android.net.NetworkSpecifier other) { return false; }
}
