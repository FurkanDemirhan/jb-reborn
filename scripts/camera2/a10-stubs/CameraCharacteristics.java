/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.hardware.camera2;

/** jbr [compat API 21], hand-written: the key namespace only; this platform exposes no camera2 devices. */
public final class CameraCharacteristics {
    public static final class Key<T> {
        private final String mName;
        public Key(String name, Class<T> type) { mName = name; }
        public final String getName() { return mName; }
        @Override public String toString() { return mName; }
    }
    // jbr C36: remaining Android 10 key constants (link-only: no cameras on this platform)
    /** @hide */ public static final Key<Object> COLOR_CORRECTION_AVAILABLE_ABERRATION_MODES = new Key<Object>("android.colorCorrection.availableAberrationModes", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AE_AVAILABLE_ANTIBANDING_MODES = new Key<Object>("android.control.aeAvailableAntibandingModes", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AE_AVAILABLE_MODES = new Key<Object>("android.control.aeAvailableModes", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES = new Key<Object>("android.control.aeAvailableTargetFpsRanges", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AE_COMPENSATION_RANGE = new Key<Object>("android.control.aeCompensationRange", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AE_COMPENSATION_STEP = new Key<Object>("android.control.aeCompensationStep", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AF_AVAILABLE_MODES = new Key<Object>("android.control.afAvailableModes", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AVAILABLE_EFFECTS = new Key<Object>("android.control.availableEffects", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AVAILABLE_SCENE_MODES = new Key<Object>("android.control.availableSceneModes", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AVAILABLE_VIDEO_STABILIZATION_MODES = new Key<Object>("android.control.availableVideoStabilizationModes", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AWB_AVAILABLE_MODES = new Key<Object>("android.control.awbAvailableModes", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_MAX_REGIONS = new Key<Object>("android.control.maxRegions", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_MAX_REGIONS_AE = new Key<Object>("android.control.maxRegionsAe", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_MAX_REGIONS_AWB = new Key<Object>("android.control.maxRegionsAwb", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_MAX_REGIONS_AF = new Key<Object>("android.control.maxRegionsAf", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AVAILABLE_HIGH_SPEED_VIDEO_CONFIGURATIONS = new Key<Object>("android.control.availableHighSpeedVideoConfigurations", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AE_LOCK_AVAILABLE = new Key<Object>("android.control.aeLockAvailable", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AWB_LOCK_AVAILABLE = new Key<Object>("android.control.awbLockAvailable", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AVAILABLE_MODES = new Key<Object>("android.control.availableModes", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_POST_RAW_SENSITIVITY_BOOST_RANGE = new Key<Object>("android.control.postRawSensitivityBoostRange", Object.class);
    /** @hide */ public static final Key<Object> EDGE_AVAILABLE_EDGE_MODES = new Key<Object>("android.edge.availableEdgeModes", Object.class);
    /** @hide */ public static final Key<Object> HOT_PIXEL_AVAILABLE_HOT_PIXEL_MODES = new Key<Object>("android.hotPixel.availableHotPixelModes", Object.class);
    /** @hide */ public static final Key<Object> JPEG_AVAILABLE_THUMBNAIL_SIZES = new Key<Object>("android.jpeg.availableThumbnailSizes", Object.class);
    /** @hide */ public static final Key<Object> LENS_INFO_AVAILABLE_APERTURES = new Key<Object>("android.lens.info.availableApertures", Object.class);
    /** @hide */ public static final Key<Object> LENS_INFO_AVAILABLE_FILTER_DENSITIES = new Key<Object>("android.lens.info.availableFilterDensities", Object.class);
    /** @hide */ public static final Key<Object> LENS_INFO_AVAILABLE_FOCAL_LENGTHS = new Key<Object>("android.lens.info.availableFocalLengths", Object.class);
    /** @hide */ public static final Key<Object> LENS_INFO_AVAILABLE_OPTICAL_STABILIZATION = new Key<Object>("android.lens.info.availableOpticalStabilization", Object.class);
    /** @hide */ public static final Key<Object> LENS_INFO_HYPERFOCAL_DISTANCE = new Key<Object>("android.lens.info.hyperfocalDistance", Object.class);
    /** @hide */ public static final Key<Object> LENS_INFO_MINIMUM_FOCUS_DISTANCE = new Key<Object>("android.lens.info.minimumFocusDistance", Object.class);
    /** @hide */ public static final Key<Object> LENS_INFO_SHADING_MAP_SIZE = new Key<Object>("android.lens.info.shadingMapSize", Object.class);
    /** @hide */ public static final Key<Object> LENS_INFO_FOCUS_DISTANCE_CALIBRATION = new Key<Object>("android.lens.info.focusDistanceCalibration", Object.class);
    /** @hide */ public static final Key<Object> LENS_POSE_ROTATION = new Key<Object>("android.lens.poseRotation", Object.class);
    /** @hide */ public static final Key<Object> LENS_POSE_TRANSLATION = new Key<Object>("android.lens.poseTranslation", Object.class);
    /** @hide */ public static final Key<Object> LENS_INTRINSIC_CALIBRATION = new Key<Object>("android.lens.intrinsicCalibration", Object.class);
    /** @hide */ public static final Key<Object> LENS_RADIAL_DISTORTION = new Key<Object>("android.lens.radialDistortion", Object.class);
    /** @hide */ public static final Key<Object> LENS_POSE_REFERENCE = new Key<Object>("android.lens.poseReference", Object.class);
    /** @hide */ public static final Key<Object> LENS_DISTORTION = new Key<Object>("android.lens.distortion", Object.class);
    /** @hide */ public static final Key<Object> NOISE_REDUCTION_AVAILABLE_NOISE_REDUCTION_MODES = new Key<Object>("android.noiseReduction.availableNoiseReductionModes", Object.class);
    /** @hide */ public static final Key<Object> QUIRKS_USE_PARTIAL_RESULT = new Key<Object>("android.quirks.usePartialResult", Object.class);
    /** @hide */ public static final Key<Object> REQUEST_MAX_NUM_OUTPUT_STREAMS = new Key<Object>("android.request.maxNumOutputStreams", Object.class);
    /** @hide */ public static final Key<Object> REQUEST_MAX_NUM_OUTPUT_RAW = new Key<Object>("android.request.maxNumOutputRaw", Object.class);
    /** @hide */ public static final Key<Object> REQUEST_MAX_NUM_OUTPUT_PROC = new Key<Object>("android.request.maxNumOutputProc", Object.class);
    /** @hide */ public static final Key<Object> REQUEST_MAX_NUM_OUTPUT_PROC_STALLING = new Key<Object>("android.request.maxNumOutputProcStalling", Object.class);
    /** @hide */ public static final Key<Object> REQUEST_MAX_NUM_INPUT_STREAMS = new Key<Object>("android.request.maxNumInputStreams", Object.class);
    /** @hide */ public static final Key<Object> REQUEST_PIPELINE_MAX_DEPTH = new Key<Object>("android.request.pipelineMaxDepth", Object.class);
    /** @hide */ public static final Key<Object> REQUEST_PARTIAL_RESULT_COUNT = new Key<Object>("android.request.partialResultCount", Object.class);
    /** @hide */ public static final Key<Object> REQUEST_AVAILABLE_CAPABILITIES = new Key<Object>("android.request.availableCapabilities", Object.class);
    /** @hide */ public static final Key<Object> REQUEST_AVAILABLE_REQUEST_KEYS = new Key<Object>("android.request.availableRequestKeys", Object.class);
    /** @hide */ public static final Key<Object> REQUEST_AVAILABLE_RESULT_KEYS = new Key<Object>("android.request.availableResultKeys", Object.class);
    /** @hide */ public static final Key<Object> REQUEST_AVAILABLE_CHARACTERISTICS_KEYS = new Key<Object>("android.request.availableCharacteristicsKeys", Object.class);
    /** @hide */ public static final Key<Object> REQUEST_AVAILABLE_SESSION_KEYS = new Key<Object>("android.request.availableSessionKeys", Object.class);
    /** @hide */ public static final Key<Object> REQUEST_AVAILABLE_PHYSICAL_CAMERA_REQUEST_KEYS = new Key<Object>("android.request.availablePhysicalCameraRequestKeys", Object.class);
    /** @hide */ public static final Key<Object> REQUEST_CHARACTERISTIC_KEYS_NEEDING_PERMISSION = new Key<Object>("android.request.characteristicKeysNeedingPermission", Object.class);
    /** @hide */ public static final Key<Object> SCALER_AVAILABLE_FORMATS = new Key<Object>("android.scaler.availableFormats", Object.class);
    /** @hide */ public static final Key<Object> SCALER_AVAILABLE_JPEG_MIN_DURATIONS = new Key<Object>("android.scaler.availableJpegMinDurations", Object.class);
    /** @hide */ public static final Key<Object> SCALER_AVAILABLE_JPEG_SIZES = new Key<Object>("android.scaler.availableJpegSizes", Object.class);
    /** @hide */ public static final Key<Object> SCALER_AVAILABLE_MAX_DIGITAL_ZOOM = new Key<Object>("android.scaler.availableMaxDigitalZoom", Object.class);
    /** @hide */ public static final Key<Object> SCALER_AVAILABLE_PROCESSED_MIN_DURATIONS = new Key<Object>("android.scaler.availableProcessedMinDurations", Object.class);
    /** @hide */ public static final Key<Object> SCALER_AVAILABLE_PROCESSED_SIZES = new Key<Object>("android.scaler.availableProcessedSizes", Object.class);
    /** @hide */ public static final Key<Object> SCALER_AVAILABLE_INPUT_OUTPUT_FORMATS_MAP = new Key<Object>("android.scaler.availableInputOutputFormatsMap", Object.class);
    /** @hide */ public static final Key<Object> SCALER_AVAILABLE_STREAM_CONFIGURATIONS = new Key<Object>("android.scaler.availableStreamConfigurations", Object.class);
    /** @hide */ public static final Key<Object> SCALER_AVAILABLE_MIN_FRAME_DURATIONS = new Key<Object>("android.scaler.availableMinFrameDurations", Object.class);
    /** @hide */ public static final Key<Object> SCALER_AVAILABLE_STALL_DURATIONS = new Key<Object>("android.scaler.availableStallDurations", Object.class);
    /** @hide */ public static final Key<Object> SCALER_STREAM_CONFIGURATION_MAP = new Key<Object>("android.scaler.streamConfigurationMap", Object.class);
    /** @hide */ public static final Key<Object> SCALER_CROPPING_TYPE = new Key<Object>("android.scaler.croppingType", Object.class);
    /** @hide */ public static final Key<Object> SCALER_AVAILABLE_RECOMMENDED_STREAM_CONFIGURATIONS = new Key<Object>("android.scaler.availableRecommendedStreamConfigurations", Object.class);
    /** @hide */ public static final Key<Object> SCALER_AVAILABLE_RECOMMENDED_INPUT_OUTPUT_FORMATS_MAP = new Key<Object>("android.scaler.availableRecommendedInputOutputFormatsMap", Object.class);
    /** @hide */ public static final Key<Object> SCALER_MANDATORY_STREAM_COMBINATIONS = new Key<Object>("android.scaler.mandatoryStreamCombinations", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_INFO_ACTIVE_ARRAY_SIZE = new Key<Object>("android.sensor.info.activeArraySize", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_INFO_SENSITIVITY_RANGE = new Key<Object>("android.sensor.info.sensitivityRange", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_INFO_COLOR_FILTER_ARRANGEMENT = new Key<Object>("android.sensor.info.colorFilterArrangement", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_INFO_EXPOSURE_TIME_RANGE = new Key<Object>("android.sensor.info.exposureTimeRange", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_INFO_MAX_FRAME_DURATION = new Key<Object>("android.sensor.info.maxFrameDuration", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_INFO_PHYSICAL_SIZE = new Key<Object>("android.sensor.info.physicalSize", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_INFO_PIXEL_ARRAY_SIZE = new Key<Object>("android.sensor.info.pixelArraySize", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_INFO_WHITE_LEVEL = new Key<Object>("android.sensor.info.whiteLevel", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_INFO_TIMESTAMP_SOURCE = new Key<Object>("android.sensor.info.timestampSource", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_INFO_LENS_SHADING_APPLIED = new Key<Object>("android.sensor.info.lensShadingApplied", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_INFO_PRE_CORRECTION_ACTIVE_ARRAY_SIZE = new Key<Object>("android.sensor.info.preCorrectionActiveArraySize", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_REFERENCE_ILLUMINANT1 = new Key<Object>("android.sensor.referenceIlluminant1", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_REFERENCE_ILLUMINANT2 = new Key<Object>("android.sensor.referenceIlluminant2", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_CALIBRATION_TRANSFORM1 = new Key<Object>("android.sensor.calibrationTransform1", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_CALIBRATION_TRANSFORM2 = new Key<Object>("android.sensor.calibrationTransform2", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_COLOR_TRANSFORM1 = new Key<Object>("android.sensor.colorTransform1", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_COLOR_TRANSFORM2 = new Key<Object>("android.sensor.colorTransform2", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_FORWARD_MATRIX1 = new Key<Object>("android.sensor.forwardMatrix1", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_FORWARD_MATRIX2 = new Key<Object>("android.sensor.forwardMatrix2", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_BLACK_LEVEL_PATTERN = new Key<Object>("android.sensor.blackLevelPattern", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_MAX_ANALOG_SENSITIVITY = new Key<Object>("android.sensor.maxAnalogSensitivity", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_AVAILABLE_TEST_PATTERN_MODES = new Key<Object>("android.sensor.availableTestPatternModes", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_OPTICAL_BLACK_REGIONS = new Key<Object>("android.sensor.opticalBlackRegions", Object.class);
    /** @hide */ public static final Key<Object> SHADING_AVAILABLE_MODES = new Key<Object>("android.shading.availableModes", Object.class);
    /** @hide */ public static final Key<Object> STATISTICS_INFO_AVAILABLE_FACE_DETECT_MODES = new Key<Object>("android.statistics.info.availableFaceDetectModes", Object.class);
    /** @hide */ public static final Key<Object> STATISTICS_INFO_MAX_FACE_COUNT = new Key<Object>("android.statistics.info.maxFaceCount", Object.class);
    /** @hide */ public static final Key<Object> STATISTICS_INFO_AVAILABLE_HOT_PIXEL_MAP_MODES = new Key<Object>("android.statistics.info.availableHotPixelMapModes", Object.class);
    /** @hide */ public static final Key<Object> STATISTICS_INFO_AVAILABLE_LENS_SHADING_MAP_MODES = new Key<Object>("android.statistics.info.availableLensShadingMapModes", Object.class);
    /** @hide */ public static final Key<Object> STATISTICS_INFO_AVAILABLE_OIS_DATA_MODES = new Key<Object>("android.statistics.info.availableOisDataModes", Object.class);
    /** @hide */ public static final Key<Object> TONEMAP_MAX_CURVE_POINTS = new Key<Object>("android.tonemap.maxCurvePoints", Object.class);
    /** @hide */ public static final Key<Object> TONEMAP_AVAILABLE_TONE_MAP_MODES = new Key<Object>("android.tonemap.availableToneMapModes", Object.class);
    /** @hide */ public static final Key<Object> LED_AVAILABLE_LEDS = new Key<Object>("android.led.availableLeds", Object.class);
    /** @hide */ public static final Key<Object> INFO_VERSION = new Key<Object>("android.info.version", Object.class);
    /** @hide */ public static final Key<Object> SYNC_MAX_LATENCY = new Key<Object>("android.sync.maxLatency", Object.class);
    /** @hide */ public static final Key<Object> REPROCESS_MAX_CAPTURE_STALL = new Key<Object>("android.reprocess.maxCaptureStall", Object.class);
    /** @hide */ public static final Key<Object> DEPTH_AVAILABLE_DEPTH_STREAM_CONFIGURATIONS = new Key<Object>("android.depth.availableDepthStreamConfigurations", Object.class);
    /** @hide */ public static final Key<Object> DEPTH_AVAILABLE_DEPTH_MIN_FRAME_DURATIONS = new Key<Object>("android.depth.availableDepthMinFrameDurations", Object.class);
    /** @hide */ public static final Key<Object> DEPTH_AVAILABLE_DEPTH_STALL_DURATIONS = new Key<Object>("android.depth.availableDepthStallDurations", Object.class);
    /** @hide */ public static final Key<Object> DEPTH_DEPTH_IS_EXCLUSIVE = new Key<Object>("android.depth.depthIsExclusive", Object.class);
    /** @hide */ public static final Key<Object> DEPTH_AVAILABLE_RECOMMENDED_DEPTH_STREAM_CONFIGURATIONS = new Key<Object>("android.depth.availableRecommendedDepthStreamConfigurations", Object.class);
    /** @hide */ public static final Key<Object> DEPTH_AVAILABLE_DYNAMIC_DEPTH_STREAM_CONFIGURATIONS = new Key<Object>("android.depth.availableDynamicDepthStreamConfigurations", Object.class);
    /** @hide */ public static final Key<Object> DEPTH_AVAILABLE_DYNAMIC_DEPTH_MIN_FRAME_DURATIONS = new Key<Object>("android.depth.availableDynamicDepthMinFrameDurations", Object.class);
    /** @hide */ public static final Key<Object> DEPTH_AVAILABLE_DYNAMIC_DEPTH_STALL_DURATIONS = new Key<Object>("android.depth.availableDynamicDepthStallDurations", Object.class);
    /** @hide */ public static final Key<Object> LOGICAL_MULTI_CAMERA_PHYSICAL_IDS = new Key<Object>("android.logicalMultiCamera.physicalIds", Object.class);
    /** @hide */ public static final Key<Object> LOGICAL_MULTI_CAMERA_SENSOR_SYNC_TYPE = new Key<Object>("android.logicalMultiCamera.sensorSyncType", Object.class);
    /** @hide */ public static final Key<Object> DISTORTION_CORRECTION_AVAILABLE_MODES = new Key<Object>("android.distortionCorrection.availableModes", Object.class);
    /** @hide */ public static final Key<Object> HEIC_AVAILABLE_HEIC_STREAM_CONFIGURATIONS = new Key<Object>("android.heic.availableHeicStreamConfigurations", Object.class);
    /** @hide */ public static final Key<Object> HEIC_AVAILABLE_HEIC_MIN_FRAME_DURATIONS = new Key<Object>("android.heic.availableHeicMinFrameDurations", Object.class);
    /** @hide */ public static final Key<Object> HEIC_AVAILABLE_HEIC_STALL_DURATIONS = new Key<Object>("android.heic.availableHeicStallDurations", Object.class);
    public static final int LENS_FACING_FRONT = 0;
    public static final int LENS_FACING_BACK = 1;
    public static final int LENS_FACING_EXTERNAL = 2;
    public static final Key<Integer> LENS_FACING = new Key<Integer>("android.lens.facing", Integer.class);
    public static final Key<Boolean> FLASH_INFO_AVAILABLE = new Key<Boolean>("android.flash.info.available", Boolean.class);
    public static final Key<Integer> SENSOR_ORIENTATION = new Key<Integer>("android.sensor.orientation", Integer.class);
    public static final Key<Integer> INFO_SUPPORTED_HARDWARE_LEVEL = new Key<Integer>("android.info.supportedHardwareLevel", Integer.class);
    CameraCharacteristics() { }
    public <T> T get(Key<T> key) { return null; }
}
