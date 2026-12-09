/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package android.hardware.camera2;

/**
 * jbr [compat API 21], C36: camera2 result type (link-only, see CaptureRequest).
 * @hide
 */
public class CaptureResult {
    /** @hide */
    public static final class Key<T> {
        private final String mName;
        public Key(String name, Class<T> type) { mName = name; }
        public String getName() { return mName; }
        @Override public String toString() { return "CaptureResult.Key(" + mName + ")"; }
        @Override public boolean equals(Object o) { return o instanceof Key && ((Key<?>) o).mName.equals(mName); }
        @Override public int hashCode() { return mName.hashCode(); }
    }
    /** @hide */ public static final Key<Object> COLOR_CORRECTION_MODE = new Key<Object>("android.colorCorrection.mode", Object.class);
    /** @hide */ public static final Key<Object> COLOR_CORRECTION_TRANSFORM = new Key<Object>("android.colorCorrection.transform", Object.class);
    /** @hide */ public static final Key<Object> COLOR_CORRECTION_GAINS = new Key<Object>("android.colorCorrection.gains", Object.class);
    /** @hide */ public static final Key<Object> COLOR_CORRECTION_ABERRATION_MODE = new Key<Object>("android.colorCorrection.aberrationMode", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AE_ANTIBANDING_MODE = new Key<Object>("android.control.aeAntibandingMode", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AE_EXPOSURE_COMPENSATION = new Key<Object>("android.control.aeExposureCompensation", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AE_LOCK = new Key<Object>("android.control.aeLock", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AE_MODE = new Key<Object>("android.control.aeMode", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AE_REGIONS = new Key<Object>("android.control.aeRegions", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AE_TARGET_FPS_RANGE = new Key<Object>("android.control.aeTargetFpsRange", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AE_PRECAPTURE_TRIGGER = new Key<Object>("android.control.aePrecaptureTrigger", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AE_STATE = new Key<Object>("android.control.aeState", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AF_MODE = new Key<Object>("android.control.afMode", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AF_REGIONS = new Key<Object>("android.control.afRegions", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AF_TRIGGER = new Key<Object>("android.control.afTrigger", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AF_STATE = new Key<Object>("android.control.afState", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AWB_LOCK = new Key<Object>("android.control.awbLock", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AWB_MODE = new Key<Object>("android.control.awbMode", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AWB_REGIONS = new Key<Object>("android.control.awbRegions", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_CAPTURE_INTENT = new Key<Object>("android.control.captureIntent", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AWB_STATE = new Key<Object>("android.control.awbState", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_EFFECT_MODE = new Key<Object>("android.control.effectMode", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_MODE = new Key<Object>("android.control.mode", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_SCENE_MODE = new Key<Object>("android.control.sceneMode", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_VIDEO_STABILIZATION_MODE = new Key<Object>("android.control.videoStabilizationMode", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_POST_RAW_SENSITIVITY_BOOST = new Key<Object>("android.control.postRawSensitivityBoost", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_ENABLE_ZSL = new Key<Object>("android.control.enableZsl", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AF_SCENE_CHANGE = new Key<Object>("android.control.afSceneChange", Object.class);
    /** @hide */ public static final Key<Object> EDGE_MODE = new Key<Object>("android.edge.mode", Object.class);
    /** @hide */ public static final Key<Object> FLASH_MODE = new Key<Object>("android.flash.mode", Object.class);
    /** @hide */ public static final Key<Object> FLASH_STATE = new Key<Object>("android.flash.state", Object.class);
    /** @hide */ public static final Key<Object> HOT_PIXEL_MODE = new Key<Object>("android.hotPixel.mode", Object.class);
    /** @hide */ public static final Key<Object> JPEG_GPS_LOCATION = new Key<Object>("android.jpeg.gpsLocation", Object.class);
    /** @hide */ public static final Key<Object> JPEG_GPS_COORDINATES = new Key<Object>("android.jpeg.gpsCoordinates", Object.class);
    /** @hide */ public static final Key<Object> JPEG_GPS_PROCESSING_METHOD = new Key<Object>("android.jpeg.gpsProcessingMethod", Object.class);
    /** @hide */ public static final Key<Object> JPEG_GPS_TIMESTAMP = new Key<Object>("android.jpeg.gpsTimestamp", Object.class);
    /** @hide */ public static final Key<Object> JPEG_ORIENTATION = new Key<Object>("android.jpeg.orientation", Object.class);
    /** @hide */ public static final Key<Object> JPEG_QUALITY = new Key<Object>("android.jpeg.quality", Object.class);
    /** @hide */ public static final Key<Object> JPEG_THUMBNAIL_QUALITY = new Key<Object>("android.jpeg.thumbnailQuality", Object.class);
    /** @hide */ public static final Key<Object> JPEG_THUMBNAIL_SIZE = new Key<Object>("android.jpeg.thumbnailSize", Object.class);
    /** @hide */ public static final Key<Object> LENS_APERTURE = new Key<Object>("android.lens.aperture", Object.class);
    /** @hide */ public static final Key<Object> LENS_FILTER_DENSITY = new Key<Object>("android.lens.filterDensity", Object.class);
    /** @hide */ public static final Key<Object> LENS_FOCAL_LENGTH = new Key<Object>("android.lens.focalLength", Object.class);
    /** @hide */ public static final Key<Object> LENS_FOCUS_DISTANCE = new Key<Object>("android.lens.focusDistance", Object.class);
    /** @hide */ public static final Key<Object> LENS_FOCUS_RANGE = new Key<Object>("android.lens.focusRange", Object.class);
    /** @hide */ public static final Key<Object> LENS_OPTICAL_STABILIZATION_MODE = new Key<Object>("android.lens.opticalStabilizationMode", Object.class);
    /** @hide */ public static final Key<Object> LENS_STATE = new Key<Object>("android.lens.state", Object.class);
    /** @hide */ public static final Key<Object> LENS_POSE_ROTATION = new Key<Object>("android.lens.poseRotation", Object.class);
    /** @hide */ public static final Key<Object> LENS_POSE_TRANSLATION = new Key<Object>("android.lens.poseTranslation", Object.class);
    /** @hide */ public static final Key<Object> LENS_INTRINSIC_CALIBRATION = new Key<Object>("android.lens.intrinsicCalibration", Object.class);
    /** @hide */ public static final Key<Object> LENS_RADIAL_DISTORTION = new Key<Object>("android.lens.radialDistortion", Object.class);
    /** @hide */ public static final Key<Object> LENS_DISTORTION = new Key<Object>("android.lens.distortion", Object.class);
    /** @hide */ public static final Key<Object> NOISE_REDUCTION_MODE = new Key<Object>("android.noiseReduction.mode", Object.class);
    /** @hide */ public static final Key<Object> QUIRKS_PARTIAL_RESULT = new Key<Object>("android.quirks.partialResult", Object.class);
    /** @hide */ public static final Key<Object> REQUEST_FRAME_COUNT = new Key<Object>("android.request.frameCount", Object.class);
    /** @hide */ public static final Key<Object> REQUEST_ID = new Key<Object>("android.request.id", Object.class);
    /** @hide */ public static final Key<Object> REQUEST_PIPELINE_DEPTH = new Key<Object>("android.request.pipelineDepth", Object.class);
    /** @hide */ public static final Key<Object> SCALER_CROP_REGION = new Key<Object>("android.scaler.cropRegion", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_EXPOSURE_TIME = new Key<Object>("android.sensor.exposureTime", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_FRAME_DURATION = new Key<Object>("android.sensor.frameDuration", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_SENSITIVITY = new Key<Object>("android.sensor.sensitivity", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_TIMESTAMP = new Key<Object>("android.sensor.timestamp", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_NEUTRAL_COLOR_POINT = new Key<Object>("android.sensor.neutralColorPoint", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_NOISE_PROFILE = new Key<Object>("android.sensor.noiseProfile", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_GREEN_SPLIT = new Key<Object>("android.sensor.greenSplit", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_TEST_PATTERN_DATA = new Key<Object>("android.sensor.testPatternData", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_TEST_PATTERN_MODE = new Key<Object>("android.sensor.testPatternMode", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_ROLLING_SHUTTER_SKEW = new Key<Object>("android.sensor.rollingShutterSkew", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_DYNAMIC_BLACK_LEVEL = new Key<Object>("android.sensor.dynamicBlackLevel", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_DYNAMIC_WHITE_LEVEL = new Key<Object>("android.sensor.dynamicWhiteLevel", Object.class);
    /** @hide */ public static final Key<Object> SHADING_MODE = new Key<Object>("android.shading.mode", Object.class);
    /** @hide */ public static final Key<Object> STATISTICS_FACE_DETECT_MODE = new Key<Object>("android.statistics.faceDetectMode", Object.class);
    /** @hide */ public static final Key<Object> STATISTICS_FACE_IDS = new Key<Object>("android.statistics.faceIds", Object.class);
    /** @hide */ public static final Key<Object> STATISTICS_FACE_LANDMARKS = new Key<Object>("android.statistics.faceLandmarks", Object.class);
    /** @hide */ public static final Key<Object> STATISTICS_FACE_RECTANGLES = new Key<Object>("android.statistics.faceRectangles", Object.class);
    /** @hide */ public static final Key<Object> STATISTICS_FACE_SCORES = new Key<Object>("android.statistics.faceScores", Object.class);
    /** @hide */ public static final Key<Object> STATISTICS_FACES = new Key<Object>("android.statistics.faces", Object.class);
    /** @hide */ public static final Key<Object> STATISTICS_LENS_SHADING_CORRECTION_MAP = new Key<Object>("android.statistics.lensShadingCorrectionMap", Object.class);
    /** @hide */ public static final Key<Object> STATISTICS_LENS_SHADING_MAP = new Key<Object>("android.statistics.lensShadingMap", Object.class);
    /** @hide */ public static final Key<Object> STATISTICS_PREDICTED_COLOR_GAINS = new Key<Object>("android.statistics.predictedColorGains", Object.class);
    /** @hide */ public static final Key<Object> STATISTICS_PREDICTED_COLOR_TRANSFORM = new Key<Object>("android.statistics.predictedColorTransform", Object.class);
    /** @hide */ public static final Key<Object> STATISTICS_SCENE_FLICKER = new Key<Object>("android.statistics.sceneFlicker", Object.class);
    /** @hide */ public static final Key<Object> STATISTICS_HOT_PIXEL_MAP_MODE = new Key<Object>("android.statistics.hotPixelMapMode", Object.class);
    /** @hide */ public static final Key<Object> STATISTICS_HOT_PIXEL_MAP = new Key<Object>("android.statistics.hotPixelMap", Object.class);
    /** @hide */ public static final Key<Object> STATISTICS_LENS_SHADING_MAP_MODE = new Key<Object>("android.statistics.lensShadingMapMode", Object.class);
    /** @hide */ public static final Key<Object> STATISTICS_OIS_DATA_MODE = new Key<Object>("android.statistics.oisDataMode", Object.class);
    /** @hide */ public static final Key<Object> STATISTICS_OIS_TIMESTAMPS = new Key<Object>("android.statistics.oisTimestamps", Object.class);
    /** @hide */ public static final Key<Object> STATISTICS_OIS_X_SHIFTS = new Key<Object>("android.statistics.oisXShifts", Object.class);
    /** @hide */ public static final Key<Object> STATISTICS_OIS_Y_SHIFTS = new Key<Object>("android.statistics.oisYShifts", Object.class);
    /** @hide */ public static final Key<Object> STATISTICS_OIS_SAMPLES = new Key<Object>("android.statistics.oisSamples", Object.class);
    /** @hide */ public static final Key<Object> TONEMAP_CURVE_BLUE = new Key<Object>("android.tonemap.curveBlue", Object.class);
    /** @hide */ public static final Key<Object> TONEMAP_CURVE_GREEN = new Key<Object>("android.tonemap.curveGreen", Object.class);
    /** @hide */ public static final Key<Object> TONEMAP_CURVE_RED = new Key<Object>("android.tonemap.curveRed", Object.class);
    /** @hide */ public static final Key<Object> TONEMAP_CURVE = new Key<Object>("android.tonemap.curve", Object.class);
    /** @hide */ public static final Key<Object> TONEMAP_MODE = new Key<Object>("android.tonemap.mode", Object.class);
    /** @hide */ public static final Key<Object> TONEMAP_GAMMA = new Key<Object>("android.tonemap.gamma", Object.class);
    /** @hide */ public static final Key<Object> TONEMAP_PRESET_CURVE = new Key<Object>("android.tonemap.presetCurve", Object.class);
    /** @hide */ public static final Key<Object> LED_TRANSMIT = new Key<Object>("android.led.transmit", Object.class);
    /** @hide */ public static final Key<Object> BLACK_LEVEL_LOCK = new Key<Object>("android.blackLevel.lock", Object.class);
    /** @hide */ public static final Key<Object> SYNC_FRAME_NUMBER = new Key<Object>("android.sync.frameNumber", Object.class);
    /** @hide */ public static final Key<Object> REPROCESS_EFFECTIVE_EXPOSURE_FACTOR = new Key<Object>("android.reprocess.effectiveExposureFactor", Object.class);
    /** @hide */ public static final Key<Object> LOGICAL_MULTI_CAMERA_ACTIVE_PHYSICAL_ID = new Key<Object>("android.logicalMultiCamera.activePhysicalId", Object.class);
    /** @hide */ public static final Key<Object> DISTORTION_CORRECTION_MODE = new Key<Object>("android.distortionCorrection.mode", Object.class);

    /** @hide */ protected CaptureResult() { }
    public <T> T get(Key<T> key) { return null; }
    public CaptureRequest getRequest() { return null; }
    public long getFrameNumber() { return 0; }
    public int getSequenceId() { return 0; }
}
