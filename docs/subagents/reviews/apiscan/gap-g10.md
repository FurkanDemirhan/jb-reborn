# apiscan gap-g10

summary: 59 items (23 class, 36 members; 192 names, 17 of them annotation artifacts); ADD-REAL 21 (H 2 / M 5 / L 14); ADD-STUB 3; SKIP 35

Paths are relative to `aosp-art/`. Constants are copied from A10 `frameworks/base/api/current.txt` and matched against the A10 source (see Notes). Stub and sketch files go in `frameworks/base/core/java` where `WifiAwareManager.java` already lives.

## ADD-REAL / ADD-STUB

### android.net.LocalSocket -> frameworks/base/core/java/android/net/LocalSocket.java   [L]
- constants:
  - `public static final int SOCKET_DGRAM = 1;`
  - `public static final int SOCKET_STREAM = 2;`
  - `public static final int SOCKET_SEQPACKET = 3;`

### android.net.VpnService -> frameworks/base/core/java/android/net/VpnService.java   [L]
- constants:
  - `public static final String SERVICE_META_DATA_SUPPORTS_ALWAYS_ON = "android.net.VpnService.SUPPORTS_ALWAYS_ON";`
- note: manifest meta-data key read by the system only; no always-on VPN exists here, so the constant is inert.

### android.net.wifi.ScanResult -> frameworks/base/wifi/java/android/net/wifi/ScanResult.java   [M]
- constants:
  - `public static final int CHANNEL_WIDTH_20MHZ = 0;`
  - `public static final int CHANNEL_WIDTH_40MHZ = 1;`
  - `public static final int CHANNEL_WIDTH_80MHZ = 2;`
  - `public static final int CHANNEL_WIDTH_160MHZ = 3;`
  - `public static final int CHANNEL_WIDTH_80MHZ_PLUS_MHZ = 4;`
- note: the field `public int channelWidth` exists (line 224) but nothing assigns it, so every result reads 0 (20 MHz). The constants make comparisons compile and run, but the value is wrong for 40/80 MHz APs. Fix separately if wanted.

### android.net.wifi.WifiConfiguration.GroupCipher -> frameworks/base/wifi/java/android/net/wifi/WifiConfiguration.java (nested GroupCipher)   [L]
- constants:
  - `public static final int GCMP_256 = 5;`
- note: `toString()` guards the index with `strings.length`, so no crash. Name lookup prints "??" for this bit.

### android.net.wifi.WifiConfiguration.KeyMgmt -> frameworks/base/wifi/java/android/net/wifi/WifiConfiguration.java (nested KeyMgmt)   [L]
- constants:
  - `public static final int SAE = 8;`
  - `public static final int OWE = 9;`
  - `public static final int SUITE_B_192 = 10;`
- note: `strings[]` has 5 entries; the `toString()` guard covers the new bits. wpa_supplicant here cannot use SAE/OWE, so a config that sets them will not connect. Harmless for the constants.

### android.net.wifi.WifiConfiguration.PairwiseCipher -> frameworks/base/wifi/java/android/net/wifi/WifiConfiguration.java (nested PairwiseCipher)   [L]
- constants:
  - `public static final int GCMP_256 = 3;`

### android.net.wifi.WifiInfo -> frameworks/base/wifi/java/android/net/wifi/WifiInfo.java   [L]
- constants:
  - `public static final String FREQUENCY_UNITS = "MHz";`
  - `public static final int LINK_SPEED_UNKNOWN = -1;`
- note: `getRxLinkSpeedMbps()` and `getTxLinkSpeedMbps()` (the annotation-hidden entry) are already present in our file.

### android.net.wifi.WifiManager -> frameworks/base/wifi/java/android/net/wifi/WifiManager.java   [L]
- constants:
```
public static final String ACTION_REQUEST_SCAN_ALWAYS_AVAILABLE = "android.net.wifi.action.REQUEST_SCAN_ALWAYS_AVAILABLE";
public static final String ACTION_WIFI_NETWORK_SUGGESTION_POST_CONNECTION = "android.net.wifi.action.WIFI_NETWORK_SUGGESTION_POST_CONNECTION";
public static final String EXTRA_NETWORK_SUGGESTION = "android.net.wifi.extra.NETWORK_SUGGESTION";
public static final String EXTRA_RESULTS_UPDATED = "resultsUpdated";
public static final int STATUS_NETWORK_SUGGESTIONS_SUCCESS = 0;
public static final int STATUS_NETWORK_SUGGESTIONS_ERROR_INTERNAL = 1;
public static final int STATUS_NETWORK_SUGGESTIONS_ERROR_APP_DISALLOWED = 2;
public static final int STATUS_NETWORK_SUGGESTIONS_ERROR_ADD_DUPLICATE = 3;
public static final int STATUS_NETWORK_SUGGESTIONS_ERROR_ADD_EXCEEDS_MAX_PER_APP = 4;
public static final int STATUS_NETWORK_SUGGESTIONS_ERROR_REMOVE_INVALID = 5;
public static final int WIFI_MODE_FULL_LOW_LATENCY = 4;
```
- note: the existing `addNetworkSuggestions` / `removeNetworkSuggestions` stubs return 0, which matches `STATUS_NETWORK_SUGGESTIONS_SUCCESS`. The annotation-hidden methods (`getPasspointConfigurations`, `removePasspointConfiguration`) are present too.

### android.net.wifi.aware.WifiAwareManager -> frameworks/base/core/java/android/net/wifi/aware/WifiAwareManager.java   [L]  (also ADD-STUB attach, see below)
- constants:
  - `public static final int WIFI_AWARE_DATA_PATH_ROLE_INITIATOR = 0;`
  - `public static final int WIFI_AWARE_DATA_PATH_ROLE_RESPONDER = 1;`
- methods:
  - `public void attach(AttachCallback attachCallback, Handler handler)` | ADD-STUB, L | Fail the attach through the callback (`onAttachFailed` is the failure path that A10 uses). Needs `import android.os.Handler;`. Sketch:
    ```java
    public void attach(final AttachCallback cb, Handler handler) {
        if (cb == null) return;
        if (handler == null) cb.onAttachFailed();
        else handler.post(new Runnable() { public void run() { cb.onAttachFailed(); } });
    }
    ```
  - `public void attach(AttachCallback attachCallback, IdentityChangedListener listener, Handler handler)` | ADD-STUB, L | Same as above; the listener is never called. Sketch: `attach(attachCallback, handler);`
  - `getCharacteristics()`: not added, see SKIP.

### android.net.wifi.aware.AttachCallback -> NEW FILE frameworks/base/core/java/android/net/wifi/aware/AttachCallback.java   [L]  (ADD-STUB)
- methods: `public void onAttached(WifiAwareSession session)` | L | never called here | `{ }`; `public void onAttachFailed()` | L | the callback that `attach` fires | `{ }`
- sketch (whole file):
    ```java
    package android.net.wifi.aware;
    /** jbr [compat stub]: Wi-Fi Aware is unavailable on this platform. */
    public class AttachCallback {
        public void onAttached(WifiAwareSession session) { }
        public void onAttachFailed() { }
    }
    ```

### android.net.wifi.aware.IdentityChangedListener -> NEW FILE frameworks/base/core/java/android/net/wifi/aware/IdentityChangedListener.java   [L]  (ADD-STUB)
- methods: `public void onIdentityChanged(byte[] mac)` | L | never called here | `{ }`
- sketch: `public class IdentityChangedListener { public void onIdentityChanged(byte[] mac) { } }` (same package, class javadoc as in AttachCallback)

### android.net.wifi.aware.WifiAwareSession -> NEW FILE frameworks/base/core/java/android/net/wifi/aware/WifiAwareSession.java   [L]  (ADD-STUB)
- sketch: `public class WifiAwareSession { }` with a one-line javadoc. It is a signature holder only; `AttachCallback.onAttached` needs the type. Nothing constructs it.

### android.net.wifi.p2p.WifiP2pConfig -> frameworks/base/wifi/java/android/net/wifi/p2p/WifiP2pConfig.java   [L]
- constants:
  - `public static final int GROUP_OWNER_BAND_AUTO = 0;`
  - `public static final int GROUP_OWNER_BAND_2GHZ = 1;`
  - `public static final int GROUP_OWNER_BAND_5GHZ = 2;`

### android.net.wifi.p2p.WifiP2pManager -> frameworks/base/wifi/java/android/net/wifi/p2p/WifiP2pManager.java   [L]
- constants:
  - `public static final String EXTRA_P2P_DEVICE_LIST = "wifiP2pDeviceList";`
  - `public static final String EXTRA_WIFI_P2P_GROUP = "p2pGroupInfo";`
- note: no code under `aosp-art` sends these extras (grep: no hits). An app that reads them from a broadcast gets null, so it must fall back to `requestPeers` / `requestGroupInfo`. The `createGroup(Channel, WifiP2pConfig, ActionListener)` overload is already a stub.

### android.nfc.NfcAdapter -> frameworks/base/core/java/android/nfc/NfcAdapter.java   [M]
- constants:
```
public static final String ACTION_TRANSACTION_DETECTED = "android.nfc.action.TRANSACTION_DETECTED";
public static final String EXTRA_AID = "android.nfc.extra.AID";
public static final String EXTRA_DATA = "android.nfc.extra.DATA";
public static final String EXTRA_READER_PRESENCE_CHECK_DELAY = "presence";
public static final String EXTRA_SECURE_ELEMENT_NAME = "android.nfc.extra.SECURE_ELEMENT_NAME";
public static final int FLAG_READER_NFC_A = 1;
public static final int FLAG_READER_NFC_B = 2;
public static final int FLAG_READER_NFC_F = 4;
public static final int FLAG_READER_NFC_V = 8;
public static final int FLAG_READER_NFC_BARCODE = 16;
public static final int FLAG_READER_SKIP_NDEF_CHECK = 128;
public static final int FLAG_READER_NO_PLATFORM_SOUNDS = 256;
```
- note: `enableReaderMode(Activity, ReaderCallback, int, Bundle)` already exists as a no-op stub, so these flags do nothing until it is implemented.

### android.os.BatteryManager -> frameworks/base/core/java/android/os/BatteryManager.java   [M]
- constants:
```
public static final String ACTION_CHARGING = "android.os.action.CHARGING";
public static final String ACTION_DISCHARGING = "android.os.action.DISCHARGING";
public static final int BATTERY_PROPERTY_CHARGE_COUNTER = 1;
public static final int BATTERY_PROPERTY_CURRENT_NOW = 2;
public static final int BATTERY_PROPERTY_CURRENT_AVERAGE = 3;
public static final int BATTERY_PROPERTY_CAPACITY = 4;
public static final int BATTERY_PROPERTY_ENERGY_COUNTER = 5;
public static final int BATTERY_PROPERTY_STATUS = 6;
public static final String EXTRA_BATTERY_LOW = "battery_low";
```
- note: `getIntProperty` already exists and answers only ids 4 and 6; the others return `Integer.MIN_VALUE`. The two ACTION_ constants are not sent here (no reference under `frameworks/base/services`).

### android.os.Build.VERSION_CODES -> frameworks/base/core/java/android/os/Build.java (nested VERSION_CODES, insert after line 488 `JELLY_BEAN_MR1 = 17`)   [H]
- constants:
```
public static final int JELLY_BEAN_MR2 = 18;
public static final int KITKAT = 19;
public static final int KITKAT_WATCH = 20;
public static final int LOLLIPOP = 21;
public static final int LOLLIPOP_MR1 = 22;
public static final int M = 23;
public static final int N = 24;
public static final int N_MR1 = 25;
public static final int O = 26;
public static final int O_MR1 = 27;
public static final int P = 28;
public static final int Q = 29;
```
- note: `SDK_INT` stays 17, so `SDK_INT >= VERSION_CODES.KITKAT` and later checks evaluate false, which is the intended behaviour. The constants are compile-time values, so this is zero runtime cost.

### android.os.DropBoxManager -> frameworks/base/core/java/android/os/DropBoxManager.java   [L]
- constants:
  - `public static final String EXTRA_DROPPED_COUNT = "android.os.extra.DROPPED_COUNT";`
- note: `getNextEntry` (the annotation-hidden entry) is already present. It needs READ_LOGS and PACKAGE_USAGE_STATS, so it is not added.

### android.os.Environment -> frameworks/base/core/java/android/os/Environment.java   [L]
- constants:
  - `public static final String MEDIA_EJECTING = "ejecting";`
  - `public static final String MEDIA_UNKNOWN = "unknown";`

### android.os.FileUtils -> frameworks/base/core/java/android/os/FileUtils.java   [L]
- methods:
  - `public static void closeQuietly(AutoCloseable closeable)` | L | Delegate to `libcore.io.IoUtils.closeQuietly` (`libcore/luni/src/main`, line 55; it handles null). Sketch: `IoUtils.closeQuietly(closeable);`. Needs `import libcore.io.IoUtils;`
  - `public static void closeQuietly(FileDescriptor fd)` | L | Delegate to `IoUtils.closeQuietly(FileDescriptor)` (line 69) | sketch: `IoUtils.closeQuietly(fd);` Needs `import java.io.FileDescriptor;`
  - `public static long copy(InputStream in, OutputStream out) throws IOException` | L | Stream copy, 8 KB buffer. Needs `import java.io.OutputStream;` (InputStream and IOException are already imported). Sketch:
    ```java
    public static long copy(InputStream in, OutputStream out) throws IOException {
        byte[] buf = new byte[8192];
        long total = 0;
        int n;
        while ((n = in.read(buf)) != -1) { out.write(buf, 0, n); total += n; }
        return total;
    }
    ```
- shortcut: the `copy` overloads with `CancellationSignal` / `Executor` / `ProgressListener` and the `FileDescriptor` copies (native sendfile) are not added. Add them when an app needs them.

### android.os.storage.StorageManager -> frameworks/base/core/java/android/os/storage/StorageManager.java   [L]
- constants:
  - `public static final String ACTION_MANAGE_STORAGE = "android.os.storage.action.MANAGE_STORAGE";`
  - `public static final String EXTRA_REQUESTED_BYTES = "android.os.storage.extra.REQUESTED_BYTES";`
  - `public static final String EXTRA_UUID = "android.os.storage.extra.UUID";`
- note: no activity handles `ACTION_MANAGE_STORAGE` here. An app that starts it without checking `resolveActivity` gets ActivityNotFoundException, as it would already do on this platform.

### android.os.PowerManager -> frameworks/base/core/java/android/os/PowerManager.java   [M]
- constants:
```
public static final String ACTION_DEVICE_IDLE_MODE_CHANGED = "android.os.action.DEVICE_IDLE_MODE_CHANGED";
public static final String ACTION_POWER_SAVE_MODE_CHANGED = "android.os.action.POWER_SAVE_MODE_CHANGED";
public static final int LOCATION_MODE_NO_CHANGE = 0;
public static final int LOCATION_MODE_GPS_DISABLED_WHEN_SCREEN_OFF = 1;
public static final int LOCATION_MODE_ALL_DISABLED_WHEN_SCREEN_OFF = 2;
public static final int LOCATION_MODE_FOREGROUND_ONLY = 3;
public static final int LOCATION_MODE_THROTTLE_REQUESTS_WHEN_SCREEN_OFF = 4;
public static final int RELEASE_FLAG_WAIT_FOR_NO_PROXIMITY = 1;
public static final int THERMAL_STATUS_NONE = 0;
public static final int THERMAL_STATUS_LIGHT = 1;
public static final int THERMAL_STATUS_MODERATE = 2;
public static final int THERMAL_STATUS_SEVERE = 3;
public static final int THERMAL_STATUS_CRITICAL = 4;
public static final int THERMAL_STATUS_EMERGENCY = 5;
public static final int THERMAL_STATUS_SHUTDOWN = 6;
```
- note: `getCurrentThermalStatus()` returns 0, `getLocationPowerSaveMode()` returns 0 and `isPowerSaveMode()` returns false, which agrees with these constants. The two ACTION_ constants are never broadcast.

### android.os.Process -> frameworks/base/core/java/android/os/Process.java   [H for THREAD_PRIORITY_VIDEO; L for the rest]
- constants:
  - `public static final int THREAD_PRIORITY_VIDEO = -10;`   (H, media players)
  - `public static final int INVALID_UID = -1;`   (L)
  - `public static final int ROOT_UID = 0;`   (L)
- note: -10 goes to the native `setThreadPriority(int)`. Whether a non-root app may set it on this kernel is not verified; test on the device.

### android.os.UserManager -> frameworks/base/core/java/android/os/UserManager.java   [M]
- constants (65; one per line; string values as in A10):
```
public static final String ALLOW_PARENT_PROFILE_APP_LINKING = "allow_parent_profile_app_linking";
public static final String DISALLOW_ADD_MANAGED_PROFILE = "no_add_managed_profile";
public static final String DISALLOW_ADD_USER = "no_add_user";
public static final String DISALLOW_ADJUST_VOLUME = "no_adjust_volume";
public static final String DISALLOW_AIRPLANE_MODE = "no_airplane_mode";
public static final String DISALLOW_AMBIENT_DISPLAY = "no_ambient_display";
public static final String DISALLOW_APPS_CONTROL = "no_control_apps";
public static final String DISALLOW_AUTOFILL = "no_autofill";
public static final String DISALLOW_BLUETOOTH = "no_bluetooth";
public static final String DISALLOW_BLUETOOTH_SHARING = "no_bluetooth_sharing";
public static final String DISALLOW_CONFIG_BLUETOOTH = "no_config_bluetooth";
public static final String DISALLOW_CONFIG_BRIGHTNESS = "no_config_brightness";
public static final String DISALLOW_CONFIG_CELL_BROADCASTS = "no_config_cell_broadcasts";
public static final String DISALLOW_CONFIG_CREDENTIALS = "no_config_credentials";
public static final String DISALLOW_CONFIG_DATE_TIME = "no_config_date_time";
public static final String DISALLOW_CONFIG_LOCALE = "no_config_locale";
public static final String DISALLOW_CONFIG_LOCATION = "no_config_location";
public static final String DISALLOW_CONFIG_MOBILE_NETWORKS = "no_config_mobile_networks";
public static final String DISALLOW_CONFIG_PRIVATE_DNS = "disallow_config_private_dns";
public static final String DISALLOW_CONFIG_SCREEN_TIMEOUT = "no_config_screen_timeout";
public static final String DISALLOW_CONFIG_TETHERING = "no_config_tethering";
public static final String DISALLOW_CONFIG_VPN = "no_config_vpn";
public static final String DISALLOW_CONFIG_WIFI = "no_config_wifi";
public static final String DISALLOW_CONTENT_CAPTURE = "no_content_capture";
public static final String DISALLOW_CONTENT_SUGGESTIONS = "no_content_suggestions";
public static final String DISALLOW_CREATE_WINDOWS = "no_create_windows";
public static final String DISALLOW_CROSS_PROFILE_COPY_PASTE = "no_cross_profile_copy_paste";
public static final String DISALLOW_DATA_ROAMING = "no_data_roaming";
public static final String DISALLOW_DEBUGGING_FEATURES = "no_debugging_features";
public static final String DISALLOW_FACTORY_RESET = "no_factory_reset";
public static final String DISALLOW_FUN = "no_fun";
public static final String DISALLOW_INSTALL_APPS = "no_install_apps";
public static final String DISALLOW_INSTALL_UNKNOWN_SOURCES = "no_install_unknown_sources";
public static final String DISALLOW_INSTALL_UNKNOWN_SOURCES_GLOBALLY = "no_install_unknown_sources_globally";
public static final String DISALLOW_MODIFY_ACCOUNTS = "no_modify_accounts";
public static final String DISALLOW_MOUNT_PHYSICAL_MEDIA = "no_physical_media";
public static final String DISALLOW_NETWORK_RESET = "no_network_reset";
public static final String DISALLOW_OUTGOING_BEAM = "no_outgoing_beam";
public static final String DISALLOW_OUTGOING_CALLS = "no_outgoing_calls";
public static final String DISALLOW_PRINTING = "no_printing";
public static final String DISALLOW_REMOVE_MANAGED_PROFILE = "no_remove_managed_profile";
public static final String DISALLOW_REMOVE_USER = "no_remove_user";
public static final String DISALLOW_SAFE_BOOT = "no_safe_boot";
public static final String DISALLOW_SET_USER_ICON = "no_set_user_icon";
public static final String DISALLOW_SET_WALLPAPER = "no_set_wallpaper";
public static final String DISALLOW_SHARE_INTO_MANAGED_PROFILE = "no_sharing_into_profile";
public static final String DISALLOW_SHARE_LOCATION = "no_share_location";
public static final String DISALLOW_SMS = "no_sms";
public static final String DISALLOW_SYSTEM_ERROR_DIALOGS = "no_system_error_dialogs";
public static final String DISALLOW_UNIFIED_PASSWORD = "no_unified_password";
public static final String DISALLOW_UNINSTALL_APPS = "no_uninstall_apps";
public static final String DISALLOW_UNMUTE_MICROPHONE = "no_unmute_microphone";
public static final String DISALLOW_USB_FILE_TRANSFER = "no_usb_file_transfer";
public static final String DISALLOW_USER_SWITCH = "no_user_switch";
public static final String ENSURE_VERIFY_APPS = "ensure_verify_apps";
public static final String KEY_RESTRICTIONS_PENDING = "restrictions_pending";
public static final int USER_CREATION_FAILED_NOT_PERMITTED = 1;
public static final int USER_CREATION_FAILED_NO_MORE_USERS = 2;
public static final int USER_OPERATION_ERROR_CURRENT_USER = 4;
public static final int USER_OPERATION_ERROR_LOW_STORAGE = 5;
public static final int USER_OPERATION_ERROR_MANAGED_PROFILE = 2;
public static final int USER_OPERATION_ERROR_MAX_RUNNING_USERS = 3;
public static final int USER_OPERATION_ERROR_MAX_USERS = 6;
public static final int USER_OPERATION_ERROR_UNKNOWN = 1;
public static final int USER_OPERATION_SUCCESS = 0;
```
- note: these are keys only. Whether a restriction has any effect depends on our UserManager and device-policy code, which was not checked.

## SKIP (one line per class: reason)

Wi-Fi Aware / RTT (class items):
- android.net.wifi.aware.Characteristics: returned only by `WifiAwareManager.getCharacteristics()`, which is not added. A10 returns the service's object or throws, and there is no safe object to return here. Unreachable while `isAvailable()` is false.
- android.net.wifi.aware.DiscoverySession: session type, reachable only after a successful attach, which never happens here.
- android.net.wifi.aware.DiscoverySessionCallback: session callback, same gate.
- android.net.wifi.aware.ParcelablePeerHandle: Aware peer type, session-only, niche.
- android.net.wifi.aware.PeerHandle: Aware peer type, session-only, niche.
- android.net.wifi.aware.PublishConfig: session config value, no reachable use.
- android.net.wifi.aware.PublishConfig.Builder: builder for the above, no reachable use.
- android.net.wifi.aware.PublishDiscoverySession: session type, same gate.
- android.net.wifi.aware.SubscribeConfig: session config value, no reachable use.
- android.net.wifi.aware.SubscribeConfig.Builder: builder for the above, no reachable use.
- android.net.wifi.aware.SubscribeDiscoverySession: session type, same gate.
- android.net.wifi.aware.WifiAwareNetworkInfo: Aware data-path info, needs a live Aware network.
- android.net.wifi.aware.WifiAwareNetworkSpecifier: Aware data-path specifier, needs a live session.
- android.net.wifi.aware.WifiAwareNetworkSpecifier.Builder: builder for the above, same.
- android.net.wifi.rtt.CivicLocationKeys: RTT civic-location keys, RTT needs 802.11mc hardware this device lacks; niche.
- android.net.wifi.rtt.RangingRequest: RTT request type; `startRanging` is missing and `WifiRttManager.isAvailable()` returns false.
- android.net.wifi.rtt.RangingRequest.Builder: builder for the above, same.
- android.net.wifi.rtt.RangingResult: RTT result type, same.
- android.net.wifi.rtt.RangingResultCallback: callback for `startRanging`; adding it cascades into RangingRequest and RangingResult, for an unreachable path.
- android.net.wifi.rtt.ResponderLocation: RTT result type, same.

Members:
- android.net.wifi.rtt.WifiRttManager: `startRanging(RangingRequest, Executor, RangingResultCallback)` is missing (the scanner hid it behind `@RequiresPermission`). Gated by `isAvailable()`; see the RTT entries above.
- android.os.Build: all real members are present. `getSerial()` is privileged (READ_PRIVILEGED_PHONE_STATE); do not add any device-identifier path.
- android.os.LocaleList: `isPseudoLocale(android.icu.util.ULocale)` needs ICU4J `android.icu.util.ULocale`, which is not in our tree (`aosp-art/external` has only icu4c). The other members are present.
- android.os.PatternMatcher: `PATTERN_ADVANCED_GLOB`. `matchPattern()` returns false for unknown types, so a bare constant would make such patterns silently never match. Port A10's advanced matcher first, if an app needs it.
- android.os.RecoverySystem: `installPackage` is present. Scanner noise only.
- android.os.SystemClock: `currentGnssTimeClock()` returns `java.time.Clock`, which framework code may not use, and GNSS time is not available.
- android.os.Vibrator: the annotated members are present. Scanner noise only.
- android.preference.PreferenceDataStore: A10 methods are Java 8 default methods, which the javac 7 dialect cannot express in an interface. Abstract methods would break any implementer that calls them. Nothing calls them: `Preference.setPreferenceDataStore` is a no-op stub here. Revisit when Preference honours a store.
- android.print.PageRange: present (scanner noise). Two copies exist: core/java and jbr-promoted-src.
- android.print.PrintAttributes: present (scanner noise).
- android.print.PrintAttributes.MediaSize: present (scanner noise).
- android.print.PrintAttributes.Resolution: present (scanner noise).
- android.print.PrintDocumentInfo: present (scanner noise). Two copies exist: core/java and jbr-promoted-src.
- android.print.PrintJobInfo: present (scanner noise).
- android.print.pdf.PrintedPdfDocument: present (scanner noise).

## Notes

- Premise check: javac inlines compile-time constants (`static final` primitive or String with a constant initializer). An app built against A10 therefore does not get NoSuchFieldError for a missing constant. Constants matter for reflection and for values passed to APIs. The real crash modes are missing classes and methods, which is where the stubs are.
- Scanner: 17 of the 192 names are annotation artifacts (`m:@RequiresPermission`, `@IntRange`, `@Size`). The real method names on those lines were hidden. I checked every annotated A10 method of the input classes against our tree: all are present except `WifiRttManager.startRanging` and `SystemClock.currentGnssTimeClock`, both SKIP. Fix the scanner to strip annotations before reading names.
- Value check: 138 constants matched between A10 `current.txt` and the A10 source. The 19 other differences were all representation forms (hex, `1 << 0`, references such as `Temperature.THROTTLING_LIGHT`, `WifiProtoEnums.*`, `Activity.RESULT_FIRST_USER + 1`) or a regex artifact (`GroupCipher.GCMP_256`, verified at A10 line 274 = 5). I kept the `current.txt` value for each. I did not independently resolve the referenced constants.
- Pre-existing gaps that these constants do not fix: `ScanResult.channelWidth` is never assigned; the P2P extras and the BatteryManager ACTION_ broadcasts are not sent; `Preference.setPreferenceDataStore` is a no-op; `NfcAdapter.enableReaderMode` is a no-op; the UserManager DISALLOW_ keys have no effect unless enforced (not checked).
- Duplicates: `PageRange.java` and `PrintDocumentInfo.java` exist in both `frameworks/base/core/java/android/print` and `aosp-art/jbr-promoted-src/android/print`. I did not check which copy the build uses.
- Imports needed: `WifiAwareManager.java` needs `android.os.Handler`. `FileUtils.java` needs `libcore.io.IoUtils`, `java.io.FileDescriptor` and `java.io.OutputStream`. `InputStream` and `IOException` are already imported.
- Cost: constants add no methods. The stubs add 3 small classes (`AttachCallback`, `IdentityChangedListener`, `WifiAwareSession`) and 8 small methods (2 `WifiAwareManager.attach`, 2 `AttachCallback`, 1 `IdentityChangedListener`, 3 `FileUtils`). Log this in `docs/04-backport-and-app-compat.md` when applied.
- Not checked: device runtime behaviour. Every finding comes from source reading and grep on the trees named above.
