/* Hand-edited copy of the generated stub: concrete like the Android 10 class (apps instantiate it); overlay/jbr-compat-src wins. Licensed under the Apache License, Version 2.0. */

package android.net.wifi;

/**
 * jbr [compat API 29]: one Wi-Fi network an app asks to be connected to with ConnectivityManager.requestNetwork().
 * The user confirms; the whole phone then uses that network until the app releases the request. Open and WPA/WPA2
 * passphrase networks only (no enterprise, no WPA3, no BSSID matching on this platform).
 * @hide
 */
public class WifiNetworkSpecifier extends android.net.NetworkSpecifier implements android.os.Parcelable {
    public static final android.os.Parcelable.Creator<android.net.wifi.WifiNetworkSpecifier> CREATOR =
            new android.os.Parcelable.Creator<android.net.wifi.WifiNetworkSpecifier>() {
        public android.net.wifi.WifiNetworkSpecifier createFromParcel(android.os.Parcel in) {
            WifiNetworkSpecifier s = new WifiNetworkSpecifier();
            s.mSsid = in.readString();
            s.mPattern = in.readInt() == 0 ? null : android.os.PatternMatcher.CREATOR.createFromParcel(in);
            s.mPassphrase = in.readString();
            s.mHidden = in.readInt() != 0;
            s.mUnsupported = in.readInt() != 0;
            return s;
        }
        public android.net.wifi.WifiNetworkSpecifier[] newArray(int size) { return new android.net.wifi.WifiNetworkSpecifier[size]; }
    };
    private String mSsid;
    private android.os.PatternMatcher mPattern;
    private String mPassphrase;
    private boolean mHidden;
    private boolean mUnsupported;

    public int describeContents() { return 0; }
    public void writeToParcel(android.os.Parcel p0, int p1) {
        p0.writeString(mSsid);
        p0.writeInt(mPattern == null ? 0 : 1);
        if (mPattern != null) mPattern.writeToParcel(p0, p1);
        p0.writeString(mPassphrase);
        p0.writeInt(mHidden ? 1 : 0);
        p0.writeInt(mUnsupported ? 1 : 0);
    }

    /** The configuration to connect with, or null if this platform cannot; SSID null when a pattern is to be matched. @hide */
    public WifiConfiguration jbrConfig() {
        if (mUnsupported) return null;
        WifiConfiguration config = jbrConfig(mSsid, mPassphrase);
        config.hiddenSSID = mHidden;
        return config;
    }

    /** @hide */
    public android.os.PatternMatcher jbrPattern() { return mPattern; }

    static WifiConfiguration jbrConfig(String ssid, String passphrase) {
        WifiConfiguration config = new WifiConfiguration();
        if (ssid != null) config.SSID = "\"" + ssid + "\"";
        if (passphrase == null) {
            config.allowedKeyManagement.set(WifiConfiguration.KeyMgmt.NONE);
        } else {
            config.allowedKeyManagement.set(WifiConfiguration.KeyMgmt.WPA_PSK);
            config.preSharedKey = passphrase.matches("[0-9A-Fa-f]{64}") ? passphrase : "\"" + passphrase + "\"";
        }
        return config;
    }

    /**
     * jbr [compat stub]. @hide
     */
    public static final class Builder {
        private final WifiNetworkSpecifier mBuilt = new WifiNetworkSpecifier();
        public Builder() { }
        /** null when no network is named. */
        public android.net.wifi.WifiNetworkSpecifier build() {
            if (mBuilt.mSsid == null && mBuilt.mPattern == null) return null;
            WifiNetworkSpecifier s = new WifiNetworkSpecifier();
            s.mSsid = mBuilt.mSsid;
            s.mPattern = mBuilt.mPattern;
            s.mPassphrase = mBuilt.mPassphrase;
            s.mHidden = mBuilt.mHidden;
            s.mUnsupported = mBuilt.mUnsupported;
            return s;
        }
        public android.net.wifi.WifiNetworkSpecifier.Builder setBssid(android.net.MacAddress p0) { return this; }
        public android.net.wifi.WifiNetworkSpecifier.Builder setBssidPattern(android.net.MacAddress p0, android.net.MacAddress p1) { return this; }
        public android.net.wifi.WifiNetworkSpecifier.Builder setIsEnhancedOpen(boolean p0) { mBuilt.mUnsupported |= p0; return this; }
        public android.net.wifi.WifiNetworkSpecifier.Builder setIsHiddenSsid(boolean p0) { mBuilt.mHidden = p0; return this; }
        public android.net.wifi.WifiNetworkSpecifier.Builder setSsid(String p0) { mBuilt.mSsid = p0; return this; }
        public android.net.wifi.WifiNetworkSpecifier.Builder setSsidPattern(android.os.PatternMatcher p0) { mBuilt.mPattern = p0; return this; }
        public android.net.wifi.WifiNetworkSpecifier.Builder setWpa2EnterpriseConfig(android.net.wifi.WifiEnterpriseConfig p0) { mBuilt.mUnsupported = true; return this; }
        public android.net.wifi.WifiNetworkSpecifier.Builder setWpa2Passphrase(String p0) { mBuilt.mPassphrase = p0; return this; }
        public android.net.wifi.WifiNetworkSpecifier.Builder setWpa3EnterpriseConfig(android.net.wifi.WifiEnterpriseConfig p0) { mBuilt.mUnsupported = true; return this; }
        public android.net.wifi.WifiNetworkSpecifier.Builder setWpa3Passphrase(String p0) { mBuilt.mUnsupported = true; return this; }
    }
    @Override public boolean satisfiedBy(android.net.NetworkSpecifier other) { return false; }
}
