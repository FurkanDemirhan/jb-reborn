package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import android.animation.AnimatorSet;
import android.animation.ValueAnimator;
import android.app.RemoteAction;
import android.app.admin.SecurityLog;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.le.ScanRecord;
import android.bluetooth.le.ScanResult;
import android.companion.AssociationRequest;
import android.companion.BluetoothDeviceFilter;
import android.companion.BluetoothLeDeviceFilter;
import android.companion.DeviceFilter;
import android.companion.WifiDeviceFilter;
import android.content.pm.SharedLibraryInfo;
import android.content.pm.VersionedPackage;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.fonts.Font;
import android.graphics.fonts.SystemFonts;
import android.icu.util.ULocale;
import android.media.AudioAttributes;
import android.media.AudioFormat;
import android.media.AudioManager;
import android.media.VolumeShaper;
import android.mtp.MtpObjectInfo;
import android.net.ConnectivityManager;
import android.net.NetworkCapabilities;
import android.net.NetworkRequest;
import android.net.ProxyInfo;
import android.net.Uri;
import android.os.LocaleList;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.ParcelUuid;
import android.os.UserHandle;
import android.print.PrintAttributes;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.security.keystore.KeyProtection;
import android.text.Html;
import android.text.Spannable;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.TextUtils;
import android.text.style.EasyEditSpan;
import android.text.style.LocaleSpan;
import android.text.style.QuoteSpan;
import android.text.style.URLSpan;
import android.text.util.Linkify;
import android.view.Display;
import android.view.View;
import android.view.accessibility.CaptioningManager;
import android.view.textclassifier.TextClassification;
import android.view.textclassifier.TextClassifier;
import android.view.textclassifier.TextLanguage;
import android.view.textclassifier.TextLinks;
import android.view.textclassifier.TextSelection;

import java.lang.reflect.Constructor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.Spliterator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Android 10 behaviour of the classes implemented for the 4.2.2 ROM on 2026-12-17. Every expected value
 * comes from the Android 10 sources under ref/android-10 (cited per class in the comments) or from
 * artifacts/apidiff/ref.tsv, never from this ROM's implementation.
 */
public class Round10Tests {

    // ---------------------------------------------------------------- helpers

    private static byte[] bytes(int... values) {
        byte[] out = new byte[values.length];
        for (int i = 0; i < values.length; i++) {
            out[i] = (byte) values[i];
        }
        return out;
    }

    private static <T> T roundTrip(Parcelable p, Parcelable.Creator<T> creator) {
        Parcel parcel = Parcel.obtain();
        try {
            p.writeToParcel(parcel, 0);
            parcel.setDataPosition(0);
            return creator.createFromParcel(parcel);
        } finally {
            parcel.recycle();
        }
    }

    private static boolean has(int flags, int bit) {
        return (flags & bit) == bit;
    }

    private static ParcelUuid uuid(String text) {
        return ParcelUuid.fromString(text);
    }

    /**
     * Calls a public method by reflection. Used for members Android 10 has but this ROM's compile
     * classpath lacks: the call fails with a message naming the missing member, so the ROM is the failure.
     */
    private static Object call(Object target, String name, Object... args) {
        for (Method m : target.getClass().getMethods()) {
            if (m.getName().equals(name) && matches(m.getParameterTypes(), args)) {
                return invokeOrRethrow(m, target, args);
            }
        }
        fail("ROM lacks " + target.getClass().getName() + "." + name + " (Android 10 has it)");
        return null;
    }

    private static Object staticCall(Class<?> cls, String name, Object... args) {
        for (Method m : cls.getMethods()) {
            if (m.getName().equals(name) && matches(m.getParameterTypes(), args)
                    && Modifier.isStatic(m.getModifiers())) {
                return invokeOrRethrow(m, null, args);
            }
        }
        fail("ROM lacks static " + cls.getName() + "." + name + " (Android 10 has it)");
        return null;
    }

    private static Object invokeOrRethrow(Method m, Object target, Object[] args) {
        try {
            return m.invoke(target, args);
        } catch (InvocationTargetException e) {
            throw unchecked(e.getCause());
        } catch (IllegalAccessException e) {
            throw new AssertionError("cannot call " + m.getName() + ": " + e);
        }
    }

    /** Constructor by reflection, same contract as call(): a missing Android 10 constructor fails the test. */
    private static Object construct(Class<?> cls, Object... args) {
        for (java.lang.reflect.Constructor<?> c : cls.getConstructors()) {
            if (matches(c.getParameterTypes(), args)) {
                try {
                    return c.newInstance(args);
                } catch (InvocationTargetException e) {
                    throw unchecked(e.getCause());
                } catch (ReflectiveOperationException e) {
                    throw new AssertionError("cannot construct " + cls.getName() + ": " + e);
                }
            }
        }
        fail("ROM lacks constructor " + cls.getName() + " for " + args.length
                + " argument(s) of the Android 10 types (Android 10 has it)");
        return null;
    }

    private static Object staticField(Class<?> cls, String name) {
        try {
            return cls.getField(name).get(null);
        } catch (NoSuchFieldException e) {
            fail("ROM lacks " + cls.getName() + "." + name + " (Android 10 has it)");
            return null;
        } catch (IllegalAccessException e) {
            throw new AssertionError("cannot read " + name + ": " + e);
        }
    }

    private static RuntimeException unchecked(Throwable t) {
        if (t instanceof RuntimeException) {
            return (RuntimeException) t;
        }
        if (t instanceof Error) {
            throw (Error) t;
        }
        return new RuntimeException("threw " + t);
    }

    private static boolean matches(Class<?>[] params, Object[] args) {
        if (params.length != args.length) {
            return false;
        }
        for (int i = 0; i < params.length; i++) {
            if (!accepts(params[i], args[i])) {
                return false;
            }
        }
        return true;
    }

    private static boolean accepts(Class<?> p, Object a) {
        if (a == null) {
            return !p.isPrimitive();
        }
        if (!p.isPrimitive()) {
            return p.isInstance(a);
        }
        if (p == int.class) return a instanceof Integer;
        if (p == long.class) return a instanceof Long || a instanceof Integer;
        if (p == float.class) return a instanceof Float;
        if (p == double.class) return a instanceof Double || a instanceof Float || a instanceof Integer;
        if (p == boolean.class) return a instanceof Boolean;
        if (p == byte.class) return a instanceof Byte;
        if (p == short.class) return a instanceof Short;
        if (p == char.class) return a instanceof Character;
        return false;
    }

    private static Object field(Object target, String name) {
        try {
            return target.getClass().getField(name).get(target);
        } catch (NoSuchFieldException e) {
            fail("ROM lacks field " + target.getClass().getName() + "." + name + " (Android 10 has it)");
            return null;
        } catch (IllegalAccessException e) {
            throw new AssertionError("cannot read " + name + ": " + e);
        }
    }

    private static int staticInt(Class<?> cls, String name) {
        try {
            return cls.getField(name).getInt(null);
        } catch (NoSuchFieldException e) {
            fail("ROM lacks " + cls.getName() + "." + name + " (Android 10 has it)");
            return 0;
        } catch (IllegalAccessException e) {
            throw new AssertionError("cannot read " + name + ": " + e);
        }
    }

    private static int callInt(Object target, String name, Object... args) {
        return (Integer) call(target, name, args);
    }

    private static long callLong(Object target, String name, Object... args) {
        return (Long) call(target, name, args);
    }

    private static boolean callBool(Object target, String name, Object... args) {
        return (Boolean) call(target, name, args);
    }

    // Android 10 values of constants this ROM does not expose at compile time (source line in each comment)
    private static final int PHY_LE_1M = 1;                  // BluetoothDevice.java:823
    private static final int PHY_LE_2M = 2;                  // BluetoothDevice.java:829
    private static final int PHY_LE_CODED = 3;               // BluetoothDevice.java:835
    private static final int MEDIUM_BLUETOOTH = 0;           // companion/DeviceFilter.java:37
    private static final int MEDIUM_BLUETOOTH_LE = 1;        // companion/DeviceFilter.java:39
    private static final int MEDIUM_WIFI = 2;                // companion/DeviceFilter.java:41
    private static final int REQUEST_ID_UNSET = 0;           // ConnectivityManager.java:731
    private static final int STREAM_ACCESSIBILITY = 10;      // media/AudioSystem.java:76
    private static final int AUDIO_FLAG_SECURE = 1 << 1;     // AudioAttributes.java:296
    private static final int AUDIO_FLAG_NO_SYSTEM_CAPTURE = 1 << 12; // AudioAttributes.java:389
    private static final int ENCODING_PCM_FLOAT = 4;         // AudioFormat.java:237
    private static final int SAMPLE_RATE_UNSPECIFIED = 0;    // AudioFormat.java:423
    private static final int OPTION_FLAG_CLOCK_TIME = 1 << 1; // VolumeShaper.java:341
    private static final int TRANSPORT_TEST = 7;             // NetworkCapabilities.java:682
    private static final int HTML_MODE_LEGACY = 0;          // Html.java:155
    private static final int HTML_MODE_COMPACT = 0x3F;       // Html.java:163-169
    private static final int HTML_SEPARATOR_PARAGRAPH = 1;   // Html.java:112
    private static final int HTML_OPTION_USE_CSS_COLORS = 0x100; // Html.java:148
    private static final int AUDIO_FLAG_MUTE_HAPTIC = 1 << 11; // AudioAttributes.java:383
    private static final int INSET_UNDEFINED = Integer.MIN_VALUE; // LayerDrawable.java:94
    private static final int PADDING_MODE_NEST = 0;          // LayerDrawable.java:79
    private static final int PADDING_MODE_STACK = 1;         // LayerDrawable.java:86

    // ---------------------------------------------------------------- android.bluetooth.le.ScanRecord
    // ref/android-10/frameworks/base/core/java/android/bluetooth/le/ScanRecord.java (parseFromBytes)

    public void testScanRecordParseNullReturnsNull() {
        assertNull("parseFromBytes(null)", ScanRecord.parseFromBytes(null));
    }

    public void testScanRecordEmptyBytesHaveDefaults() {
        byte[] raw = new byte[0];
        ScanRecord r = ScanRecord.parseFromBytes(raw);
        assertNotNull("record", r);
        assertEquals("flags absent is -1", -1, r.getAdvertiseFlags());
        assertNull("no service uuids is null", r.getServiceUuids());
        assertEquals("solicitation list empty", 0, r.getServiceSolicitationUuids().size());
        assertEquals("no manufacturer data", 0, r.getManufacturerSpecificData().size());
        assertEquals("no service data", 0, r.getServiceData().size());
        assertEquals("absent tx power is MIN_VALUE", Integer.MIN_VALUE, r.getTxPowerLevel());
        assertNull("no local name", r.getDeviceName());
        assertSame("getBytes returns the input array", raw, r.getBytes());
    }

    public void testScanRecordFlagsFieldIsRead() {
        assertEquals("flags value", 6, ScanRecord.parseFromBytes(bytes(0x02, 0x01, 0x06)).getAdvertiseFlags());
    }

    public void testScanRecord16BitUuidListsAreLittleEndianAndOrdered() {
        ScanRecord complete = ScanRecord.parseFromBytes(bytes(0x03, 0x03, 0x0F, 0x18));
        assertEquals("complete list has one uuid", 1, complete.getServiceUuids().size());
        assertEquals("0x180F on the Bluetooth base uuid",
                uuid("0000180f-0000-1000-8000-00805f9b34fb"), complete.getServiceUuids().get(0));

        List<ParcelUuid> partial = ScanRecord.parseFromBytes(bytes(0x05, 0x02, 0x0F, 0x18, 0x0A, 0x18))
                .getServiceUuids();
        assertEquals("partial list has two uuids", 2, partial.size());
        assertEquals("first uuid kept first", uuid("0000180f-0000-1000-8000-00805f9b34fb"), partial.get(0));
        assertEquals("second uuid", uuid("0000180a-0000-1000-8000-00805f9b34fb"), partial.get(1));
    }

    public void testScanRecord128BitUuidIsLittleEndian() {
        // 6E400001-B5A3-F393-E0A9-E50E24DCCA9E stored least significant byte first
        byte[] raw = bytes(0x11, 0x07,
                0x9E, 0xCA, 0xDC, 0x24, 0x0E, 0xE5, 0xA9, 0xE0,
                0x93, 0xF3, 0xA3, 0xB5, 0x01, 0x00, 0x40, 0x6E);
        List<ParcelUuid> uuids = ScanRecord.parseFromBytes(raw).getServiceUuids();
        assertEquals("one 128-bit uuid", 1, uuids.size());
        assertEquals("128-bit uuid decoded", uuid("6e400001-b5a3-f393-e0a9-e50e24dcca9e"), uuids.get(0));
    }

    public void testScanRecordManufacturerIdIsLittleEndian() {
        ScanRecord r = ScanRecord.parseFromBytes(bytes(0x05, 0xFF, 0x4C, 0x00, 0x02, 0x15));
        assertEquals("one manufacturer entry", 1, r.getManufacturerSpecificData().size());
        assertEquals("id 0x004C maps to the payload after the id", bytes(0x02, 0x15),
                r.getManufacturerSpecificData(0x004C));
        assertNull("other manufacturer id", r.getManufacturerSpecificData(0x0006));
    }

    public void testScanRecordServiceData16BitIsKeyedByUuid() {
        ScanRecord r = ScanRecord.parseFromBytes(bytes(0x05, 0x16, 0xAA, 0xFE, 0x10, 0x20));
        assertEquals("payload after the 16-bit uuid", bytes(0x10, 0x20),
                r.getServiceData(uuid("0000feaa-0000-1000-8000-00805f9b34fb")));
        assertNull("null uuid lookup", r.getServiceData((ParcelUuid) null));
    }

    public void testScanRecordTxPowerIsSignedByte() {
        assertEquals("0xF6 is -10 dBm", -10,
                ScanRecord.parseFromBytes(bytes(0x02, 0x0A, 0xF6)).getTxPowerLevel());
    }

    public void testScanRecordLocalNameShortAndComplete() {
        assertEquals("short name", "JBR", ScanRecord.parseFromBytes(bytes(0x04, 0x08, 'J', 'B', 'R')).getDeviceName());
        assertEquals("complete name", "JBR", ScanRecord.parseFromBytes(bytes(0x04, 0x09, 'J', 'B', 'R')).getDeviceName());
    }

    public void testScanRecordZeroLengthByteStopsParsing() {
        ScanRecord r = ScanRecord.parseFromBytes(bytes(0x02, 0x01, 0x06, 0x00, 0x02, 0x0A, 0xF6));
        assertEquals("field before the zero length is read", 6, r.getAdvertiseFlags());
        assertEquals("field after the zero length is ignored", Integer.MIN_VALUE, r.getTxPowerLevel());
    }

    public void testScanRecordTruncatedFieldYieldsEmptyRecordWithRawBytes() {
        byte[] raw = bytes(0x05, 0x09, 0x41);
        ScanRecord r = ScanRecord.parseFromBytes(raw);
        assertEquals("error gives flags -1", -1, r.getAdvertiseFlags());
        assertNull("error gives no name", r.getDeviceName());
        assertEquals("error gives MIN_VALUE tx power", Integer.MIN_VALUE, r.getTxPowerLevel());
        assertSame("raw bytes are kept", raw, r.getBytes());
    }

    public void testScanRecordUnknownFieldIsSkippedAndSolicitationParsed() {
        ScanRecord r = ScanRecord.parseFromBytes(bytes(0x03, 0x0D, 0x01, 0x02, 0x02, 0x01, 0x06,
                0x03, 0x14, 0x0F, 0x18));
        assertEquals("flags after an unknown field", 6, r.getAdvertiseFlags());
        assertEquals("one solicitation uuid", 1, r.getServiceSolicitationUuids().size());
        assertEquals("solicitation uuid", uuid("0000180f-0000-1000-8000-00805f9b34fb"),
                r.getServiceSolicitationUuids().get(0));
    }

    public void testScanRecordMixedAdvertisement() {
        ScanRecord r = ScanRecord.parseFromBytes(bytes(
                0x02, 0x01, 0x06,
                0x03, 0x03, 0x0F, 0x18,
                0x04, 0x09, 'J', 'B', 'R',
                0x02, 0x0A, 0xF6,
                0x05, 0xFF, 0x4C, 0x00, 0x02, 0x15));
        assertEquals("flags", 6, r.getAdvertiseFlags());
        assertEquals("uuid", uuid("0000180f-0000-1000-8000-00805f9b34fb"), r.getServiceUuids().get(0));
        assertEquals("name", "JBR", r.getDeviceName());
        assertEquals("tx power", -10, r.getTxPowerLevel());
        assertEquals("manufacturer payload", bytes(0x02, 0x15), r.getManufacturerSpecificData(0x004C));
    }

    // ---------------------------------------------------------------- android.bluetooth.le.ScanResult
    // ref/android-10/frameworks/base/core/java/android/bluetooth/le/ScanResult.java

    public void testScanResultLegacyConstructorDefaults() {
        ScanResult sr = new ScanResult(null, null, -40, 1234L);
        assertTrue("legacy", sr.isLegacy());
        assertTrue("connectable", sr.isConnectable());
        assertEquals("data complete", 0, sr.getDataStatus());
        assertEquals("primary phy LE 1M", PHY_LE_1M, sr.getPrimaryPhy());
        assertEquals("secondary phy unused", ScanResult.PHY_UNUSED, sr.getSecondaryPhy());
        assertEquals("sid not present", ScanResult.SID_NOT_PRESENT, sr.getAdvertisingSid());
        assertEquals("tx power 127 means not available", 127, sr.getTxPower());
        assertEquals("periodic interval 0", 0, sr.getPeriodicAdvertisingInterval());
        assertEquals("rssi", -40, sr.getRssi());
        assertEquals("timestamp", 1234L, sr.getTimestampNanos());
    }

    public void testScanResultParcelRoundTripKeepsFields() {
        ScanRecord record = ScanRecord.parseFromBytes(bytes(0x02, 0x01, 0x06));
        ScanResult sr = new ScanResult(null, 0x01, PHY_LE_CODED, 2, 5, -20, -70, 100,
                record, 99L);
        ScanResult back = roundTrip(sr, ScanResult.CREATOR);
        assertFalse("not legacy", back.isLegacy());
        assertTrue("connectable", back.isConnectable());
        assertEquals("primary phy", PHY_LE_CODED, back.getPrimaryPhy());
        assertEquals("secondary phy", 2, back.getSecondaryPhy());
        assertEquals("sid", 5, back.getAdvertisingSid());
        assertEquals("tx power", -20, back.getTxPower());
        assertEquals("rssi", -70, back.getRssi());
        assertEquals("periodic interval", 100, back.getPeriodicAdvertisingInterval());
        assertEquals("timestamp", 99L, back.getTimestampNanos());
        assertNull("null device stays null", back.getDevice());
        assertEquals("scan record bytes survive", 6, back.getScanRecord().getAdvertiseFlags());
    }

    // ---------------------------------------------------------------- android.companion
    // ref/android-10/frameworks/base/core/java/android/companion/*.java

    public void testAssociationRequestDefaults() {
        AssociationRequest req = new AssociationRequest.Builder().build();
        assertFalse("single device defaults to false", req.isSingleDevice());
        assertEquals("no filters", 0, req.getDeviceFilters().size());
    }

    public void testAssociationRequestSkipsNullFilterAndKeepsSingleDevice() {
        AssociationRequest req = new AssociationRequest.Builder()
                .setSingleDevice(true)
                .addDeviceFilter(new WifiDeviceFilter.Builder().build())
                .addDeviceFilter(null)
                .build();
        assertTrue("single device", req.isSingleDevice());
        assertEquals("null filter ignored", 1, req.getDeviceFilters().size());
        assertTrue("wifi filter kept", req.getDeviceFilters().get(0) instanceof WifiDeviceFilter);
    }

    public void testAssociationRequestBuilderIsSingleUse() {
        AssociationRequest.Builder builder = new AssociationRequest.Builder();
        builder.build();
        assertThrows("setter after build", IllegalStateException.class,
                () -> builder.setSingleDevice(true));
        assertThrows("second build", IllegalStateException.class, () -> builder.build());
    }

    public void testAssociationRequestParcelRoundTrip() {
        AssociationRequest req = new AssociationRequest.Builder()
                .setSingleDevice(true)
                .addDeviceFilter(new BluetoothDeviceFilter.Builder().setAddress("00:11:22:33:44:55").build())
                .build();
        AssociationRequest back = roundTrip(req, AssociationRequest.CREATOR);
        assertEquals("equal after parcel", req, back);
        assertEquals("hash equal after parcel", req.hashCode(), back.hashCode());
        assertTrue("single device kept", back.isSingleDevice());
    }

    public void testBluetoothDeviceFilterBuilderFields() {
        ParcelUuid service = uuid("0000180d-0000-1000-8000-00805f9b34fb");
        BluetoothDeviceFilter f = new BluetoothDeviceFilter.Builder()
                .setAddress("00:11:22:33:44:55")
                .addServiceUuid(service, null)
                .build();
        assertEquals("address", "00:11:22:33:44:55", f.getAddress());
        assertEquals("one service uuid", 1, f.getServiceUuids().size());
        assertEquals("uuid kept", service, f.getServiceUuids().get(0));
        assertEquals("one mask entry", 1, f.getServiceUuidMasks().size());
        assertNull("no name pattern", f.getNamePattern());
    }

    public void testBluetoothDeviceFilterPatternSurvivesParcelAndEqualsWhenPatternless() {
        BluetoothDeviceFilter named = new BluetoothDeviceFilter.Builder()
                .setNamePattern(Pattern.compile("JBR.*"))
                .setAddress("AA:BB:CC:DD:EE:FF")
                .build();
        BluetoothDeviceFilter back = roundTrip(named, BluetoothDeviceFilter.CREATOR);
        assertEquals("pattern text", "JBR.*", back.getNamePattern().pattern());
        assertEquals("address", "AA:BB:CC:DD:EE:FF", back.getAddress());

        BluetoothDeviceFilter a = new BluetoothDeviceFilter.Builder().setAddress("01:02:03:04:05:06").build();
        BluetoothDeviceFilter b = new BluetoothDeviceFilter.Builder().setAddress("01:02:03:04:05:06").build();
        assertEquals("equal filters", a, b);
        assertEquals("equal hashes", a.hashCode(), b.hashCode());
        assertEquals("equal after parcel", a, roundTrip(a, BluetoothDeviceFilter.CREATOR));
    }

    public void testBluetoothLeDeviceFilterDefaults() {
        BluetoothLeDeviceFilter f = new BluetoothLeDeviceFilter.Builder().build();
        assertNotNull("scan filter defaults to the empty filter", f.getScanFilter());
        assertNull("no raw data filter", f.getRawDataFilter());
        assertNull("no rename prefix", f.getRenamePrefix());
        assertEquals("rename bytes unset is -1", -1, f.getRenameBytesFrom());
        assertFalse("reverse order off", f.isRenameBytesReverseOrder());
    }

    public void testBluetoothLeDeviceFilterRawMaskLengthMustMatch() {
        assertThrows("mask and filter lengths differ", IllegalArgumentException.class,
                () -> new BluetoothLeDeviceFilter.Builder().setRawDataFilter(new byte[2], new byte[3]));
    }

    public void testBluetoothLeDeviceFilterRenameRules() {
        assertEquals("prefix length limit", 10, BluetoothLeDeviceFilter.getRenamePrefixLengthLimit());
        assertThrows("prefix longer than the limit", IllegalArgumentException.class,
                () -> new BluetoothLeDeviceFilter.Builder()
                        .setRenameFromBytes("ABCDEFGHIJK", "", 0, 1, ByteOrder.BIG_ENDIAN));
        assertThrows("empty byte range", IllegalArgumentException.class,
                () -> new BluetoothLeDeviceFilter.Builder().setRenameFromName("A", "", 0, 0));
    }

    // ---------------------------------------------------------------- android.mtp.MtpObjectInfo.Builder
    // ref/android-10/frameworks/base/media/java/android/mtp/MtpObjectInfo.java

    public void testMtpObjectInfoBuilderDefaults() {
        MtpObjectInfo info = new MtpObjectInfo.Builder().build();
        assertEquals("handle defaults to -1", -1, info.getObjectHandle());
        assertEquals("name defaults to empty", "", info.getName());
        assertEquals("keywords default to empty", "", info.getKeywords());
        assertEquals("compressed size 0", 0, info.getCompressedSize());
        assertEquals("storage 0", 0, info.getStorageId());
    }

    public void testMtpObjectInfoScalarSettersAreReadBack() {
        MtpObjectInfo info = new MtpObjectInfo.Builder()
                .setObjectHandle(7)
                .setStorageId(0x00010001)
                .setFormat(0x3001)
                .setParent(5)
                .setAssociationType(1)
                .setAssociationDesc(2)
                .setName("song.mp3")
                .setDateCreated(1600000000000L)
                .build();
        assertEquals("handle", 7, info.getObjectHandle());
        assertEquals("storage", 0x00010001, info.getStorageId());
        assertEquals("format", 0x3001, info.getFormat());
        assertEquals("parent", 5, info.getParent());
        assertEquals("association type", 1, info.getAssociationType());
        assertEquals("association desc", 2, info.getAssociationDesc());
        assertEquals("name", "song.mp3", info.getName());
        assertEquals("date created", 1600000000000L, info.getDateCreated());
        assertThrows("null name is rejected", NullPointerException.class,
                () -> new MtpObjectInfo.Builder().setName(null));
    }

    public void testMtpObjectInfoUnsignedRangesAreChecked() {
        assertThrows("negative size", IllegalArgumentException.class,
                () -> new MtpObjectInfo.Builder().setCompressedSize(-1L));
        assertThrows("size above 32 bits", IllegalArgumentException.class,
                () -> new MtpObjectInfo.Builder().setCompressedSize(0x100000000L));
        MtpObjectInfo big = new MtpObjectInfo.Builder().setCompressedSize(0xFFFFFFFFL).build();
        assertEquals("unsigned 32-bit size", 4294967295L, big.getCompressedSizeLong());
        MtpObjectInfo seq = new MtpObjectInfo.Builder().setSequenceNumber(0x80000000L).build();
        assertEquals("sequence number above int max", 2147483648L, seq.getSequenceNumberLong());
    }

    public void testMtpObjectInfoCopyBuilderDropsHandleAndBuilderIsSingleUse() {
        MtpObjectInfo info = new MtpObjectInfo.Builder()
                .setObjectHandle(7).setName("a.txt").setCompressedSize(10).build();
        MtpObjectInfo copy = new MtpObjectInfo.Builder(info).build();
        assertEquals("copy gets a fresh handle", -1, copy.getObjectHandle());
        assertEquals("name copied", "a.txt", copy.getName());
        assertEquals("size copied", 10, copy.getCompressedSize());

        MtpObjectInfo.Builder builder = new MtpObjectInfo.Builder();
        builder.build();
        assertNull("second build returns null", builder.build());
    }

    // ---------------------------------------------------------------- android.view.textclassifier
    // ref/android-10/frameworks/base/core/java/android/view/textclassifier/*.java

    public void testTextSelectionBuilderRejectsBadRange() {
        assertThrows("negative start", IllegalArgumentException.class, () -> new TextSelection.Builder(-1, 3));
        assertThrows("empty range", IllegalArgumentException.class, () -> new TextSelection.Builder(3, 3));
        assertThrows("reversed range", IllegalArgumentException.class, () -> new TextSelection.Builder(4, 3));
    }

    public void testTextSelectionEntitiesSortedByConfidenceAndFiltered() {
        TextSelection s = new TextSelection.Builder(0, 5)
                .setEntityType(TextClassifier.TYPE_URL, 0.3f)
                .setEntityType(TextClassifier.TYPE_EMAIL, 0.9f)
                .setEntityType(TextClassifier.TYPE_PHONE, 0f)
                .setEntityType(TextClassifier.TYPE_ADDRESS, 1.5f)
                .build();
        assertEquals("zero score dropped", 3, s.getEntityCount());
        assertEquals("highest first", TextClassifier.TYPE_ADDRESS, s.getEntity(0));
        assertEquals("then email", TextClassifier.TYPE_EMAIL, s.getEntity(1));
        assertEquals("then url", TextClassifier.TYPE_URL, s.getEntity(2));
        assertEquals("scores above one clamp to one", 1.0, s.getConfidenceScore(TextClassifier.TYPE_ADDRESS), 1e-6);
        assertEquals("dropped type scores zero", 0.0, s.getConfidenceScore(TextClassifier.TYPE_PHONE), 0.0);
    }

    public void testTextSelectionDefaultsWithoutEntities() {
        TextSelection s = new TextSelection.Builder(1, 2).build();
        assertEquals("no entities", 0, s.getEntityCount());
        assertEquals("unknown type scores zero", 0.0, s.getConfidenceScore(TextClassifier.TYPE_URL), 0.0);
        assertEquals("extras default to an empty bundle", 0, s.getExtras().size());
        assertNull("id unset", s.getId());
    }

    public void testTextSelectionRequestValidatesTextAndRange() {
        assertThrows("null text", IllegalArgumentException.class,
                () -> new TextSelection.Request.Builder(null, 0, 1));
        assertThrows("end past text", IllegalArgumentException.class,
                () -> new TextSelection.Request.Builder("abc", 0, 4));
        assertThrows("empty range", IllegalArgumentException.class,
                () -> new TextSelection.Request.Builder("abc", 2, 2));
        assertThrows("negative start", IllegalArgumentException.class,
                () -> new TextSelection.Request.Builder("abc", -1, 2));
    }

    public void testTextSelectionRequestDefaults() {
        TextSelection.Request r = new TextSelection.Request.Builder("hello", 0, 5).build();
        assertEquals("text", "hello", r.getText().toString());
        assertEquals("start", 0, r.getStartIndex());
        assertEquals("end", 5, r.getEndIndex());
        assertFalse("dark launch off", r.isDarkLaunchAllowed());
        assertNull("no default locales", r.getDefaultLocales());
        assertEquals("no extras", 0, r.getExtras().size());
        assertEquals("user id unset", UserHandle.USER_NULL, r.getUserId());
    }

    public void testTextSelectionRequestParcelRoundTripDropsDarkLaunchFlag() {
        TextSelection.Request r = new TextSelection.Request.Builder("hello world", 6, 11)
                .setDefaultLocales(LocaleList.forLanguageTags("en-US"))
                .setDarkLaunchAllowed(true)
                .build();
        TextSelection.Request back = roundTrip(r, TextSelection.Request.CREATOR);
        assertEquals("text", "hello world", back.getText().toString());
        assertEquals("start", 6, back.getStartIndex());
        assertEquals("end", 11, back.getEndIndex());
        assertEquals("locale", "en-US", back.getDefaultLocales().get(0).toLanguageTag());
        assertFalse("dark launch flag is not parcelled in Android 10", back.isDarkLaunchAllowed());
    }

    public void testNoOpSuggestSelectionKeepsTheSpan() {
        TextSelection s = TextClassifier.NO_OP.suggestSelection("hello world", 6, 11, null);
        assertEquals("start unchanged", 6, s.getSelectionStartIndex());
        assertEquals("end unchanged", 11, s.getSelectionEndIndex());
        assertEquals("no entities", 0, s.getEntityCount());
    }

    public void testNoOpClassifyTextIsEmpty() {
        TextClassification c = TextClassifier.NO_OP.classifyText("call 5551234", 5, 12, null);
        assertEquals("no entities", 0, c.getEntityCount());
        assertTrue("no actions", c.getActions().isEmpty());
    }

    public void testNoOpMaxGenerateLinksTextLength() {
        // looked up on the public interface: NoOpTextClassifier is package-private, so call() on it cannot invoke the method
        Method limit = null;
        try {
            limit = TextClassifier.class.getMethod("getMaxGenerateLinksTextLength");
        } catch (NoSuchMethodException e) {
            fail("ROM lacks android.view.textclassifier.TextClassifier.getMaxGenerateLinksTextLength (Android 10 has it)");
        }
        assertEquals("no generate-links length limit", Integer.MAX_VALUE,
                ((Integer) invokeOrRethrow(limit, TextClassifier.NO_OP, new Object[0])).intValue());
    }

    public void testClassificationEntitiesSortedAndNullActionRejected() {
        TextClassification c = new TextClassification.Builder()
                .setText("mail me")
                .setEntityType(TextClassifier.TYPE_EMAIL, 0.2f)
                .setEntityType(TextClassifier.TYPE_URL, 0.8f)
                .build();
        assertEquals("text", "mail me", c.getText());
        assertEquals("two entities", 2, c.getEntityCount());
        assertEquals("url first", TextClassifier.TYPE_URL, c.getEntity(0));
        assertEquals("email score", 0.2, c.getConfidenceScore(TextClassifier.TYPE_EMAIL), 1e-6);
        assertThrows("null action", IllegalArgumentException.class,
                () -> new TextClassification.Builder().addAction((RemoteAction) null));
    }

    public void testClassificationRequestValidationAndDefaults() {
        assertThrows("empty range", IllegalArgumentException.class,
                () -> new TextClassification.Request.Builder("abc", 1, 1));
        assertThrows("null text", IllegalArgumentException.class,
                () -> new TextClassification.Request.Builder(null, 0, 1));
        TextClassification.Request r = new TextClassification.Request.Builder("abc", 0, 2).build();
        assertNull("no reference time", call(r, "getReferenceTime"));
        assertEquals("user id unset", UserHandle.USER_NULL, r.getUserId());
    }

    public void testTextLinksBuilderRejectsBadLinks() {
        assertThrows("link without a positive score", IllegalArgumentException.class,
                () -> new TextLinks.Builder("a http://x").addLink(0, 3, Collections.singletonMap("url", 0f)));
        assertThrows("reversed link range", IllegalArgumentException.class,
                () -> new TextLinks.Builder("abcdef").addLink(5, 3, Collections.singletonMap("url", 1f)));
    }

    public void testTextLinksKeepLinkDetails() {
        Map<String, Float> scores = new HashMap<>();
        scores.put("url", 0.9f);
        scores.put("email", 0.1f);
        TextLinks links = new TextLinks.Builder("a http://x.y b").addLink(2, 11, scores).build();
        assertEquals("text", "a http://x.y b", links.getText());
        assertEquals("one link", 1, links.getLinks().size());
        TextLinks.TextLink link = links.getLinks().iterator().next();
        assertEquals("start", 2, link.getStart());
        assertEquals("end", 11, link.getEnd());
        assertEquals("two entities", 2, link.getEntityCount());
        assertEquals("url sorted first", TextClassifier.TYPE_URL, link.getEntity(0));
        assertEquals("url score", 0.9, link.getConfidenceScore(TextClassifier.TYPE_URL), 1e-6);
        assertEquals("no extras", 0, links.getExtras().size());
    }

    public void testTextLinksRequestDefaults() {
        TextLinks.Request r = new TextLinks.Request.Builder("x").build();
        assertTrue("legacy fallback on by default", r.isLegacyFallback());
        assertNull("no entity config", r.getEntityConfig());
        assertNull("no default locales", r.getDefaultLocales());
        assertEquals("user id unset", UserHandle.USER_NULL, r.getUserId());
        assertEquals("no extras", 0, r.getExtras().size());
        assertThrows("null text", NullPointerException.class, () -> new TextLinks.Request.Builder(null));
    }

    private static ULocale lang(String tag) {
        return (ULocale) staticCall(ULocale.class, "forLanguageTag", tag);
    }

    public void testTextLanguageSortedByConfidence() {
        TextLanguage l = new TextLanguage.Builder()
                .setId("id-1")
                .putLocale(lang("fr"), 0.3f)
                .putLocale(lang("en"), 0.9f)
                .build();
        assertEquals("id", "id-1", l.getId());
        assertEquals("two hypotheses", 2, l.getLocaleHypothesisCount());
        assertEquals("most confident first", "en", l.getLocale(0).toLanguageTag());
        assertEquals("then fr", "fr", l.getLocale(1).toLanguageTag());
        assertEquals("fr score", 0.3, l.getConfidenceScore(lang("fr")), 1e-6);
        assertThrows("null extras", NullPointerException.class, () -> new TextLanguage.Builder().setExtras(null));
    }

    public void testEntityConfigDefaultsIncludeClassifierTypes() {
        TextClassifier.EntityConfig c = new TextClassifier.EntityConfig.Builder().build();
        assertEquals("no hints", 0, c.getHints().size());
        Collection<String> resolved = c.resolveEntityListModifications(
                Arrays.asList(TextClassifier.TYPE_EMAIL, TextClassifier.TYPE_URL));
        assertEquals("both classifier types kept", 2, resolved.size());
        assertTrue("email kept", resolved.contains(TextClassifier.TYPE_EMAIL));
        assertTrue("classifier types included", callBool(c, "shouldIncludeTypesFromTextClassifier"));
    }

    public void testEntityConfigExplicitListOnly() {
        TextClassifier.EntityConfig c = new TextClassifier.EntityConfig.Builder()
                .includeTypesFromTextClassifier(false)
                .setIncludedTypes(Arrays.asList(TextClassifier.TYPE_PHONE))
                .setExcludedTypes(Arrays.asList(TextClassifier.TYPE_URL))
                .build();
        Collection<String> resolved = c.resolveEntityListModifications(
                Arrays.asList(TextClassifier.TYPE_EMAIL, TextClassifier.TYPE_URL));
        assertEquals("only the explicit inclusion survives", 1, resolved.size());
        assertTrue("phone", resolved.contains(TextClassifier.TYPE_PHONE));
    }

    public void testEntityConfigIncludesClassifierTypesMinusExclusions() {
        TextClassifier.EntityConfig c = new TextClassifier.EntityConfig.Builder()
                .setIncludedTypes(Arrays.asList(TextClassifier.TYPE_PHONE))
                .setExcludedTypes(Arrays.asList(TextClassifier.TYPE_EMAIL))
                .build();
        Collection<String> resolved = c.resolveEntityListModifications(
                Arrays.asList(TextClassifier.TYPE_EMAIL, TextClassifier.TYPE_URL));
        assertEquals("url and phone", 2, resolved.size());
        assertTrue("url", resolved.contains(TextClassifier.TYPE_URL));
        assertTrue("phone", resolved.contains(TextClassifier.TYPE_PHONE));
        assertFalse("email excluded", resolved.contains(TextClassifier.TYPE_EMAIL));
    }

    public void testEntityConfigParcelRoundTrip() {
        TextClassifier.EntityConfig c = new TextClassifier.EntityConfig.Builder()
                .includeTypesFromTextClassifier(false)
                .setHints(Arrays.asList("a"))
                .build();
        TextClassifier.EntityConfig back = roundTrip(c, TextClassifier.EntityConfig.CREATOR);
        assertTrue("hint kept", back.getHints().contains("a"));
        assertFalse("include flag kept", callBool(back, "shouldIncludeTypesFromTextClassifier"));
    }

    // ---------------------------------------------------------------- android.print.PrintAttributes
    // ref/android-10/frameworks/base/core/java/android/print/PrintAttributes.java

    public void testPrintAttributesBuilderLeavesFieldsUnset() {
        PrintAttributes a = new PrintAttributes.Builder().build();
        assertNull("no media size", a.getMediaSize());
        assertNull("no resolution", a.getResolution());
        assertNull("no margins", a.getMinMargins());
        assertEquals("colour mode unset", 0, a.getColorMode());
        assertEquals("duplex unset", 0, a.getDuplexMode());
    }

    public void testPrintAttributesColorModeIsValidated() {
        assertThrows("zero colour mode", IllegalArgumentException.class,
                () -> new PrintAttributes.Builder().setColorMode(0));
        assertThrows("two colour modes at once", IllegalArgumentException.class,
                () -> new PrintAttributes.Builder().setColorMode(
                        PrintAttributes.COLOR_MODE_COLOR | PrintAttributes.COLOR_MODE_MONOCHROME));
        assertEquals("monochrome accepted", PrintAttributes.COLOR_MODE_MONOCHROME,
                new PrintAttributes.Builder().setColorMode(PrintAttributes.COLOR_MODE_MONOCHROME)
                        .build().getColorMode());
    }

    public void testPrintAttributesDuplexModeIsValidated() {
        assertThrows("zero duplex mode", IllegalArgumentException.class,
                () -> new PrintAttributes.Builder().setDuplexMode(0));
        assertThrows("two duplex modes at once", IllegalArgumentException.class,
                () -> new PrintAttributes.Builder().setDuplexMode(
                        PrintAttributes.DUPLEX_MODE_LONG_EDGE | PrintAttributes.DUPLEX_MODE_SHORT_EDGE));
        assertEquals("short edge accepted", PrintAttributes.DUPLEX_MODE_SHORT_EDGE,
                new PrintAttributes.Builder().setDuplexMode(PrintAttributes.DUPLEX_MODE_SHORT_EDGE)
                        .build().getDuplexMode());
    }

    public void testPrintAttributesIsPortraitNeedsMediaSize() {
        assertThrows("isPortrait without a media size", NullPointerException.class,
                () -> new PrintAttributes.Builder().build().isPortrait());
    }

    public void testMediaSizeOrientationAndAsLandscape() {
        PrintAttributes.MediaSize portrait = PrintAttributes.MediaSize.ISO_A4;
        assertEquals("A4 width in mils", 8270, portrait.getWidthMils());
        assertEquals("A4 height in mils", 11690, portrait.getHeightMils());
        assertTrue("A4 is portrait", portrait.isPortrait());
        PrintAttributes.MediaSize landscape = portrait.asLandscape();
        assertEquals("landscape width", 11690, landscape.getWidthMils());
        assertEquals("landscape height", 8270, landscape.getHeightMils());
        assertFalse("landscape is not portrait", landscape.isPortrait());
        assertSame("asLandscape on landscape returns itself", landscape, landscape.asLandscape());
    }

    public void testPredefinedMediaSizeLookup() {
        // getStandardMediaSizeById and getAllPredefinedSizes are @hide in Android 10; the public constants remain
        assertEquals("id of ISO_A4", "ISO_A4", PrintAttributes.MediaSize.ISO_A4.getId());
        assertEquals("A4 width in mils from the constant", 8270, PrintAttributes.MediaSize.ISO_A4.getWidthMils());
    }

    public void testMediaSizeConstructorValidation() {
        // the 6-argument constructor is @hide in Android 10; the public 4-argument one enforces the same rules
        assertThrows("empty id", IllegalArgumentException.class,
                () -> new PrintAttributes.MediaSize("", "A", 1, 1));
        assertThrows("zero width", IllegalArgumentException.class,
                () -> new PrintAttributes.MediaSize("ID", "A", 0, 1));
        assertThrows("empty label", IllegalArgumentException.class,
                () -> new PrintAttributes.MediaSize("ID", "", 1, 1));
    }

    public void testMediaSizeEqualityIgnoresIdAndLabel() {
        PrintAttributes.MediaSize a = new PrintAttributes.MediaSize("A", "Alpha", 100, 200);
        PrintAttributes.MediaSize b = new PrintAttributes.MediaSize("B", "Beta", 100, 200);
        assertEquals("same dimensions are equal", a, b);
        assertEquals("hash follows dimensions", a.hashCode(), b.hashCode());
    }

    public void testMarginsValueSemantics() {
        PrintAttributes.Margins m = new PrintAttributes.Margins(1, 2, 3, 4);
        assertEquals("left", 1, m.getLeftMils());
        assertEquals("top", 2, m.getTopMils());
        assertEquals("right", 3, m.getRightMils());
        assertEquals("bottom", 4, m.getBottomMils());
        assertEquals("equal margins", m, new PrintAttributes.Margins(1, 2, 3, 4));
        assertEquals("equal hash", m.hashCode(), new PrintAttributes.Margins(1, 2, 3, 4).hashCode());
        assertFalse("reversed margins differ", m.equals(new PrintAttributes.Margins(4, 3, 2, 1)));
        assertEquals("NO_MARGINS left", 0, PrintAttributes.Margins.NO_MARGINS.getLeftMils());
    }

    public void testPrintAttributesParcelRoundTripAndEquality() {
        PrintAttributes a = new PrintAttributes.Builder()
                .setMediaSize(new PrintAttributes.MediaSize("CUSTOM", "Custom", 1000, 2000))
                .setResolution(new PrintAttributes.Resolution("r", "R", 300, 300))
                .setMinMargins(new PrintAttributes.Margins(5, 6, 7, 8))
                .setColorMode(PrintAttributes.COLOR_MODE_MONOCHROME)
                .setDuplexMode(PrintAttributes.DUPLEX_MODE_NONE)
                .build();
        PrintAttributes back = roundTrip(a, PrintAttributes.CREATOR);
        assertEquals("equal after parcel", a, back);
        assertEquals("hash equal after parcel", a.hashCode(), back.hashCode());
        assertEquals("custom media size id", "CUSTOM", back.getMediaSize().getId());
        assertEquals("custom width", 1000, back.getMediaSize().getWidthMils());
    }

    // ---------------------------------------------------------------- android.net
    // ref/android-10/frameworks/base/core/java/android/net/{NetworkCapabilities,NetworkRequest,ProxyInfo}.java

    public void testNetworkRequestDefaultCapabilitiesAndRanges() {
        // NetworkCapabilities() and its addCapability/addTransportType are @hide in Android 10: go through the
        // public NetworkRequest.Builder, which applies the same defaults and range checks
        NetworkRequest r = new NetworkRequest.Builder().build();
        assertTrue("not restricted by default", r.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_RESTRICTED));
        assertTrue("trusted by default", r.hasCapability(NetworkCapabilities.NET_CAPABILITY_TRUSTED));
        assertTrue("not vpn by default", r.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_VPN));
        assertFalse("no internet capability", r.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET));
        // 24 is NET_CAPABILITY_PARTIAL_CONNECTIVITY (NetworkCapabilities.java:314), so 25 is past the last one
        assertThrows("capability past the last one", IllegalArgumentException.class,
                () -> new NetworkRequest.Builder().addCapability(25));
        assertThrows("transport past the last one", IllegalArgumentException.class,
                () -> new NetworkRequest.Builder().addTransportType(TRANSPORT_TEST + 1));
    }

    public void testNetworkRequestTransportsHeldAndParcel() {
        NetworkRequest r = new NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build();
        assertTrue("wifi held", r.hasTransport(NetworkCapabilities.TRANSPORT_WIFI));
        assertFalse("cellular not held", r.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR));
        NetworkRequest back = roundTrip(r, NetworkRequest.CREATOR);
        assertEquals("parcel equal", r, back);
        assertEquals("parcel hash equal", r.hashCode(), back.hashCode());
        assertTrue("parcel keeps wifi", back.hasTransport(NetworkCapabilities.TRANSPORT_WIFI));
    }

    public void testNetworkRequestRestrictionFollowsCapabilities() {
        NetworkRequest restricted = new NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_IMS).build();
        assertFalse("IMS is restricted, so NOT_RESTRICTED is removed",
                restricted.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_RESTRICTED));
        NetworkRequest open = new NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_IMS)
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET).build();
        assertTrue("an unrestricted capability keeps NOT_RESTRICTED",
                open.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_RESTRICTED));
    }

    public void testNetworkRequestParcelRoundTripKeepsEquality() {
        NetworkRequest r = new NetworkRequest.Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build();
        NetworkRequest back = roundTrip(r, NetworkRequest.CREATOR);
        assertEquals("equal after parcel", r, back);
        assertEquals("hash equal after parcel", r.hashCode(), back.hashCode());
    }

    public void testProxyInfoDirectProxyFields() {
        ProxyInfo p = ProxyInfo.buildDirectProxy("proxy.example", 8080);
        assertEquals("host", "proxy.example", p.getHost());
        assertEquals("port", 8080, p.getPort());
        assertEquals("no pac url (Uri.EMPTY)", "", p.getPacFileUrl().toString());
        assertEquals("no parsed exclusions", 0, p.getExclusionList().length);
    }

    public void testProxyInfoDirectExclusionListKeepsSpelling() {
        // getExclusionListAsString() is @hide in Android 10; the parsed list is the public view
        ProxyInfo p = ProxyInfo.buildDirectProxy("p.example", 3128, Arrays.asList("Local.Example", "*.Corp"));
        assertEquals("parsed list keeps case", new String[] {"Local.Example", "*.Corp"}, p.getExclusionList());
    }

    public void testPacProxyUsesLocalhostAndLocalPort() {
        // LOCAL_HOST ("localhost") and LOCAL_PORT (-1) are @hide in Android 10; the public getters report them
        Uri pac = Uri.parse("http://example.com/proxy.pac");
        ProxyInfo p = ProxyInfo.buildPacProxy(pac);
        assertEquals("localhost", "localhost", p.getHost());
        assertEquals("local port -1", -1, p.getPort());
        assertEquals("pac url", pac, p.getPacFileUrl());
        assertThrows("null pac url", NullPointerException.class, () -> ProxyInfo.buildPacProxy(null));
    }

    public void testProxyInfoEqualityAndParcel() {
        // the (host, port, exclusion string) constructor is @hide in Android 10: build both through buildDirectProxy
        ProxyInfo a = ProxyInfo.buildDirectProxy("p.example", 3128, Arrays.asList("Local.Example"));
        ProxyInfo b = ProxyInfo.buildDirectProxy("p.example", 3128, Arrays.asList("Local.Example"));
        assertEquals("equal host, port and exclusions", a, b);
        assertEquals("equal hashes", a.hashCode(), b.hashCode());
        ProxyInfo back = roundTrip(a, ProxyInfo.CREATOR);
        assertEquals("equal after parcel", a, back);
        assertEquals("exclusion list kept", new String[] {"Local.Example"}, back.getExclusionList());
    }

    // ---------------------------------------------------------------- android.media
    // ref/android-10/frameworks/base/media/java/android/media/{AudioAttributes,AudioFormat,VolumeShaper}.java

    public void testAudioAttributesBuilderDefaults() {
        AudioAttributes aa = new AudioAttributes.Builder().build();
        assertEquals("content type unknown", AudioAttributes.CONTENT_TYPE_UNKNOWN, aa.getContentType());
        assertEquals("usage unknown", AudioAttributes.USAGE_UNKNOWN, aa.getUsage());
        assertEquals("no flags", 0, aa.getFlags());
    }

    public void testAudioAttributesContentTypeAndUsageAreClamped() {
        assertEquals("out of range content type becomes unknown", AudioAttributes.CONTENT_TYPE_UNKNOWN,
                new AudioAttributes.Builder().setContentType(99).build().getContentType());
        assertEquals("negative content type becomes unknown", AudioAttributes.CONTENT_TYPE_UNKNOWN,
                new AudioAttributes.Builder().setContentType(-1).build().getContentType());
        assertEquals("music kept", AudioAttributes.CONTENT_TYPE_MUSIC,
                new AudioAttributes.Builder().setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build().getContentType());
        assertEquals("unknown usage becomes USAGE_UNKNOWN", AudioAttributes.USAGE_UNKNOWN,
                new AudioAttributes.Builder().setUsage(999).build().getUsage());
        assertEquals("game kept", AudioAttributes.USAGE_GAME,
                new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build().getUsage());
    }

    public void testAudioAttributesPublicFlagsHideSecureAndScoBits() {
        AudioAttributes aa = new AudioAttributes.Builder()
                .setFlags(AUDIO_FLAG_SECURE | AudioAttributes.FLAG_HW_AV_SYNC).build();
        // getAllFlags() (the hidden bits) is @hide in Android 10, so only the public view is checked
        assertEquals("only the public flag shows in getFlags", AudioAttributes.FLAG_HW_AV_SYNC, aa.getFlags());
    }

    public void testAudioAttributesSetFlagsMasksUnknownAndMuteHapticBits() {
        // FLAG_MUTE_HAPTIC and getAllFlags() are @hide in Android 10: check only the public flag view
        int publicFlags = AudioAttributes.FLAG_AUDIBILITY_ENFORCED | AudioAttributes.FLAG_HW_AV_SYNC
                | AudioAttributes.FLAG_LOW_LATENCY;
        assertEquals("setFlags(-1) shows only the public flags", publicFlags,
                new AudioAttributes.Builder().setFlags(-1).build().getFlags());
    }

    public void testAudioAttributesLegacyAccessibilityStreamIsRejected() {
        assertEquals("accessibility stream id", STREAM_ACCESSIBILITY, staticInt(AudioManager.class, "STREAM_ACCESSIBILITY"));
        assertThrows("STREAM_ACCESSIBILITY is not a playback stream", IllegalArgumentException.class,
                () -> new AudioAttributes.Builder().setLegacyStreamType(STREAM_ACCESSIBILITY));
    }

    public void testAudioFormatBuilderDefaultsAreUnset() {
        AudioFormat f = new AudioFormat.Builder().build();
        assertEquals("encoding invalid", AudioFormat.ENCODING_INVALID, f.getEncoding());
        assertEquals("sample rate unspecified", SAMPLE_RATE_UNSPECIFIED, f.getSampleRate());
        assertEquals("channel mask invalid", AudioFormat.CHANNEL_INVALID, f.getChannelMask());
        assertEquals("index mask invalid", AudioFormat.CHANNEL_INVALID, f.getChannelIndexMask());
        assertEquals("no channels", 0, f.getChannelCount());
        assertEquals("frame size floor is 1", 1, f.getFrameSizeInBytes());
    }

    public void testAudioFormatEncodingValidation() {
        assertEquals("default encoding resolves to PCM 16-bit", AudioFormat.ENCODING_PCM_16BIT,
                new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_DEFAULT).build().getEncoding());
        assertThrows("ENCODING_INVALID rejected", IllegalArgumentException.class,
                () -> new AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_INVALID));
        assertThrows("unknown encoding rejected", IllegalArgumentException.class,
                () -> new AudioFormat.Builder().setEncoding(99));
    }

    public void testAudioFormatChannelCountAndFrameSize() {
        AudioFormat stereo = new AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                .setSampleRate(44100).build();
        assertEquals("stereo channel count", 2, stereo.getChannelCount());
        assertEquals("16-bit stereo frame is 4 bytes", 4, stereo.getFrameSizeInBytes());
        assertEquals("sample rate", 44100, stereo.getSampleRate());

        AudioFormat surround = new AudioFormat.Builder()
                .setEncoding(ENCODING_PCM_FLOAT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_7POINT1_SURROUND).build();
        assertEquals("7.1 has eight channels", 8, surround.getChannelCount());
        assertEquals("float 7.1 frame is 32 bytes", 32, surround.getFrameSizeInBytes());
    }

    public void testAudioFormatSampleRateAndMaskValidation() {
        assertThrows("rate below the minimum", IllegalArgumentException.class,
                () -> new AudioFormat.Builder().setSampleRate(100));
        assertEquals("unspecified rate is allowed", SAMPLE_RATE_UNSPECIFIED,
                new AudioFormat.Builder().setSampleRate(SAMPLE_RATE_UNSPECIFIED).build().getSampleRate());
        assertThrows("zero channel mask", IllegalArgumentException.class,
                () -> new AudioFormat.Builder().setChannelMask(AudioFormat.CHANNEL_INVALID));
        assertThrows("zero channel index mask", IllegalArgumentException.class,
                () -> new AudioFormat.Builder().setChannelIndexMask(0));
        AudioFormat.Builder stereoBuilder = new AudioFormat.Builder().setChannelMask(AudioFormat.CHANNEL_OUT_STEREO);
        assertThrows("index mask with three channels against two", IllegalArgumentException.class,
                () -> stereoBuilder.setChannelIndexMask(0x7));
    }

    public void testVolumeShaperConfigurationBuilderDefaults() {
        VolumeShaper.Configuration c = new VolumeShaper.Configuration.Builder()
                .setCurve(new float[] {0f, 1f}, new float[] {0f, 1f}).build();
        assertEquals("cubic interpolation by default", VolumeShaper.Configuration.INTERPOLATOR_TYPE_CUBIC,
                c.getInterpolatorType());
        assertEquals("one second by default", 1000L, c.getDuration());
        assertEquals("two curve points", 2, c.getTimes().length);
        assertEquals("curve points kept", 2, c.getVolumes().length);
    }

    public void testVolumeShaperCurveValidation() {
        assertThrows("no curve set", IllegalStateException.class,
                () -> new VolumeShaper.Configuration.Builder().build());
        assertThrows("curve must start at zero", IllegalArgumentException.class,
                () -> new VolumeShaper.Configuration.Builder()
                        .setCurve(new float[] {0.1f, 1f}, new float[] {0f, 1f}));
        assertThrows("times must increase", IllegalArgumentException.class,
                () -> new VolumeShaper.Configuration.Builder()
                        .setCurve(new float[] {0f, 0.6f, 0.5f, 1f}, new float[] {0f, 0.5f, 0.5f, 1f}));
        assertThrows("linear volume above one", IllegalArgumentException.class,
                () -> new VolumeShaper.Configuration.Builder()
                        .setCurve(new float[] {0f, 1f}, new float[] {0f, 1.5f}));
        assertThrows("arrays of different length", IllegalArgumentException.class,
                () -> new VolumeShaper.Configuration.Builder()
                        .setCurve(new float[] {0f, 1f}, new float[] {0f, 0.5f, 1f}));
    }

    public void testVolumeShaperBuilderParameterValidation() {
        assertThrows("unknown interpolator", IllegalArgumentException.class,
                () -> new VolumeShaper.Configuration.Builder().setInterpolatorType(99));
        assertThrows("zero duration", IllegalArgumentException.class,
                () -> new VolumeShaper.Configuration.Builder().setDuration(0));
        // setOptionFlags (@TestApi) and setId (@hide) are not public in Android 10, so they are not checked here
        assertEquals("sixteen curve points at most", 16, VolumeShaper.Configuration.getMaximumCurvePoints());
    }

    public void testVolumeShaperConfigurationEqualityAndCopy() {
        VolumeShaper.Configuration c1 = new VolumeShaper.Configuration.Builder()
                .setCurve(new float[] {0f, 1f}, new float[] {0f, 1f})
                .setDuration(250).build();
        VolumeShaper.Configuration c2 = new VolumeShaper.Configuration.Builder(c1).build();
        assertEquals("copy equal", c1, c2);
        assertEquals("copy hash equal", c1.hashCode(), c2.hashCode());
        VolumeShaper.Configuration c3 = new VolumeShaper.Configuration.Builder(c1)
                .setInterpolatorType(VolumeShaper.Configuration.INTERPOLATOR_TYPE_LINEAR).build();
        assertFalse("interpolator differs", c1.equals(c3));
        assertEquals("duration kept", 250L, c2.getDuration());
    }

    // ---------------------------------------------------------------- android.security.keystore
    // ref/android-10/frameworks/base/keystore/java/android/security/keystore/{KeyProtection,KeyGenParameterSpec}.java

    public void testKeyProtectionDefaults() {
        KeyProtection p = new KeyProtection.Builder(
                KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT).build();
        assertEquals("purposes kept", KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT,
                p.getPurposes());
        assertFalse("digests not specified", p.isDigestsSpecified());
        assertThrows("getDigests without digests", IllegalStateException.class, () -> p.getDigests());
        assertFalse("no user authentication", p.isUserAuthenticationRequired());
        assertEquals("validity duration -1", -1, callInt(p, "getUserAuthenticationValidityDurationSeconds"));
        assertTrue("invalidated by biometric enrollment by default",
                callBool(p, "isInvalidatedByBiometricEnrollment"));
        assertFalse("unlocked device not required", p.isUnlockedDeviceRequired());
        assertNull("no key validity start", p.getKeyValidityStart());
    }

    public void testKeyProtectionValidityDurationRange() {
        assertThrows("below -1", IllegalArgumentException.class,
                () -> call(new KeyProtection.Builder(KeyProperties.PURPOSE_SIGN),
                        "setUserAuthenticationValidityDurationSeconds", -2));
        KeyProtection p = ((KeyProtection.Builder) call(new KeyProtection.Builder(KeyProperties.PURPOSE_SIGN),
                "setUserAuthenticationValidityDurationSeconds", 60)).build();
        assertEquals("60 seconds kept", 60, callInt(p, "getUserAuthenticationValidityDurationSeconds"));
    }

    public void testKeyProtectionDigestsAndUnlockedFlag() {
        KeyProtection p = new KeyProtection.Builder(KeyProperties.PURPOSE_SIGN)
                .setDigests(KeyProperties.DIGEST_SHA256)
                .setUnlockedDeviceRequired(true).build();
        assertTrue("digests specified", p.isDigestsSpecified());
        assertEquals("sha-256 digest", new String[] {"SHA-256"}, p.getDigests());
        assertTrue("unlocked device required", p.isUnlockedDeviceRequired());
    }

    public void testKeyGenParameterSpecDefaults() {
        KeyGenParameterSpec spec = new KeyGenParameterSpec.Builder("alias", KeyProperties.PURPOSE_SIGN).build();
        assertEquals("alias", "alias", spec.getKeystoreAlias());
        assertEquals("key size unset", -1, spec.getKeySize());
        assertTrue("randomized encryption required by default", spec.isRandomizedEncryptionRequired());
        assertFalse("no user authentication", spec.isUserAuthenticationRequired());
        assertEquals("validity duration -1", -1, callInt(spec, "getUserAuthenticationValidityDurationSeconds"));
        assertFalse("no user presence", spec.isUserPresenceRequired());
        assertTrue("invalidated by biometric enrollment by default",
                callBool(spec, "isInvalidatedByBiometricEnrollment"));
        assertFalse("unlocked device not required", spec.isUnlockedDeviceRequired());
        assertFalse("digests not specified", spec.isDigestsSpecified());
        assertNull("no key validity start", spec.getKeyValidityStart());
    }

    public void testKeyGenParameterSpecAliasAndKeySizeRules() {
        assertThrows("null alias", NullPointerException.class,
                () -> new KeyGenParameterSpec.Builder(null, KeyProperties.PURPOSE_SIGN));
        assertThrows("empty alias", IllegalArgumentException.class,
                () -> new KeyGenParameterSpec.Builder("", KeyProperties.PURPOSE_SIGN));
        assertThrows("negative key size", IllegalArgumentException.class,
                () -> new KeyGenParameterSpec.Builder("a", KeyProperties.PURPOSE_SIGN).setKeySize(-1));
        assertThrows("validity below -1", IllegalArgumentException.class,
                () -> call(new KeyGenParameterSpec.Builder("a", KeyProperties.PURPOSE_SIGN),
                        "setUserAuthenticationValidityDurationSeconds", -2));
    }

    // ---------------------------------------------------------------- android.graphics.Typeface and fonts
    // ref/android-10/frameworks/base/graphics/java/android/graphics/{Typeface,fonts/Font,fonts/SystemFonts}.java
    // weights: libs/hwui computeRelativeStyle adds 300 for bold and keeps the base weight (ref.tsv: create() gives 400)

    public void testTypefaceInvalidStyleFallsBackToNormal() {
        assertEquals("style 8 is NORMAL, weight 400", 400, Typeface.create(Typeface.DEFAULT, 8).getWeight());
    }

    public void testTypefaceBoldAddsThreeHundredWeight() {
        assertEquals("BOLD weight 700", 700, Typeface.create(Typeface.DEFAULT, Typeface.BOLD).getWeight());
    }

    public void testTypefaceItalicDoesNotChangeWeight() {
        assertEquals("ITALIC keeps 400", 400, Typeface.create(Typeface.DEFAULT, Typeface.ITALIC).getWeight());
        assertEquals("BOLD_ITALIC keeps 700", 700, Typeface.create(Typeface.DEFAULT, Typeface.BOLD_ITALIC).getWeight());
    }

    public void testSystemFontsAreAvailableWithReadOnlyBuffers() {
        Set<Font> fonts = SystemFonts.getAvailableFonts();
        assertTrue("system fonts are listed", !fonts.isEmpty());
        for (Font f : fonts) {
            assertTrue("font buffer is read-only", f.getBuffer().isReadOnly());
        }
    }

    public void testFontBuilderRejectsNullAndHeapBuffers() {
        assertThrows("heap buffer is not a valid font source", IllegalArgumentException.class,
                () -> new Font.Builder(ByteBuffer.allocate(16)));
        assertThrows("null buffer", NullPointerException.class,
                () -> new Font.Builder((ByteBuffer) null));
    }

    // ---------------------------------------------------------------- CaptioningManager.CaptionStyle
    // ref/android-10/frameworks/base/core/java/android/view/accessibility/CaptioningManager.java

    public void testCaptionStyleDefaultHasEveryOverride() {
        CaptioningManager.CaptionStyle d = CaptioningManager.CaptionStyle.DEFAULT;
        assertTrue("foreground", d.hasForegroundColor());
        assertTrue("background", d.hasBackgroundColor());
        assertTrue("edge type", d.hasEdgeType());
        assertTrue("edge colour", d.hasEdgeColor());
        assertTrue("window colour", d.hasWindowColor());
    }

    public void testCaptionStyleDefaultValues() {
        CaptioningManager.CaptionStyle d = CaptioningManager.CaptionStyle.DEFAULT;
        assertEquals("white text", Color.WHITE, d.foregroundColor);
        assertEquals("black background", Color.BLACK, d.backgroundColor);
        assertEquals("no edge", CaptioningManager.CaptionStyle.EDGE_TYPE_NONE, d.edgeType);
        assertEquals("black edge colour", Color.BLACK, d.edgeColor);
        assertNull("no typeface", d.getTypeface());
    }

    // ---------------------------------------------------------------- android.view.Display.HdrCapabilities
    // ref/android-10/frameworks/base/core/java/android/view/Display.java

    public void testHdrCapabilitiesDefaults() {
        Display.HdrCapabilities h = (Display.HdrCapabilities) construct(Display.HdrCapabilities.class);
        assertEquals("no hdr types", 0, h.getSupportedHdrTypes().length);
        assertEquals("max luminance invalid", Display.HdrCapabilities.INVALID_LUMINANCE,
                h.getDesiredMaxLuminance(), 0.0);
        assertEquals("max average invalid", Display.HdrCapabilities.INVALID_LUMINANCE,
                h.getDesiredMaxAverageLuminance(), 0.0);
        assertEquals("min luminance invalid", Display.HdrCapabilities.INVALID_LUMINANCE,
                h.getDesiredMinLuminance(), 0.0);
    }

    // ---------------------------------------------------------------- android.graphics.drawable.LayerDrawable
    // ref/android-10/frameworks/base/graphics/java/android/graphics/drawable/LayerDrawable.java

    private static LayerDrawable twoColourLayers() {
        return new LayerDrawable(new Drawable[] {
                new ColorDrawable(Color.RED), new ColorDrawable(Color.GREEN)});
    }

    public void testLayerDrawableLayerIdsDefaultToNoId() {
        LayerDrawable ld = twoColourLayers();
        assertEquals("two layers", 2, ld.getNumberOfLayers());
        assertEquals("layer id defaults to View.NO_ID", View.NO_ID, ld.getId(0));
        assertEquals("NO_ID finds the first layer", 0, ld.findIndexByLayerId(View.NO_ID));
        assertEquals("unknown id not found", -1, ld.findIndexByLayerId(42));
        assertNull("no drawable under unknown id", ld.findDrawableByLayerId(42));
        assertFalse("cannot set an unknown id", ld.setDrawableByLayerId(42, new ColorDrawable(Color.BLUE)));
    }

    public void testLayerDrawableInsetDefaults() {
        LayerDrawable ld = twoColourLayers();
        assertEquals("INSET_UNDEFINED is MIN_VALUE", INSET_UNDEFINED, staticInt(LayerDrawable.class, "INSET_UNDEFINED"));
        assertEquals("left inset defaults to 0", 0, ld.getLayerInsetLeft(0));
        assertEquals("start inset undefined", INSET_UNDEFINED, ld.getLayerInsetStart(0));
        assertEquals("end inset undefined", INSET_UNDEFINED, ld.getLayerInsetEnd(0));
    }

    public void testLayerDrawablePaddingModeDefaultsToNest() {
        LayerDrawable ld = twoColourLayers();
        assertEquals("nest is 0", PADDING_MODE_NEST, staticInt(LayerDrawable.class, "PADDING_MODE_NEST"));
        assertEquals("stack is 1", PADDING_MODE_STACK, staticInt(LayerDrawable.class, "PADDING_MODE_STACK"));
        assertEquals("default padding mode", PADDING_MODE_NEST, ld.getPaddingMode());
        ld.setPaddingMode(PADDING_MODE_STACK);
        assertEquals("stack after set", PADDING_MODE_STACK, ld.getPaddingMode());
    }

    // ---------------------------------------------------------------- android.text.Html
    // ref/android-10/frameworks/base/core/java/android/text/Html.java (HtmlToSpannedConverter):
    // a block margin is 1 newline when its FROM_HTML_SEPARATOR flag is set, else 2 (LEGACY has no flags)

    public void testHtmlModeFlagValues() {
        assertEquals("legacy mode is 0", HTML_MODE_LEGACY, staticInt(Html.class, "FROM_HTML_MODE_LEGACY"));
        assertEquals("compact mode is the six separators", HTML_MODE_COMPACT,
                staticInt(Html.class, "FROM_HTML_MODE_COMPACT"));
        assertEquals("paragraph separator", HTML_SEPARATOR_PARAGRAPH,
                staticInt(Html.class, "FROM_HTML_SEPARATOR_LINE_BREAK_PARAGRAPH"));
        assertEquals("css colours option", HTML_OPTION_USE_CSS_COLORS,
                staticInt(Html.class, "FROM_HTML_OPTION_USE_CSS_COLORS"));
    }

    public void testHtmlLegacyParagraphsUseTwoNewlines() {
        assertEquals("two newlines after each paragraph", "a\n\nb\n\n",
                Html.fromHtml("<p>a</p><p>b</p>", HTML_MODE_LEGACY).toString());
    }

    public void testHtmlCompactParagraphsUseOneNewline() {
        assertEquals("one newline after each paragraph", "a\nb\n",
                Html.fromHtml("<p>a</p><p>b</p>", HTML_MODE_COMPACT).toString());
    }

    public void testHtmlBlockquoteLegacyVersusCompact() {
        String source = "<blockquote>Q</blockquote>after";
        Spanned legacy = Html.fromHtml(source, HTML_MODE_LEGACY);
        Spanned compact = Html.fromHtml(source, HTML_MODE_COMPACT);
        assertEquals("legacy blockquote gets two newlines", "Q\n\nafter", legacy.toString());
        assertEquals("compact blockquote gets one newline", "Q\nafter", compact.toString());
        assertEquals("legacy keeps one quote span", 1, legacy.getSpans(0, legacy.length(), QuoteSpan.class).length);
        assertEquals("compact keeps one quote span", 1, compact.getSpans(0, compact.length(), QuoteSpan.class).length);
    }

    public void testHtmlBrIsOneNewlineInEveryMode() {
        assertEquals("legacy br", "a\nb", Html.fromHtml("a<br>b", HTML_MODE_LEGACY).toString());
        assertEquals("compact br", "a\nb", Html.fromHtml("a<br>b", HTML_MODE_COMPACT).toString());
    }

    // ---------------------------------------------------------------- android.text.util.Linkify

    public void testLinkifyWebUrlWithNullFactoryUsesDefaultUrlSpan() {
        Spannable text = new SpannableString("visit http://example.com now");
        assertTrue("a web link was found", (Boolean) staticCall(Linkify.class, "addLinks", text, Linkify.WEB_URLS, null));
        URLSpan[] spans = text.getSpans(0, text.length(), URLSpan.class);
        assertEquals("one url span", 1, spans.length);
        assertEquals("url of the match", "http://example.com", spans[0].getURL());
    }

    public void testLinkifyNoLinksOrNoMaskReturnsFalse() {
        assertFalse("no link in plain text",
                (Boolean) staticCall(Linkify.class, "addLinks", new SpannableString("plain words"), Linkify.WEB_URLS, null));
        assertFalse("mask 0 links nothing",
                (Boolean) staticCall(Linkify.class, "addLinks", new SpannableString("http://example.com"), 0, null));
    }

    // ---------------------------------------------------------------- android.animation.AnimatorSet
    // ref/android-10/frameworks/base/core/java/android/animation/AnimatorSet.java

    private static ValueAnimator animator(long durationMs) {
        ValueAnimator a = ValueAnimator.ofFloat(0f, 1f);
        a.setDuration(durationMs);
        return a;
    }

    public void testAnimatorSetTotalDurationSequenceAndTogether() {
        AnimatorSet sequence = new AnimatorSet();
        sequence.playSequentially(animator(100), animator(200));
        assertEquals("sequence adds durations", 300L, callLong(sequence, "getTotalDuration"));

        AnimatorSet together = new AnimatorSet();
        together.playTogether(animator(100), animator(200));
        assertEquals("together takes the longest", 200L, callLong(together, "getTotalDuration"));
    }

    public void testAnimatorSetSeekOutsideTheRangeThrows() {
        AnimatorSet sequence = new AnimatorSet();
        sequence.playSequentially(animator(100), animator(200));
        assertThrows("seek past the total duration", UnsupportedOperationException.class,
                () -> sequence.setCurrentPlayTime(301));
        assertThrows("seek before zero", UnsupportedOperationException.class,
                () -> sequence.setCurrentPlayTime(-1));
        assertFalse("never started", sequence.isStarted());
    }

    // ---------------------------------------------------------------- android.text.style

    public void testEasyEditSpanDefaultsAndConstants() {
        EasyEditSpan span = new EasyEditSpan();
        assertTrue("delete enabled by default", span.isDeleteEnabled());
        assertNull("no pending intent", span.getPendingIntent());
        assertEquals("span type id", TextUtils.EASY_EDIT_SPAN, span.getSpanTypeId());
        assertEquals("extra name", "android.text.style.EXTRA_TEXT_CHANGED_TYPE", EasyEditSpan.EXTRA_TEXT_CHANGED_TYPE);
        assertEquals("deleted", 1, EasyEditSpan.TEXT_DELETED);
        assertEquals("modified", 2, EasyEditSpan.TEXT_MODIFIED);
    }

    public void testEasyEditSpanParcelRoundTrip() {
        EasyEditSpan span = new EasyEditSpan();
        span.setDeleteEnabled(false);
        Parcel parcel = Parcel.obtain();
        try {
            span.writeToParcel(parcel, 0);
            parcel.setDataPosition(0);
            EasyEditSpan back = (EasyEditSpan) construct(EasyEditSpan.class, parcel);
            assertFalse("delete flag kept", back.isDeleteEnabled());
            assertNull("no pending intent", back.getPendingIntent());
        } finally {
            parcel.recycle();
        }
    }

    public void testLocaleSpanNullLocaleGivesEmptyList() {
        LocaleSpan span = new LocaleSpan((Locale) null);
        assertEquals("no locales", 0, span.getLocales().size());
        assertNull("first locale is null", span.getLocale());
    }

    public void testLocaleSpanKeepsLocaleListOrder() {
        LocaleSpan span = new LocaleSpan(LocaleList.forLanguageTags("en-US,de-DE"));
        assertEquals("two locales", 2, span.getLocales().size());
        assertEquals("first locale", "en-US", span.getLocale().toLanguageTag());
        assertEquals("second locale", "de-DE", span.getLocales().get(1).toLanguageTag());
        assertEquals("span type id", TextUtils.LOCALE_SPAN, span.getSpanTypeId());
    }

    public void testLocaleSpanParcelRoundTrip() {
        LocaleSpan span = new LocaleSpan(Locale.FRANCE);
        Parcel parcel = Parcel.obtain();
        try {
            span.writeToParcel(parcel, 0);
            parcel.setDataPosition(0);
            LocaleSpan back = new LocaleSpan(parcel);
            assertEquals("locale survives", Locale.FRANCE, back.getLocale());
        } finally {
            parcel.recycle();
        }
    }

    // ---------------------------------------------------------------- android.app.admin.SecurityLog.SecurityEvent
    // ref/android-10/frameworks/base/core/java/android/app/admin/SecurityLog.java and android/util/EventLog.java (V1 layout)

    public void testSecurityEventParcelRoundTripKeepsIdTimeTagAndData() {
        byte[] hello = "hello".getBytes(StandardCharsets.UTF_8);
        ByteBuffer buf = ByteBuffer.allocate(34).order(ByteOrder.nativeOrder());
        buf.putShort(0, (short) 14);              // payload length: tag(4) + type(1) + length(4) + 5 bytes
        buf.putShort(2, (short) 0);               // header size 0 selects the v1 layout
        buf.putInt(12, 1000);                     // seconds
        buf.putInt(16, 500);                      // nanoseconds
        buf.putInt(20, SecurityLog.TAG_ADB_SHELL_CMD);
        buf.put(24, (byte) 2);                    // string type
        buf.putInt(25, hello.length);
        buf.position(29);
        buf.put(hello);
        SecurityLog.SecurityEvent event = new SecurityLog.SecurityEvent(77L, buf.array());
        SecurityLog.SecurityEvent back = roundTrip(event, SecurityLog.SecurityEvent.CREATOR);
        assertEquals("id survives", 77L, back.getId());
        assertEquals("time is seconds * 1e9 + nanos", 1000000000500L, back.getTimeNanos());
        assertEquals("tag survives", SecurityLog.TAG_ADB_SHELL_CMD, back.getTag());
        assertEquals("string payload", "hello", back.getData());
        assertEquals("adb shell command is an info event", SecurityLog.LEVEL_INFO, back.getLogLevel());
    }

    // ---------------------------------------------------------------- android.content.pm.SharedLibraryInfo
    // ref/android-10/frameworks/base/core/java/android/content/pm/SharedLibraryInfo.java

    public void testSharedLibraryInfoGettersAndTypeFlags() {
        SharedLibraryInfo info = new SharedLibraryInfo("/system/framework/jbr.jar", "com.example.lib",
                null, "jbr-lib", 3L, SharedLibraryInfo.TYPE_DYNAMIC,
                new VersionedPackage("com.example.app", 7L), null, null);
        assertEquals("name", "jbr-lib", info.getName());
        assertEquals("path", "/system/framework/jbr.jar", info.getPath());
        assertEquals("package", "com.example.lib", info.getPackageName());
        assertTrue("dynamic", info.isDynamic());
        assertFalse("not static", info.isStatic());
        assertFalse("not builtin", info.isBuiltin());
        assertEquals("long version", 3L, info.getLongVersion());
        assertEquals("int version", 3, info.getVersion());
        assertEquals("declaring package", "com.example.app", info.getDeclaringPackage().getPackageName());
        assertEquals("no dependent packages", 0, info.getDependentPackages().size());
    }

    public void testSharedLibraryInfoCodePathsPreferPath() {
        SharedLibraryInfo withPath = new SharedLibraryInfo("/x.jar", "p", Arrays.asList("/a"), "n", 1L,
                SharedLibraryInfo.TYPE_STATIC, null, null, null);
        assertEquals("path wins over code paths", Arrays.asList("/x.jar"), withPath.getAllCodePaths());
        SharedLibraryInfo withoutPath = new SharedLibraryInfo(null, "p", Arrays.asList("/a", "/b"), "n", 1L,
                SharedLibraryInfo.TYPE_STATIC, null, null, null);
        assertEquals("code paths otherwise", Arrays.asList("/a", "/b"), withoutPath.getAllCodePaths());
    }

    public void testSharedLibraryInfoParcelRoundTripKeepsDependencies() {
        SharedLibraryInfo info = new SharedLibraryInfo("/system/framework/jbr.jar", "com.example.lib",
                null, "jbr-lib", 3L, SharedLibraryInfo.TYPE_DYNAMIC,
                new VersionedPackage("com.example.app", 7L), null, null);
        SharedLibraryInfo dep = new SharedLibraryInfo(null, "dep.pkg", null, "dep", 2L,
                SharedLibraryInfo.TYPE_STATIC, null, null, null);
        info.addDependency(dep);
        SharedLibraryInfo back = roundTrip(info, SharedLibraryInfo.CREATOR);
        assertEquals("name kept", "jbr-lib", back.getName());
        assertEquals("declaring package version kept", 7L, back.getDeclaringPackage().getLongVersionCode());
        assertEquals("one dependency", 1, back.getDependencies().size());
        assertEquals("dependency name", "dep", back.getDependencies().get(0).getName());
    }

    // ---------------------------------------------------------------- java.* and android.os.MessageQueue

    public void testMessageQueueWithoutMessagesIsIdle() throws Exception {
        // MessageQueue(boolean) is package-private, so it is reached by reflection
        Class<?> cls = Class.forName("android.os.MessageQueue");
        Constructor<?> ctor = cls.getDeclaredConstructor(boolean.class);
        ctor.setAccessible(true);
        Object queue = ctor.newInstance(true);
        Method isIdle = cls.getMethod("isIdle");
        assertTrue("an empty queue is idle", ((Boolean) isIdle.invoke(queue)).booleanValue());
    }

    public void testMatcherGroupOutOfRangeThrows() {
        Matcher m = Pattern.compile("(a)").matcher("a");
        assertTrue("find", m.find());
        assertThrows("group 2 of a one-group pattern", IndexOutOfBoundsException.class, () -> m.group(2));
        assertThrows("negative group", IndexOutOfBoundsException.class, () -> m.group(-1));
    }

    public void testMatcherUnmatchedOptionalGroupIsNull() {
        Matcher m = Pattern.compile("(a)?b").matcher("b");
        assertTrue("matches", m.matches());
        assertNull("group 1 did not participate", m.group(1));
        assertEquals("whole match", "b", m.group(0));
    }

    public void testStringJoinVarargsAndNullDelimiter() {
        assertEquals("joined", "a, b, c", String.join(", ", "a", "b", "c"));
        assertEquals("no elements gives empty string", "", String.join("-"));
        assertEquals("single element has no delimiter", "x", String.join("-", "x"));
        assertThrows("null delimiter", NullPointerException.class, () -> String.join(null, "a"));
        assertEquals("iterable overload", "x/y", String.join("/", Arrays.asList("x", "y")));
    }

    public void testIntArraySpliteratorCharacteristics() {
        Spliterator.OfInt sp = Arrays.spliterator(new int[] {1, 2, 3});
        assertEquals("estimate is the array length", 3L, sp.estimateSize());
        int c = sp.characteristics();
        assertTrue("ORDERED", has(c, Spliterator.ORDERED));
        assertTrue("IMMUTABLE", has(c, Spliterator.IMMUTABLE));
        assertTrue("SIZED", has(c, Spliterator.SIZED));
        assertTrue("SUBSIZED", has(c, Spliterator.SUBSIZED));
    }

    public void testArraysAsListSpliteratorIsOrdered() {
        Spliterator<String> sp = Arrays.asList("a", "b").spliterator();
        assertTrue("ORDERED", has(sp.characteristics(), Spliterator.ORDERED));
        assertEquals("two elements", 2L, sp.estimateSize());
    }

    public void testObjectsRequireNonNullSupplierMessage() {
        String s = "x";
        assertSame("non-null passes through", s, Objects.requireNonNull(s, () -> "unused"));
        try {
            Objects.requireNonNull(null, () -> "boom");
            fail("requireNonNull(null, supplier) did not throw");
        } catch (NullPointerException expected) {
            assertEquals("message comes from the supplier", "boom", expected.getMessage());
        }
    }

    public void testMediaSizeLabelsAreReadable() {
        assertEquals("ISO label", "ISO A4", PrintAttributes.MediaSize.ISO_A4.getLabel(null));
        assertEquals("US label", "Letter", PrintAttributes.MediaSize.NA_LETTER.getLabel(null));
    }

    /** C123: a 32-bit userspace must not advertise aarch64, even on a 64-bit kernel. */
    public void testOsArchIs32Bit() {
        String arch = System.getProperty("os.arch");
        assertTrue(arch, arch.startsWith("arm") && !arch.contains("64"));
    }

    /** C124: library wrappers forward these two to the window's callback. */
    public void testWindowCallbackTypedMethods() throws Exception {
        Class<?> cb = android.view.Window.Callback.class;
        cb.getMethod("onSearchRequested", Class.forName("android.view.SearchEvent"));
        cb.getMethod("onWindowStartingActionMode", android.view.ActionMode.Callback.class, int.class);
    }
}
