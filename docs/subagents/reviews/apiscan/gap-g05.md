# apiscan gap-g05
summary: 32 items; ADD-REAL 13 (H 2 / M 5 / L 6); ADD-STUB 1 (L 1); SKIP 18

Input: 32 class entries, 191 names = 164 `f:` fields + 27 `m:` entries. Every field was checked against A10 `api/current.txt` and the A10 source literal (164/164 match; 19 are shift/expression values evaluated by hand, all match). Our tree was checked per class.

Premise correction: javac inlines compile-time constants (`static final` primitive or String with a constant initializer, JLS 13.1). An app built against A10 never reads these fields at runtime, so a missing constant does not raise NoSuchFieldError. The constants matter for code compiled against this SDK, for reflection, and as the pair of existing methods. The runtime crashes in this batch are the missing methods (NoSuchMethodError): `DrmManagerClient.close()`, `AdaptiveIconDrawable.setOpacity(int)`, `Icon.setTintBlendMode(BlendMode)`.

Other findings: `m:@RequiresPermission`, `m:@IntRange`, `m:@Size`, `m:@FloatRange` (23 entries) are annotation text that the scanner read as method names. They are not API. Already present, no action: `Resources.getFont(int)` (our Resources.java:1481, jbr compat API 26).

## ADD-REAL / ADD-STUB

### android.content.pm.PackageManager -> frameworks/base/core/java/android/content/pm/PackageManager.java   [H]
- constants (93, values from A10 api/current.txt, source-verified; `FEATURE_NFC_BEAM` keeps A10's typo `android.sofware.nfc.beam` on purpose, that is the string apps check):
```java
public static final int CERT_INPUT_RAW_X509 = 0;
public static final int CERT_INPUT_SHA256 = 1;
public static final int COMPONENT_ENABLED_STATE_DISABLED_UNTIL_USED = 4;
public static final String FEATURE_ACTIVITIES_ON_SECONDARY_DISPLAYS = "android.software.activities_on_secondary_displays";
public static final String FEATURE_APP_WIDGETS = "android.software.app_widgets";
public static final String FEATURE_AUDIO_OUTPUT = "android.hardware.audio.output";
public static final String FEATURE_AUDIO_PRO = "android.hardware.audio.pro";
public static final String FEATURE_AUTOFILL = "android.software.autofill";
public static final String FEATURE_AUTOMOTIVE = "android.hardware.type.automotive";
public static final String FEATURE_BACKUP = "android.software.backup";
public static final String FEATURE_BLUETOOTH_LE = "android.hardware.bluetooth_le";
public static final String FEATURE_CAMERA_AR = "android.hardware.camera.ar";
public static final String FEATURE_CAMERA_CAPABILITY_MANUAL_POST_PROCESSING = "android.hardware.camera.capability.manual_post_processing";
public static final String FEATURE_CAMERA_CAPABILITY_MANUAL_SENSOR = "android.hardware.camera.capability.manual_sensor";
public static final String FEATURE_CAMERA_CAPABILITY_RAW = "android.hardware.camera.capability.raw";
public static final String FEATURE_CAMERA_EXTERNAL = "android.hardware.camera.external";
public static final String FEATURE_CAMERA_LEVEL_FULL = "android.hardware.camera.level.full";
public static final String FEATURE_CANT_SAVE_STATE = "android.software.cant_save_state";
public static final String FEATURE_COMPANION_DEVICE_SETUP = "android.software.companion_device_setup";
public static final String FEATURE_CONNECTION_SERVICE = "android.software.connectionservice";
public static final String FEATURE_CONSUMER_IR = "android.hardware.consumerir";
public static final String FEATURE_DEVICE_ADMIN = "android.software.device_admin";
public static final String FEATURE_EMBEDDED = "android.hardware.type.embedded";
public static final String FEATURE_ETHERNET = "android.hardware.ethernet";
public static final String FEATURE_FACE = "android.hardware.biometrics.face";
public static final String FEATURE_FINGERPRINT = "android.hardware.fingerprint";
public static final String FEATURE_FREEFORM_WINDOW_MANAGEMENT = "android.software.freeform_window_management";
public static final String FEATURE_GAMEPAD = "android.hardware.gamepad";
public static final String FEATURE_HIFI_SENSORS = "android.hardware.sensor.hifi_sensors";
public static final String FEATURE_HOME_SCREEN = "android.software.home_screen";
public static final String FEATURE_INPUT_METHODS = "android.software.input_methods";
public static final String FEATURE_IPSEC_TUNNELS = "android.software.ipsec_tunnels";
public static final String FEATURE_IRIS = "android.hardware.biometrics.iris";
public static final String FEATURE_LEANBACK = "android.software.leanback";
public static final String FEATURE_LEANBACK_ONLY = "android.software.leanback_only";
public static final String FEATURE_LIVE_TV = "android.software.live_tv";
public static final String FEATURE_MANAGED_USERS = "android.software.managed_users";
public static final String FEATURE_MIDI = "android.software.midi";
public static final String FEATURE_NFC_BEAM = "android.sofware.nfc.beam";
public static final String FEATURE_NFC_HOST_CARD_EMULATION = "android.hardware.nfc.hce";
public static final String FEATURE_NFC_HOST_CARD_EMULATION_NFCF = "android.hardware.nfc.hcef";
public static final String FEATURE_NFC_OFF_HOST_CARD_EMULATION_ESE = "android.hardware.nfc.ese";
public static final String FEATURE_NFC_OFF_HOST_CARD_EMULATION_UICC = "android.hardware.nfc.uicc";
public static final String FEATURE_OPENGLES_EXTENSION_PACK = "android.hardware.opengles.aep";
public static final String FEATURE_PC = "android.hardware.type.pc";
public static final String FEATURE_PICTURE_IN_PICTURE = "android.software.picture_in_picture";
public static final String FEATURE_PRINTING = "android.software.print";
public static final String FEATURE_RAM_LOW = "android.hardware.ram.low";
public static final String FEATURE_RAM_NORMAL = "android.hardware.ram.normal";
public static final String FEATURE_SECURELY_REMOVES_USERS = "android.software.securely_removes_users";
public static final String FEATURE_SECURE_LOCK_SCREEN = "android.software.secure_lock_screen";
public static final String FEATURE_SENSOR_AMBIENT_TEMPERATURE = "android.hardware.sensor.ambient_temperature";
public static final String FEATURE_SENSOR_HEART_RATE = "android.hardware.sensor.heartrate";
public static final String FEATURE_SENSOR_HEART_RATE_ECG = "android.hardware.sensor.heartrate.ecg";
public static final String FEATURE_SENSOR_RELATIVE_HUMIDITY = "android.hardware.sensor.relative_humidity";
public static final String FEATURE_SENSOR_STEP_COUNTER = "android.hardware.sensor.stepcounter";
public static final String FEATURE_SENSOR_STEP_DETECTOR = "android.hardware.sensor.stepdetector";
public static final String FEATURE_STRONGBOX_KEYSTORE = "android.hardware.strongbox_keystore";
public static final String FEATURE_TELEPHONY_EUICC = "android.hardware.telephony.euicc";
public static final String FEATURE_TELEPHONY_IMS = "android.hardware.telephony.ims";
public static final String FEATURE_TELEPHONY_MBMS = "android.hardware.telephony.mbms";
public static final String FEATURE_VERIFIED_BOOT = "android.software.verified_boot";
public static final String FEATURE_VR_HEADTRACKING = "android.hardware.vr.headtracking";
@Deprecated public static final String FEATURE_VR_MODE = "android.software.vr.mode";
public static final String FEATURE_VR_MODE_HIGH_PERFORMANCE = "android.hardware.vr.high_performance";
public static final String FEATURE_VULKAN_HARDWARE_COMPUTE = "android.hardware.vulkan.compute";
public static final String FEATURE_VULKAN_HARDWARE_LEVEL = "android.hardware.vulkan.level";
public static final String FEATURE_VULKAN_HARDWARE_VERSION = "android.hardware.vulkan.version";
public static final String FEATURE_WATCH = "android.hardware.type.watch";
public static final String FEATURE_WEBVIEW = "android.software.webview";
public static final String FEATURE_WIFI_AWARE = "android.hardware.wifi.aware";
public static final String FEATURE_WIFI_PASSPOINT = "android.hardware.wifi.passpoint";
public static final String FEATURE_WIFI_RTT = "android.hardware.wifi.rtt";
public static final int FLAG_PERMISSION_WHITELIST_INSTALLER = 2;
public static final int FLAG_PERMISSION_WHITELIST_SYSTEM = 1;
public static final int FLAG_PERMISSION_WHITELIST_UPGRADE = 4;
@Deprecated public static final int GET_DISABLED_UNTIL_USED_COMPONENTS = 32768;
public static final int GET_SIGNING_CERTIFICATES = 134217728;
public static final int INSTALL_REASON_DEVICE_RESTORE = 2;
public static final int INSTALL_REASON_DEVICE_SETUP = 3;
public static final int INSTALL_REASON_POLICY = 1;
public static final int INSTALL_REASON_UNKNOWN = 0;
public static final int INSTALL_REASON_USER = 4;
public static final int MATCH_ALL = 131072;
public static final int MATCH_APEX = 1073741824;
public static final int MATCH_DIRECT_BOOT_AUTO = 268435456;
public static final int MATCH_DIRECT_BOOT_AWARE = 524288;
public static final int MATCH_DIRECT_BOOT_UNAWARE = 262144;
public static final int MATCH_DISABLED_COMPONENTS = 512;
public static final int MATCH_DISABLED_UNTIL_USED_COMPONENTS = 32768;
public static final int MATCH_SYSTEM_ONLY = 1048576;
public static final int MATCH_UNINSTALLED_PACKAGES = 8192;
public static final int VERSION_CODE_HIGHEST = -1;
```
- methods: none (`m:@RequiresPermission` is scanner noise).
- Collisions: `MATCH_DISABLED_COMPONENTS` (512) and `MATCH_UNINSTALLED_PACKAGES` (8192) are the same bits as our `GET_DISABLED_COMPONENTS` / `GET_UNINSTALLED_PACKAGES`, so they alias the existing flags. Hex forms of the other new values (0x8000, 0x20000, 0x40000, 0x80000, 0x100000, 0x10000000, 0x40000000, 0x08000000) were searched in our PackageManager.java and services/java/com/android/server/pm: no hits. Decimal literals were not searched.
- Risk: `GET_SIGNING_CERTIFICATES` is safe to add, but nothing in our tree writes `PackageInfo.signingInfo` (PackageInfo.java:380 is declared, no writer in core/ or services/). Callers that pass the flag get null. Separate gap, not in this batch.

### android.content.pm.PermissionInfo -> frameworks/base/core/java/android/content/pm/PermissionInfo.java   [H]
- constants (13):
```java
public static final int FLAG_HARD_RESTRICTED = 4;
public static final int FLAG_IMMUTABLY_RESTRICTED = 16;
public static final int FLAG_INSTALLED = 1073741824;
public static final int FLAG_SOFT_RESTRICTED = 8;
public static final int PROTECTION_FLAG_APPOP = 64;
public static final int PROTECTION_FLAG_INSTALLER = 256;
public static final int PROTECTION_FLAG_INSTANT = 4096;
public static final int PROTECTION_FLAG_PRE23 = 128;
public static final int PROTECTION_FLAG_PREINSTALLED = 1024;
public static final int PROTECTION_FLAG_PRIVILEGED = 16;
public static final int PROTECTION_FLAG_RUNTIME_ONLY = 8192;
public static final int PROTECTION_FLAG_SETUP = 2048;
public static final int PROTECTION_FLAG_VERIFIER = 512;
```
- methods: none.
- Decision needed (not changed here): our `PROTECTION_MASK_FLAGS` is `0xf0` (PermissionInfo.java:79). A10 has 65520 (`0xfff0`, deprecated). `PackageParser.java:1603` tests `protectionLevel` against it, so that check ignores flag bits 0x100 and up (INSTALLER, PREINSTALLED, SETUP, INSTANT, RUNTIME_ONLY, VERIFIER). Widen the mask in the same change, or accept the gap.

### android.content.pm.ServiceInfo -> frameworks/base/core/java/android/content/pm/ServiceInfo.java   [M]
- constants (10):
```java
public static final int FLAG_EXTERNAL_SERVICE = 4;
public static final int FLAG_USE_APP_ZYGOTE = 8;
public static final int FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE = 16;
public static final int FOREGROUND_SERVICE_TYPE_DATA_SYNC = 1;
public static final int FOREGROUND_SERVICE_TYPE_LOCATION = 8;
public static final int FOREGROUND_SERVICE_TYPE_MANIFEST = -1;
public static final int FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK = 2;
public static final int FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION = 32;
public static final int FOREGROUND_SERVICE_TYPE_NONE = 0;
public static final int FOREGROUND_SERVICE_TYPE_PHONE_CALL = 4;
```
- methods: none.
- Inert until `Service.startForeground(int, Notification, int)` exists. Our Service.java has only the 2-arg overload (line 641). Not in this batch. No collision with our FLAG_STOP_WITH_TASK (1), FLAG_ISOLATED_PROCESS (2), FLAG_SINGLE_USER (0x40000000).

### android.content.res.Configuration -> frameworks/base/core/java/android/content/res/Configuration.java   [M]
- constants (17):
```java
public static final int COLOR_MODE_HDR_MASK = 12;
public static final int COLOR_MODE_HDR_NO = 4;
public static final int COLOR_MODE_HDR_SHIFT = 2;
public static final int COLOR_MODE_HDR_UNDEFINED = 0;
public static final int COLOR_MODE_HDR_YES = 8;
public static final int COLOR_MODE_UNDEFINED = 0;
public static final int COLOR_MODE_WIDE_COLOR_GAMUT_MASK = 3;
public static final int COLOR_MODE_WIDE_COLOR_GAMUT_NO = 1;
public static final int COLOR_MODE_WIDE_COLOR_GAMUT_UNDEFINED = 0;
public static final int COLOR_MODE_WIDE_COLOR_GAMUT_YES = 2;
public static final int MNC_ZERO = 65535;
public static final int SCREENLAYOUT_ROUND_MASK = 768;
public static final int SCREENLAYOUT_ROUND_NO = 256;
public static final int SCREENLAYOUT_ROUND_UNDEFINED = 0;
public static final int SCREENLAYOUT_ROUND_YES = 512;
public static final int UI_MODE_TYPE_VR_HEADSET = 7;
public static final int UI_MODE_TYPE_WATCH = 6;
```
- methods: none.
- Pairs with our existing `colorMode` (Configuration.java:1334) and `screenLayout`. Values 6 and 7 are free in our file (UI_MODE_TYPE_* stops at APPLIANCE = 5). Bits 0x300 are free for the ROUND constants.

### android.content.res.Resources -> frameworks/base/core/java/android/content/res/Resources.java   [M]
- constants (1):
```java
public static final int ID_NULL = 0;
```
- methods: `getFont(int)` is already present (Resources.java:1481, jbr compat API 26). No action.

### android.drm.DrmManagerClient -> frameworks/base/drm/java/android/drm/DrmManagerClient.java   [L]
- methods: `public void close();` (A10 DrmManagerClient.java:287, `@Override` from AutoCloseable) | L | Apps that call `close()` or use try-with-resources get NoSuchMethodError today. A10 `release()` is deprecated and calls `close()`; ours has the teardown in `release()` (line 268). | sketch (change line 45 to `public class DrmManagerClient implements AutoCloseable {`; AutoCloseable exists in our libcore at `libcore/luni/src/main.4.2.2/java/java/lang/AutoCloseable.java`):
```java
@Override public void close() { if (!mReleased) release(); }
```
`mReleased` is the existing guard field (line 113), so a second close does not log the release warning.

### android.graphics.ImageFormat -> frameworks/base/graphics/java/android/graphics/ImageFormat.java   [M]
- constants (12). No value collides with our existing constants (0, 4, 0x10, 0x11, 0x12, 0x14, 0x16, 0x20, 0x23, 0x25, 0x100, 0x200, 0x32315659):
```java
public static final int DEPTH16 = 1144402265;
public static final int DEPTH_JPEG = 1768253795;
public static final int DEPTH_POINT_CLOUD = 257;
public static final int FLEX_RGBA_8888 = 42;
public static final int FLEX_RGB_888 = 41;
public static final int HEIC = 1212500294;
public static final int PRIVATE = 34;
public static final int RAW12 = 38;
public static final int RAW_PRIVATE = 36;
public static final int Y8 = 538982489;
public static final int YUV_422_888 = 39;
public static final int YUV_444_888 = 40;
```
- methods: none.
- Inert for camera2 and ImageReader users: `ImageReader` and `Image` are not in our tree (no media/java/android/media/ImageReader.java).

### android.graphics.Paint -> frameworks/base/graphics/java/android/graphics/Paint.java   [M]
- constants (11):
```java
public static final int EMBEDDED_BITMAP_TEXT_FLAG = 1024;
public static final int END_HYPHEN_EDIT_INSERT_ARMENIAN_HYPHEN = 3;
public static final int END_HYPHEN_EDIT_INSERT_HYPHEN = 2;
public static final int END_HYPHEN_EDIT_INSERT_MAQAF = 4;
public static final int END_HYPHEN_EDIT_INSERT_UCAS_HYPHEN = 5;
public static final int END_HYPHEN_EDIT_INSERT_ZWJ_AND_HYPHEN = 6;
public static final int END_HYPHEN_EDIT_NO_EDIT = 0;
public static final int END_HYPHEN_EDIT_REPLACE_WITH_HYPHEN = 1;
public static final int START_HYPHEN_EDIT_INSERT_HYPHEN = 1;
public static final int START_HYPHEN_EDIT_INSERT_ZWJ = 2;
public static final int START_HYPHEN_EDIT_NO_EDIT = 0;
```
- methods: none.
- `EMBEDDED_BITMAP_TEXT_FLAG` = 0x400 equals Skia's `kEmbeddedBitmapText_Flag` (external/skia/include/core/SkPaint.h:106), so `setFlags` with it does real work. Our Paint has no 0x400 flag.
- Hyphen constants pair with our existing `setStartHyphenEdit(int)` / `setEndHyphenEdit(int)` (Paint.java:2599 / 2574), which only store the value. Hyphen layout is not implemented.

### android.graphics.PixelFormat -> frameworks/base/graphics/java/android/graphics/PixelFormat.java   [L]
- constants (2):
```java
public static final int RGBA_1010102 = 43;
public static final int RGBA_F16 = 22;
```
- Inert unless the surface and gralloc path handles these formats (not checked). No collision with our values.

### android.graphics.drawable.AdaptiveIconDrawable -> frameworks/base/core/java/android/graphics/drawable/AdaptiveIconDrawable.java   [L] (ADD-STUB)
- methods: `public void setOpacity(int opacity);` | L | Apps that call it get NoSuchMethodError today. A10 writes `mLayerState.mOpacityOverride` (AdaptiveIconDrawable.java:716) and copies it (:975) but never reads it; `getOpacity()` is fixed to TRANSLUCENT (:720). So a no-op matches A10 behaviour exactly. | sketch:
```java
// shortcut: A10 stores this and never reads it (getOpacity() is fixed TRANSLUCENT), so a no-op is identical; revisit only if A10 starts reading it
public void setOpacity(int opacity) { }
```

### android.graphics.drawable.Icon -> frameworks/base/core/java/android/graphics/drawable/Icon.java   [L]
- methods: `@NonNull public Icon setTintBlendMode(@NonNull BlendMode mode);` (A10 Icon.java:711) | L | Apps that call it get NoSuchMethodError today. `BlendMode` exists in our tree as a compat stub enum (frameworks/base/core/java/android/graphics/BlendMode.java, 29 values). Our Icon has `setTintMode(PorterDuff.Mode)` (Icon.java:110). | sketch (add `import android.graphics.BlendMode;`):
```java
public Icon setTintBlendMode(BlendMode mode) {
    // shortcut: only BlendModes named like a PorterDuff.Mode (SRC_OVER, MULTIPLY, ...) apply, others keep the tint mode; upgrade with a real blend path
    try { return setTintMode(PorterDuff.Mode.valueOf(mode.name())); } catch (IllegalArgumentException e) { return this; }
}
```
The name mapping is verified: our PorterDuff.Mode has CLEAR, SRC, DST, SRC_OVER, DST_OVER, SRC_IN, DST_IN, SRC_OUT, DST_OUT, SRC_ATOP, DST_ATOP, XOR, DARKEN, LIGHTEN, MULTIPLY, SCREEN, ADD, OVERLAY. BlendMode.PLUS and the non-Porter-Duff modes fall through to the no-op branch.

### android.graphics.drawable.LayerDrawable -> frameworks/base/graphics/java/android/graphics/drawable/LayerDrawable.java   [L]
- constants (3):
```java
public static final int INSET_UNDEFINED = -2147483648;
public static final int PADDING_MODE_NEST = 0;
public static final int PADDING_MODE_STACK = 1;
```
- methods: none.
- Pairs with our `setPaddingMode(int)` (LayerDrawable.java:937, no-op) and `getPaddingMode()` (line 852, returns 0 = NEST). The inset sentinel only matters with the A10 layer-inset setters, which our tree stubs (e.g. `setLayerInsetBottom`, line 887, is a no-op).

### android.graphics.drawable.RippleDrawable -> frameworks/base/graphics/java/android/graphics/drawable/RippleDrawable.java   [L]
- constants (1):
```java
public static final int RADIUS_AUTO = -1;
```
- methods: none. Pairs with our existing `setRadius(int)` (RippleDrawable.java:71). Whether that setter handles -1 was not checked.

### android.hardware.Camera -> frameworks/base/core/java/android/hardware/Camera.java   [L]
- constants (1; A10 Camera.java:2025 is `@Deprecated`):
```java
@Deprecated public static final int CAMERA_ERROR_EVICTED = 2;
```
- methods: none. Our Camera.java defines CAMERA_ERROR_UNKNOWN (1) and CAMERA_ERROR_SERVER_DIED (100) and never raises 2. The constant is inert unless the error path delivers it.

## SKIP (one line per class: reason)
- android.content.pm.SharedLibraryInfo: scanner noise only (`m:@IntRange`); class present (stub).
- android.database.sqlite.SQLiteDatabase.OpenParams: scanner noise only; nested class present in our SQLiteDatabase.java.
- android.graphics.Color: scanner noise only (`@IntRange`, `@Size`); class present.
- android.graphics.ColorSpace: scanner noise only; class present.
- android.graphics.ColorSpace.Connector: scanner noise only; nested class present.
- android.graphics.ColorSpace.Model: scanner noise only; nested enum present.
- android.graphics.ColorSpace.Rgb: scanner noise only; nested class present.
- android.graphics.Path: scanner noise only (`@Size`, `@FloatRange`); class present.
- android.graphics.RenderNode: scanner noise only (`@FloatRange`); class present.
- android.graphics.Typeface: scanner noise only; class present.
- android.graphics.Typeface.CustomFallbackBuilder: scanner noise only; nested class present.
- android.graphics.drawable.Drawable: scanner noise only (`@IntRange`); class present.
- android.graphics.fonts.Font: scanner noise only (`@IntRange`); class present.
- android.graphics.fonts.FontFamily: scanner noise only (`@IntRange`); class present.
- android.graphics.fonts.FontStyle: scanner noise only (`@IntRange`); class present.
- android.graphics.text.LineBreaker.ParagraphConstraints: scanner noise only (`@FloatRange`, `@IntRange`); nested class present.
- android.graphics.text.LineBreaker.Result: scanner noise only (`@IntRange`); nested class present.
- android.graphics.text.MeasuredText: scanner noise only (`@FloatRange`); class present.

## Notes (outside this batch, not changed)
- Not checked: whether our PackageManagerService honours any of the new MATCH_* bits beyond the two aliases; native support for RGBA_F16 and RGBA_1010102; whether the Paint hyphen values reach text layout; decimal-literal collisions in services/pm. `Service.startForeground(int, Notification, int)` is absent from our tree and not in any gap-g*.json input, so it needs its own gap item. `PermissionInfo.getProtectionFlags()` exists only as a stub that returns 0 (PermissionInfo.java:292), so the PROTECTION_FLAG_* constants read back as 0 through it until that stub is made real.
- Risk for the implementer: the PROTECTION_MASK_FLAGS decision above, and the `GET_SIGNING_CERTIFICATES` null-signingInfo behaviour.
- No source file was edited. This report is the only file written.
