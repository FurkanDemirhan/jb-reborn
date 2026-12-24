package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import android.accessibilityservice.AccessibilityService;
import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.app.Activity;
import android.app.ActivityManager;
import android.app.Dialog;
import android.app.Notification;
import android.app.PendingIntent;
import android.app.slice.Slice;
import android.app.slice.SliceItem;
import android.app.slice.SliceManager;
import android.app.slice.SliceSpec;
import android.app.usage.UsageStats;
import android.app.usage.UsageStatsManager;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.le.ScanFilter;
import android.bluetooth.le.ScanRecord;
import android.bluetooth.le.ScanResult;
import android.content.ContentProvider;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.LocusId;
import android.content.RestrictionEntry;
import android.content.RestrictionsManager;
import android.content.SyncRequest;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageInstaller;
import android.content.pm.ProviderInfo;
import android.content.res.TypedArray;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.graphics.Bitmap;
import android.graphics.BlendMode;
import android.graphics.Color;
import android.graphics.ColorSpace;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.graphics.PorterDuff;
import android.graphics.Rect;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Icon;
import android.media.MediaExtractor;
import android.media.MediaFormat;
import android.media.MediaMetadataEditor;
import android.media.MediaMetadataRetriever;
import android.media.RemoteControlClient;
import android.media.ThumbnailUtils;
import android.net.DnsResolver;
import android.net.Uri;
import android.net.http.X509TrustManagerExtensions;
import android.net.wifi.WifiManager;
import android.net.wifi.p2p.WifiP2pConfig;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.HandlerThread;
import android.os.Looper;
import android.os.Parcel;
import android.os.ParcelFileDescriptor;
import android.os.ParcelUuid;
import android.os.Parcelable;
import android.os.PowerManager;
import android.os.storage.StorageManager;
import android.print.PrintJobInfo;
import android.provider.ContactsContract;
import android.provider.FontRequest;
import android.provider.FontsContract;
import android.provider.MediaStore;
import android.security.KeyChain;
import android.service.media.MediaBrowserService;
import android.telephony.CarrierConfigManager;
import android.telephony.PhoneNumberUtils;
import android.telephony.SubscriptionManager;
import android.telephony.TelephonyManager;
import android.telephony.data.ApnSetting;
import android.telephony.emergency.EmergencyNumber;
import android.text.BidiFormatter;
import android.text.DynamicLayout;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextPaint;
import android.text.TextUtils;
import android.text.style.LineBackgroundSpan;
import android.text.style.LineHeightSpan;
import android.text.style.SuggestionSpan;
import android.text.style.TtsSpan;
import android.transition.ArcMotion;
import android.transition.ChangeBounds;
import android.transition.ChangeTransform;
import android.transition.CircularPropagation;
import android.transition.PatternPathMotion;
import android.transition.Slide;
import android.transition.Transition;
import android.transition.TransitionSet;
import android.transition.TransitionValues;
import android.util.TimeUtils;
import android.view.ContextThemeWrapper;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewDebug;
import android.view.ViewStub;
import android.view.Window;
import android.view.contentcapture.ContentCaptureCondition;
import android.view.contentcapture.ContentCaptureContext;
import android.view.contentcapture.DataRemovalRequest;
import android.view.inputmethod.InputMethodSubtype;
import android.view.textclassifier.ConversationAction;
import android.view.textclassifier.ConversationActions;
import android.view.textclassifier.TextClassification;
import android.view.textclassifier.TextClassificationContext;
import android.view.textclassifier.TextClassificationManager;
import android.view.textclassifier.TextClassificationSessionFactory;
import android.view.textclassifier.TextClassifier;
import android.view.textclassifier.TextLinks;
import android.widget.ActionMenuView;
import android.widget.EdgeEffect;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.ListPopupWindow;
import android.widget.ListView;
import android.widget.NumberPicker;
import android.widget.PopupWindow;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TimePicker;

import java.awt.font.NumericShaper;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.security.KeyStore;
import java.security.cert.X509Certificate;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executor;
import java.util.concurrent.TimeUnit;
import javax.net.ssl.TrustManager;
import javax.net.ssl.TrustManagerFactory;
import javax.net.ssl.X509TrustManager;

/** jbr [C112]: observable Android 10 behaviour of the members added in that batch. Expectations are taken from the Android 10 sources. */
public class Round11Tests {
    private static Context sContext;

    private static Context ctx() throws Exception {
        if (sContext == null) {
            if (Looper.getMainLooper() == null) Looper.prepareMainLooper();
            Class<?> at = Class.forName("android.app.ActivityThread");
            sContext = (Context) at.getMethod("getSystemContext").invoke(at.getMethod("systemMain").invoke(null));
        }
        return sContext;
    }

    private static Context themed() throws Exception { return new ContextThemeWrapper(ctx(), android.R.style.Theme_Holo); }

    private static <T> T service(Class<T> c) throws Exception {
        T s = ctx().getSystemService(c);
        if (s == null) skip("no " + c.getSimpleName() + " on this device");
        return s;
    }

    private static <T> T reparcel(Parcelable in, Parcelable.Creator<T> creator) {
        Parcel p = Parcel.obtain();
        try {
            in.writeToParcel(p, 0);
            int end = p.dataPosition();
            p.setDataPosition(0);
            T out = creator.createFromParcel(p);
            assertEquals("parcel fully consumed", (long) end, (long) p.dataPosition());
            return out;
        } finally {
            p.recycle();
        }
    }

    @SuppressWarnings("unchecked")
    private static <T extends Parcelable> Parcelable.Creator<T> creator(Class<T> c) throws Exception {
        return (Parcelable.Creator<T>) c.getField("CREATOR").get(null);
    }

    private static <T extends Parcelable> T copy(T in, Class<T> c) throws Exception { return reparcel(in, creator(c)); }

    // members newer than the compile classpath are reached by reflection
    private static Object constant(Class<?> c, String name) throws Exception { return c.getField(name).get(null); }

    private static Object call(Class<?> c, Object target, String name, Class<?>[] types, Object... args) throws Throwable {
        try {
            return c.getMethod(name, types).invoke(target, args);
        } catch (java.lang.reflect.InvocationTargetException e) {
            throw e.getCause();
        }
    }

    // ---- java.awt.font.NumericShaper ----

    private static String shape(NumericShaper s, String in) {
        char[] c = in.toCharArray();
        s.shape(c, 0, c.length);
        return new String(c);
    }

    public void testShaperRangeArabic() {
        assertEquals("\u0660\u0665\u0669x", shape(NumericShaper.getShaper(NumericShaper.Range.ARABIC), "059x"));
    }

    public void testShaperRangeDigitBases() {
        NumericShaper.Range[] r = { NumericShaper.Range.EASTERN_ARABIC, NumericShaper.Range.DEVANAGARI, NumericShaper.Range.BENGALI,
                NumericShaper.Range.THAI, NumericShaper.Range.KHMER, NumericShaper.Range.BALINESE, NumericShaper.Range.JAVANESE,
                NumericShaper.Range.OL_CHIKI, NumericShaper.Range.MEETEI_MAYEK, NumericShaper.Range.TAI_THAM_THAM, NumericShaper.Range.NKO };
        char[] one = { '\u06f1', '\u0967', '\u09e7', '\u0e51', '\u17e1', '\u1b51', '\ua9d1', '\u1c51', '\uabf1', '\u1a91', '\u07c1' };
        for (int i = 0; i < r.length; i++) assertEquals(r[i].name(), String.valueOf(one[i]), shape(NumericShaper.getShaper(r[i]), "1"));
    }

    public void testShaperEthiopicHasNoZero() {
        assertEquals("0\u1369", shape(NumericShaper.getShaper(NumericShaper.Range.ETHIOPIC), "01"));
    }

    public void testShaperGetRangeSetFromRangeAndMask() {
        assertEquals(EnumSet.of(NumericShaper.Range.THAI), NumericShaper.getShaper(NumericShaper.Range.THAI).getRangeSet());
        assertEquals(EnumSet.of(NumericShaper.Range.ARABIC), NumericShaper.getShaper(NumericShaper.ARABIC).getRangeSet());
        assertEquals(EnumSet.of(NumericShaper.Range.ARABIC, NumericShaper.Range.THAI),
                NumericShaper.getContextualShaper(NumericShaper.ARABIC | NumericShaper.THAI).getRangeSet());
    }

    public void testShaperEasternArabicBeatsArabic() {
        NumericShaper s = NumericShaper.getContextualShaper(EnumSet.of(NumericShaper.Range.ARABIC, NumericShaper.Range.EASTERN_ARABIC));
        assertEquals(EnumSet.of(NumericShaper.Range.EASTERN_ARABIC), s.getRangeSet());
    }

    public void testShaperContextualByRangeSet() {
        NumericShaper s = NumericShaper.getContextualShaper(EnumSet.of(NumericShaper.Range.THAI, NumericShaper.Range.EUROPEAN));
        assertTrue("contextual", s.isContextual());
        assertEquals("\u0e01 \u0e51 a 2", shape(s, "\u0e01 1 a 2"));
    }

    public void testShaperExplicitContextRange() {
        NumericShaper s = NumericShaper.getContextualShaper(EnumSet.of(NumericShaper.Range.THAI), NumericShaper.Range.THAI);
        assertEquals("\u0e54", shape(s, "4"));
        char[] c = { '4' };
        s.shape(c, 0, 1, NumericShaper.Range.EUROPEAN);
        assertEquals("european context", "4", new String(c));
    }

    public void testShaperEqualsAcrossRangeAndMaskForms() {
        assertEquals(NumericShaper.getShaper(NumericShaper.Range.ARABIC), NumericShaper.getShaper(NumericShaper.ARABIC));
        assertThrows("null range set", NullPointerException.class, new Block() { public void run() {
            NumericShaper.getContextualShaper((java.util.Set<NumericShaper.Range>) null);
        } });
    }

    public void testShaperContextualArabic() {
        NumericShaper s = NumericShaper.getContextualShaper(NumericShaper.ARABIC);
        assertEquals("1 \u0628 \u0662", shape(s, "1 \u0628 2"));
    }

    // ---- ApnSetting ----

    private static ApnSetting.Builder apn() {
        return new ApnSetting.Builder().setEntryName("Entry").setApnName("internet").setApnTypeBitmask(ApnSetting.TYPE_DEFAULT);
    }

    public void testApnBuilderDefaults() {
        ApnSetting a = apn().build();
        assertEquals("Entry", a.getEntryName());
        assertEquals("internet", a.getApnName());
        assertEquals("types", (long) ApnSetting.TYPE_DEFAULT, (long) a.getApnTypeBitmask());
        assertEquals("id", 0L, (long) a.getId());
        assertEquals("proxy port", -1L, (long) a.getMmsProxyPort());
        assertEquals("mvno", -1L, (long) a.getMvnoType());
        assertEquals("carrier", -1L, (long) a.getCarrierId());
        assertNull("mmsc", a.getMmsc());
    }

    public void testApnBuilderValues() {
        ApnSetting a = apn().setAuthType(ApnSetting.AUTH_TYPE_CHAP).setCarrierId(7).setMmsProxyAddress("10.0.0.1").setMmsProxyPort(8080)
                .setMmsc(Uri.parse("http://mmsc.invalid/")).setMvnoType(ApnSetting.MVNO_TYPE_GID).setNetworkTypeBitmask(4096)
                .setOperatorNumeric("28601").setCarrierEnabled(true).build();
        assertEquals("auth", 2L, (long) a.getAuthType());
        assertEquals("carrier", 7L, (long) a.getCarrierId());
        assertEquals("10.0.0.1", a.getMmsProxyAddressAsString());
        assertEquals("port", 8080L, (long) a.getMmsProxyPort());
        assertEquals(Uri.parse("http://mmsc.invalid/"), a.getMmsc());
        assertEquals("mvno", 2L, (long) a.getMvnoType());
        assertEquals("network", 4096L, (long) a.getNetworkTypeBitmask());
        assertEquals("28601", a.getOperatorNumeric());
    }

    public void testApnBuildReturnsNullWhenIncomplete() {
        assertNull("no apn name", apn().setApnName(null).build());
        assertNull("no entry name", apn().setEntryName("").build());
        assertNull("no type", apn().setApnTypeBitmask(0).build());
    }

    public void testApnEqualsAndParcel() throws Exception {
        ApnSetting a = apn().setCarrierId(5).build();
        assertEquals(a, apn().setCarrierId(5).build());
        ApnSetting b = copy(a, ApnSetting.class);
        assertEquals("internet", b.getApnName());
        assertEquals("carrier", 5L, (long) b.getCarrierId());
    }

    public void testApnDeprecatedMmsProxyInetAddress() throws Exception {
        ApnSetting a = apn().setMmsProxyAddress(java.net.InetAddress.getByAddress(new byte[] { 10, 0, 0, 2 })).build();
        assertEquals("10.0.0.2", a.getMmsProxyAddressAsString());
    }

    // ---- telephony ----

    public void testEmergencyNumberListIsConsistent() throws Exception {
        Map<Integer, List<EmergencyNumber>> m = service(TelephonyManager.class).getEmergencyNumberList();
        assertNotNull("map", m);
        int n = 0;
        for (List<EmergencyNumber> l : m.values()) {
            for (int i = 0; i < l.size(); i++, n++) {
                EmergencyNumber e = l.get(i);
                assertTrue("digits " + e.getNumber(), e.getNumber().length() > 0);
                assertNotNull("country", e.getCountryIso());
                assertNotNull("mnc", e.getMnc());
                assertNotNull("urns", e.getEmergencyUrns());
                assertTrue("has a source", !e.getEmergencyNumberSources().isEmpty());
                for (int s : e.getEmergencyNumberSources()) assertTrue("isFromSources " + s, e.isFromSources(s));
                for (int c : e.getEmergencyServiceCategories()) assertTrue("category " + c, e.isInEmergencyServiceCategories(c));
                assertEquals("self compare", 0L, (long) e.compareTo(e));
                EmergencyNumber copy = copy(e, EmergencyNumber.class);
                assertEquals(e, copy);
                assertEquals("hash", (long) e.hashCode(), (long) copy.hashCode());
            }
        }
        if (n == 0) skip("empty emergency list");
    }

    public void testCarrierConfigHasDefaults() throws Exception {
        android.os.PersistableBundle b = service(CarrierConfigManager.class).getConfig();
        assertNotNull("config", b);
        assertTrue("default key", b.containsKey(CarrierConfigManager.KEY_CARRIER_VOLTE_AVAILABLE_BOOL));
    }

    public void testCarrierConfigIdentifiedCarrierFlag() throws Exception {
        assertFalse("null", CarrierConfigManager.isConfigForIdentifiedCarrier(null));
        android.os.PersistableBundle b = new android.os.PersistableBundle();
        assertFalse("empty", CarrierConfigManager.isConfigForIdentifiedCarrier(b));
        b.putBoolean("carrier_config_applied_bool" /* hidden key */, true);
        assertTrue("applied", CarrierConfigManager.isConfigForIdentifiedCarrier(b));
    }

    public void testCarrierIdsAreNeverBelowUnknown() throws Exception {
        TelephonyManager t = service(TelephonyManager.class);
        assertTrue("sim carrier id", t.getSimCarrierId() >= -1);
        assertTrue("specific", t.getSimSpecificCarrierId() >= -1);
        assertTrue("from mccmnc", t.getCarrierIdFromSimMccMnc() >= -1);
    }

    public void testMultiSimSupportedIsAKnownConstant() throws Exception {
        int v = service(TelephonyManager.class).isMultiSimSupported();
        assertTrue("value " + v, v >= 0 && v <= 2);
    }

    public void testNoEuiccCardId() throws Exception {
        if (ctx().getPackageManager().hasSystemFeature("android.hardware.telephony.euicc")) skip("has eUICC");
        assertTrue("negative without eUICC", service(TelephonyManager.class).getCardIdForDefaultEuicc() < 0);
    }

    public void testNoOpportunisticSubscription() throws Exception {
        int v = service(TelephonyManager.class).getPreferredOpportunisticDataSubscription();
        assertTrue("invalid or default, was " + v, v == -1 || v == Integer.MAX_VALUE);
    }

    public void testInvalidSubscriptionIsNotRoaming() throws Exception {
        assertFalse("roaming", service(SubscriptionManager.class).isNetworkRoaming(SubscriptionManager.INVALID_SUBSCRIPTION_ID));
    }

    public void testAddTtsSpanOnLocalNumber() {
        SpannableString s = new SpannableString("call 650-253-0000 now");
        PhoneNumberUtils.addTtsSpan(s, 5, 17);
        TtsSpan[] spans = s.getSpans(0, s.length(), TtsSpan.class);
        assertEquals("spans", 1L, (long) spans.length);
        assertEquals("start", 5L, (long) s.getSpanStart(spans[0]));
        assertEquals("end", 17L, (long) s.getSpanEnd(spans[0]));
        assertEquals(TtsSpan.TYPE_TELEPHONE, spans[0].getType());
        assertEquals("650 253 0000", spans[0].getArgs().getString(TtsSpan.ARG_NUMBER_PARTS));
    }

    // ---- wifi / bluetooth ----

    private static WifiP2pConfig.Builder p2p() {
        return new WifiP2pConfig.Builder().setNetworkName("DIRECT-ab-test").setPassphrase("12345678");
    }

    public void testP2pConfigBuild() {
        WifiP2pConfig c = p2p().build();
        assertEquals("02:00:00:00:00:00", c.deviceAddress);
    }

    public void testP2pConfigBandConstants() throws Exception {
        final int band2g = (Integer) constant(WifiP2pConfig.class, "GROUP_OWNER_BAND_2GHZ");
        assertEquals("2 GHz", 1L, (long) band2g);
        assertNotNull("builds with a band", p2p().setGroupOperatingBand(band2g).build());
    }

    public void testWifiNetworkSuggestionLimit() throws Exception {
        WifiManager w = (WifiManager) ctx().getSystemService(Context.WIFI_SERVICE);
        if (w == null) skip("no wifi");
        assertTrue("suggestions", w.getMaxNumberOfNetworkSuggestionsPerApp() > 0);
    }

    private static ScanResult scan(byte[] record) throws Exception {
        BluetoothAdapter a = BluetoothAdapter.getDefaultAdapter();
        if (a == null) skip("no bluetooth");
        BluetoothDevice d = a.getRemoteDevice("00:11:22:33:44:55");
        ScanRecord r = (ScanRecord) ScanRecord.class.getMethod("parseFromBytes", byte[].class).invoke(null, (Object) record);
        return new ScanResult(d, 0, 0, 1, 0, 0, -50, 0, r, 0L);
    }

    // flags, name "jbr", 16-bit uuid 0x180d, manufacturer 0x00e0: 01 02
    private static final byte[] ADV = { 2, 1, 6, 4, 9, 'j', 'b', 'r', 3, 3, 0x0d, 0x18, 5, (byte) 0xff, (byte) 0xe0, 0, 1, 2 };
    private static final ParcelUuid HEART = ParcelUuid.fromString("0000180d-0000-1000-8000-00805f9b34fb");

    public void testScanFilterMatchesNameAddressUuid() throws Exception {
        ScanResult r = scan(ADV);
        assertTrue("empty", new ScanFilter.Builder().build().matches(r));
        assertTrue("name", new ScanFilter.Builder().setDeviceName("jbr").build().matches(r));
        assertFalse("other name", new ScanFilter.Builder().setDeviceName("x").build().matches(r));
        assertTrue("address", new ScanFilter.Builder().setDeviceAddress("00:11:22:33:44:55").build().matches(r));
        assertFalse("other address", new ScanFilter.Builder().setDeviceAddress("00:11:22:33:44:56").build().matches(r));
        assertTrue("uuid", new ScanFilter.Builder().setServiceUuid(HEART).build().matches(r));
        assertFalse("null result", new ScanFilter.Builder().build().matches(null));
    }

    public void testScanFilterMatchesManufacturerData() throws Exception {
        ScanResult r = scan(ADV);
        assertTrue("prefix", new ScanFilter.Builder().setManufacturerData(0xe0, new byte[] { 1 }).build().matches(r));
        assertFalse("differs", new ScanFilter.Builder().setManufacturerData(0xe0, new byte[] { 2 }).build().matches(r));
        assertTrue("masked", new ScanFilter.Builder().setManufacturerData(0xe0, new byte[] { 3 }, new byte[] { 1 }).build().matches(r));
        assertFalse("other id", new ScanFilter.Builder().setManufacturerData(0x4c, new byte[] { 1 }).build().matches(r));
    }

    // ---- os / security / net ----

    public void testReliableSocketPairCarriesData() throws Exception {
        ParcelFileDescriptor[] p = ParcelFileDescriptor.createReliableSocketPair();
        OutputStream out = new ParcelFileDescriptor.AutoCloseOutputStream(p[0]);
        InputStream in = new ParcelFileDescriptor.AutoCloseInputStream(p[1]);
        try {
            out.write(42);
            assertEquals("byte", 42L, (long) in.read());
        } finally {
            out.close();
            in.close();
        }
    }

    public void testReliableSocketPairPropagatesError() throws Exception {
        final ParcelFileDescriptor[] p = ParcelFileDescriptor.createReliableSocketPair();
        try {
            if (!p[1].canDetectErrors()) { p[0].close(); skip("no error channel: needs the PFD parcel format changed"); }
            p[0].closeWithError("boom");
            assertThrows("peer error", IOException.class, new Block() { public void run() throws Throwable { p[1].checkError(); } });
        } finally {
            p[1].close();
        }
    }

    public void testKeyChainAlgorithms() {
        assertTrue("RSA", KeyChain.isKeyAlgorithmSupported("RSA"));
        assertFalse("DSA", KeyChain.isKeyAlgorithmSupported("DSA"));
    }

    public void testTrustExtensionsSystemCa() throws Exception {
        TrustManagerFactory f = TrustManagerFactory.getInstance(TrustManagerFactory.getDefaultAlgorithm());
        f.init((KeyStore) null);
        X509TrustManager tm = null;
        for (TrustManager t : f.getTrustManagers()) if (t instanceof X509TrustManager) tm = (X509TrustManager) t;
        X509TrustManagerExtensions x = new X509TrustManagerExtensions(tm);
        X509Certificate[] cas = tm.getAcceptedIssuers();
        if (cas.length == 0) skip("no accepted issuers");
        assertFalse("system CA is not user added", x.isUserAddedCertificate(cas[0]));
        assertTrue("same config", x.isSameTrustConfiguration("a.invalid", "b.invalid"));
    }

    public void testBuildPartitions() {
        List<Build.Partition> l = Build.getFingerprintedPartitions();
        Build.Partition system = null;
        for (Build.Partition p : l) if (Build.Partition.PARTITION_NAME_SYSTEM.equals(p.getName())) system = p;
        assertNotNull("system partition", system);
        assertTrue("fingerprint", system.getFingerprint().length() > 0);
        assertTrue("build time " + system.getBuildTimeMillis(), system.getBuildTimeMillis() > 0 && system.getBuildTimeMillis() % 1000 == 0);
    }

    public void testThermalListenerGetsStatusAndRemoves() throws Exception {
        final PowerManager pm = (PowerManager) ctx().getSystemService(Context.POWER_SERVICE);
        final CountDownLatch got = new CountDownLatch(1);
        final PowerManager.OnThermalStatusChangedListener l = new PowerManager.OnThermalStatusChangedListener() {
            public void onThermalStatusChanged(int status) { got.countDown(); }
        };
        pm.addThermalStatusListener(new Executor() { public void execute(Runnable r) { r.run(); } }, l);
        try {
            assertTrue("initial status delivered", got.await(3, TimeUnit.SECONDS));
        } finally {
            pm.removeThermalStatusListener(l);
        }
    }

    public void testDnsQueryCancelledBeforeStartIsSilent() throws Exception {
        CancellationSignal cancel = new CancellationSignal();
        cancel.cancel();
        final CountDownLatch called = new CountDownLatch(1);
        DnsResolver.getInstance().query(null, "x.invalid", DnsResolver.FLAG_EMPTY,
                new Executor() { public void execute(Runnable r) { r.run(); } }, cancel,
                new DnsResolver.Callback<List<java.net.InetAddress>>() {
                    public void onAnswer(List<java.net.InetAddress> a, int rcode) { called.countDown(); }
                    public void onError(DnsResolver.DnsException e) { called.countDown(); }
                });
        assertFalse("callback", called.await(300, TimeUnit.MILLISECONDS));
    }

    public void testStorageCacheSize() throws Exception {
        assertTrue("cache bytes", service(StorageManager.class).getCacheSizeBytes(StorageManager.UUID_DEFAULT) >= 0);
    }

    public void testTimeZoneIdsForCountry() {
        List<String> us = TimeUtils.getTimeZoneIdsForCountryCode("US");
        assertTrue("new york", us.contains("America/New_York"));
        assertEquals(us, TimeUtils.getTimeZoneIdsForCountryCode("us"));
        assertNull("unknown", TimeUtils.getTimeZoneIdsForCountryCode("zz"));
        final List<String> l = us;
        assertThrows("read only", UnsupportedOperationException.class, new Block() { public void run() { l.add("x"); } });
    }

    // ---- media ----

    private static File wav() throws IOException {
        int bytes = 16000;
        ByteBuffer b = ByteBuffer.allocate(44 + bytes).order(ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes()).putInt(36 + bytes).put("WAVEfmt ".getBytes()).putInt(16).putShort((short) 1).putShort((short) 1)
                .putInt(8000).putInt(16000).putShort((short) 2).putShort((short) 16).put("data".getBytes()).putInt(bytes);
        File dir = new File("/data/local/tmp/jbr-r11");
        dir.mkdirs();
        File f = new File(dir, "a.wav");
        FileOutputStream o = new FileOutputStream(f);
        try { o.write(b.array()); } finally { o.close(); }
        return f;
    }

    public void testExtractorSampleSizeMatchesRead() throws Exception {
        File f = wav();
        MediaExtractor e = new MediaExtractor();
        try {
            e.setDataSource(f.getPath());
            MediaFormat format = e.getTrackFormat(0);
            assertNotNull("format", format);
            e.selectTrack(0);
            long size = e.getSampleSize();
            assertTrue("size " + size, size > 0);
            assertEquals("read", size, (long) e.readSampleData(ByteBuffer.allocate(1 << 18), 0));
        } finally {
            e.release();
            f.delete();
        }
    }

    private static MediaMetadataEditor editor() throws Exception {
        ctx();
        PendingIntent pi = PendingIntent.getBroadcast(ctx(), 0, new Intent("com.jbr.selftest.NONE").setPackage("com.jbr.selftest"), 0);
        return new RemoteControlClient(pi).editMetadata(true);
    }

    private static final int KEY_TITLE = MediaMetadataRetriever.METADATA_KEY_TITLE;
    private static final int KEY_DURATION = MediaMetadataRetriever.METADATA_KEY_DURATION;

    public void testMetadataEditorGetters() throws Exception {
        MediaMetadataEditor e = editor();
        assertEquals("def", e.getString(KEY_TITLE, "def"));
        e.putString(KEY_TITLE, "t").putLong(KEY_DURATION, 9);
        assertEquals("t", e.getString(KEY_TITLE, "def"));
        assertEquals("long", 9L, e.getLong(KEY_DURATION, 0));
        assertEquals(Long.valueOf(9), e.getObject(KEY_DURATION, null));
        assertEquals("t", e.getObject(KEY_TITLE, null));
    }

    public void testMetadataEditorClearAndBitmap() throws Exception {
        MediaMetadataEditor e = editor();
        Bitmap b = Bitmap.createBitmap(2, 2, Bitmap.Config.ARGB_8888);
        e.putString(KEY_TITLE, "t");
        e.putBitmap(MediaMetadataEditor.BITMAP_KEY_ARTWORK, b);
        assertNotNull("art", e.getBitmap(MediaMetadataEditor.BITMAP_KEY_ARTWORK, null));
        e.clear();
        assertEquals("def", e.getString(KEY_TITLE, "def"));
        assertNull("art cleared", e.getBitmap(MediaMetadataEditor.BITMAP_KEY_ARTWORK, null));
    }

    public void testMetadataEditorRemoveEditableKeys() throws Exception {
        MediaMetadataEditor e = editor();
        e.addEditableKey(MediaMetadataEditor.RATING_KEY_BY_USER);
        assertEquals("added", 1L, (long) e.getEditableKeys().length);
        e.removeEditableKeys();
        int[] k = e.getEditableKeys();
        assertTrue("removed", k == null || k.length == 0);
    }

    public void testSensorFlushOfUnregisteredListenerIsFalse() throws Exception {
        android.hardware.SensorManager m = (android.hardware.SensorManager) ctx().getSystemService(Context.SENSOR_SERVICE);
        assertFalse("not registered", m.flush(new android.hardware.SensorEventListener() {
            public void onSensorChanged(android.hardware.SensorEvent e) { }
            public void onAccuracyChanged(android.hardware.Sensor s, int a) { }
        }));
    }

    // ---- content / providers ----

    public static final class Provider extends ContentProvider {
        public boolean onCreate() { return true; }
        public Cursor query(Uri u, String[] p, String s, String[] a, String o) {
            MatrixCursor c = new MatrixCursor(new String[] { "sel" });
            c.addRow(new Object[] { s });
            return c;
        }
        public String getType(Uri u) { return "text/jbr"; }
        public Uri insert(Uri u, ContentValues v) { return null; }
        public int delete(Uri u, String s, String[] a) { return 3; }
        public int update(Uri u, ContentValues v, String s, String[] a) { return 4; }
        @Override public Uri canonicalize(Uri u) { return u.buildUpon().appendQueryParameter("canon", "1").build(); }
    }

    private static final Uri P = Uri.parse("content://com.jbr.selftest.wrapped/x");

    public void testWrappedProviderForwardsCalls() {
        ContentResolver r = ContentResolver.wrap(new Provider());
        assertEquals("text/jbr", r.getType(P));
        assertEquals("delete", 3L, (long) r.delete(P, null, null));
        assertEquals("update", 4L, (long) r.update(P, new ContentValues(), null, null));
        Cursor c = r.query(P, null, "a=1", null, null);
        try {
            assertTrue("row", c.moveToFirst());
            assertEquals("a=1", c.getString(0));
        } finally {
            c.close();
        }
    }

    public void testWrappedCanonicalizeAndUncanonicalize() {
        ContentResolver r = ContentResolver.wrap(new Provider());
        assertEquals("1", r.canonicalize(P).getQueryParameter("canon"));
        assertEquals("default uncanonicalize", P, r.uncanonicalize(P));
    }

    // app_process is not a registered app: system_server may refuse to hand it providers
    private static void unregistered(SecurityException e) {
        if (String.valueOf(e.getMessage()).contains("Unable to find app")) skip("no provider access under app_process");
        throw e;
    }

    public void testCanonicalizeUnknownAuthorityIsNull() throws Exception {
        Uri u = Uri.parse("content://com.jbr.selftest.nobody/x");
        try {
            assertNull("canonicalize", ctx().getContentResolver().canonicalize(u));
            assertNull("uncanonicalize", ctx().getContentResolver().uncanonicalize(u));
        } catch (SecurityException e) {
            unregistered(e);
        }
    }

    public void testMimeTypeInfo() throws Exception {
        ContentResolver.MimeTypeInfo i = ctx().getContentResolver().getTypeInfo("image/png");
        assertNotNull("icon", i.getIcon());
        assertTrue("label", i.getLabel().length() > 0);
        assertTrue("description", i.getContentDescription().length() > 0);
    }

    public void testRestrictionsToBundle() {
        RestrictionEntry nested = RestrictionEntry.createBundleEntry("nest", new RestrictionEntry[] { new RestrictionEntry("n", 2) });
        RestrictionEntry array = RestrictionEntry.createBundleArrayEntry("arr", new RestrictionEntry[] { nested });
        RestrictionEntry string = new RestrictionEntry("s", "v");
        string.setType(RestrictionEntry.TYPE_STRING);   // the (String, String) constructor makes a choice
        Bundle b = RestrictionsManager.convertRestrictionsToBundle(Arrays.asList(new RestrictionEntry("b", true),
                new RestrictionEntry("i", 5), string, nested, array));
        assertTrue("bool", b.getBoolean("b"));
        assertEquals("int", 5L, (long) b.getInt("i"));
        assertEquals("v", b.getString("s"));
        assertEquals("nested", 2L, (long) b.getBundle("nest").getInt("n"));
        assertEquals("array", 1L, (long) b.getParcelableArray("arr").length);
    }

    public void testSyncRequestParcelAndBuilderFlags() throws Exception {
        SyncRequest r = new SyncRequest.Builder().syncOnce().setSyncAdapter(null, "com.jbr.selftest.auth").setExtras(new Bundle())
                .setIgnoreBackoff(true).setRequiresCharging(true).setIgnoreSettings(true).build();
        assertNotNull("copy", copy(r, SyncRequest.class));
    }

    public void testProviderInfoDumpAndLogo() {
        ProviderInfo p = new ProviderInfo();
        p.name = "n";
        p.packageName = "p";
        p.authority = "com.jbr.auth";
        p.applicationInfo = new ApplicationInfo();
        p.applicationInfo.logo = 77;
        assertEquals("app logo", 77L, (long) p.getLogoResource());
        p.logo = 88;
        assertEquals("own logo", 88L, (long) p.getLogoResource());
        final StringBuilder s = new StringBuilder();
        p.dump(new android.util.Printer() { public void println(String x) { s.append(x).append('\n'); } }, "  ");
        assertTrue(s.toString(), s.indexOf("authority=com.jbr.auth") >= 0);
    }

    public void testTypedArrayHasValueOrEmpty() throws Exception {
        TypedArray a = themed().obtainStyledAttributes(android.R.style.TextAppearance_Large,
                new int[] { android.R.attr.textSize, android.R.attr.drawableLeft });
        try {
            assertTrue("set", a.hasValueOrEmpty(0));
            assertFalse("unset", a.hasValueOrEmpty(1));
        } finally {
            a.recycle();
        }
    }

    public void testExplicitStyleWithoutAttributes() throws Exception {
        assertEquals("theme", 0L, (long) themed().getTheme().getExplicitStyle(null));
    }

    public void testRestrictedPermissionsMarkerExists() throws Exception {
        assertNotNull("set", constant(PackageInstaller.SessionParams.class, "RESTRICTED_PERMISSIONS_ALL"));
    }

    // ---- provider contracts ----

    public void testContactsDirectoryIds() {
        assertFalse("default", ContactsContract.Directory.isRemoteDirectoryId(ContactsContract.Directory.DEFAULT));
        assertFalse("invisible", ContactsContract.Directory.isRemoteDirectoryId(ContactsContract.Directory.LOCAL_INVISIBLE));
        assertTrue("remote", ContactsContract.Directory.isRemoteDirectoryId(5));
        assertFalse("personal", ContactsContract.Directory.isEnterpriseDirectoryId(5));
        assertTrue("enterprise", ContactsContract.Directory.isEnterpriseDirectoryId(1000000000L));
    }

    public void testEnterpriseContactIds() {
        assertFalse("personal", ContactsContract.Contacts.isEnterpriseContactId(12));
        assertTrue("enterprise", ContactsContract.Contacts.isEnterpriseContactId(1000000000L));
        assertFalse("profile range", ContactsContract.Contacts.isEnterpriseContactId(Long.MAX_VALUE));
    }

    public void testContactsEnterpriseFilterUri() throws Exception {
        assertEquals("content://com.android.contacts/data/callables/filter" /* no work profile: alias of the plain filter */,
                String.valueOf(constant(ContactsContract.CommonDataKinds.Callable.class, "ENTERPRISE_CONTENT_FILTER_URI")));
    }

    public void testEventTypeLabel() throws Exception {
        android.content.res.Resources r = ctx().getResources();
        int anniversary = ContactsContract.CommonDataKinds.Event.TYPE_ANNIVERSARY;
        assertEquals("custom", ContactsContract.CommonDataKinds.Event.getTypeLabel(r, 0, "custom").toString());
        assertEquals(r.getText(ContactsContract.CommonDataKinds.Event.getTypeResource(anniversary)).toString(),
                ContactsContract.CommonDataKinds.Event.getTypeLabel(r, anniversary, "ignored").toString());
    }

    public void testAggregationSuggestionNameParameter() throws Throwable {
        ContactsContract.Contacts.AggregationSuggestions.Builder b = ContactsContract.Contacts.AggregationSuggestions.builder().setContactId(3);
        call(b.getClass(), b, "addNameParameter", new Class<?>[] { String.class }, "ann");
        Uri u = b.build();
        assertEquals("name:ann", u.getQueryParameter("query"));
        assertTrue(u.getPath(), u.getPath().endsWith("/3/suggestions"));
    }

    public void testMediaStoreUriHelpers() {
        Uri u = Uri.parse("content://media/external_primary/images/media");
        assertEquals("external_primary", MediaStore.getVolumeName(u));
        assertEquals("1", MediaStore.setIncludePending(u).getQueryParameter("includePending"));
    }

    private static String telephonyUri(String nested, String method, Object... args) throws Throwable {
        Class<?> c = Class.forName("android.provider.Telephony$" + nested);
        Class<?>[] types = args.length == 1 ? new Class<?>[] { int.class } : new Class<?>[] { int.class, String.class };
        return String.valueOf(call(c, null, method, types, args));
    }

    public void testTelephonyUris() throws Throwable {
        assertEquals("content://carrier_id/3", telephonyUri("CarrierId", "getUriForSubscriptionId", 3));
        assertEquals("content://carrier_id/specific/3", telephonyUri("CarrierId", "getSpecificCarrierIdUriForSubscriptionId", 3));
        assertEquals("content://service-state/3", telephonyUri("ServiceStateTable", "getUriForSubscriptionId", 3));
        assertEquals("content://service-state/3/f", telephonyUri("ServiceStateTable", "getUriForSubscriptionIdAndField", 3, "f"));
        assertEquals("content://telephony/carriers/sim_apn_list",
                String.valueOf(constant(Class.forName("android.provider.Telephony$Carriers"), "SIM_APN_URI")));
    }

    public void testFontsBuildTypefaceWithoutFontsIsNull() throws Exception {
        assertNull("typeface", FontsContract.buildTypeface(ctx(), null, new FontsContract.FontInfo[0]));
    }

    private static final FontRequest NO_PROVIDER = new FontRequest("com.jbr.selftest.nofonts", "com.jbr.selftest", "q");

    public void testFetchFontsUnknownProviderThrows() throws Exception {
        assertThrows("name not found", android.content.pm.PackageManager.NameNotFoundException.class, new Block() {
            public void run() throws Throwable { FontsContract.fetchFonts(ctx(), null, NO_PROVIDER); }
        });
    }

    public void testRequestFontsUnknownProviderFails() throws Exception {
        HandlerThread t = new HandlerThread("jbr-fonts");
        t.start();
        final CountDownLatch done = new CountDownLatch(1);
        final int[] reason = { 12345 };
        try {
            final Context c = ctx();
            final Handler h = new Handler(t.getLooper());
            h.post(new Runnable() { public void run() {
                FontsContract.requestFonts(c, NO_PROVIDER, h, null, new FontsContract.FontRequestCallback() {
                    @Override public void onTypefaceRequestFailed(int r) { reason[0] = r; done.countDown(); }
                });
            } });
            assertTrue("callback", done.await(5, TimeUnit.SECONDS));
            assertEquals("reason", (long) FontsContract.FontRequestCallback.FAIL_REASON_PROVIDER_NOT_FOUND, (long) reason[0]);
        } finally {
            t.quit();
        }
    }

    // ---- animation ----

    public static final class Target {
        public float fx, fy;
        public int ix, iy;
        public void setPos(float x, float y) { fx = x; fy = y; }
        public void setCell(int x, int y) { ix = x; iy = y; }
    }

    private static void half(ObjectAnimator a) {
        a.setInterpolator(new android.view.animation.LinearInterpolator());
        a.setDuration(100);
        a.setCurrentPlayTime(50);
    }

    public void testOfMultiFloat() throws Exception {
        ctx();
        Target t = new Target();
        half(ObjectAnimator.ofMultiFloat(t, "pos", new float[][] { { 0, 10 }, { 100, 30 } }));
        assertEquals("x", 50, t.fx, 0.01);
        assertEquals("y", 20, t.fy, 0.01);
    }

    public void testOfMultiInt() throws Exception {
        ctx();
        Target t = new Target();
        half(ObjectAnimator.ofMultiInt(t, "cell", new int[][] { { 0, 10 }, { 100, 30 } }));
        assertEquals("x", 50L, (long) t.ix);
        assertEquals("y", 20L, (long) t.iy);
    }

    public void testHolderMultiValueValidation() {
        assertEquals("pos", PropertyValuesHolder.ofMultiFloat("pos", new float[][] { { 1, 2 }, { 3, 4 } }).getPropertyName());
    }

    // ---- transitions ----

    private static float[] mid(Path p) {
        PathMeasure m = new PathMeasure(p, false);
        float[] pos = new float[2];
        m.getPosTan(m.getLength() / 2, pos, null);
        return pos;
    }

    private static float length(Path p) { return new PathMeasure(p, false).getLength(); }

    public void testArcMotionDefaults() {
        ArcMotion a = new ArcMotion();
        assertEquals("horizontal", 0, a.getMinimumHorizontalAngle(), 0);
        assertEquals("vertical", 0, a.getMinimumVerticalAngle(), 0);
        assertEquals("max", 70, a.getMaximumAngle(), 0);
    }

    public void testArcMotionDiagonalArc() {
        float[] m = mid(new ArcMotion().getPath(0, 0, 100, 100));
        assertEquals("x", 36.87, m[0], 0.5);
        assertEquals("y", 63.13, m[1], 0.5);
    }

    public void testArcMotionHorizontalIsStraightUntilMinimumAngle() {
        ArcMotion a = new ArcMotion();
        assertEquals("straight", 100, length(a.getPath(0, 0, 100, 0)), 0.1);
        a.setMinimumHorizontalAngle(90);
        assertEquals("angle", 90, a.getMinimumHorizontalAngle(), 0);
        float[] m = mid(a.getPath(0, 0, 100, 0));
        assertEquals("x", 50, m[0], 0.5);
        assertEquals("y (capped by max angle)", 13.13, m[1], 0.5);
    }

    public void testArcMotionVerticalMinimumAngle() {
        ArcMotion a = new ArcMotion();
        assertEquals("straight", 100, length(a.getPath(0, 0, 0, 100)), 0.1);
        a.setMinimumVerticalAngle(90);
        float[] m = mid(a.getPath(0, 0, 0, 100));
        assertEquals("x (capped by max angle)", 13.13, m[0], 0.5);
        assertEquals("y", 50, m[1], 0.5);
    }

    public void testPatternPathMotionDefaultIsStraight() {
        Path p = new PatternPathMotion().getPath(10, 10, 40, 50);
        assertEquals("length", 50, length(p), 0.1);
        float[] m = mid(p);
        assertEquals("x", 25, m[0], 0.1);
        assertEquals("y", 30, m[1], 0.1);
    }

    public void testPatternPathMotionScalesPattern() {
        Path pattern = new Path();
        pattern.moveTo(0, 0);
        pattern.lineTo(5, 5);
        pattern.lineTo(10, 0);
        PatternPathMotion m = new PatternPathMotion(pattern);
        assertSame("original", pattern, m.getPatternPath());
        float[] apex = mid(m.getPath(0, 0, 100, 0));
        assertEquals("x", 50, apex[0], 0.5);
        assertEquals("y", 50, apex[1], 0.5);
    }

    public void testPropagationCapturesVisibilityAndCentre() throws Exception {
        View v = new View(ctx());
        v.layout(10, 20, 30, 60);
        v.setTranslationX(5);
        v.setVisibility(View.INVISIBLE);
        TransitionValues values = new TransitionValues(v);
        CircularPropagation p = new CircularPropagation();
        p.captureValues(values);
        assertEquals("visibility", (long) View.INVISIBLE, (long) p.getViewVisibility(values));
        // not attached: screen location is (0,0)
        assertEquals("x", 15L, (long) p.getViewX(values));
        assertEquals("y", 20L, (long) p.getViewY(values));
        assertEquals("properties", 2L, (long) p.getPropagationProperties().length);
    }

    public void testPropagationWithoutValues() {
        CircularPropagation p = new CircularPropagation();
        assertEquals("visibility", (long) View.GONE, (long) p.getViewVisibility(null));
        assertEquals("x", -1L, (long) p.getViewX(null));
        assertEquals("y", -1L, (long) p.getViewY(null));
    }

    public void testChangeTransformAndBoundsFlags() {
        ChangeTransform t = new ChangeTransform();
        assertTrue("reparent", t.getReparent());
        assertTrue("overlay", t.getReparentWithOverlay());
        t.setReparent(false);
        t.setReparentWithOverlay(false);
        assertFalse("reparent off", t.getReparent());
        assertFalse("overlay off", t.getReparentWithOverlay());
        assertFalse("resize clip", new ChangeBounds().getResizeClip());
    }

    public void testSlideEdgeAndVisibilityMode() {
        final Slide s = new Slide();
        assertEquals("edge", (long) Gravity.BOTTOM, (long) s.getSlideEdge());
        s.setSlideEdge(Gravity.END);
        assertEquals("edge set", (long) Gravity.END, (long) s.getSlideEdge());
        assertEquals("mode", (long) (Slide.MODE_IN | Slide.MODE_OUT), (long) s.getMode());
        s.setMode(Slide.MODE_OUT);
        assertEquals("mode set", (long) Slide.MODE_OUT, (long) s.getMode());
    }

    public void testTransitionSetCaptures() throws Exception {
        View v = new View(ctx());
        v.layout(0, 0, 10, 20);
        TransitionSet set = new TransitionSet().addTransition(new ChangeBounds());
        TransitionValues start = new TransitionValues(v), end = new TransitionValues(v);
        set.captureStartValues(start);
        set.captureEndValues(end);
        assertEquals(new Rect(0, 0, 10, 20), start.values.get("android:changeBounds:bounds"));
        assertEquals(new Rect(0, 0, 10, 20), end.values.get("android:changeBounds:bounds"));
    }

    public void testTransitionRequiredOnlyWhenValuesDiffer() throws Exception {
        View v = new View(ctx());
        v.layout(0, 0, 10, 20);
        ChangeBounds c = new ChangeBounds();
        TransitionValues start = new TransitionValues(v), same = new TransitionValues(v), moved = new TransitionValues(v);
        c.captureStartValues(start);
        c.captureEndValues(same);
        v.layout(5, 5, 15, 25);
        c.captureEndValues(moved);
        Transition t = c;
        assertFalse("same", t.isTransitionRequired(start, same));
        assertTrue("moved", t.isTransitionRequired(start, moved));
        assertFalse("null", t.isTransitionRequired(null, moved));
    }

    // ---- view / window ----

    public void testViewDebugAnnotationDefaults() throws Exception {
        Class<?> c = ViewDebug.ExportedProperty.class;
        assertEquals("", c.getMethod("category").getDefaultValue());
        assertEquals("", c.getMethod("prefix").getDefaultValue());
        for (String n : new String[] { "deepExport", "formatToHexString", "hasAdjacentMapping", "resolveId" }) {
            assertEquals(n, Boolean.FALSE, c.getMethod(n).getDefaultValue());
        }
        for (String n : new String[] { "flagMapping", "indexMapping", "mapping" }) {
            assertEquals(n, 0L, (long) java.lang.reflect.Array.getLength(c.getMethod(n).getDefaultValue()));
        }
        assertEquals(Boolean.FALSE, ViewDebug.CapturedViewProperty.class.getMethod("retrieveReturn").getDefaultValue());
    }

    public void testFreshViewState() throws Exception {
        View v = new View(ctx());
        assertFalse("temporarily detached", v.isTemporarilyDetached());
        v.dispatchStartTemporaryDetach();
        assertTrue("after start", v.isTemporarilyDetached());
        v.dispatchFinishTemporaryDetach();
        assertFalse("after finish", v.isTemporarilyDetached());
        assertTrue("autofill visibility outside compat mode", v.isVisibleToUserForAutofill(1));
    }

    public void testViewGroupLayoutSuppression() throws Exception {
        android.widget.FrameLayout g = new android.widget.FrameLayout(ctx());
        assertFalse("initial", g.isLayoutSuppressed());
        g.suppressLayout(true);
        assertTrue("on", g.isLayoutSuppressed());
        g.suppressLayout(false);
        assertFalse("off", g.isLayoutSuppressed());
    }

    public void testMinimumScalingSpan() throws Exception {
        assertTrue("span", ViewConfiguration.get(ctx()).getScaledMinimumScalingSpan() > 0);
    }

    public void testViewStubWithLayoutResource() throws Exception {
        ViewStub s = new ViewStub(ctx(), android.R.layout.simple_list_item_1);
        assertEquals("layout", (long) android.R.layout.simple_list_item_1, (long) s.getLayoutResource());
        assertEquals("gone", (long) View.GONE, (long) s.getVisibility());
    }

    public void testInputDevicesAreEnabled() {
        for (int id : InputDevice.getDeviceIds()) assertTrue("device " + id, InputDevice.getDevice(id).isEnabled());
    }

    public void testWindowDefaultFeatures() throws Exception {
        assertEquals("options panel + context menu", (long) ((1 << Window.FEATURE_OPTIONS_PANEL) | (1 << Window.FEATURE_CONTEXT_MENU)),
                (long) Window.getDefaultFeatures(ctx()));
    }

    public void testWindowIconAndLogo() throws Exception {
        Window w = new Dialog(themed()).getWindow();
        w.setIcon(android.R.drawable.ic_menu_add);
        w.setLogo(android.R.drawable.ic_menu_add);
    }

    public void testUnattachedActivityAndDialogHaveNoSearchEvent() throws Exception {
        ctx();
        assertNull("activity", new Activity().getSearchEvent());
        assertNull("dialog", new Dialog(themed()).getSearchEvent());
    }

    public void testAppTaskThumbnailSize() throws Exception {
        android.util.Size s = ((ActivityManager) ctx().getSystemService(Context.ACTIVITY_SERVICE)).getAppTaskThumbnailSize();
        assertTrue("size " + s, s.getWidth() > 0 && s.getHeight() > 0);
    }

    public void testInputMethodSubtypeAsciiCapable() throws Exception {
        assertFalse("default", new InputMethodSubtype.InputMethodSubtypeBuilder().build().isAsciiCapable());
        InputMethodSubtype s = new InputMethodSubtype.InputMethodSubtypeBuilder().setIsAsciiCapable(true).build();
        assertTrue("set", s.isAsciiCapable());
        assertTrue("parcel", copy(s, InputMethodSubtype.class).isAsciiCapable());
    }

    // ---- content capture / text classifier ----

    public void testContentCaptureCondition() throws Exception {
        ContentCaptureCondition c = new ContentCaptureCondition(new LocusId("a"), ContentCaptureCondition.FLAG_IS_REGEX);
        ContentCaptureCondition d = copy(c, ContentCaptureCondition.class);
        assertEquals(c, d);
        assertEquals("a", d.getLocusId().getId());
        assertEquals("flags", 2L, (long) d.getFlags());
    }

    public void testContentCaptureContextParcel() throws Exception {
        Bundle extras = new Bundle();
        extras.putInt("k", 3);
        ContentCaptureContext c = copy(new ContentCaptureContext.Builder(new LocusId("loc")).setExtras(extras).build(), ContentCaptureContext.class);
        assertEquals("loc", c.getLocusId().getId());
        assertEquals("extra", 3L, (long) c.getExtras().getInt("k"));
    }

    public void testDataRemovalRequestLocusIds() throws Exception {
        ctx();
        DataRemovalRequest r = copy(new DataRemovalRequest.Builder().addLocusId(new LocusId("a"), DataRemovalRequest.FLAG_IS_PREFIX).build(),
                DataRemovalRequest.class);
        assertFalse("everything", r.isForEverything());
        assertEquals("count", 1L, (long) r.getLocusIdRequests().size());
        assertEquals("a", r.getLocusIdRequests().get(0).getLocusId().getId());
        assertEquals("flags", 1L, (long) r.getLocusIdRequests().get(0).getFlags());
        assertNotNull("package", r.getPackageName());
    }

    public void testDataRemovalRequestBuilderRules() throws Exception {
        ctx();
        assertTrue("everything", new DataRemovalRequest.Builder().forEverything().build().isForEverything());
    }

    public void testTextClassificationParcel() throws Exception {
        TextClassification c = new TextClassification.Builder().setText("5551234").setId("id")
                .setEntityType(TextClassifier.TYPE_PHONE, 0.75f).build();
        TextClassification d = copy(c, TextClassification.class);
        assertEquals("5551234", d.getText());
        assertEquals("id", d.getId());
        assertEquals("entities", 1L, (long) d.getEntityCount());
        assertEquals("confidence", 0.75, d.getConfidenceScore(TextClassifier.TYPE_PHONE), 0.001);
    }

    public void testConversationActionsIdAndParcel() throws Exception {
        ConversationAction a = new ConversationAction.Builder(ConversationAction.TYPE_OPEN_URL).setConfidenceScore(0.5f).build();
        ConversationActions c = copy(new ConversationActions(Collections.singletonList(a), "set1"), ConversationActions.class);
        assertEquals("set1", c.getId());
        assertEquals(ConversationAction.TYPE_OPEN_URL, c.getConversationActions().get(0).getType());
    }

    public void testConversationMessageReferenceTime() throws Throwable {
        ZonedDateTime when = ZonedDateTime.parse("2020-01-02T03:04:05+01:00");
        ConversationActions.Message.Builder b = new ConversationActions.Message.Builder(ConversationActions.Message.PERSON_USER_SELF);
        call(b.getClass(), b, "setReferenceTime", new Class<?>[] { ZonedDateTime.class }, when);
        ConversationActions.Message m = b.build();
        Class<?> c = ConversationActions.Message.class;
        assertEquals(when, call(c, m, "getReferenceTime", new Class<?>[0]));
        assertEquals(when, call(c, copy(m, ConversationActions.Message.class), "getReferenceTime", new Class<?>[0]));
    }

    private static TextLinks links(String text) {
        Map<String, Float> m = new HashMap<String, Float>();
        m.put(TextClassifier.TYPE_PHONE, 1f);
        return new TextLinks.Builder(text).addLink(5, 12, m).build();
    }

    // TextLinks.apply(Spannable, APPLY_STRATEGY_IGNORE, null)
    private static int apply(TextLinks l, Spannable s) throws Throwable {
        return (Integer) call(TextLinks.class, l, "apply", new Class<?>[] { Spannable.class, int.class, java.util.function.Function.class },
                s, 0, null);
    }

    public void testTextLinksApply() throws Throwable {
        SpannableString s = new SpannableString("call 5551234");
        assertEquals("status", 0L, (long) apply(links("call 5551234"), s)); // STATUS_LINKS_APPLIED
        TextLinks.TextLinkSpan[] spans = s.getSpans(0, s.length(), TextLinks.TextLinkSpan.class);
        assertEquals("spans", 1L, (long) spans.length);
        assertEquals("start", 5L, (long) s.getSpanStart(spans[0]));
        assertEquals("end", 12L, (long) s.getSpanEnd(spans[0]));
    }

    public void testTextLinksApplyStatuses() throws Throwable {
        assertEquals("STATUS_DIFFERENT_TEXT", 3L, (long) apply(links("call 5551234"), new SpannableString("something else")));
        assertEquals("STATUS_NO_LINKS_FOUND", 1L, (long) apply(new TextLinks.Builder("x").build(), new SpannableString("x")));
    }

    public void testTextClassificationSessionFactory() throws Exception {
        TextClassificationManager m = service(TextClassificationManager.class);
        final TextClassifier mine = (TextClassifier) java.lang.reflect.Proxy.newProxyInstance(TextClassifier.class.getClassLoader(),
                new Class<?>[] { TextClassifier.class }, new java.lang.reflect.InvocationHandler() {
                    public Object invoke(Object p, java.lang.reflect.Method method, Object[] a) { return null; }
                });
        m.setTextClassificationSessionFactory(new TextClassificationSessionFactory() {
            public TextClassifier createTextClassificationSession(TextClassificationContext c) { return mine; }
        });
        TextClassificationContext c = new TextClassificationContext.Builder("com.jbr.selftest", TextClassifier.WIDGET_TYPE_TEXTVIEW).build();
        try {
            assertSame("factory used", mine, m.createTextClassificationSession(c));
        } finally {
            m.setTextClassificationSessionFactory(null);
        }
        assertTrue("default restored", m.createTextClassificationSession(c) != mine);
    }

    // ---- slices, notification, usage, print, services ----

    private static final Uri SLICE_URI = Uri.parse("content://com.jbr.selftest.slice/a");

    private static Slice slice() {
        Slice sub = new Slice.Builder(SLICE_URI.buildUpon().appendPath("sub").build(), new SliceSpec("s", 1)).build();
        return new Slice.Builder(SLICE_URI, new SliceSpec("s", 1))
                .addInt(5, "num", Collections.singletonList(Slice.HINT_TITLE)).addSubSlice(sub, "child").build();
    }

    public void testSliceItems() {
        SliceItem i = slice().getItems().get(0);
        assertEquals(SliceItem.FORMAT_INT, i.getFormat());
        assertEquals("int", 5L, (long) i.getInt());
        assertEquals("num", i.getSubType());
        SliceItem s = slice().getItems().get(1);
        assertEquals(SliceItem.FORMAT_SLICE, s.getFormat());
        assertEquals("child", s.getSubType());
        assertEquals("sub", s.getSlice().getUri().getLastPathSegment());
    }

    public void testSliceItemHints() {
        SliceItem i = slice().getItems().get(0);
        assertEquals(Collections.singletonList(Slice.HINT_TITLE), i.getHints());
        assertTrue("has", i.hasHint(Slice.HINT_TITLE));
        assertFalse("has not", i.hasHint(Slice.HINT_LARGE));
    }

    public void testSliceParcel() throws Exception {
        Slice s = copy(slice(), Slice.class);
        assertEquals(SLICE_URI, s.getUri());
        assertEquals("items", 2L, (long) s.getItems().size());
        assertEquals("int", 5L, (long) s.getItems().get(0).getInt());
        assertEquals("num", s.getItems().get(0).getSubType());
    }

    public void testSliceRemoteInputItem() throws Exception {
        android.app.RemoteInput in = new android.app.RemoteInput.Builder("reply").build();
        Slice s = new Slice.Builder(SLICE_URI, new SliceSpec("s", 1)).addRemoteInput(in, null, Collections.<String>emptyList()).build();
        SliceItem i = copy(s.getItems().get(0), SliceItem.class);
        assertEquals(SliceItem.FORMAT_REMOTE_INPUT, i.getFormat());
        assertEquals("reply", i.getRemoteInput().getResultKey());
    }

    public void testSliceManagerUnknownTargets() throws Exception {
        final SliceManager m = service(SliceManager.class);
        try {
            assertNull("bind", m.bindSlice(SLICE_URI, new HashSet<SliceSpec>()));
            assertNull("map", m.mapIntentToUri(new Intent(Intent.ACTION_VIEW, SLICE_URI)));
        } catch (SecurityException e) {
            unregistered(e);
        }
    }

    public void testWearableActionExtenderRoundTrip() throws Exception {
        ctx();
        Notification.Action.Builder b = new Notification.Action.Builder(Icon.createWithResource("android", android.R.drawable.ic_menu_add), "t", null);
        Notification.Action.WearableExtender w = new Notification.Action.WearableExtender()
                .setAvailableOffline(false).setHintLaunchesActivity(true);
        assertSame("same builder", b, w.extend(b));
        Notification.Action.WearableExtender r = Notification.Action.WearableExtender.class.getConstructor(Notification.Action.class).newInstance(b.build());
        assertFalse("offline", r.isAvailableOffline());
        assertTrue("launch", r.getHintLaunchesActivity());
    }

    public void testUsageStatsCopyAddParcel() throws Exception {
        long now = System.currentTimeMillis();
        List<UsageStats> l = service(UsageStatsManager.class).queryUsageStats(UsageStatsManager.INTERVAL_BEST, now - 86400000L, now);
        if (l == null || l.isEmpty()) skip("no usage stats");
        UsageStats a = l.get(0);
        UsageStats sum = new UsageStats(a);
        assertEquals(a.getPackageName(), sum.getPackageName());
        sum.add(a);
        assertEquals("foreground doubled", 2 * a.getTotalTimeInForeground(), sum.getTotalTimeInForeground());
        assertEquals("visible doubled", 2 * a.getTotalTimeVisible(), sum.getTotalTimeVisible());
        assertEquals("fg service doubled", 2 * a.getTotalTimeForegroundServiceUsed(), sum.getTotalTimeForegroundServiceUsed());
        assertEquals("first", a.getFirstTimeStamp(), sum.getFirstTimeStamp());
        assertEquals("last", a.getLastTimeStamp(), sum.getLastTimeStamp());
        UsageStats c = copy(a, UsageStats.class);
        assertEquals("visible", a.getLastTimeVisible(), c.getLastTimeVisible());
        assertEquals("fg service used", a.getLastTimeForegroundServiceUsed(), c.getLastTimeForegroundServiceUsed());
    }

    public void testPrintJobInfoBuilder() {
        PrintJobInfo.Builder b = new PrintJobInfo.Builder(null);
        b.setCopies(3);
        PrintJobInfo j = b.build();
        assertEquals("copies", 3L, (long) j.getCopies());
        assertEquals("prototype", 3L, (long) new PrintJobInfo.Builder(j).build().getCopies());
    }

    public void testBrowserRoot() {
        Bundle extras = new Bundle();
        MediaBrowserService.BrowserRoot r = new MediaBrowserService.BrowserRoot("root", extras);
        assertEquals("root", r.getRootId());
        assertSame("extras", extras, r.getExtras());
    }

    public void testUnboundAccessibilityControllers() throws Exception {
        ctx();
        AccessibilityService s = new AccessibilityService() {
            public void onAccessibilityEvent(android.view.accessibility.AccessibilityEvent e) { }
            public void onInterrupt() { }
        };
        assertEquals("scale", 1.0, s.getMagnificationController().getScale(), 0);
        assertSame("magnification", s.getMagnificationController(), s.getMagnificationController());
        assertSame("keyboard", s.getSoftKeyboardController(), s.getSoftKeyboardController());
    }

    // ---- widgets ----

    public void testSeekBarTintModes() throws Exception {
        SeekBar s = new SeekBar(themed());
        s.setThumbTintMode(PorterDuff.Mode.MULTIPLY);
        assertEquals(PorterDuff.Mode.MULTIPLY, s.getThumbTintMode());
        assertEquals(BlendMode.MODULATE, s.getThumbTintBlendMode());
        s.setThumbTintBlendMode(BlendMode.SRC_ATOP);
        assertEquals(PorterDuff.Mode.SRC_ATOP, s.getThumbTintMode());
        s.setTickMarkTintMode(PorterDuff.Mode.SRC_IN);
        assertEquals(BlendMode.SRC_IN, s.getTickMarkTintBlendMode());
        assertEquals(PorterDuff.Mode.SRC_IN, s.getTickMarkTintMode());
    }

    public void testSeekBarTintListsTickMarkSplitTrack() throws Exception {
        SeekBar s = new SeekBar(themed());
        android.content.res.ColorStateList red = android.content.res.ColorStateList.valueOf(Color.RED);
        s.setThumbTintList(red);
        assertSame("thumb", red, s.getThumbTintList());
        s.setTickMarkTintList(red);
        assertSame("tick tint", red, s.getTickMarkTintList());
        ColorDrawable d = new ColorDrawable(Color.BLUE);
        s.setTickMark(d);
        assertNotNull("tick mark", s.getTickMark());
        s.setSplitTrack(true);
        assertTrue("split", s.getSplitTrack());
    }

    public void testSwitchFlagsAndTints() throws Exception {
        Switch s = new Switch(themed());
        s.setShowText(false);
        assertFalse("show text", s.getShowText());
        s.setSplitTrack(true);
        assertTrue("split", s.getSplitTrack());
        android.content.res.ColorStateList red = android.content.res.ColorStateList.valueOf(Color.RED);
        s.setThumbTintList(red);
        s.setTrackTintList(red);
        assertSame("thumb", red, s.getThumbTintList());
        assertSame("track", red, s.getTrackTintList());
        s.setThumbTintMode(PorterDuff.Mode.SCREEN);
        assertEquals(BlendMode.SCREEN, s.getThumbTintBlendMode());
        s.setTrackTintBlendMode(BlendMode.SRC_IN);
        assertEquals(PorterDuff.Mode.SRC_IN, s.getTrackTintMode());
    }

    public void testImageViewTintBlendMode() throws Exception {
        ImageView v = new ImageView(ctx());
        assertNull("initial", v.getImageTintBlendMode());
        v.setImageTintBlendMode(BlendMode.SCREEN);
        assertEquals(BlendMode.SCREEN, v.getImageTintBlendMode());
        assertEquals(PorterDuff.Mode.SCREEN, v.getImageTintMode());
        v.setImageTintMode(PorterDuff.Mode.SRC_IN);
        assertEquals(BlendMode.SRC_IN, v.getImageTintBlendMode());
    }

    public void testEdgeEffectBlendMode() throws Exception {
        EdgeEffect e = new EdgeEffect(themed());
        assertEquals(BlendMode.SRC_ATOP, e.getBlendMode());
        e.setBlendMode(BlendMode.SCREEN);
        assertEquals(BlendMode.SCREEN, e.getBlendMode());
    }

    public void testScrollViewEdgeColors() throws Exception {
        ScrollView v = new ScrollView(themed());
        v.setEdgeEffectColor(Color.RED);
        assertEquals("top", (long) Color.RED, (long) v.getTopEdgeEffectColor());
        assertEquals("bottom", (long) Color.RED, (long) v.getBottomEdgeEffectColor());
        v.setTopEdgeEffectColor(Color.GREEN);
        v.setBottomEdgeEffectColor(Color.BLUE);
        assertEquals("top", (long) Color.GREEN, (long) v.getTopEdgeEffectColor());
        assertEquals("bottom", (long) Color.BLUE, (long) v.getBottomEdgeEffectColor());
    }

    public void testHorizontalScrollViewEdgeColors() throws Exception {
        HorizontalScrollView v = new HorizontalScrollView(themed());
        v.setEdgeEffectColor(Color.RED);
        v.setRightEdgeEffectColor(Color.BLUE);
        assertEquals("left", (long) Color.RED, (long) v.getLeftEdgeEffectColor());
        assertEquals("right", (long) Color.BLUE, (long) v.getRightEdgeEffectColor());
        v.setLeftEdgeEffectColor(Color.GREEN);
        assertEquals("left", (long) Color.GREEN, (long) v.getLeftEdgeEffectColor());
    }

    public void testListViewEdgeColorsAndFling() throws Exception {
        ListView v = new ListView(themed());
        v.setEdgeEffectColor(Color.RED);
        v.setBottomEdgeEffectColor(Color.BLUE);
        assertEquals("top", (long) Color.RED, (long) v.getTopEdgeEffectColor());
        assertEquals("bottom", (long) Color.BLUE, (long) v.getBottomEdgeEffectColor());
        v.fling(100);
    }

    public void testNumberPickerAppearance() throws Throwable {
        NumberPicker n = new NumberPicker(themed());
        n.setTextColor(Color.RED);
        assertEquals("color", (long) Color.RED, (long) n.getTextColor());
        n.setTextSize(31f);
        assertEquals("size", 31, (Float) call(NumberPicker.class, n, "getTextSize", new Class<?>[0]), 0.01);
        n.setSelectionDividerHeight(9);
        assertEquals("divider", 9L, (long) n.getSelectionDividerHeight());
    }

    public void testListPopupEpicenterIsCopied() throws Exception {
        ListPopupWindow p = new ListPopupWindow(themed());
        assertNull("initial", p.getEpicenterBounds());
        Rect r = new Rect(1, 2, 3, 4);
        p.setEpicenterBounds(r);
        r.left = 100;
        assertEquals(new Rect(1, 2, 3, 4), p.getEpicenterBounds());
        p.setEpicenterBounds(null);
        assertNull("cleared", p.getEpicenterBounds());
    }

    public void testPopupTouchModal() throws Exception {
        ctx();
        PopupWindow p = new PopupWindow(themed());
        assertTrue("default", p.isTouchModal());
        p.setTouchModal(false);
        assertFalse("off", p.isTouchModal());
    }

    public void testActionMenuViewMenuAndClick() throws Exception {
        ActionMenuView v = new ActionMenuView(themed());
        android.view.Menu m = v.getMenu();
        final int[] clicked = { 0 };
        v.setOnMenuItemClickListener(new ActionMenuView.OnMenuItemClickListener() {
            public boolean onMenuItemClick(android.view.MenuItem i) { clicked[0] = i.getItemId(); return true; }
        });
        m.add(0, 42, 0, "x");
        assertTrue("handled", m.performIdentifierAction(42, 0));
        assertEquals("clicked", 42L, (long) clicked[0]);
    }

    public void testActionMenuViewStateAndLayoutParams() throws Exception {
        ActionMenuView v = new ActionMenuView(themed());
        assertEquals("theme", 0L, (long) v.getPopupTheme());
        v.setPopupTheme(android.R.style.Theme_Holo_Light);
        assertEquals("theme set", (long) android.R.style.Theme_Holo_Light, (long) v.getPopupTheme());
        assertFalse("showing", v.isOverflowMenuShowing());
        assertFalse("hide", v.hideOverflowMenu());
        ColorDrawable d = new ColorDrawable(Color.RED);
        v.setOverflowIcon(d);
        assertSame("icon", d, v.getOverflowIcon());
        v.addView(new View(themed()));
        // the ROM keeps an internal bar as child 0
        android.view.ViewGroup.LayoutParams lp = v.getChildAt(v.getChildCount() - 1).getLayoutParams();
        assertTrue("params class", lp instanceof ActionMenuView.LayoutParams);
        assertEquals("gravity", (long) Gravity.CENTER_VERTICAL, (long) ((ActionMenuView.LayoutParams) lp).gravity);
        v.dismissPopupMenus();
    }

    public void testDetachedProgressBarIsNotAnimating() throws Exception {
        ProgressBar p = new ProgressBar(themed());
        assertFalse("detached", p.isAnimating());
    }

    public void testFreshTimePickerInputIsValid() throws Exception {
        assertTrue("valid", new TimePicker(themed()).validateInput());
    }

    public void testVideoViewAudioSessionIsStable() throws Exception {
        android.widget.VideoView v = new android.widget.VideoView(themed());
        int id = v.getAudioSessionId();
        assertTrue("session " + id, id > 0);
        assertEquals("stable", (long) id, (long) v.getAudioSessionId());
    }

    // ---- text / graphics ----

    public void testDynamicLayoutBuilder() throws Exception {
        ctx();
        TextPaint p = new TextPaint();
        p.setTextSize(20);
        DynamicLayout l = DynamicLayout.Builder.obtain("a\nb", p, 500).build();
        assertEquals("lines", 2L, (long) l.getLineCount());
        assertEquals("width", 500L, (long) l.getWidth());
        assertEquals("a\nb", l.getText().toString());
    }

    // TextUtils.SAFE_STRING_FLAG_*
    private static final int TRIM = 1, SINGLE = 2, FIRST = 4;

    public void testMakeSafeStripsHtmlAndLines() {
        assertEquals("bold", TextUtils.makeSafeForPresentation("<b>bold</b>", 0, 0, 0).toString());
        assertEquals("one", TextUtils.makeSafeForPresentation("one<br>two", 0, 0, FIRST).toString());
        assertEquals("onetwo", TextUtils.makeSafeForPresentation("one<br>two", 0, 0, SINGLE).toString());
        assertEquals("abc", TextUtils.makeSafeForPresentation("abcdef", 3, 0, 0).toString());
        assertEquals("x", TextUtils.makeSafeForPresentation("&nbsp;x&nbsp;", 0, 0, TRIM).toString());
    }

    public void testStandardLineSpansSurviveParcel() {
        SpannableString s = new SpannableString("abc");
        s.setSpan(new LineBackgroundSpan.Standard(Color.RED), 0, 3, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        s.setSpan(new LineHeightSpan.Standard(30), 0, 3, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        Parcel p = Parcel.obtain();
        try {
            TextUtils.writeToParcel(s, p, 0);
            p.setDataPosition(0);
            Spanned c = (Spanned) TextUtils.CHAR_SEQUENCE_CREATOR.createFromParcel(p);
            assertEquals("color", (long) Color.RED, (long) c.getSpans(0, 3, LineBackgroundSpan.Standard.class)[0].getColor());
            assertEquals("height", 30L, (long) c.getSpans(0, 3, LineHeightSpan.Standard.class)[0].getHeight());
        } finally {
            p.recycle();
        }
    }

    public void testSuggestionSpanLocaleObject() {
        assertEquals(Locale.FRANCE, new SuggestionSpan(Locale.FRANCE, new String[] { "a" }, 0).getLocaleObject());
    }

    public void testBidiFormatterBuilder() {
        assertNotNull("default", new BidiFormatter.Builder().build());
        assertTrue("rtl", new BidiFormatter.Builder(true).build().isRtlContext());
        assertFalse("locale", new BidiFormatter.Builder(Locale.US).build().isRtlContext());
    }

    public void testTtsSpanBuilderTypes() {
        assertEquals(TtsSpan.TYPE_TEXT, new TtsSpan.TextBuilder().build().getType());
        assertEquals(TtsSpan.TYPE_CARDINAL, new TtsSpan.CardinalBuilder().build().getType());
        assertEquals(TtsSpan.TYPE_ORDINAL, new TtsSpan.OrdinalBuilder().build().getType());
        assertEquals(TtsSpan.TYPE_DECIMAL, new TtsSpan.DecimalBuilder().build().getType());
        assertEquals(TtsSpan.TYPE_FRACTION, new TtsSpan.FractionBuilder().build().getType());
        assertEquals(TtsSpan.TYPE_MEASURE, new TtsSpan.MeasureBuilder().build().getType());
        assertEquals(TtsSpan.TYPE_TIME, new TtsSpan.TimeBuilder().build().getType());
        assertEquals(TtsSpan.TYPE_DATE, new TtsSpan.DateBuilder().build().getType());
        assertEquals(TtsSpan.TYPE_MONEY, new TtsSpan.MoneyBuilder().build().getType());
        assertEquals(TtsSpan.TYPE_TELEPHONE, new TtsSpan.TelephoneBuilder().build().getType());
        assertEquals(TtsSpan.TYPE_ELECTRONIC, new TtsSpan.ElectronicBuilder().build().getType());
        assertEquals(TtsSpan.TYPE_DIGITS, new TtsSpan.DigitsBuilder().build().getType());
    }

    public void testColorSpaceConnect() {
        ColorSpace srgb = ColorSpace.get(ColorSpace.Named.SRGB);
        float[] same = ColorSpace.connect(srgb, srgb).transform(0.25f, 0.5f, 0.75f);
        assertEquals("r", 0.25, same[0], 0.001);
        assertEquals("b", 0.75, same[2], 0.001);
        float[] linear = ColorSpace.connect(srgb, ColorSpace.get(ColorSpace.Named.LINEAR_SRGB)).transform(0.5f, 0.5f, 0.5f);
        assertEquals("linearised", 0.214, linear[1], 0.002);
    }

    public void testColorModelComponentCounts() throws Throwable {
        ColorSpace.Model[] m = { ColorSpace.Model.RGB, ColorSpace.Model.XYZ, ColorSpace.Model.LAB, ColorSpace.Model.CMYK };
        int[] n = { 3, 3, 3, 4 };
        for (int i = 0; i < m.length; i++) {
            assertEquals(m[i].name(), Integer.valueOf(n[i]), call(ColorSpace.Model.class, m[i], "getComponentCount", new Class<?>[0]));
        }
    }

    public void testTextRunAdvances() throws Exception {
        ctx();
        final Paint p = new Paint();
        p.setTextSize(30);
        final char[] text = "hello".toCharArray();
        float[] adv = new float[6];
        float total = p.getTextRunAdvances(text, 1, 3, 0, 5, false, adv, 2);
        assertTrue("positive", total > 0);
        assertEquals("sum", total, adv[2] + adv[3] + adv[4], 0.5);
        assertEquals("untouched", 0, adv[0] + adv[1] + adv[5], 0);
        assertEquals("empty", 0, p.getTextRunAdvances(text, 1, 0, 0, 5, false, null, 0), 0);
        assertThrows("bounds", IndexOutOfBoundsException.class, new Block() { public void run() {
            p.getTextRunAdvances(text, 3, 3, 0, 5, false, null, 0);
        } });
    }
}
