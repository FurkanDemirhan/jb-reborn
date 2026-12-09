/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package android.hardware.camera2;

import android.view.Surface;
import java.util.HashMap;
import java.util.HashSet;

/**
 * jbr [compat API 21], C36: camera2 request type. This platform has no camera2 HAL (CameraManager lists no cameras); the class
 * exists so camera libraries (CameraX) link. Keys generated from the Android 10 source (artifacts/scratch/c36/gen_camera2.py).
 * @hide
 */
public final class CaptureRequest {
    /** @hide */
    public static final class Key<T> {
        private final String mName;
        public Key(String name, Class<T> type) { mName = name; }
        public String getName() { return mName; }
        @Override public String toString() { return "CaptureRequest.Key(" + mName + ")"; }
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
    /** @hide */ public static final Key<Object> CONTROL_AF_MODE = new Key<Object>("android.control.afMode", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AF_REGIONS = new Key<Object>("android.control.afRegions", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AF_TRIGGER = new Key<Object>("android.control.afTrigger", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AWB_LOCK = new Key<Object>("android.control.awbLock", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AWB_MODE = new Key<Object>("android.control.awbMode", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_AWB_REGIONS = new Key<Object>("android.control.awbRegions", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_CAPTURE_INTENT = new Key<Object>("android.control.captureIntent", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_EFFECT_MODE = new Key<Object>("android.control.effectMode", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_MODE = new Key<Object>("android.control.mode", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_SCENE_MODE = new Key<Object>("android.control.sceneMode", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_VIDEO_STABILIZATION_MODE = new Key<Object>("android.control.videoStabilizationMode", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_POST_RAW_SENSITIVITY_BOOST = new Key<Object>("android.control.postRawSensitivityBoost", Object.class);
    /** @hide */ public static final Key<Object> CONTROL_ENABLE_ZSL = new Key<Object>("android.control.enableZsl", Object.class);
    /** @hide */ public static final Key<Object> EDGE_MODE = new Key<Object>("android.edge.mode", Object.class);
    /** @hide */ public static final Key<Object> FLASH_MODE = new Key<Object>("android.flash.mode", Object.class);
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
    /** @hide */ public static final Key<Object> LENS_OPTICAL_STABILIZATION_MODE = new Key<Object>("android.lens.opticalStabilizationMode", Object.class);
    /** @hide */ public static final Key<Object> NOISE_REDUCTION_MODE = new Key<Object>("android.noiseReduction.mode", Object.class);
    /** @hide */ public static final Key<Object> REQUEST_ID = new Key<Object>("android.request.id", Object.class);
    /** @hide */ public static final Key<Object> SCALER_CROP_REGION = new Key<Object>("android.scaler.cropRegion", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_EXPOSURE_TIME = new Key<Object>("android.sensor.exposureTime", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_FRAME_DURATION = new Key<Object>("android.sensor.frameDuration", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_SENSITIVITY = new Key<Object>("android.sensor.sensitivity", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_TEST_PATTERN_DATA = new Key<Object>("android.sensor.testPatternData", Object.class);
    /** @hide */ public static final Key<Object> SENSOR_TEST_PATTERN_MODE = new Key<Object>("android.sensor.testPatternMode", Object.class);
    /** @hide */ public static final Key<Object> SHADING_MODE = new Key<Object>("android.shading.mode", Object.class);
    /** @hide */ public static final Key<Object> STATISTICS_FACE_DETECT_MODE = new Key<Object>("android.statistics.faceDetectMode", Object.class);
    /** @hide */ public static final Key<Object> STATISTICS_HOT_PIXEL_MAP_MODE = new Key<Object>("android.statistics.hotPixelMapMode", Object.class);
    /** @hide */ public static final Key<Object> STATISTICS_LENS_SHADING_MAP_MODE = new Key<Object>("android.statistics.lensShadingMapMode", Object.class);
    /** @hide */ public static final Key<Object> STATISTICS_OIS_DATA_MODE = new Key<Object>("android.statistics.oisDataMode", Object.class);
    /** @hide */ public static final Key<Object> TONEMAP_CURVE_BLUE = new Key<Object>("android.tonemap.curveBlue", Object.class);
    /** @hide */ public static final Key<Object> TONEMAP_CURVE_GREEN = new Key<Object>("android.tonemap.curveGreen", Object.class);
    /** @hide */ public static final Key<Object> TONEMAP_CURVE_RED = new Key<Object>("android.tonemap.curveRed", Object.class);
    /** @hide */ public static final Key<Object> TONEMAP_CURVE = new Key<Object>("android.tonemap.curve", Object.class);
    /** @hide */ public static final Key<Object> TONEMAP_MODE = new Key<Object>("android.tonemap.mode", Object.class);
    /** @hide */ public static final Key<Object> TONEMAP_GAMMA = new Key<Object>("android.tonemap.gamma", Object.class);
    /** @hide */ public static final Key<Object> TONEMAP_PRESET_CURVE = new Key<Object>("android.tonemap.presetCurve", Object.class);
    /** @hide */ public static final Key<Object> LED_TRANSMIT = new Key<Object>("android.led.transmit", Object.class);
    /** @hide */ public static final Key<Object> BLACK_LEVEL_LOCK = new Key<Object>("android.blackLevel.lock", Object.class);
    /** @hide */ public static final Key<Object> REPROCESS_EFFECTIVE_EXPOSURE_FACTOR = new Key<Object>("android.reprocess.effectiveExposureFactor", Object.class);
    /** @hide */ public static final Key<Object> DISTORTION_CORRECTION_MODE = new Key<Object>("android.distortionCorrection.mode", Object.class);

    private final HashMap<Key<?>, Object> mValues;
    private final HashSet<Surface> mTargets;
    private final Object mTag;

    private CaptureRequest(HashMap<Key<?>, Object> values, HashSet<Surface> targets, Object tag) { mValues = values; mTargets = targets; mTag = tag; }

    @SuppressWarnings("unchecked")
    public <T> T get(Key<T> key) { return (T) mValues.get(key); }
    public Object getTag() { return mTag; }
    public boolean isReprocess() { return false; }

    /** @hide */
    public static final class Builder {
        private final HashMap<Key<?>, Object> mValues = new HashMap<Key<?>, Object>();
        private final HashSet<Surface> mTargets = new HashSet<Surface>();
        private Object mTag;
        /** @hide */ public Builder() { }
        public void addTarget(Surface outputTarget) { mTargets.add(outputTarget); }
        public void removeTarget(Surface outputTarget) { mTargets.remove(outputTarget); }
        public <T> void set(Key<T> key, T value) { mValues.put(key, value); }
        @SuppressWarnings("unchecked")
        public <T> T get(Key<T> key) { return (T) mValues.get(key); }
        public void setTag(Object tag) { mTag = tag; }
        public CaptureRequest build() { return new CaptureRequest(new HashMap<Key<?>, Object>(mValues), new HashSet<Surface>(mTargets), mTag); }
    }
}
