/* Hand-edited copy of the generated stub; overlay/jbr-compat-src wins. Licensed under the Apache License, Version 2.0. */

package android.net.wifi;

/**
 * jbr [compat API 29]: a network an app suggests. Once the user allows the app, WifiService saves it like a network
 * the user added, unless one of that name is saved already. Open and WPA/WPA2 passphrase networks only.
 * @hide
 */
public final class WifiNetworkSuggestion implements android.os.Parcelable {
    public static final android.os.Parcelable.Creator<android.net.wifi.WifiNetworkSuggestion> CREATOR =
            new android.os.Parcelable.Creator<android.net.wifi.WifiNetworkSuggestion>() {
        public android.net.wifi.WifiNetworkSuggestion createFromParcel(android.os.Parcel in) { return new WifiNetworkSuggestion(in); }
        public android.net.wifi.WifiNetworkSuggestion[] newArray(int size) { return new android.net.wifi.WifiNetworkSuggestion[size]; }
    };
    private final String mSsid;
    private final String mPassphrase;
    private final boolean mHidden;
    private final boolean mUnsupported;

    private WifiNetworkSuggestion(String ssid, String passphrase, boolean hidden, boolean unsupported) {
        mSsid = ssid;
        mPassphrase = passphrase;
        mHidden = hidden;
        mUnsupported = unsupported;
    }
    private WifiNetworkSuggestion(android.os.Parcel in) {
        this(in.readString(), in.readString(), in.readInt() != 0, in.readInt() != 0);
    }
    public int describeContents() { return 0; }
    public void writeToParcel(android.os.Parcel p0, int p1) {
        p0.writeString(mSsid);
        p0.writeString(mPassphrase);
        p0.writeInt(mHidden ? 1 : 0);
        p0.writeInt(mUnsupported ? 1 : 0);
    }

    /** null when this platform cannot use the suggestion. */
    WifiConfiguration jbrConfig() {
        if (mUnsupported || mSsid == null) return null;
        WifiConfiguration config = WifiNetworkSpecifier.jbrConfig(mSsid, mPassphrase);
        config.hiddenSSID = mHidden;
        return config;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof WifiNetworkSuggestion)) return false;
        WifiNetworkSuggestion s = (WifiNetworkSuggestion) o;
        return android.text.TextUtils.equals(mSsid, s.mSsid) && (mPassphrase == null) == (s.mPassphrase == null);
    }

    @Override
    public int hashCode() {
        return mSsid == null ? 0 : mSsid.hashCode();
    }

    /**
     * jbr [compat stub]. @hide
     */
    public static final class Builder {
        private String mSsid;
        private String mPassphrase;
        private boolean mHidden;
        private boolean mUnsupported;
        public Builder() { }
        public android.net.wifi.WifiNetworkSuggestion build() { return new WifiNetworkSuggestion(mSsid, mPassphrase, mHidden, mUnsupported); }
        public android.net.wifi.WifiNetworkSuggestion.Builder setBssid(android.net.MacAddress p0) { return this; }
        public android.net.wifi.WifiNetworkSuggestion.Builder setIsAppInteractionRequired(boolean p0) { return this; }
        public android.net.wifi.WifiNetworkSuggestion.Builder setIsEnhancedOpen(boolean p0) { mUnsupported |= p0; return this; }
        public android.net.wifi.WifiNetworkSuggestion.Builder setIsHiddenSsid(boolean p0) { mHidden = p0; return this; }
        public android.net.wifi.WifiNetworkSuggestion.Builder setIsMetered(boolean p0) { return this; }
        public android.net.wifi.WifiNetworkSuggestion.Builder setIsUserInteractionRequired(boolean p0) { return this; }
        public android.net.wifi.WifiNetworkSuggestion.Builder setPriority(int p0) { return this; }
        public android.net.wifi.WifiNetworkSuggestion.Builder setSsid(String p0) { mSsid = p0; return this; }
        public android.net.wifi.WifiNetworkSuggestion.Builder setWpa2EnterpriseConfig(android.net.wifi.WifiEnterpriseConfig p0) { mUnsupported = true; return this; }
        public android.net.wifi.WifiNetworkSuggestion.Builder setWpa2Passphrase(String p0) { mPassphrase = p0; return this; }
        public android.net.wifi.WifiNetworkSuggestion.Builder setWpa3EnterpriseConfig(android.net.wifi.WifiEnterpriseConfig p0) { mUnsupported = true; return this; }
        public android.net.wifi.WifiNetworkSuggestion.Builder setWpa3Passphrase(String p0) { mUnsupported = true; return this; }
    }
}
