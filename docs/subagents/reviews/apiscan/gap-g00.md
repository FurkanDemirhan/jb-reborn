# apiscan gap-g00

summary: 61 items (2 classes: android.Manifest.permission 55 fields, android.Manifest.permission_group 6 fields); ADD-REAL 0 (H0/M0/L0); ADD-STUB 1 (H1/M0/L0); SKIP 60

## Key finding (read first)

All 61 names are `public static final String` constants. aapt generates them from the `<permission>` and `<permission-group>` tags of `frameworks/base/core/res/AndroidManifest.xml` (`tools/aapt/Resource.cpp` 1349-1420, emitted at 2089). The Java class is generated, so the lever is the manifest, never hand-written Java.

javac inlines compile-time String constants into the app's dex at app build time. A missing field in our framework therefore cannot raise NoSuchFieldError for these names. The only effect is whether the name is declared in the framework manifest, which changes PackageManager behaviour. That is what each item below is judged on.

Mechanics checked in `aosp-art/frameworks/base/services/java/com/android/server/pm/PackageManagerService.java`:
- `checkPermission` (~2044) returns DENIED for any name the app has not been granted. None of the 61 names is declared in our `core/res/AndroidManifest.xml` today (grep: 0 hits).
- normal and dangerous permissions are granted to any requester at install (~4962). signature permissions go only to platform-signed packages (~4968). A third-party app never gets a signature or privileged name.
- `AppSecurityPermissions.isDisplayablePermission` (`frameworks/base/core/java/android/widget/AppSecurityPermissions.java` 559-563) always shows normal and dangerous permissions in the install dialog. Declaring one adds a line to every app that requests it.
- If a second package redeclares a name, the first owner wins and the second is ignored with a warning (~4538-4545). This is not an install failure.

## ADD-REAL / ADD-STUB

### android.Manifest.permission -> frameworks/base/core/res/AndroidManifest.xml (strings in frameworks/base/core/res/res/values/strings.xml)   [H]
- constants: none written by hand. aapt generates `public static final String FOREGROUND_SERVICE="android.permission.FOREGROUND_SERVICE";` (value verified in `ref/android-10/frameworks/base/api/current.txt`).
- manifest, in the main `<permission>` block:
```xml
    <!-- Allows the app to make use of foreground services. -->
    <permission android:name="android.permission.FOREGROUND_SERVICE"
        android:label="@string/permlab_foregroundService"
        android:description="@string/permdesc_foregroundService"
        android:protectionLevel="normal" />
```
- strings (absent in our tree; texts copied from A10 `res/values/strings.xml` 980-982):
```xml
    <string name="permlab_foregroundService">run foreground service</string>
    <string name="permdesc_foregroundService">Allows the app to make use of foreground services.</string>
```
- methods: none (fields only).
- must do: declaration only, nothing enforced. The A10 protectionLevel is `normal|instant`; drop `instant`, which is an A10-only flag. `startForeground()` exists on 4.2, and an app that gates on `checkSelfPermission(FOREGROUND_SERVICE)` then gets GRANTED instead of DENIED.
- cost, decide before merging: each app that requests it gets a new "run foreground service" line in the 4.2 install dialog (AppSecurityPermissions 559-563). CLAUDE.md rule 3 says new UI behaviour is opt-in, so this needs an explicit yes. If the answer is no, drop this item and it becomes SKIP.
- priority H follows the brief's category (notification and permission APIs used by media and messaging apps). I did not find a specific app that fails without it.

No other item is ADD. USE_FULL_SCREEN_INTENT was considered and skipped (see below).

## SKIP (grouped by reason, each name listed once)

- **signature / signature|privileged / appop / installer (32).** Third-party apps are never granted these (PackageManagerService ~4968). Declaring changes nothing for apps, and only `getPermissionInfo` would start to work: BIND_AUTOFILL_SERVICE, BIND_CALL_REDIRECTION_SERVICE, BIND_CARRIER_MESSAGING_CLIENT_SERVICE, BIND_CARRIER_MESSAGING_SERVICE (deprecated), BIND_CARRIER_SERVICES, BIND_CHOOSER_TARGET_SERVICE, BIND_CONDITION_PROVIDER_SERVICE, BIND_DREAM_SERVICE, BIND_INCALL_SERVICE, BIND_MIDI_DEVICE_SERVICE, BIND_NFC_SERVICE, BIND_NOTIFICATION_LISTENER_SERVICE, BIND_PRINT_SERVICE, BIND_QUICK_SETTINGS_TILE, BIND_SCREENING_SERVICE, BIND_TELECOM_CONNECTION_SERVICE, BIND_TV_INPUT, BIND_VISUAL_VOICEMAIL_SERVICE, BIND_VOICE_INTERACTION, BIND_VR_LISTENER_SERVICE, BLUETOOTH_PRIVILEGED, CAPTURE_AUDIO_OUTPUT, GET_ACCOUNTS_PRIVILEGED, INSTANT_APP_FOREGROUND_SERVICE, LOCATION_HARDWARE, MEDIA_CONTENT_CONTROL, READ_VOICEMAIL, WRITE_VOICEMAIL, SEND_RESPOND_VIA_MESSAGE, SMS_FINANCIAL_TRANSACTIONS, START_VIEW_PERMISSION_USAGE, REQUEST_INSTALL_PACKAGES.
- **dangerous, no working 4.2 consumer (7).** Declaring would make checkPermission GRANTED and add an install-dialog line for a feature that does not work here: ACCEPT_HANDOVER (Telecom absent), ACCESS_BACKGROUND_LOCATION (no A10 API gated by it; 4.2 location is not restricted anyway), ACCESS_MEDIA_LOCATION (guarded `MediaStore.setRequireOriginal` is a null stub in our tree), ACTIVITY_RECOGNITION (no framework API), ANSWER_PHONE_CALLS (Telecom absent), BODY_SENSORS (no body-sensor type), READ_PHONE_NUMBERS (A10 `getLine1Number` accepts READ_PHONE_STATE as well, so granting this adds no capability).
- **normal, no working 4.2 consumer (12).** Same reason, auto-granted at install: ACCESS_NOTIFICATION_POLICY (DND check is a stub returning false), CALL_COMPANION_APP, REQUEST_COMPANION_RUN_IN_BACKGROUND, REQUEST_COMPANION_USE_DATA_IN_BACKGROUND (CompanionDeviceManager is a compat stub), MANAGE_OWN_CALLS (Telecom), NFC_TRANSACTION_EVENT (secure-element events absent), REQUEST_DELETE_PACKAGES (guards the `PackageInstaller.uninstall` overload that takes this permission), REQUEST_IGNORE_BATTERY_OPTIMIZATIONS (guards the battery-optimization Settings intent, absent in our `Settings.java`), REQUEST_PASSWORD_COMPLEXITY (guarded `DevicePolicyManager.getPasswordComplexity` is a stub returning 0), TRANSMIT_IR (ConsumerIrManager is a compat stub, so no IR hardware path), USE_BIOMETRIC and USE_FINGERPRINT (fingerprint and biometric APIs need hardware the target device class lacks; USE_FINGERPRINT is @Deprecated in A10).
- **normal, but a raw name would show (1).** USE_FULL_SCREEN_INTENT: A10 gives no label, so the 4.2 install dialog would print the raw permission name. Nothing on 4.2 checks it.
- **Owned by our Launcher2 (2).** INSTALL_SHORTCUT, UNINSTALL_SHORTCUT. `packages/apps/Launcher2/AndroidManifest.xml` 31 and 37 already declare both (dangerous, group SYSTEM_TOOLS). A framework declaration would become the first owner, and Launcher2's level and group would be ignored (PackageManagerService ~4544). Values match A10 (`com.android.launcher.permission.*`).
- **android.Manifest.permission_group (6):** CONTACTS, SMS, CALL_LOG, PHONE, SENSORS, ACTIVITY_RECOGNITION. Groups only feed Settings and install-dialog UI. No permission in this set uses one (the ADD item has no group in A10), and their String constants are inlined. Values verified as `android.permission-group.<NAME>`.

Count check: 55 permissions = 1 ADD (FOREGROUND_SERVICE) + 54 SKIP (32 signature, 7 dangerous, 12 normal, 1 USE_FULL_SCREEN_INTENT, 2 Launcher2). Plus 6 group SKIPs. Total: ADD 1, SKIP 60, 61 names. Each name was checked to appear in exactly one bucket.

## Verification notes

- All 55 permission names and 6 group names were checked against `ref/android-10/frameworks/base/api/current.txt`. BIND_CARRIER_MESSAGING_SERVICE and USE_FINGERPRINT are marked `@Deprecated` there, so a plain grep for `field public static final` misses them. Their values match their names.
- A10 manifest protection levels were read from `ref/android-10/frameworks/base/core/res/AndroidManifest.xml`.
- Not verified: no build, no boot, no device run. I did not check how the FOREGROUND_SERVICE install line renders on device. I did not find a real app that breaks without the declaration.
- Nothing was edited except this report.
