# apiscan gap-g09
summary: 33 items; ADD-REAL 18 (H 1, M 9, L 8); ADD-STUB 3 (methods only; MediaPlayer, MediaRecorder, Visualizer, also counted under ADD-REAL because they carry constants); SKIP 15 (12 DynamicsProcessing family, 3 scanner-noise entries)

## Notes (read first)
1. **Constants do not crash prebuilt apps.** All 198 `f:` entries are compile-time constants (literal initialisers, checked in the A10 source). javac and d8 inline them into app bytecode, so an app built against Android 10 never reads these fields at run time and a missing constant cannot raise NoSuchFieldError. The brief's "constants are HIGH" premise does not hold for this batch. Adding a constant only changes behaviour where the framework receives its value. The H/M/L below follow the brief's definition (how likely popular apps touch the API), not crash risk.
2. **Crash risk sits in methods and classes:** the routing listeners (MediaPlayer, MediaRecorder), `Visualizer.getMeasurementPeakRms` and `Visualizer.MeasurementPeakRms`, and the DynamicsProcessing family. Those raise NoSuchMethodError or NoClassDefFoundError, which are `Error`s that a `catch (RuntimeException)` does not catch.
3. **Values verified in the A10 source file, not only in api/current.txt.** All 198 match. Eight source forms are `1 << n`; they are written as the decimal they equal.
4. **Scanner noise:** `m:@FloatRange` (MediaTimestamp), `m:@IntRange` (IpPrefix, LinkAddress) and `m:@RequiresPermission` (ConnectivityManager) are annotation tokens, not members. api/current.txt contains no such member.
5. **Static review only.** Nothing was built or run. Native-support claims come from reading `frameworks/av/include/media/mediarecorder.h` and `system/core/include/system/audio.h`.

## ADD-REAL / ADD-STUB

### android.media.MediaFormat -> frameworks/base/media/java/android/media/MediaFormat.java   [H]
Insert after `KEY_FLAC_COMPRESSION_LEVEL` (line 166). None of these names exist in our file.
```java
// [H] MIMETYPE_*
public static final String MIMETYPE_AUDIO_AAC = "audio/mp4a-latm";
public static final String MIMETYPE_AUDIO_AC3 = "audio/ac3";
public static final String MIMETYPE_AUDIO_AC4 = "audio/ac4";
public static final String MIMETYPE_AUDIO_AMR_NB = "audio/3gpp";
public static final String MIMETYPE_AUDIO_AMR_WB = "audio/amr-wb";
public static final String MIMETYPE_AUDIO_EAC3 = "audio/eac3";
public static final String MIMETYPE_AUDIO_EAC3_JOC = "audio/eac3-joc";
public static final String MIMETYPE_AUDIO_FLAC = "audio/flac";
public static final String MIMETYPE_AUDIO_G711_ALAW = "audio/g711-alaw";
public static final String MIMETYPE_AUDIO_G711_MLAW = "audio/g711-mlaw";
public static final String MIMETYPE_AUDIO_MPEG = "audio/mpeg";
public static final String MIMETYPE_AUDIO_MSGSM = "audio/gsm";
public static final String MIMETYPE_AUDIO_OPUS = "audio/opus";
public static final String MIMETYPE_AUDIO_QCELP = "audio/qcelp";
public static final String MIMETYPE_AUDIO_RAW = "audio/raw";
public static final String MIMETYPE_AUDIO_SCRAMBLED = "audio/scrambled";
public static final String MIMETYPE_AUDIO_VORBIS = "audio/vorbis";
public static final String MIMETYPE_IMAGE_ANDROID_HEIC = "image/vnd.android.heic";
public static final String MIMETYPE_TEXT_CEA_608 = "text/cea-608";
public static final String MIMETYPE_TEXT_CEA_708 = "text/cea-708";
public static final String MIMETYPE_TEXT_SUBRIP = "application/x-subrip";
public static final String MIMETYPE_TEXT_VTT = "text/vtt";
public static final String MIMETYPE_VIDEO_AV1 = "video/av01";
public static final String MIMETYPE_VIDEO_AVC = "video/avc";
public static final String MIMETYPE_VIDEO_DOLBY_VISION = "video/dolby-vision";
public static final String MIMETYPE_VIDEO_H263 = "video/3gpp";
public static final String MIMETYPE_VIDEO_HEVC = "video/hevc";
public static final String MIMETYPE_VIDEO_MPEG2 = "video/mpeg2";
public static final String MIMETYPE_VIDEO_MPEG4 = "video/mp4v-es";
public static final String MIMETYPE_VIDEO_RAW = "video/raw";
public static final String MIMETYPE_VIDEO_SCRAMBLED = "video/scrambled";
public static final String MIMETYPE_VIDEO_VP8 = "video/x-vnd.on2.vp8";
public static final String MIMETYPE_VIDEO_VP9 = "video/x-vnd.on2.vp9";
// [H] COLOR_* values and KEY_* (colour, language, track flags, profile/level, size, rotation, encoder mode)
public static final int COLOR_RANGE_FULL = 1;
public static final int COLOR_RANGE_LIMITED = 2;
public static final int COLOR_STANDARD_BT2020 = 6;
public static final int COLOR_STANDARD_BT601_NTSC = 4;
public static final int COLOR_STANDARD_BT601_PAL = 2;
public static final int COLOR_STANDARD_BT709 = 1;
public static final int COLOR_TRANSFER_HLG = 7;
public static final int COLOR_TRANSFER_LINEAR = 1;
public static final int COLOR_TRANSFER_SDR_VIDEO = 3;
public static final int COLOR_TRANSFER_ST2084 = 6;
public static final String KEY_COLOR_RANGE = "color-range";
public static final String KEY_COLOR_STANDARD = "color-standard";
public static final String KEY_COLOR_TRANSFER = "color-transfer";
public static final String KEY_HDR_STATIC_INFO = "hdr-static-info";
public static final String KEY_LANGUAGE = "language";
public static final String KEY_IS_DEFAULT = "is-default";
public static final String KEY_IS_AUTOSELECT = "is-autoselect";
public static final String KEY_IS_FORCED_SUBTITLE = "is-forced-subtitle";
public static final String KEY_PROFILE = "profile";
public static final String KEY_LEVEL = "level";
public static final String KEY_ROTATION = "rotation-degrees";
public static final String KEY_MAX_WIDTH = "max-width";
public static final String KEY_MAX_HEIGHT = "max-height";
public static final String KEY_BITRATE_MODE = "bitrate-mode";
public static final String KEY_COMPLEXITY = "complexity";
public static final String KEY_QUALITY = "quality";
public static final String KEY_PCM_ENCODING = "pcm-encoding";
// [M] KEY_*
public static final String KEY_AUDIO_SESSION_ID = "audio-session-id";
public static final String KEY_PRIORITY = "priority";
public static final String KEY_OPERATING_RATE = "operating-rate";
public static final String KEY_CAPTURE_RATE = "capture-rate";
public static final String KEY_LATENCY = "latency";
public static final String KEY_MAX_B_FRAMES = "max-bframes";
public static final String KEY_INTRA_REFRESH_PERIOD = "intra-refresh-period";
public static final String KEY_TRACK_ID = "track-id";
// [M] TYPE_* (pairs with getValueTypeForKey below)
public static final int TYPE_NULL = 0;
public static final int TYPE_INTEGER = 1;
public static final int TYPE_LONG = 2;
public static final int TYPE_FLOAT = 3;
public static final int TYPE_STRING = 4;
public static final int TYPE_BYTE_BUFFER = 5;
// [L] KEY_* (AAC DRC, HEIF tiles/grids, encoder tuning, HDR10+)
public static final String KEY_AAC_DRC_ATTENUATION_FACTOR = "aac-drc-cut-level";
public static final String KEY_AAC_DRC_BOOST_FACTOR = "aac-drc-boost-level";
public static final String KEY_AAC_DRC_EFFECT_TYPE = "aac-drc-effect-type";
public static final String KEY_AAC_DRC_HEAVY_COMPRESSION = "aac-drc-heavy-compression";
public static final String KEY_AAC_DRC_TARGET_REFERENCE_LEVEL = "aac-target-ref-level";
public static final String KEY_AAC_ENCODED_TARGET_LEVEL = "aac-encoded-target-level";
public static final String KEY_AAC_MAX_OUTPUT_CHANNEL_COUNT = "aac-max-output-channel_count";
public static final String KEY_AAC_SBR_MODE = "aac-sbr-mode";
public static final String KEY_CREATE_INPUT_SURFACE_SUSPENDED = "create-input-buffers-suspended";
public static final String KEY_GRID_COLUMNS = "grid-cols";
public static final String KEY_GRID_ROWS = "grid-rows";
public static final String KEY_HAPTIC_CHANNEL_COUNT = "haptic-channel-count";
public static final String KEY_HDR10_PLUS_INFO = "hdr10-plus-info";
public static final String KEY_MAX_FPS_TO_ENCODER = "max-fps-to-encoder";
public static final String KEY_MAX_PTS_GAP_TO_ENCODER = "max-pts-gap-to-encoder";
public static final String KEY_OUTPUT_REORDER_DEPTH = "output-reorder-depth";
public static final String KEY_PREPEND_HEADER_TO_SYNC_FRAMES = "prepend-sps-pps-to-idr-frames";
public static final String KEY_PUSH_BLANK_BUFFERS_ON_STOP = "push-blank-buffers-on-shutdown";
public static final String KEY_REPEAT_PREVIOUS_FRAME_AFTER = "repeat-previous-frame-after";
public static final String KEY_TEMPORAL_LAYERING = "ts-schema";
public static final String KEY_TILE_HEIGHT = "tile-height";
public static final String KEY_TILE_WIDTH = "tile-width";
```
- methods: `public final @Type int getValueTypeForKey(@NonNull String name)` (existing stub at line 415, not in the input) | M | the stub always returns TYPE_NULL (0), so a present key reports the wrong type. A10 is plain map logic and throws RuntimeException for unknown value types | sketch: `public int getValueTypeForKey(String p0) { Object v = mMap.get(p0); if (v == null) return TYPE_NULL; if (v instanceof Integer) return TYPE_INTEGER; if (v instanceof Long) return TYPE_LONG; if (v instanceof Float) return TYPE_FLOAT; if (v instanceof String) return TYPE_STRING; if (v instanceof java.nio.ByteBuffer) return TYPE_BYTE_BUFFER; throw new RuntimeException("invalid value for key"); }`

### android.media.MediaMetadataRetriever -> frameworks/base/media/java/android/media/MediaMetadataRetriever.java   [M]
Insert after `METADATA_KEY_VIDEO_ROTATION` (line 493). The native 4.2.2 key table stops at 24, so keys 25-34 are expected to return null; that was not checked in the native code.
```java
public static final int METADATA_KEY_CAPTURE_FRAMERATE = 25;
public static final int METADATA_KEY_HAS_IMAGE = 26;
public static final int METADATA_KEY_IMAGE_COUNT = 27;
public static final int METADATA_KEY_IMAGE_PRIMARY = 28;
public static final int METADATA_KEY_IMAGE_WIDTH = 29;
public static final int METADATA_KEY_IMAGE_HEIGHT = 30;
public static final int METADATA_KEY_IMAGE_ROTATION = 31;
public static final int METADATA_KEY_VIDEO_FRAME_COUNT = 32;
public static final int METADATA_KEY_EXIF_OFFSET = 33;
public static final int METADATA_KEY_EXIF_LENGTH = 34;
```

### android.media.MediaPlayer -> frameworks/base/media/java/android/media/MediaPlayer.java   [M]
Constants: insert after `MEDIA_INFO_VIDEO_TRACK_LAGGING` (line 2403).
```java
public static final int MEDIA_INFO_AUDIO_NOT_PLAYING = 804;
public static final int MEDIA_INFO_VIDEO_NOT_PLAYING = 805;
public static final int MEDIA_INFO_UNSUPPORTED_SUBTITLE = 901;
public static final int MEDIA_INFO_SUBTITLE_TIMED_OUT = 902;
public static final int SEEK_PREVIOUS_SYNC = 0;
public static final int SEEK_NEXT_SYNC = 1;
public static final int SEEK_CLOSEST_SYNC = 2;
public static final int SEEK_CLOSEST = 3;
// [L] inert: prepareDrm() is a no-op stub (line 2726), so the status callback never fires
public static final int PREPARE_DRM_STATUS_SUCCESS = 0;
public static final int PREPARE_DRM_STATUS_PROVISIONING_NETWORK_ERROR = 1;
public static final int PREPARE_DRM_STATUS_PROVISIONING_SERVER_ERROR = 2;
public static final int PREPARE_DRM_STATUS_PREPARATION_ERROR = 3;
```
- methods: `public void addOnRoutingChangedListener(android.media.AudioRouting.OnRoutingChangedListener, android.os.Handler)` | M | this device never reports a routing change, so the listener is never called | sketch: `public void addOnRoutingChangedListener(android.media.AudioRouting.OnRoutingChangedListener p0, android.os.Handler p1) { }`
- methods: `public void removeOnRoutingChangedListener(android.media.AudioRouting.OnRoutingChangedListener)` | M | no-op, matching the add side | sketch: `public void removeOnRoutingChangedListener(android.media.AudioRouting.OnRoutingChangedListener p0) { }`
- Both go in the existing `jbr-stubgen` block, next to `getRoutedDevice` (line 2706). `AudioRouting` and its nested `OnRoutingChangedListener` exist in `frameworks/base/core/java/android/media/AudioRouting.java` (line 76).
- Existing stub, outside the input: `seekTo(long msec, int mode)` (line 2746) is a silent no-op. A10 takes msec in milliseconds. Priority M. Sketch: `public void seekTo(long p0, int p1) { seekTo((int) p0); } // shortcut: sync mode ignored, native seeks to a nearby point; upgrade when native seek modes exist`

### android.media.MediaPlayer.TrackInfo -> frameworks/base/media/java/android/media/MediaPlayer.java   [M]
Insert after `MEDIA_TRACK_TYPE_TIMEDTEXT = 3` (line 1597). Whether native 4.2.2 ever reports 4 or 5 was not checked.
```java
public static final int MEDIA_TRACK_TYPE_SUBTITLE = 4;
public static final int MEDIA_TRACK_TYPE_METADATA = 5;
```

### android.media.MediaRecorder -> frameworks/base/media/java/android/media/MediaRecorder.java   [L]
Constants: insert with the other top-level constants.
```java
public static final int MEDIA_RECORDER_INFO_MAX_FILESIZE_APPROACHING = 802;
public static final int MEDIA_RECORDER_INFO_NEXT_OUTPUT_FILE_STARTED = 803;
```
- methods: `public void addOnRoutingChangedListener(android.media.AudioRouting.OnRoutingChangedListener, android.os.Handler)` | L | no-op, same reasoning as MediaPlayer | sketch: `public void addOnRoutingChangedListener(android.media.AudioRouting.OnRoutingChangedListener p0, android.os.Handler p1) { }`
- methods: `public void removeOnRoutingChangedListener(android.media.AudioRouting.OnRoutingChangedListener)` | L | no-op | sketch: `public void removeOnRoutingChangedListener(android.media.AudioRouting.OnRoutingChangedListener p0) { }` (place both next to `getRoutedDevice`, line 1122)

### android.media.MediaRecorder.AudioEncoder -> frameworks/base/media/java/android/media/MediaRecorder.java   [L]
Insert inside the nested class (line 250). Native `AUDIO_ENCODER` ends at 5 (`mediarecorder.h` line 81), so Opus and Vorbis are expected to fail at `prepare()`; not run.
```java
public static final int VORBIS = 6;
public static final int OPUS = 7;
```

### android.media.MediaRecorder.AudioSource -> frameworks/base/media/java/android/media/MediaRecorder.java   [M]
Insert inside the nested class (line 145). REMOTE_SUBMIX is SKIPPED (see SKIP). Our tree already has the 4.2.2 name `REMOTE_SUBMIX_SOURCE = 8` (@hide).
```java
public static final int UNPROCESSED = 9;
public static final int VOICE_PERFORMANCE = 10;
```
- Constants alone change nothing. Native `AUDIO_SOURCE_MAX` is 8 (`system/core/include/system/audio.h` line 71). `setAudioSource` is a JNI method (`media/jni/android_media_MediaRecorder.cpp` lines 178-187) that passes `as` straight to native and throws `RuntimeException("setAudioSource failed.")` on error. So an app that passes 9 or 10 is expected to fail today, with or without these constants. Only a value mapping changes that. Trade-off: MIC and VOICE_RECOGNITION may apply processing that UNPROCESSED does not. Decision for the lead; sketch if chosen (C++, JNI layer): `if (as == 9) as = 1; else if (as == 10) as = 6;` before `mr->setAudioSource(as)`.
- `getAudioSourceMax()` returns 8 in our tree, which is consistent with the native limit.

### android.media.MediaRecorder.OutputFormat -> frameworks/base/media/java/android/media/MediaRecorder.java   [L]
Insert inside the nested class (line 208). `MPEG_2_TS = 8` is supported natively (`OUTPUT_FORMAT_MPEG2TS = 8`, `mediarecorder.h` line 68). WEBM and OGG are not in the native enum, so they are expected to fail at prepare.
```java
public static final int MPEG_2_TS = 8;
public static final int WEBM = 9;
public static final int OGG = 11;
```

### android.media.MediaRecorder.VideoEncoder -> frameworks/base/media/java/android/media/MediaRecorder.java   [M]
Insert inside the nested class (line 272). Native `VIDEO_ENCODER` ends at 3 (`mediarecorder.h` line 90), so HEVC and VP8 are not natively supported. Priority M because camera apps check for HEVC.
```java
public static final int HEVC = 5;
public static final int VP8 = 4;
```

### android.media.MediaRecorder.VideoSource -> frameworks/base/media/java/android/media/MediaRecorder.java   [M]
Insert inside the nested class (line 192). Native `VIDEO_SOURCE_GRALLOC_BUFFER = 2` exists (`mediarecorder.h` line 42). The Java side is not wired: `getSurface()` (line 1127) returns null, so this constant stays inert until that stub is real.
```java
public static final int SURFACE = 2;
```

### android.media.MediaRouter -> frameworks/base/media/java/android/media/MediaRouter.java   [M]
Insert in the MediaRouter class body (constants block).
```java
public static final int CALLBACK_FLAG_PERFORM_ACTIVE_SCAN = 1;
public static final int CALLBACK_FLAG_UNFILTERED_EVENTS = 2;
```
- Existing stub, outside the input: `addCallback(int types, Callback cb, int flags)` (line 2279) is a silent no-op, so callers never get callbacks. Priority M. Sketch: `public void addCallback(int p0, android.media.MediaRouter.Callback p1, int p2) { addCallback(p0, p1); } // shortcut: flags ignored (no active scan on this device)`

### android.media.MediaRouter.RouteInfo -> frameworks/base/media/java/android/media/MediaRouter.java   [M]
Insert inside the nested class (line 919).
```java
public static final int DEVICE_TYPE_UNKNOWN = 0;
public static final int DEVICE_TYPE_TV = 1;
public static final int DEVICE_TYPE_SPEAKER = 2;
public static final int DEVICE_TYPE_BLUETOOTH = 3;
```
- Existing `getDeviceType()` (line 1343) returns 0 (UNKNOWN), which is a valid answer. Leave it.

### android.media.RemoteControlClient -> frameworks/base/media/java/android/media/RemoteControlClient.java   [L]
Insert after `FLAG_KEY_MEDIA_PAUSE` (around line 252). The A10 api file marks these @Deprecated; the annotation is optional.
```java
public static final int FLAG_KEY_MEDIA_POSITION_UPDATE = 256;
public static final int FLAG_KEY_MEDIA_RATING = 512;
```

### android.media.audiofx.Visualizer.MeasurementPeakRms -> frameworks/base/media/java/android/media/audiofx/Visualizer.java   [L]
Value class, so ADD-REAL. Add as a nested class next to the other nested types. The A10 source has public `mPeak` and `mRms` fields (lines 522 and 526) and a public default constructor.
```java
/** jbr [compat stub]: value holder; values are never filled on this device. */
public static final class MeasurementPeakRms {
    public int mPeak;
    public int mRms;
}
```

### android.media.audiofx.Visualizer -> frameworks/base/media/java/android/media/audiofx/Visualizer.java   [L]
Constants: insert after the `ERROR_*` block (line 133).
```java
public static final int MEASUREMENT_MODE_NONE = 0;
public static final int MEASUREMENT_MODE_PEAK_RMS = 1;
```
- methods: `public int getMeasurementPeakRms(android.media.audiofx.Visualizer.MeasurementPeakRms)` | L | no measurement on this device, so return the error code. `ERROR_INVALID_OPERATION` is -5 in our file and in A10 | sketch: `public int getMeasurementPeakRms(android.media.audiofx.Visualizer.MeasurementPeakRms p0) { return ERROR_INVALID_OPERATION; }` (place next to the stubs at line 727)
- Existing `getMeasurementMode()` and `setMeasurementMode()` stubs return 0. Harmless, leave them.

### android.media.audiofx.Virtualizer -> frameworks/base/media/java/android/media/audiofx/Virtualizer.java   [L]
Insert before the constructor (line 100).
```java
public static final int VIRTUALIZATION_MODE_OFF = 0;
public static final int VIRTUALIZATION_MODE_AUTO = 1;
public static final int VIRTUALIZATION_MODE_BINAURAL = 2;
public static final int VIRTUALIZATION_MODE_TRANSAURAL = 3;
```
- Existing `getVirtualizationMode()` (line 366) returns 0 (OFF), the correct default. No method change.

### android.mtp.MtpConstants -> frameworks/base/media/java/android/mtp/MtpConstants.java   [L]
Insert in the FORMAT_* block (around line 186) and the OPERATION_* group. Values are written as the A10 source literals (hex kept). Only useful to code that uses MtpServer or MtpDevice.
```java
public static final int FORMAT_DEFINED = 0x3800;
public static final int FORMAT_DNG = 0x3811;
public static final int OPERATION_CLOSE_SESSION = 0x1003;
public static final int OPERATION_COPY_OBJECT = 0x101A;
public static final int OPERATION_DELETE_OBJECT = 0x100B;
public static final int OPERATION_FORMAT_STORE = 0x100F;
public static final int OPERATION_GET_DEVICE_INFO = 0x1001;
public static final int OPERATION_GET_DEVICE_PROP_DESC = 0x1014;
public static final int OPERATION_GET_DEVICE_PROP_VALUE = 0x1015;
public static final int OPERATION_GET_NUM_OBJECTS = 0x1006;
public static final int OPERATION_GET_OBJECT = 0x1009;
public static final int OPERATION_GET_OBJECT_HANDLES = 0x1007;
public static final int OPERATION_GET_OBJECT_INFO = 0x1008;
public static final int OPERATION_GET_OBJECT_PROPS_SUPPORTED = 0x9801;
public static final int OPERATION_GET_OBJECT_PROP_DESC = 0x9802;
public static final int OPERATION_GET_OBJECT_PROP_VALUE = 0x9803;
public static final int OPERATION_GET_OBJECT_REFERENCES = 0x9810;
public static final int OPERATION_GET_PARTIAL_OBJECT = 0x101B;
public static final int OPERATION_GET_PARTIAL_OBJECT_64 = 0x95C1;
public static final int OPERATION_GET_STORAGE_INFO = 0x1005;
public static final int OPERATION_GET_STORAGE_I_DS = 0x1004;
public static final int OPERATION_GET_THUMB = 0x100A;
public static final int OPERATION_INITIATE_CAPTURE = 0x100E;
public static final int OPERATION_INITIATE_OPEN_CAPTURE = 0x101C;
public static final int OPERATION_MOVE_OBJECT = 0x1019;
public static final int OPERATION_OPEN_SESSION = 0x1002;
public static final int OPERATION_POWER_DOWN = 0x1013;
public static final int OPERATION_RESET_DEVICE = 0x1010;
public static final int OPERATION_RESET_DEVICE_PROP_VALUE = 0x1017;
public static final int OPERATION_SELF_TEST = 0x1011;
public static final int OPERATION_SEND_OBJECT = 0x100D;
public static final int OPERATION_SEND_OBJECT_INFO = 0x100C;
public static final int OPERATION_SET_DEVICE_PROP_VALUE = 0x1016;
public static final int OPERATION_SET_OBJECT_PROP_VALUE = 0x9804;
public static final int OPERATION_SET_OBJECT_PROTECTION = 0x1012;
public static final int OPERATION_SET_OBJECT_REFERENCES = 0x9811;
public static final int OPERATION_SKIP = 0x9820;
public static final int OPERATION_TERMINATE_OPEN_CAPTURE = 0x1018;
```

### android.net.ConnectivityManager -> frameworks/base/core/java/android/net/ConnectivityManager.java   [M]
Insert after `EXTRA_NETWORK_INFO` (line 95). `TYPE_VPN` keeps its @Deprecated annotation as in A10.
```java
public static final String ACTION_CAPTIVE_PORTAL_SIGN_IN = "android.net.conn.CAPTIVE_PORTAL";
public static final String EXTRA_CAPTIVE_PORTAL = "android.net.extra.CAPTIVE_PORTAL";
public static final String EXTRA_CAPTIVE_PORTAL_URL = "android.net.extra.CAPTIVE_PORTAL_URL";
public static final String ACTION_RESTRICT_BACKGROUND_CHANGED = "android.net.conn.RESTRICT_BACKGROUND_CHANGED";
public static final String EXTRA_NETWORK = "android.net.extra.NETWORK";
public static final String EXTRA_NETWORK_REQUEST = "android.net.extra.NETWORK_REQUEST";
public static final int RESTRICT_BACKGROUND_STATUS_DISABLED = 1;
public static final int RESTRICT_BACKGROUND_STATUS_WHITELISTED = 2;
public static final int RESTRICT_BACKGROUND_STATUS_ENABLED = 3;
@Deprecated public static final int TYPE_VPN = 17;
public static final int MULTIPATH_PREFERENCE_HANDOVER = 1;
public static final int MULTIPATH_PREFERENCE_RELIABILITY = 2;
public static final int MULTIPATH_PREFERENCE_PERFORMANCE = 4;
```
- Existing stub, outside the input: `getRestrictBackgroundStatus()` (line 1216) returns 0, which matches none of the A10 values. Priority M. Sketch: `public int getRestrictBackgroundStatus() { return RESTRICT_BACKGROUND_STATUS_DISABLED; } // no data saver on this device`

## SKIP (one line per class)
- android.media.audiofx.DynamicsProcessing (outer class, L): needs a native effect that 4.2.2 has no library for. A10 `AudioEffect` constructors throw UnsupportedOperationException or RuntimeException when the effect is missing (A10 lines 465-468; ours 384-387), so that is the honest device behaviour. A usable stub covers 157 ctor/method lines and 2 `VARIANT_*` fields across the family. The Config.Builder chain runs before the DynamicsProcessing constructor, so the value classes must be complete too. That cost is too high for framework.jar, which is near its dex method limit. Defer until an app is shown to need it.
- android.media.audiofx.DynamicsProcessing.BandBase, .BandStage, .Channel, .Config, .Config.Builder, .Eq, .EqBand, .Limiter, .Mbc, .MbcBand, .Stage (11 nested classes, L): same family and same reason. They are plain data classes, so they could be ADD-REAL later, but only together with the outer class.
- android.media.MediaTimestamp (L): scanner noise (`m:@FloatRange`). The class exists in our tree at `frameworks/base/core/java/android/media/MediaTimestamp.java`.
- android.net.IpPrefix (L): scanner noise (`m:@IntRange`). The class exists in our tree.
- android.net.LinkAddress (L): scanner noise (`m:@IntRange`). The class exists in our tree.
- MediaRecorder.AudioSource.REMOTE_SUBMIX = 8 (per-constant, L): system-only. A10 marks it `@RequiresPermission(CAPTURE_AUDIO_OUTPUT)`, which third-party apps cannot hold. Our 4.2.2 name `REMOTE_SUBMIX_SOURCE = 8` already exists as @hide.

## Existing stubs that differ from A10 (outside this input; for the lead)
- `MediaPlayer.seekTo(long, int)` (line 2746): silent no-op. Real delegation sketched under MediaPlayer. Priority M.
- `MediaRouter.addCallback(int, Callback, int)` (line 2279): silent no-op. Real delegation sketched under MediaRouter. Priority M.
- `ConnectivityManager.getRestrictBackgroundStatus()` (line 1216): returns 0. Sketched under ConnectivityManager. Priority M.
- `MediaFormat.getValueTypeForKey` (line 415): always TYPE_NULL. Sketched under MediaFormat. Priority M.
- `MediaPlayer.prepareDrm` (line 2726): no-op, so `OnDrmPreparedListener` never fires. DRM is out of scope here; flagged only.
- `MediaRecorder.getSurface()` (line 1127): returns null, so the SURFACE video source cannot be used.

## Open decisions for the lead
1. `MediaRecorder.AudioSource` 9/10 mapping (see the AudioSource item). Processing trade-off, so not applied here.
2. DynamicsProcessing: defer (recommended), or a ctor-only stub. A ctor-only stub still leaves NoSuchMethodError for apps that build a Config first.
3. Constants have no runtime effect on prebuilt APKs. They are cheap to add, but the value is low. If trimming, keep the [H] and [M] groups and the stubs and value classes, since those are the crash-relevant parts.
