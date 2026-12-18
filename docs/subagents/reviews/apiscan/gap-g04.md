# apiscan gap-g04
summary: 199 names in 15 class entries (8 are annotation scan artifacts); ADD-REAL 164 (H 2 / M 38 / L 124); ADD-STUB 3 (L 3); SKIP 32 (24 real + 8 annotation artifacts)

Targets are existing AOSP 4.2.2 files under aosp-art/frameworks/base, not overlay files. Edit them in the tree and commit through the patch route (CLAUDE.md rule 4). Every constant value below was copied from A10 frameworks/base/api/current.txt (public API). No value was guessed.

## Notes (read before pasting)

1. **Constants are inlined by app compilers.** Every constant here has a compile-time initializer (a literal or a constant expression), so javac and d8 copy the value into the app and never read the field. A missing constant does not raise NoSuchFieldError in an app built against Android 10. These constants matter for framework code, for reflection, and for values the framework produces or compares. They are cheap to add (no methods, no clinit). Do not count constant-only adds as crash fixes.
2. **The crash-prone members in this batch** are `PackageInstaller.SessionInfo.isCommitted()` and `isStagedSession*()` (method calls, NoSuchMethodError) and `SessionParams.RESTRICTED_PERMISSIONS_ALL` (the one non-constant field, NoSuchFieldError). They are listed below.
3. **Constant-only adds with no behaviour behind them.** Broadcasts that 4.2.2 never sends (ACTION_*SUSPENDED, ACTION_USER_UNLOCKED, ACTION_LOCKED_BOOT_COMPLETED, ...) produce no events. Service names that ContextImpl does not map (FINGERPRINT_SERVICE, PRINT_SERVICE) still return null from getSystemService. BluetoothDevice.connectGatt overloads return null (BluetoothDevice.java:1184-1199) and getType() returns 0 (:1214).
4. **Bit collisions checked against our tree.**
   - ApplicationInfo: A10 uses all 32 bits. FLAG_EXTRACT_NATIVE_LIBS (1<<28) and FLAG_HARDWARE_ACCELERATED (1<<29) land on our hidden FLAG_CANT_SAVE_STATE and FLAG_FORWARD_LOCK. CANT_SAVE_STATE is never set (PackageParser.java:1897 sits inside `if (false)`). FORWARD_LOCK is set only when PARSE_FORWARD_LOCK is passed (PackageParser.java:991), and BackupManagerService.java:2675 skips backup when that bit is set. The two HOLD lines should wait until FORWARD_LOCK is retired or moved. If someone later sets HARDWARE_ACCELERATED on bit 29, backup would be disabled silently for those apps.
   - Intent: FLAG_RECEIVER_NO_ABORT (0x08000000) shares a bit with our hidden FLAG_RECEIVER_REGISTERED_ONLY_BEFORE_BOOT. Its only consumer, ActivityManagerService.java:12099, runs only while `!mProcessesReady`, so app broadcasts are not affected. Safe to add.
   - Context: BIND_NOT_PERCEPTIBLE (0x100) shares a bit with our hidden BIND_VISIBLE. The only consumer is a debug string in ConnectionRecord.java:95, so dumps will show "VIS" and nothing else changes. Safe to add.
   - IntentFilter: our categories are PATH=0x0500000 and TYPE=0x0600000 (IntentFilter.java:210, :214). The A10 value 0x0580000 lies between them, so our match() never returns it. Harmless.
5. **ActivityInfo orientations 11-14** (userLandscape, userPortrait, fullUser, locked): no references exist in our services or core, so WindowManager behaviour for them is unverified. The constants are safe to add.
6. **ContentResolver** already has the Bundle overload `query(Uri, String[], Bundle, CancellationSignal)` (ContentResolver.java:2109), which uses the same literal keys, and a no-op `notifyChange(Uri, ContentObserver, int)` stub (:2074). The QUERY_ARG_* constants can later replace those literals with no behaviour change.
7. **Annotation artifacts** (`m:@RequiresPermission`, `m:@CheckResult`, `m:@android.view.ViewDebug.ExportedProperty`) are annotation names, not members. Nothing to add for them.

## ADD-REAL / ADD-STUB

### android.bluetooth.BluetoothDevice -> frameworks/base/core/java/android/bluetooth/BluetoothDevice.java   [M] ADD-REAL (constants)
- constants: DEVICE_TYPE_* and TRANSPORT_* are M; PHY_* are L.
```java
public static final int DEVICE_TYPE_UNKNOWN = 0;
public static final int DEVICE_TYPE_CLASSIC = 1;
public static final int DEVICE_TYPE_LE = 2;
public static final int DEVICE_TYPE_DUAL = 3;
public static final int TRANSPORT_AUTO = 0;
public static final int TRANSPORT_BREDR = 1;
public static final int TRANSPORT_LE = 2;
public static final int PHY_LE_1M = 1;
public static final int PHY_LE_2M = 2;
public static final int PHY_LE_CODED = 3;
public static final int PHY_LE_1M_MASK = 1;
public static final int PHY_LE_2M_MASK = 2;
public static final int PHY_LE_CODED_MASK = 4;
public static final int PHY_OPTION_NO_PREFERRED = 0;
public static final int PHY_OPTION_S2 = 1;
public static final int PHY_OPTION_S8 = 2;
```
- note: these constants alone do not make BLE GATT work, because connectGatt returns null (see Notes 3).

### android.bluetooth.BluetoothHeadset -> frameworks/base/core/java/android/bluetooth/BluetoothHeadset.java   [L] ADD-REAL (constants)
- constants (L):
```java
public static final String VENDOR_RESULT_CODE_COMMAND_ANDROID = "+ANDROID";
```

### android.bluetooth.BluetoothProfile -> frameworks/base/core/java/android/bluetooth/BluetoothProfile.java   [M] ADD-REAL (constants)
- constants: GATT is M; the rest are L.
```java
public static final int GATT = 7;
public static final int GATT_SERVER = 8;
public static final int SAP = 10;
public static final int HID_DEVICE = 19;
public static final int HEARING_AID = 21;
```
- note: BluetoothProfile is an interface (BluetoothProfile.java:29), so these are its fields. Our file uses profile ids 1-6 only, so the new ids do not collide.

### android.content.ContentResolver -> frameworks/base/core/java/android/content/ContentResolver.java   [M] ADD-REAL (constants)
- constants: EXTRA_TOTAL_COUNT and the QUERY_ARG_LIMIT, OFFSET, SQL_SELECTION, SQL_SELECTION_ARGS and SQL_SORT_ORDER keys are M; the rest are L.
```java
public static final String ANY_CURSOR_ITEM_TYPE = "vnd.android.cursor.item/*";
public static final String EXTRA_HONORED_ARGS = "android.content.extra.HONORED_ARGS";
public static final String EXTRA_REFRESH_SUPPORTED = "android.content.extra.REFRESH_SUPPORTED";
public static final String EXTRA_TOTAL_COUNT = "android.content.extra.TOTAL_COUNT";
public static final int NOTIFY_SYNC_TO_NETWORK = 1;
public static final int NOTIFY_SKIP_NOTIFY_FOR_DESCENDANTS = 2;
public static final String QUERY_ARG_LIMIT = "android:query-arg-limit";
public static final String QUERY_ARG_OFFSET = "android:query-arg-offset";
public static final String QUERY_ARG_SQL_SELECTION = "android:query-arg-sql-selection";
public static final String QUERY_ARG_SQL_SELECTION_ARGS = "android:query-arg-sql-selection-args";
public static final String QUERY_ARG_SQL_SORT_ORDER = "android:query-arg-sql-sort-order";
public static final String QUERY_ARG_SORT_COLLATION = "android:query-arg-sort-collation";
public static final String QUERY_ARG_SORT_COLUMNS = "android:query-arg-sort-columns";
public static final String QUERY_ARG_SORT_DIRECTION = "android:query-arg-sort-direction";
public static final int QUERY_SORT_DIRECTION_ASCENDING = 0;
public static final int QUERY_SORT_DIRECTION_DESCENDING = 1;
public static final String SYNC_EXTRAS_REQUIRE_CHARGING = "require_charging";
```

### android.content.Context -> frameworks/base/core/java/android/content/Context.java   [H] ADD-REAL (constants)
- constants: BATTERY_SERVICE and MEDIA_SESSION_SERVICE are H. BIOMETRIC_SERVICE, FINGERPRINT_SERVICE, SHORTCUT_SERVICE and USAGE_STATS_SERVICE are M. The rest are L.
```java
public static final String BATTERY_SERVICE = "batterymanager";
public static final String MEDIA_SESSION_SERVICE = "media_session";
public static final String BIOMETRIC_SERVICE = "biometric";
public static final String FINGERPRINT_SERVICE = "fingerprint";
public static final String SHORTCUT_SERVICE = "shortcut";
public static final String USAGE_STATS_SERVICE = "usagestats";
public static final String CAPTIONING_SERVICE = "captioning";
public static final String LAUNCHER_APPS_SERVICE = "launcherapps";
public static final String MIDI_SERVICE = "midi";
public static final String PRINT_SERVICE = "print";
public static final String RESTRICTIONS_SERVICE = "restrictions";
public static final String STORAGE_STATS_SERVICE = "storagestats";
public static final String TEXT_CLASSIFICATION_SERVICE = "textclassification";
public static final int BIND_EXTERNAL_SERVICE = 0x80000000;
public static final int BIND_INCLUDE_CAPABILITIES = 0x1000;
public static final int BIND_NOT_PERCEPTIBLE = 0x100;
public static final int MODE_NO_LOCALIZED_COLLATORS = 0x0010;
public static final int RECEIVER_VISIBLE_TO_INSTANT_APPS = 0x1;
```
- note: ContextImpl has no entry for FINGERPRINT_SERVICE or PRINT_SERVICE, so getSystemService still returns null for those, as it already does for apps that inline the same string. RECEIVER_VISIBLE_TO_INSTANT_APPS only matters for a registerReceiver overload that takes flags. I did not verify that overload exists in our tree.

### android.content.Intent -> frameworks/base/core/java/android/content/Intent.java   [M] ADD-REAL (constants)
- constants: 13 are M (actions with real app use, and extras and flags apps read). The other 52 are L.
- M group:
```java
public static final String ACTION_APPLICATION_PREFERENCES = "android.intent.action.APPLICATION_PREFERENCES";
public static final String ACTION_LOCKED_BOOT_COMPLETED = "android.intent.action.LOCKED_BOOT_COMPLETED";
public static final String ACTION_PROCESS_TEXT = "android.intent.action.PROCESS_TEXT";
public static final String ACTION_SHOW_APP_INFO = "android.intent.action.SHOW_APP_INFO";
public static final String ACTION_USER_UNLOCKED = "android.intent.action.USER_UNLOCKED";
public static final String CATEGORY_TYPED_OPENABLE = "android.intent.category.TYPED_OPENABLE";
public static final String EXTRA_CHOSEN_COMPONENT = "android.intent.extra.CHOSEN_COMPONENT";
public static final String EXTRA_PACKAGE_NAME = "android.intent.extra.PACKAGE_NAME";
public static final String EXTRA_PROCESS_TEXT = "android.intent.extra.PROCESS_TEXT";
public static final String EXTRA_PROCESS_TEXT_READONLY = "android.intent.extra.PROCESS_TEXT_READONLY";
public static final String EXTRA_REFERRER_NAME = "android.intent.extra.REFERRER_NAME";
public static final String EXTRA_SHORTCUT_ID = "android.intent.extra.shortcut.ID";
public static final int FLAG_ACTIVITY_LAUNCH_ADJACENT = 0x00001000;
```
- L group:
```java
public static final String ACTION_APPLICATION_RESTRICTIONS_CHANGED = "android.intent.action.APPLICATION_RESTRICTIONS_CHANGED";
public static final String ACTION_DEFINE = "android.intent.action.DEFINE";
public static final String ACTION_GET_RESTRICTION_ENTRIES = "android.intent.action.GET_RESTRICTION_ENTRIES";
public static final String ACTION_INSTALL_FAILURE = "android.intent.action.INSTALL_FAILURE";
public static final String ACTION_MY_PACKAGE_SUSPENDED = "android.intent.action.MY_PACKAGE_SUSPENDED";
public static final String ACTION_MY_PACKAGE_UNSUSPENDED = "android.intent.action.MY_PACKAGE_UNSUSPENDED";
public static final String ACTION_PACKAGES_SUSPENDED = "android.intent.action.PACKAGES_SUSPENDED";
public static final String ACTION_PACKAGES_UNSUSPENDED = "android.intent.action.PACKAGES_UNSUSPENDED";
public static final String ACTION_QUICK_VIEW = "android.intent.action.QUICK_VIEW";
public static final String ACTION_TRANSLATE = "android.intent.action.TRANSLATE";
public static final String ACTION_VIEW_LOCUS = "android.intent.action.VIEW_LOCUS";
public static final String ACTION_VIEW_PERMISSION_USAGE = "android.intent.action.VIEW_PERMISSION_USAGE";
public static final String CATEGORY_APP_FILES = "android.intent.category.APP_FILES";
public static final String CATEGORY_LEANBACK_LAUNCHER = "android.intent.category.LEANBACK_LAUNCHER";
public static final String CATEGORY_SECONDARY_HOME = "android.intent.category.SECONDARY_HOME";
public static final String CATEGORY_VOICE = "android.intent.category.VOICE";
public static final String CATEGORY_VR_HOME = "android.intent.category.VR_HOME";
public static final String EXTRA_ALTERNATE_INTENTS = "android.intent.extra.ALTERNATE_INTENTS";
public static final String EXTRA_ASSIST_CONTEXT = "android.intent.extra.ASSIST_CONTEXT";
public static final String EXTRA_ASSIST_INPUT_DEVICE_ID = "android.intent.extra.ASSIST_INPUT_DEVICE_ID";
public static final String EXTRA_ASSIST_INPUT_HINT_KEYBOARD = "android.intent.extra.ASSIST_INPUT_HINT_KEYBOARD";
public static final String EXTRA_ASSIST_PACKAGE = "android.intent.extra.ASSIST_PACKAGE";
public static final String EXTRA_ASSIST_UID = "android.intent.extra.ASSIST_UID";
public static final String EXTRA_AUTO_LAUNCH_SINGLE_CHOICE = "android.intent.extra.AUTO_LAUNCH_SINGLE_CHOICE";
public static final String EXTRA_CHOOSER_REFINEMENT_INTENT_SENDER = "android.intent.extra.CHOOSER_REFINEMENT_INTENT_SENDER";
public static final String EXTRA_CHOOSER_TARGETS = "android.intent.extra.CHOOSER_TARGETS";
public static final String EXTRA_CHOSEN_COMPONENT_INTENT_SENDER = "android.intent.extra.CHOSEN_COMPONENT_INTENT_SENDER";
public static final String EXTRA_COMPONENT_NAME = "android.intent.extra.COMPONENT_NAME";
public static final String EXTRA_CONTENT_ANNOTATIONS = "android.intent.extra.CONTENT_ANNOTATIONS";
public static final String EXTRA_CONTENT_QUERY = "android.intent.extra.CONTENT_QUERY";
public static final String EXTRA_DURATION_MILLIS = "android.intent.extra.DURATION_MILLIS";
public static final String EXTRA_EXCLUDE_COMPONENTS = "android.intent.extra.EXCLUDE_COMPONENTS";
public static final String EXTRA_FROM_STORAGE = "android.intent.extra.FROM_STORAGE";
public static final String EXTRA_INDEX = "android.intent.extra.INDEX";
public static final String EXTRA_LOCUS_ID = "android.intent.extra.LOCUS_ID";
public static final String EXTRA_QUICK_VIEW_FEATURES = "android.intent.extra.QUICK_VIEW_FEATURES";
public static final String EXTRA_REPLACEMENT_EXTRAS = "android.intent.extra.REPLACEMENT_EXTRAS";
public static final String EXTRA_RESTRICTIONS_BUNDLE = "android.intent.extra.restrictions_bundle";
public static final String EXTRA_RESTRICTIONS_INTENT = "android.intent.extra.restrictions_intent";
public static final String EXTRA_RESTRICTIONS_LIST = "android.intent.extra.restrictions_list";
public static final String EXTRA_RESULT_RECEIVER = "android.intent.extra.RESULT_RECEIVER";
public static final String EXTRA_SPLIT_NAME = "android.intent.extra.SPLIT_NAME";
public static final String EXTRA_SUSPENDED_PACKAGE_EXTRAS = "android.intent.extra.SUSPENDED_PACKAGE_EXTRAS";
public static final int FILL_IN_IDENTIFIER = 1<<8;
public static final int FLAG_ACTIVITY_MATCH_EXTERNAL = 0x00000800;
public static final int FLAG_ACTIVITY_NEW_DOCUMENT = FLAG_ACTIVITY_CLEAR_WHEN_TASK_RESET;
public static final int FLAG_ACTIVITY_RETAIN_IN_RECENTS = 0x00002000;
public static final int FLAG_DIRECT_BOOT_AUTO = 0x00000100;
public static final int FLAG_RECEIVER_NO_ABORT = 0x08000000;
public static final int FLAG_RECEIVER_VISIBLE_TO_INSTANT_APPS = 0x00200000;
public static final int URI_ALLOW_UNSAFE = 1<<2;
public static final int URI_ANDROID_APP_SCHEME = 1<<1;
```
- note: FLAG_ACTIVITY_NEW_DOCUMENT is an alias of FLAG_ACTIVITY_CLEAR_WHEN_TASK_RESET (Intent.java:3252), the same as in A10. FLAG_RECEIVER_NO_ABORT is covered in Notes 4. parseUri checks only URI_INTENT_SCHEME (Intent.java:3654), so the URI_ flags are no-ops here.

### android.content.IntentFilter -> frameworks/base/core/java/android/content/IntentFilter.java   [L] ADD-REAL (constants)
- constants (L):
```java
public static final int MATCH_CATEGORY_SCHEME_SPECIFIC_PART = 0x0580000;
```

### android.content.pm.ActivityInfo -> frameworks/base/core/java/android/content/pm/ActivityInfo.java   [M] ADD-REAL (constants)
- constants: the four SCREEN_ORIENTATION_* are M (see Notes 5). The rest are L.
```java
public static final int COLOR_MODE_DEFAULT = 0;
public static final int COLOR_MODE_WIDE_COLOR_GAMUT = 1;
public static final int COLOR_MODE_HDR = 2;
public static final int CONFIG_COLOR_MODE = 16384;
public static final int DOCUMENT_LAUNCH_NONE = 0;
public static final int DOCUMENT_LAUNCH_INTO_EXISTING = 1;
public static final int DOCUMENT_LAUNCH_ALWAYS = 2;
public static final int DOCUMENT_LAUNCH_NEVER = 3;
public static final int FLAG_RELINQUISH_TASK_IDENTITY = 4096;
public static final int FLAG_AUTO_REMOVE_FROM_RECENTS = 8192;
public static final int FLAG_RESUME_WHILE_PAUSING = 16384;
public static final int FLAG_ENABLE_VR_MODE = 32768;
public static final int PERSIST_ROOT_ONLY = 0;
public static final int PERSIST_NEVER = 1;
public static final int PERSIST_ACROSS_REBOOTS = 2;
public static final int SCREEN_ORIENTATION_USER_LANDSCAPE = 11;
public static final int SCREEN_ORIENTATION_USER_PORTRAIT = 12;
public static final int SCREEN_ORIENTATION_FULL_USER = 13;
public static final int SCREEN_ORIENTATION_LOCKED = 14;
```
- note: the new FLAG_* and CONFIG_COLOR_MODE values do not collide with ours (ours uses 0x0001-0x0800, 0x20000000, 0x40000000 for FLAG_*, and 0x0001-0x2000, 0x40000000 for CONFIG_*). I did not verify that PackageParser maps the manifest attributes that set these bits.

### android.content.pm.ApplicationInfo -> frameworks/base/core/java/android/content/pm/ApplicationInfo.java   [M] ADD-REAL (constants)
- constants: FLAG_USES_CLEARTEXT_TRAFFIC is M. The rest are L. Free bits in our file: 25, 26, 27, 30, 31.
```java
public static final int CATEGORY_GAME = 0;
public static final int CATEGORY_AUDIO = 1;
public static final int CATEGORY_VIDEO = 2;
public static final int CATEGORY_IMAGE = 3;
public static final int CATEGORY_SOCIAL = 4;
public static final int CATEGORY_NEWS = 5;
public static final int CATEGORY_MAPS = 6;
public static final int CATEGORY_PRODUCTIVITY = 7;
public static final int CATEGORY_UNDEFINED = -1;
public static final int FLAG_FULL_BACKUP_ONLY = 67108864;
public static final int FLAG_IS_GAME = 33554432;
public static final int FLAG_USES_CLEARTEXT_TRAFFIC = 134217728;
public static final int FLAG_SUSPENDED = 1073741824;
public static final int FLAG_MULTIARCH = -2147483648;
```
- HOLD (bit collision, Notes 4): do not paste until FORWARD_LOCK and CANT_SAVE_STATE are settled.
```java
public static final int FLAG_EXTRACT_NATIVE_LIBS = 268435456;
public static final int FLAG_HARDWARE_ACCELERATED = 536870912;
```
- note: FLAG_USES_CLEARTEXT_TRAFFIC has no producer. Nothing in PackageParser or the PM service sets it, so apps that test it will see false.

### android.content.pm.PackageInstaller -> frameworks/base/core/java/android/content/pm/PackageInstaller.java   [M] ADD-REAL / ADD-STUB (nested SessionInfo and SessionParams)

#### PackageInstaller.SessionInfo (PackageInstaller.java:360)   [M]
- methods:
  - `public boolean isCommitted()` | M | ADD-REAL: whether the session is committed. Ours keeps the `sealed` field, set from SessionState.committed in info() (PackageInstaller.java:144). | sketch: `public boolean isCommitted() { return sealed; }`
  - `public boolean isStagedSessionApplied()` | L | ADD-STUB: no staged (APEX) sessions on this platform. getStagedSessions() returns an empty list (PackageInstaller.java:113). | sketch: `public boolean isStagedSessionApplied() { return false; }`
  - `public boolean isStagedSessionFailed()` | L | ADD-STUB | sketch: `public boolean isStagedSessionFailed() { return false; }`
  - `public boolean isStagedSessionReady()` | L | ADD-STUB | sketch: `public boolean isStagedSessionReady() { return false; }`
- constants (L):
```java
public static final int STAGED_SESSION_NO_ERROR = 0;
public static final int STAGED_SESSION_VERIFICATION_FAILED = 1;
public static final int STAGED_SESSION_ACTIVATION_FAILED = 2;
public static final int STAGED_SESSION_UNKNOWN = 3;
```
- note: ours already has isStaged() returning false (PackageInstaller.java:392), so the three stubs give the same answer.

#### PackageInstaller.SessionParams (PackageInstaller.java:308)   [L]
- constants (L):
```java
public static final java.util.Set<String> RESTRICTED_PERMISSIONS_ALL = java.util.Collections.unmodifiableSet(new java.util.HashSet<String>());
```
- note: this is the only non-constant field in the batch, so it is the one that can raise NoSuchFieldError. A10 declares it `@NonNull public static final Set<String>` and compares it by identity (`permissions == RESTRICTED_PERMISSIONS_ALL`). Our setWhitelistedRestrictedPermissions(Set) is an empty stub (PackageInstaller.java:333), so any instance works. The static initializer is negligible.

### android.content.ServiceConnection   [SKIP]
Listed under SKIP below.

## SKIP (one line per class: reason)

- android.bluetooth.BluetoothDevice: 1 annotation artifact (`m:@RequiresPermission`). Nothing to add.
- android.bluetooth.BluetoothManager: annotation artifact only (`m:@RequiresPermission`). Nothing to add. Our overlay copy is aosp-art/jbr-compat-src/android/bluetooth/BluetoothManager.java.
- android.bluetooth.BluetoothProfile: annotation artifact only (`m:@RequiresPermission`).
- android.bluetooth.le.BluetoothLeScanner: annotation artifact only (`m:@RequiresPermission`).
- android.content.Context: 3 annotation artifacts (`@CheckResult`, `@RequiresPermission`, `@android.view.ViewDebug.ExportedProperty`). Plus 13 service-name constants for system, telephony, hardware or TV services that do not exist on this device: CARRIER_CONFIG_SERVICE, COMPANION_DEVICE_SERVICE, CONSUMER_IR_SERVICE, CROSS_PROFILE_APPS_SERVICE (work profile), EUICC_SERVICE, HARDWARE_PROPERTIES_SERVICE, IPSEC_SERVICE (kernel/native), MEDIA_PROJECTION_SERVICE (screen capture, system), SYSTEM_HEALTH_SERVICE, TELEPHONY_SUBSCRIPTION_SERVICE, TV_INPUT_SERVICE, WIFI_AWARE_SERVICE, WIFI_RTT_RANGING_SERVICE. Apps inline these strings anyway, so skipping changes nothing at runtime.
- android.content.Intent: 6 telephony and work-profile actions (ACTION_CARRIER_SETUP; ACTION_MANAGED_PROFILE_ADDED, _AVAILABLE, _REMOVED, _UNAVAILABLE, _UNLOCKED). Work-profile broadcasts are never sent on this device. Also 3 system or multi-user extras: EXTRA_QUIET_MODE (work profile), EXTRA_USER (multi-user), EXTRA_SHUTDOWN_USERSPACE_ONLY (system shutdown).
- android.content.ServiceConnection: onBindingDied and onNullBinding (ADD-STUB candidates, rejected). This is an interface, and the javac 7 dialect cannot carry a default body. Abstract methods would break about 12 in-tree implementers (LoadedApk, SyncManager, SpeechRecognizer, TextToSpeech, AccountManagerService, AsyncChannel, the Bluetooth profile proxies). Nothing in our core or services calls these methods (grep: no hits outside ServiceConnection). Apps only override them, so there is no runtime gain.
- android.content.pm.PackageInstaller: annotation artifact only (`m:@RequiresPermission`).
