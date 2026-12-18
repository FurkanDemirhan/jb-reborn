# apiscan gap-g07
summary: 153 items (6 classes); ADD-REAL 151 (H 110 / M 22 / L 19); ADD-STUB 1; SKIP 1

Values copied from the A10 source (`ref/android-10/frameworks/base/...`) and matched against `api/current.txt`. Every type and class checked against `aosp-art/`. Paths below are relative to `aosp-art/`.

## ADD-REAL / ADD-STUB

### android.media.ExifInterface -> frameworks/base/media/java/android/media/ExifInterface.java   [H 106 / L 12]
- constants: insert after line 82 (`TAG_GPS_PROCESSING_METHOD`). 118/118 found in A10, no duplicates. The 21 `TAG_` constants already in our file match A10 values (0 mismatches).
```java
public static final String TAG_APERTURE_VALUE = "ApertureValue";
public static final String TAG_ARTIST = "Artist";
public static final String TAG_BITS_PER_SAMPLE = "BitsPerSample";
public static final String TAG_BRIGHTNESS_VALUE = "BrightnessValue";
public static final String TAG_CFA_PATTERN = "CFAPattern";
public static final String TAG_COLOR_SPACE = "ColorSpace";
public static final String TAG_COMPONENTS_CONFIGURATION = "ComponentsConfiguration";
public static final String TAG_COMPRESSED_BITS_PER_PIXEL = "CompressedBitsPerPixel";
public static final String TAG_COMPRESSION = "Compression";
public static final String TAG_CONTRAST = "Contrast";
public static final String TAG_COPYRIGHT = "Copyright";
public static final String TAG_CUSTOM_RENDERED = "CustomRendered";
public static final String TAG_DATETIME_DIGITIZED = "DateTimeDigitized";
public static final String TAG_DATETIME_ORIGINAL = "DateTimeOriginal";
public static final String TAG_DEFAULT_CROP_SIZE = "DefaultCropSize";
public static final String TAG_DEVICE_SETTING_DESCRIPTION = "DeviceSettingDescription";
public static final String TAG_DIGITAL_ZOOM_RATIO = "DigitalZoomRatio";
public static final String TAG_DNG_VERSION = "DNGVersion";
public static final String TAG_EXIF_VERSION = "ExifVersion";
public static final String TAG_EXPOSURE_BIAS_VALUE = "ExposureBiasValue";
public static final String TAG_EXPOSURE_INDEX = "ExposureIndex";
public static final String TAG_EXPOSURE_MODE = "ExposureMode";
public static final String TAG_EXPOSURE_PROGRAM = "ExposureProgram";
public static final String TAG_FILE_SOURCE = "FileSource";
public static final String TAG_FLASHPIX_VERSION = "FlashpixVersion";
public static final String TAG_FLASH_ENERGY = "FlashEnergy";
public static final String TAG_FOCAL_LENGTH_IN_35MM_FILM = "FocalLengthIn35mmFilm";
public static final String TAG_FOCAL_PLANE_RESOLUTION_UNIT = "FocalPlaneResolutionUnit";
public static final String TAG_FOCAL_PLANE_X_RESOLUTION = "FocalPlaneXResolution";
public static final String TAG_FOCAL_PLANE_Y_RESOLUTION = "FocalPlaneYResolution";
public static final String TAG_F_NUMBER = "FNumber";
public static final String TAG_GAIN_CONTROL = "GainControl";
public static final String TAG_GPS_AREA_INFORMATION = "GPSAreaInformation";
public static final String TAG_GPS_DEST_BEARING = "GPSDestBearing";
public static final String TAG_GPS_DEST_BEARING_REF = "GPSDestBearingRef";
public static final String TAG_GPS_DEST_DISTANCE = "GPSDestDistance";
public static final String TAG_GPS_DEST_DISTANCE_REF = "GPSDestDistanceRef";
public static final String TAG_GPS_DEST_LATITUDE = "GPSDestLatitude";
public static final String TAG_GPS_DEST_LATITUDE_REF = "GPSDestLatitudeRef";
public static final String TAG_GPS_DEST_LONGITUDE = "GPSDestLongitude";
public static final String TAG_GPS_DEST_LONGITUDE_REF = "GPSDestLongitudeRef";
public static final String TAG_GPS_DIFFERENTIAL = "GPSDifferential";
public static final String TAG_GPS_DOP = "GPSDOP";
public static final String TAG_GPS_IMG_DIRECTION = "GPSImgDirection";
public static final String TAG_GPS_IMG_DIRECTION_REF = "GPSImgDirectionRef";
public static final String TAG_GPS_MAP_DATUM = "GPSMapDatum";
public static final String TAG_GPS_MEASURE_MODE = "GPSMeasureMode";
public static final String TAG_GPS_SATELLITES = "GPSSatellites";
public static final String TAG_GPS_SPEED = "GPSSpeed";
public static final String TAG_GPS_SPEED_REF = "GPSSpeedRef";
public static final String TAG_GPS_STATUS = "GPSStatus";
public static final String TAG_GPS_TRACK = "GPSTrack";
public static final String TAG_GPS_TRACK_REF = "GPSTrackRef";
public static final String TAG_GPS_VERSION_ID = "GPSVersionID";
public static final String TAG_IMAGE_DESCRIPTION = "ImageDescription";
public static final String TAG_IMAGE_UNIQUE_ID = "ImageUniqueID";
public static final String TAG_INTEROPERABILITY_INDEX = "InteroperabilityIndex";
public static final String TAG_ISO_SPEED_RATINGS = "ISOSpeedRatings";
public static final String TAG_JPEG_INTERCHANGE_FORMAT = "JPEGInterchangeFormat";
public static final String TAG_JPEG_INTERCHANGE_FORMAT_LENGTH = "JPEGInterchangeFormatLength";
public static final String TAG_LIGHT_SOURCE = "LightSource";
public static final String TAG_MAKER_NOTE = "MakerNote";
public static final String TAG_MAX_APERTURE_VALUE = "MaxApertureValue";
public static final String TAG_METERING_MODE = "MeteringMode";
public static final String TAG_NEW_SUBFILE_TYPE = "NewSubfileType";
public static final String TAG_OECF = "OECF";
public static final String TAG_ORF_ASPECT_FRAME = "AspectFrame";
public static final String TAG_ORF_PREVIEW_IMAGE_LENGTH = "PreviewImageLength";
public static final String TAG_ORF_PREVIEW_IMAGE_START = "PreviewImageStart";
public static final String TAG_ORF_THUMBNAIL_IMAGE = "ThumbnailImage";
public static final String TAG_PHOTOMETRIC_INTERPRETATION = "PhotometricInterpretation";
public static final String TAG_PIXEL_X_DIMENSION = "PixelXDimension";
public static final String TAG_PIXEL_Y_DIMENSION = "PixelYDimension";
public static final String TAG_PLANAR_CONFIGURATION = "PlanarConfiguration";
public static final String TAG_PRIMARY_CHROMATICITIES = "PrimaryChromaticities";
public static final String TAG_REFERENCE_BLACK_WHITE = "ReferenceBlackWhite";
public static final String TAG_RELATED_SOUND_FILE = "RelatedSoundFile";
public static final String TAG_RESOLUTION_UNIT = "ResolutionUnit";
public static final String TAG_ROWS_PER_STRIP = "RowsPerStrip";
public static final String TAG_RW2_ISO = "ISO";
public static final String TAG_RW2_JPG_FROM_RAW = "JpgFromRaw";
public static final String TAG_RW2_SENSOR_BOTTOM_BORDER = "SensorBottomBorder";
public static final String TAG_RW2_SENSOR_LEFT_BORDER = "SensorLeftBorder";
public static final String TAG_RW2_SENSOR_RIGHT_BORDER = "SensorRightBorder";
public static final String TAG_RW2_SENSOR_TOP_BORDER = "SensorTopBorder";
public static final String TAG_SAMPLES_PER_PIXEL = "SamplesPerPixel";
public static final String TAG_SATURATION = "Saturation";
public static final String TAG_SCENE_CAPTURE_TYPE = "SceneCaptureType";
public static final String TAG_SCENE_TYPE = "SceneType";
public static final String TAG_SENSING_METHOD = "SensingMethod";
public static final String TAG_SHARPNESS = "Sharpness";
public static final String TAG_SHUTTER_SPEED_VALUE = "ShutterSpeedValue";
public static final String TAG_SOFTWARE = "Software";
public static final String TAG_SPATIAL_FREQUENCY_RESPONSE = "SpatialFrequencyResponse";
public static final String TAG_SPECTRAL_SENSITIVITY = "SpectralSensitivity";
public static final String TAG_STRIP_BYTE_COUNTS = "StripByteCounts";
public static final String TAG_STRIP_OFFSETS = "StripOffsets";
public static final String TAG_SUBFILE_TYPE = "SubfileType";
public static final String TAG_SUBJECT_AREA = "SubjectArea";
public static final String TAG_SUBJECT_DISTANCE = "SubjectDistance";
public static final String TAG_SUBJECT_DISTANCE_RANGE = "SubjectDistanceRange";
public static final String TAG_SUBJECT_LOCATION = "SubjectLocation";
public static final String TAG_SUBSEC_TIME = "SubSecTime";
public static final String TAG_SUBSEC_TIME_DIG = "SubSecTimeDigitized";
public static final String TAG_SUBSEC_TIME_DIGITIZED = "SubSecTimeDigitized";
public static final String TAG_SUBSEC_TIME_ORIG = "SubSecTimeOriginal";
public static final String TAG_SUBSEC_TIME_ORIGINAL = "SubSecTimeOriginal";
public static final String TAG_THUMBNAIL_IMAGE_LENGTH = "ThumbnailImageLength";
public static final String TAG_THUMBNAIL_IMAGE_WIDTH = "ThumbnailImageWidth";
public static final String TAG_TRANSFER_FUNCTION = "TransferFunction";
public static final String TAG_USER_COMMENT = "UserComment";
public static final String TAG_WHITE_POINT = "WhitePoint";
public static final String TAG_XMP = "Xmp";
public static final String TAG_X_RESOLUTION = "XResolution";
public static final String TAG_Y_CB_CR_COEFFICIENTS = "YCbCrCoefficients";
public static final String TAG_Y_CB_CR_POSITIONING = "YCbCrPositioning";
public static final String TAG_Y_CB_CR_SUB_SAMPLING = "YCbCrSubSampling";
public static final String TAG_Y_RESOLUTION = "YResolution";
```
- L (niche RAW/vendor keys): TAG_ORF_* (4), TAG_RW2_* (6), TAG_DNG_VERSION, TAG_DEFAULT_CROP_SIZE. The rest are H.
- methods: none.
- caveat: constants only stop NoSuchFieldError. The jhead JNI (`external/jhead/main.c:727`, `getAttributes`) emits a fixed key set (Make, Model, DateTime, FNumber, ISO, ...), so `getAttribute(TAG_ARTIST)` and most new tags still return null. Extending that key list is a native change and is outside this scan.
- cost: 0 methods, constants only.

### android.media.ImageReader -> frameworks/base/core/java/android/media/ImageReader.java   [L]
- constants: none.
- methods: `public void discardFreeBuffers()` | L | A10 doc: a memory hint only, the reader stays usable, so an empty body is the harmless default. Insert after `close()` (currently line 208).
```java
    // shortcut: no-op, frees nothing; upgrade if buffer trimming matters (needs a native hook)
    public void discardFreeBuffers() {
    }
```
- cost: +1 method in framework.jar.

### android.media.MediaCodec -> frameworks/base/media/java/android/media/MediaCodec.java   [H 2 / M 5 / L 2]
- constants: insert `BUFFER_FLAG_*` after line 157 (`BUFFER_FLAG_END_OF_STREAM`), and `CRYPTO_MODE_AES_CBC` plus `PARAMETER_KEY_*` after line 368 (`CRYPTO_MODE_AES_CTR`). Values verified in A10 source.
```java
public static final int BUFFER_FLAG_KEY_FRAME = 1;
public static final int BUFFER_FLAG_PARTIAL_FRAME = 8;
public static final int CRYPTO_MODE_AES_CBC = 2;
public static final String PARAMETER_KEY_VIDEO_BITRATE = "video-bitrate";
public static final String PARAMETER_KEY_REQUEST_SYNC_FRAME = "request-sync";
public static final String PARAMETER_KEY_SUSPEND = "drop-input-frames";
public static final String PARAMETER_KEY_SUSPEND_TIME = "drop-start-time-us";
public static final String PARAMETER_KEY_OFFSET_TIME = "time-offset-us";
public static final String PARAMETER_KEY_HDR10_PLUS_INFO = "hdr10-plus-info";
```
- prio: H = BUFFER_FLAG_KEY_FRAME, PARAMETER_KEY_VIDEO_BITRATE. M = BUFFER_FLAG_PARTIAL_FRAME, CRYPTO_MODE_AES_CBC, PARAMETER_KEY_REQUEST_SYNC_FRAME, PARAMETER_KEY_SUSPEND, PARAMETER_KEY_SUSPEND_TIME. L = PARAMETER_KEY_OFFSET_TIME, PARAMETER_KEY_HDR10_PLUS_INFO.
- The HDR10 key is `MediaFormat.KEY_HDR10_PLUS_INFO` in A10, and its value is `"hdr10-plus-info"` (A10 `MediaFormat.java:1005`). The literal is used here.
- methods: none. Our file already has a no-op `setParameters(Bundle)` stub (~line 969), so the `PARAMETER_KEY_*` values are read as keys and then ignored, which is the harmless default.

### android.media.MediaCodec.CryptoException -> frameworks/base/media/java/android/media/MediaCodec.java (existing nested class, line 319)   [M 9]
- constants: insert right after the class opening line 319. The class already has the `(int, String)` ctor and `getErrorCode()`, so no methods are needed.
```java
public static final int ERROR_NO_KEY = 1;
public static final int ERROR_KEY_EXPIRED = 2;
public static final int ERROR_RESOURCE_BUSY = 3;
public static final int ERROR_INSUFFICIENT_OUTPUT_PROTECTION = 4;
public static final int ERROR_SESSION_NOT_OPENED = 5;
public static final int ERROR_UNSUPPORTED_OPERATION = 6;
public static final int ERROR_INSUFFICIENT_SECURITY = 7;
public static final int ERROR_FRAME_TOO_LARGE = 8;
public static final int ERROR_LOST_STATE = 9;
```

### android.media.MediaCodecInfo.CodecCapabilities -> frameworks/base/media/java/android/media/MediaCodecInfo.java (nested class, line 47)   [H 2 / M 8 / L 5]
- constants: `COLOR_*` after line 94 (`COLOR_Format24BitABGR6666`). `FEATURE_*` anywhere in the class. The `isFeatureSupported(String)` stub already exists (~line 198) and returns false, which is the right default for the FEATURE_ keys. Hex values are the A10 source literals (same as the api file's decimal values).
```java
public static final int COLOR_Format32bitABGR8888 = 0x7F00A000;
public static final int COLOR_FormatRGBAFlexible = 0x7F36A888;
public static final int COLOR_FormatRGBFlexible = 0x7F36B888;
public static final int COLOR_FormatSurface = 0x7F000789;
public static final int COLOR_FormatYUV420Flexible = 0x7F420888;
public static final int COLOR_FormatYUV422Flexible = 0x7F422888;
public static final int COLOR_FormatYUV444Flexible = 0x7F444888;
public static final String FEATURE_AdaptivePlayback = "adaptive-playback";
public static final String FEATURE_SecurePlayback = "secure-playback";
public static final String FEATURE_TunneledPlayback = "tunneled-playback";
public static final String FEATURE_DynamicTimestamp = "dynamic-timestamp";
public static final String FEATURE_FrameParsing = "frame-parsing";
public static final String FEATURE_MultipleFrames = "multiple-frames";
public static final String FEATURE_PartialFrame = "partial-frame";
public static final String FEATURE_IntraRefresh = "intra-refresh";
```
- prio: H = COLOR_FormatSurface, COLOR_FormatYUV420Flexible. M = COLOR_Format32bitABGR8888, COLOR_FormatRGBAFlexible, COLOR_FormatRGBFlexible, COLOR_FormatYUV422Flexible, COLOR_FormatYUV444Flexible, FEATURE_AdaptivePlayback, FEATURE_SecurePlayback, FEATURE_TunneledPlayback. L = FEATURE_DynamicTimestamp, FEATURE_FrameParsing, FEATURE_MultipleFrames, FEATURE_PartialFrame, FEATURE_IntraRefresh.
- methods: none.

## SKIP
- android.media.MediaCas.EventListener (`m:onSessionEvent`): A10 declares it as a Java 8 `default` method. Our javac-7 dialect and ART 5.1 cannot carry a default body, and an abstract method would leave apps that only override `onEvent` incomplete. Our `MediaCas` is a stub that never fires session events, so apps lose no behaviour. Niche (CAS/DRM), L.

## Not checked
- The sketch and constants were not compiled (read-only scan, no javac or build run). They were checked by grep against our tree and A10 source only.
- Nothing was run on a device, so the ExifInterface read path above is from reading the jhead JNI code only.
