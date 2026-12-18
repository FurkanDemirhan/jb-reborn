# apiscan gap-g06
summary: 16 items (122 names, of which 7 are `m:@...` annotation noise); ADD-REAL 9 (H 1 / M 2 / L 6); ADD-STUB 2 (M 2); SKIP 5

## ADD-REAL / ADD-STUB

Constant values are from A10 `api/current.txt` (`ref/android-10/frameworks/base/api/current.txt`), cross-checked against A10 source where noted. Paths are relative to `aosp-art/`. Insert positions are line numbers in our current file.

### android.hardware.Sensor -> frameworks/base/core/java/android/hardware/Sensor.java   [M]

- constants (insert after line 120, `TYPE_ALL`; TYPE_* values also checked in A10 Sensor.java):
```
public static final int REPORTING_MODE_CONTINUOUS = 0;
public static final int REPORTING_MODE_ON_CHANGE = 1;
public static final int REPORTING_MODE_ONE_SHOT = 2;
public static final int REPORTING_MODE_SPECIAL_TRIGGER = 3;
public static final String STRING_TYPE_ACCELEROMETER = "android.sensor.accelerometer";
public static final String STRING_TYPE_ACCELEROMETER_UNCALIBRATED = "android.sensor.accelerometer_uncalibrated";
public static final String STRING_TYPE_AMBIENT_TEMPERATURE = "android.sensor.ambient_temperature";
public static final String STRING_TYPE_GAME_ROTATION_VECTOR = "android.sensor.game_rotation_vector";
public static final String STRING_TYPE_GEOMAGNETIC_ROTATION_VECTOR = "android.sensor.geomagnetic_rotation_vector";
public static final String STRING_TYPE_GRAVITY = "android.sensor.gravity";
public static final String STRING_TYPE_GYROSCOPE = "android.sensor.gyroscope";
public static final String STRING_TYPE_GYROSCOPE_UNCALIBRATED = "android.sensor.gyroscope_uncalibrated";
public static final String STRING_TYPE_HEART_BEAT = "android.sensor.heart_beat";
public static final String STRING_TYPE_HEART_RATE = "android.sensor.heart_rate";
public static final String STRING_TYPE_LIGHT = "android.sensor.light";
public static final String STRING_TYPE_LINEAR_ACCELERATION = "android.sensor.linear_acceleration";
public static final String STRING_TYPE_LOW_LATENCY_OFFBODY_DETECT = "android.sensor.low_latency_offbody_detect";
public static final String STRING_TYPE_MAGNETIC_FIELD = "android.sensor.magnetic_field";
public static final String STRING_TYPE_MAGNETIC_FIELD_UNCALIBRATED = "android.sensor.magnetic_field_uncalibrated";
public static final String STRING_TYPE_MOTION_DETECT = "android.sensor.motion_detect";
@Deprecated public static final String STRING_TYPE_ORIENTATION = "android.sensor.orientation";
public static final String STRING_TYPE_POSE_6DOF = "android.sensor.pose_6dof";
public static final String STRING_TYPE_PRESSURE = "android.sensor.pressure";
public static final String STRING_TYPE_PROXIMITY = "android.sensor.proximity";
public static final String STRING_TYPE_RELATIVE_HUMIDITY = "android.sensor.relative_humidity";
public static final String STRING_TYPE_ROTATION_VECTOR = "android.sensor.rotation_vector";
public static final String STRING_TYPE_SIGNIFICANT_MOTION = "android.sensor.significant_motion";
public static final String STRING_TYPE_STATIONARY_DETECT = "android.sensor.stationary_detect";
public static final String STRING_TYPE_STEP_COUNTER = "android.sensor.step_counter";
public static final String STRING_TYPE_STEP_DETECTOR = "android.sensor.step_detector";
@Deprecated public static final String STRING_TYPE_TEMPERATURE = "android.sensor.temperature";
public static final int TYPE_MAGNETIC_FIELD_UNCALIBRATED = 14;
public static final int TYPE_GAME_ROTATION_VECTOR = 15;
public static final int TYPE_GYROSCOPE_UNCALIBRATED = 16;
public static final int TYPE_SIGNIFICANT_MOTION = 17;
public static final int TYPE_STEP_DETECTOR = 18;
public static final int TYPE_STEP_COUNTER = 19;
public static final int TYPE_GEOMAGNETIC_ROTATION_VECTOR = 20;
public static final int TYPE_HEART_RATE = 21;
public static final int TYPE_POSE_6DOF = 28;
public static final int TYPE_STATIONARY_DETECT = 29;
public static final int TYPE_MOTION_DETECT = 30;
public static final int TYPE_HEART_BEAT = 31;
public static final int TYPE_LOW_LATENCY_OFFBODY_DETECT = 34;
public static final int TYPE_ACCELEROMETER_UNCALIBRATED = 35;
public static final int TYPE_DEVICE_PRIVATE_BASE = 0x10000;
```
- methods: none in this input. Related stubs that will mismatch these constants (`getStringType()` returns null, `getReportingMode()` returns 0): see Notes, follow-ups.

### android.hardware.SensorManager -> frameworks/base/core/java/android/hardware/SensorManager.java   [L]

- constants (insert after line 338, `SENSOR_STATUS_ACCURACY_HIGH`):
```
public static final int SENSOR_STATUS_NO_CONTACT = -1;
```

### android.hardware.display.DisplayManager -> frameworks/base/core/java/android/hardware/display/DisplayManager.java   [L]

- constants (append after the `DISPLAY_CATEGORY_PRESENTATION` declaration, line 78; its value is on line 79):
```
public static final int VIRTUAL_DISPLAY_FLAG_PUBLIC = 1;
public static final int VIRTUAL_DISPLAY_FLAG_PRESENTATION = 2;
public static final int VIRTUAL_DISPLAY_FLAG_SECURE = 4;
public static final int VIRTUAL_DISPLAY_FLAG_OWN_CONTENT_ONLY = 8;
public static final int VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR = 16;
```
- note: `createVirtualDisplay(...)` at lines 343 and 348 is a null-returning stub, so the flags have no effect today.

### android.inputmethodservice.InputMethodService -> frameworks/base/core/java/android/inputmethodservice/InputMethodService.java   [L]

- constants (insert after line 237, `BACK_DISPOSITION_WILL_DISMISS`; A10 source line 324 confirms 3):
```
public static final int BACK_DISPOSITION_ADJUST_NOTHING = 3;
```

### android.location.LocationManager -> frameworks/base/location/java/android/location/LocationManager.java   [M]   (ADD-STUB: constants real, GNSS methods stubbed)

- constants (insert after line 178, `EXTRA_GPS_ENABLED`):
```
public static final String EXTRA_PROVIDER_NAME = "android.location.extra.PROVIDER_NAME";
public static final String MODE_CHANGED_ACTION = "android.location.MODE_CHANGED";
```
- methods (A10 `api/current.txt` lines 22979, 22980, 23003; `GnssNavigationMessage` and its nested `Callback` exist in our tree at `frameworks/base/core/java/android/location/GnssNavigationMessage.java:87`):
  - `public boolean registerGnssNavigationMessageCallback(@NonNull GnssNavigationMessage.Callback)` | L | no GNSS navigation-message source on this device: report unsupported (`false`), reject null like `registerGnssStatusCallback` (line 1495) | sketch below
  - `public boolean registerGnssNavigationMessageCallback(@NonNull GnssNavigationMessage.Callback, @Nullable Handler)` | L | same as above | sketch below
  - `public void unregisterGnssNavigationMessageCallback(@NonNull GnssNavigationMessage.Callback)` | L | no-op | sketch below
```java
// shortcut: no GNSS nav-message source here, always unsupported; upgrade when a GNSS HAL path exists
public boolean registerGnssNavigationMessageCallback(GnssNavigationMessage.Callback callback) {
    if (callback == null) throw new IllegalArgumentException("invalid null callback");
    return false;
}
public boolean registerGnssNavigationMessageCallback(GnssNavigationMessage.Callback callback, Handler handler) {
    if (callback == null) throw new IllegalArgumentException("invalid null callback");
    return false;
}
public void unregisterGnssNavigationMessageCallback(GnssNavigationMessage.Callback callback) {
}
```

### android.media.AudioFormat -> frameworks/base/media/java/android/media/AudioFormat.java   [H]

- constants (insert after line 38, `ENCODING_PCM_8BIT`; A10 source confirms ENCODING_AC4=17, ENCODING_DOLBY_MAT=19, SAMPLE_RATE_UNSPECIFIED=0; no collision with our 0-3):
```
public static final int ENCODING_PCM_FLOAT = 4;
public static final int ENCODING_AC3 = 5;
public static final int ENCODING_E_AC3 = 6;
public static final int ENCODING_DTS = 7;
public static final int ENCODING_DTS_HD = 8;
public static final int ENCODING_MP3 = 9;
public static final int ENCODING_AAC_LC = 10;
public static final int ENCODING_AAC_HE_V1 = 11;
public static final int ENCODING_AAC_HE_V2 = 12;
public static final int ENCODING_IEC61937 = 13;
public static final int ENCODING_DOLBY_TRUEHD = 14;
public static final int ENCODING_AAC_ELD = 15;
public static final int ENCODING_AAC_XHE = 16;
public static final int ENCODING_AC4 = 17;
public static final int ENCODING_E_AC3_JOC = 18;
public static final int ENCODING_DOLBY_MAT = 19;
public static final int SAMPLE_RATE_UNSPECIFIED = 0;
```

### android.media.AudioManager -> frameworks/base/media/java/android/media/AudioManager.java   [M]

- constants (insert in groups; order is free; A10 source confirms ACTION_HEADSET_PLUG (line 307), AUDIOFOCUS_NONE=0 (2348), AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE=4 (2382), AUDIOFOCUS_REQUEST_DELAYED=2 (2607), FX_KEYPRESS_INVALID=9 (2203); ERROR and ERROR_DEAD_OBJECT are `AudioSystem.ERROR`=-1 and `AudioSystem.DEAD_OBJECT`=-6 (A10 AudioSystem.java 426, 431), written here as literals because our AudioSystem lacks them):
```
public static final String ACTION_HDMI_AUDIO_PLUG = "android.media.action.HDMI_AUDIO_PLUG";
public static final String ACTION_HEADSET_PLUG = "android.intent.action.HEADSET_PLUG";
public static final String ACTION_MICROPHONE_MUTE_CHANGED = "android.media.action.MICROPHONE_MUTE_CHANGED";
public static final String ACTION_SPEAKERPHONE_STATE_CHANGED = "android.media.action.SPEAKERPHONE_STATE_CHANGED";
public static final int ADJUST_MUTE = -100;
public static final int ADJUST_UNMUTE = 100;
public static final int ADJUST_TOGGLE_MUTE = 101;
public static final int AUDIOFOCUS_NONE = 0;
public static final int AUDIOFOCUS_REQUEST_DELAYED = 2;
public static final int AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE = 4;
public static final int AUDIO_SESSION_ID_GENERATE = 0;
public static final int ERROR = -1;
public static final int ERROR_DEAD_OBJECT = -6;
public static final String EXTRA_AUDIO_PLUG_STATE = "android.media.extra.AUDIO_PLUG_STATE";
public static final String EXTRA_ENCODINGS = "android.media.extra.ENCODINGS";
public static final String EXTRA_MAX_CHANNEL_COUNT = "android.media.extra.MAX_CHANNEL_COUNT";
public static final int FX_KEYPRESS_INVALID = 9;
public static final int GET_DEVICES_INPUTS = 1;
public static final int GET_DEVICES_OUTPUTS = 2;
public static final int GET_DEVICES_ALL = 3;
public static final String PROPERTY_SUPPORT_AUDIO_SOURCE_UNPROCESSED = "android.media.property.SUPPORT_AUDIO_SOURCE_UNPROCESSED";
public static final String PROPERTY_SUPPORT_MIC_NEAR_ULTRASOUND = "android.media.property.SUPPORT_MIC_NEAR_ULTRASOUND";
public static final String PROPERTY_SUPPORT_SPEAKER_NEAR_ULTRASOUND = "android.media.property.SUPPORT_SPEAKER_NEAR_ULTRASOUND";
public static final int STREAM_ACCESSIBILITY = 10;
```
- `STREAM_ACCESSIBILITY` carries a hazard, see Notes. Add it only together with the stream-range decision.
- methods: none in this input.

### android.media.AudioRecord -> frameworks/base/media/java/android/media/AudioRecord.java   [L]

- constants (insert after line 86, `ERROR_INVALID_OPERATION`; A10 source confirms ERROR_DEAD_OBJECT = AudioSystem.DEAD_OBJECT and READ_BLOCKING = 0):
```
public static final int ERROR_DEAD_OBJECT = -6;
public static final int READ_BLOCKING = 0;
public static final int READ_NON_BLOCKING = 1;
```
- note: the 4-arg `read(byte[], int, int, int)` shim (line 1009) already exists and ignores the mode.

### android.media.AudioTrack (members) -> frameworks/base/media/java/android/media/AudioTrack.java   [L]

- constants (insert after line 122, `ERROR_INVALID_OPERATION`; A10 source confirms PERFORMANCE_MODE_NONE=0, LOW_LATENCY=1 (line 282), POWER_SAVING=2 (298), WRITE_BLOCKING=0 (232)):
```
public static final int ERROR_DEAD_OBJECT = -6;
public static final int PERFORMANCE_MODE_NONE = 0;
public static final int PERFORMANCE_MODE_LOW_LATENCY = 1;
public static final int PERFORMANCE_MODE_POWER_SAVING = 2;
public static final int WRITE_BLOCKING = 0;
public static final int WRITE_NON_BLOCKING = 1;
```
- note: `Builder.setPerformanceMode` (line 1301) is a no-op and `getPerformanceMode` (1365) returns 0. The 4-arg `write` shims (1440, 1445) ignore the mode.

### android.media.AudioTrack.OnRoutingChangedListener (class) -> frameworks/base/media/java/android/media/AudioTrack.java   [M]   (ADD-STUB)

- A10 declares `@Deprecated public static interface AudioTrack.OnRoutingChangedListener extends AudioRouting.OnRoutingChangedListener` with `@Deprecated onRoutingChanged(AudioTrack)` and a Java 8 `default onRoutingChanged(AudioRouting)` (api lines 23743-23746). Our `AudioRouting.OnRoutingChangedListener` (`frameworks/base/core/java/android/media/AudioRouting.java:76`) already exists. Our `AudioTrack` has only the `AudioRouting`-typed overloads (lines 1482 and 1490), so calls compiled against A10's deprecated overloads fail with NoSuchMethodError. An app that implements the interface fails with NoClassDefFoundError.
- methods (insert after line 1491, the end of the existing `removeOnRoutingChangedListener`):
  - `public void addOnRoutingChangedListener(AudioTrack.OnRoutingChangedListener, android.os.Handler)` (api line 23628) | M | delegate to the existing AudioRouting overload; routing never changes here, so the listener is never called | sketch below
  - `public void removeOnRoutingChangedListener(AudioTrack.OnRoutingChangedListener)` (api line 23671) | M | delegate | sketch below
  - nested interface (javac 7 dialect: no `default` method; the inherited `onRoutingChanged(AudioRouting)` stays abstract and is never called here) | sketch below
```java
@Deprecated
public static interface OnRoutingChangedListener extends AudioRouting.OnRoutingChangedListener {
    @Deprecated public void onRoutingChanged(AudioTrack audioTrack);
}
/** jbr [compat API 24]: deprecated overload; routing never changes here, so this delegates. @hide */
public void addOnRoutingChangedListener(OnRoutingChangedListener listener, android.os.Handler handler) {
    addOnRoutingChangedListener((AudioRouting.OnRoutingChangedListener) listener, handler); // cast avoids self-recursion
}
public void removeOnRoutingChangedListener(OnRoutingChangedListener listener) {
    removeOnRoutingChangedListener((AudioRouting.OnRoutingChangedListener) listener);
}
```

### android.media.CamcorderProfile -> frameworks/base/media/java/android/media/CamcorderProfile.java   [L]

- constants (insert after line 135, `QUALITY_TIME_LAPSE_QVGA`; no collision with our 0-7 and 1000-1007):
```
public static final int QUALITY_2160P = 8;
public static final int QUALITY_TIME_LAPSE_2160P = 1008;
public static final int QUALITY_HIGH_SPEED_LOW = 2000;
public static final int QUALITY_HIGH_SPEED_HIGH = 2001;
public static final int QUALITY_HIGH_SPEED_480P = 2002;
public static final int QUALITY_HIGH_SPEED_720P = 2003;
public static final int QUALITY_HIGH_SPEED_1080P = 2004;
public static final int QUALITY_HIGH_SPEED_2160P = 2005;
```
- note: the constants add no lookup support. The path that `CamcorderProfile.get(...)` takes for these values was not checked.

## SKIP

- android.hardware.biometrics.BiometricManager: scanner noise (only `m:@RequiresPermission`, an annotation); already a hand-written compat stub (docs/STUB-AUDIT.md, BiometricManager row).
- android.hardware.biometrics.BiometricPrompt: scanner noise (only `m:@RequiresPermission`); already present as a `jbr [compat API 28]` stub (`BiometricPrompt.java:22`).
- android.hardware.fingerprint.FingerprintManager: scanner noise (only `m:@RequiresPermission`); already a hand-written stub (docs/STUB-AUDIT.md, FingerprintManager row).
- android.location.GnssClock: scanner noise (only `m:@FloatRange`); class already present in our tree.
- android.media.AudioTrack.MetricsConstants: niche; string keys for AudioTrack media metrics, which this platform neither produces nor exposes.

## Notes

1. **Premise check.** javac inlines `int` and `String` compile-time constants, so app code built against A10 never reads these fields at runtime and a missing constant does not produce NoSuchFieldError. The constants are still zero-cost, so they stay ADD-REAL. Their priority reflects how often apps name them, not crash risk. The real runtime failures in this batch are the AudioTrack.OnRoutingChangedListener overloads and the GNSS navigation methods (NoSuchMethodError when called).
2. **Hazards in the constants.** Apps already send these values, because javac inlines them. Adding a constant changes only framework code that references the name.
   - `STREAM_ACCESSIBILITY = 10`: native `AUDIO_STREAM_CNT` is 10 (`aosp-art/system/core/include/system/audio.h`, TTS=9). `AudioService.ensureValidStreamType` (`aosp-art/frameworks/base/media/java/android/media/AudioService.java:2441-2445`) throws IllegalArgumentException for index >= `mStreamStates.length`. The runtime length (from `AudioSystem.getNumStreamTypes()`) was not run. Mapping 10 to a real stream such as STREAM_MUSIC is a behaviour decision, so ask first.
   - `ADJUST_MUTE`, `ADJUST_UNMUTE`, `ADJUST_TOGGLE_MUTE`: `AudioService.ensureValidDirection` (line 2430) throws for values outside -1..1. This is pre-existing.
   - `AUDIOFOCUS_GAIN_TRANSIENT_EXCLUSIVE = 4`: the legacy `requestAudioFocus(l, stream, 4)` path fails the duration-hint range check in `AudioManager.requestAudioFocus` (about line 1939). The `AudioFocusRequest` path already maps 4 to GAIN_TRANSIENT (`AudioManager.java:2687`). The legacy path is not changed here.
   - `FX_KEYPRESS_INVALID = 9` equals our `NUM_SOUND_EFFECTS = 9`. `playSoundEffect` returns early for values >= NUM_SOUND_EFFECTS (line 1663), so it is harmless.
   - AudioFormat encodings: 4.2.2 natives do not play compressed or float PCM. `AudioTrack.write(float[], ...)` is a stub returning 0 (line 1450). These are constants only.
   - `READ_NON_BLOCKING` / `WRITE_NON_BLOCKING`: the 4-arg shims ignore the mode and always block.
   - `setBackDisposition` stores 3 and passes it on (lines 429, 826, 856). How the receiving side reads it was not verified.
3. **Follow-ups outside this input.** The name-level scan cannot see missing overloads, which is how the AudioTrack finding was missed.
   - `Sensor.getStringType()` returns null (`Sensor.java:297`), so `sensor.getStringType().equals(...)` throws NullPointerException. `getReportingMode()` always returns 0 (line 292). A plain-Java TYPE-to-STRING_TYPE map for types 1-13 would fix the first (ADD-REAL, not in this input).
   - `DisplayManager.createVirtualDisplay` stubs return null (lines 343, 348). Callers that dereference the result throw NullPointerException. Check docs/STUB-AUDIT.md before changing.
4. **Scan noise.** 7 of the 122 names are `m:@<Annotation>` entries (BiometricManager, BiometricPrompt, FingerprintManager, LocationManager, GnssClock, AudioFormat, AudioTrack). They are not members. The scanner should drop `m:@` entries.
5. **Verified vs not verified.** Verified: all constant values match `api/current.txt`. The entries listed above were also checked against A10 source. Not verified: runtime behaviour (no build or run), the value 4.2.2 natives return for DEAD_OBJECT, and CamcorderProfile and STRING_TYPE values beyond the API file.
