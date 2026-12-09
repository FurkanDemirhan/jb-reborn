# bug-hunter — ok

Three real problems stand out in this batch: (1) GLThreadManager can block the camera request thread forever when EGL configuration throws, because the ConditionVariable is only opened on the success path; (2) the C74 Android 10 camera2 members were appended to CameraCaptureSession itself instead of StateCallback/CaptureCallback, so app overrides either never fire or fail to link; (3) legacy face-landmark conversion feeds leftEye into rightEye and mouth. Lower down: WifiNetworkSpecifier.Builder.build() returns null, Os returns null for statvfs/uname/readlink, and the software AndroidKeyStore is a per-process cache over one shared file.

## IMPORTANT [F1] overlay/jbr-compat-src/android/hardware/camera2/legacy/GLThreadManager.java:92
`                        mTextureRenderer.configureSurfaces(configure.surfaces);
                        mCaptureCollector = checkNotNull(configure.collector);
                        configure.conditi`
- fact: The MSG_NEW_CONFIGURATION handler opens the ConditionVariable only after configureSurfaces() and checkNotNull() succeeded; the surrounding catch (Exception) logs the failure and returns without opening it.
- why: The code shows the open() is not in a finally, and block() has no timeout. The failure path is fully visible in the supplied text.
- impact: Camera app hangs (ANR) on any EGL configuration error instead of receiving an error callback; all camera2 users of the LEGACY shim. (confidence 0.8, trap None)
```
sketch (GLThreadManager.handleMessage, MSG_NEW_CONFIGURATION):
    ConfigureHolder configure = (ConfigureHolder) msg.obj;
    try {
        mTextureRenderer.cleanupEGLContext();
        mTextureRenderer.configureSurfaces(configure.surfaces);
        mCaptureCollector = checkNotNull(configure.collector);
        mConfigured = true;
    } finally {
        configure.condition.open();   // always unblock setConfigurationAndWait
    }
    break;
```
- verify: grep -n 'condition' android/hardware/camera2/legacy/GLThreadManager.java, then force an EGL failure (or configure only an abandoned surface) in QEMU and watch the camera thread stop.

## IMPORTANT [F2] overlay/jbr-compat-src/android/hardware/camera2/CameraCaptureSession.java:720
`        public void onCaptureBufferLost(CameraCaptureSession session, CaptureRequest request, Surface target, long frameNumber) { }`
- fact: The three C74 members (onCaptureQueueEmpty, onSurfacePrepared, onCaptureBufferLost) are declared on the outer CameraCaptureSession after CaptureListener closes at line 714. In Android 10 onCaptureQueueEmpty belongs to StateCallback, and onSurfacePrepared/onCaptureBufferLost belong to CaptureCallback.
- why: Braces place the methods in the outer class, and the Android 10 API puts them in the nested callback classes.
- impact: API 24-29 camera apps using these callback methods: missing callbacks, or a NoSuchMethodError crash on super calls. (confidence 0.7, trap None)
```
sketch: move the members into the right nested classes
    // in StateCallback
    public void onCaptureQueueEmpty(CameraCaptureSession session) { }
    // in CaptureCallback
    public void onSurfacePrepared(CameraCaptureSession session, Surface surface) { }
    public void onCaptureBufferLost(CameraCaptureSession session, CaptureRequest request,
            Surface target, long frameNumber) { }
```
- verify: javap -classpath framework.jar 'android.hardware.camera2.CameraCaptureSession$CaptureCallback' | grep -E 'onCaptureBufferLost|onSurfacePrepared'; javap 'android.hardware.camera2.CameraCaptureSession$StateCallback' | grep onCaptureQueueEmpty

## IMPORTANT [F3] overlay/jbr-compat-src/android/hardware/camera2/legacy/ParameterUtils.java:928
`            rightEye = convertCameraPointToActiveArrayPoint(activeArray, zoomData,
                    leftEye, /*usePreviewCrop*/true);`
- fact: In convertFaceFromLegacy, leftEye is first replaced by its converted value (lines 925-926) and then rightEye and mouth are converted from leftEye instead of from face.rightEye/face.mouth (lines 927-930).
- why: The three calls are visible and only the first uses the matching source value.
- impact: Wrong camera2 Face metadata whenever persist.jbr.camera2 is enabled and STATISTICS_FACE_DETECT_MODE is on. (confidence 0.75, trap None)
```
sketch:
    leftEye  = convertCameraPointToActiveArrayPoint(activeArray, zoomData, leftEye,  true);
    rightEye = convertCameraPointToActiveArrayPoint(activeArray, zoomData, rightEye, true);
    mouth    = convertCameraPointToActiveArrayPoint(activeArray, zoomData, mouth,    true);
```
- verify: grep -n -A1 'rightEye = convertCameraPoint' android/hardware/camera2/legacy/ParameterUtils.java

## IMPORTANT [F5] overlay/jbr-compat-src/android/net/wifi/WifiNetworkSpecifier.java:18
`        public android.net.wifi.WifiNetworkSpecifier build() { return null; }`
- fact: Builder.build() returns null and the class CREATOR is null (line 10), although Android 10's build() is a pure factory that always returns a non-null specifier (and the class is parcelable).
- why: Returning null from a factory whose result is dereferenced immediately is the classic lying stub; even without working Wi-Fi selection the object must exist and the connection attempt should fail through the callback.
- impact: Apps using WifiNetworkSpecifier (device setup / smart home, API 29) crash or misbehave; no safe fallback path for them. (confidence 0.7, trap T8)
```
sketch: make it a real value object
    private final String mSsid;   // fields set by Builder
    public static final class Builder {
        private String mSsid;
        public Builder setSsid(String ssid) { mSsid = ssid; return this; }
        public WifiNetworkSpecifier build() { return new WifiNetworkSpecifier(mSsid); }
    }
    // + real writeToParcel/CREATOR (write fields, read them back)
    // the request then simply never connects if ConnectivityManager cannot honour it
```
- verify: grep -rn 'WifiNetworkSpecifier' corpus/ apps using it in QEMU and check whether it reaches setNetworkSpecifier with null.

## IMPORTANT [F6] overlay/jbr-compat-src/android/system/Os.java:98
`    public static android.system.StructStatVfs statvfs(String p0) throws android.system.ErrnoException { return null; }`
- fact: Several Os methods that the underlying 4.2.2 libcore does implement return a constant instead: statvfs/fstatvfs (line 28, 98) and uname (line 106) return null, readlink (line 74) returns null, poll (line 65) returns 0 without polling, and getpeername (line 36) returns null.
- why: The methods are I/O primitives with observable return values, not optional hardware; returning null/0 makes callers believe a different fact than Android 10.
- impact: Libraries checking disk space, resolving links or polling file descriptors crash or spin on this ROM; they work on Android 10. (confidence 0.75, trap T8)
```
sketch:
    public static StructStatVfs statvfs(String path) throws ErrnoException {
        try { return jbrVfs(libcore.io.Libcore.os.statvfs(path)); }
        catch (libcore.io.ErrnoException e) { throw jbrE("statvfs", e); }
    }
    public static String readlink(String path) throws ErrnoException {
        try { return libcore.io.Libcore.os.readlink(path); }
        catch (libcore.io.ErrnoException e) { throw jbrE("readlink", e); }
    }
```
- verify: grep -n 'return null;\|return 0;' overlay/jbr-compat-src/android/system/Os.java, then check which of those exist in libcore.io.Os of the tree.

## IMPORTANT [F7] overlay/jbr-compat-src/android/security/keystore/JbrAndroidKeyStore.java:88
`    private static Map<String, Entry> sEntries;`
- fact: The keystore is one file per app data dir, but entries() loads it once per process into a static map (lines 97-111) and save() rewrites the whole file from that cached map (lines 113-122) with no cross-process locking and no reload on change.
- why: The cache and the read-modify-write of a shared file without file locking are visible in the code; only multi-process apps hit it.
- impact: Lost or unreadable keys for apps that use the AndroidKeyStore from more than one process - data loss risk for encrypted preferences. (confidence 0.55, trap None)
```
sketch:
    static synchronized Map<String, Entry> entries() {
        File f = storeFile();
        if (sEntries == null || f.lastModified() != sLastModified) {
            sEntries = load(f);          // re-read when another process wrote
            sLastModified = f.lastModified();
        }
        return sEntries;
    }
    // and take a FileLock on f during load+save to avoid the lost-update race
```
- verify: Add a test with two processes creating a key each and check both survive; or grep for FileLock/rename usage in the class.

## MINOR [F4] overlay/jbr-compat-src/android/hardware/camera2/params/LensShadingMap.java:130
`        if (colorChannel < 0 || colorChannel > COUNT) {`
- fact: COUNT is 4 and valid channel indices are 0..3, but the check rejects only values above 4; copyGainFactors (line 201) validates 'destination.length + offset < getGainFactorCount()' instead of 'destination.length - offset'. TonemapCurve.copyColorCurve (line 238) uses the same '+ offset' pattern, while RggbChannelVector.copyTo uses the correct '- offset'.
- why: The bounds are off by one and the offset arithmetic is inverted relative to the documented contract.
- impact: Apps passing an out-of-range channel or a large offset get a crash from deep inside arraycopy or wrong pixel data instead of the documented exception; low likelihood but cheap to fix. (confidence 0.8, trap None)
```
sketch:
    if (colorChannel < 0 || colorChannel >= COUNT) {
        throw new IllegalArgumentException("colorChannel out of range");
    }
    // copyGainFactors / TonemapCurve.copyColorCurve:
    if (destination.length - offset < getGainFactorCount()) {
        throw new ArrayIndexOutOfBoundsException("destination too small to fit elements");
    }
```
- verify: grep -n 'COUNT)' android/hardware/camera2/params/LenshShadingMap.java android/hardware/camera2/params/TonemapCurve.java android/hardware/camera2/params/RggbChannelVector.java

### observations
- AudioAttributes.areHapticChannelsMuted() always returns true (Android default is false) and Builder.setHapticChannelsMuted is ignored.
- The C74 camera2 key stubs are Key<Object>; reading them throws IllegalArgumentException (tag absent) or UnsupportedOperationException (no marshaler for Object.class), never a value (T8).
- JbrJobScheduler arms AlarmManager with RTC (wall clock), so a clock change shifts pending jobs; Android uses elapsed time.
- MediaSession.jbrUpdateRcc() reads and writes mRcc/mRccIntent without mLock: concurrent setMetadata/setActive can register two RemoteControlClients or leak one.
- PackageInstaller sessions are never removed when the user cancels the install, so sSessions and the PACKAGE_ADDED receiver live for the process lifetime.
- CameraManager.registerAvailabilityCallback posts one runnable that unregisterAvailabilityCallback cannot cancel, so a callback may still fire after unregistering.
- SubscriptionManager.from() returns a new instance on every call; Android returns a singleton, so identity comparisons fail.
- UsageStatsManager.getAppStandbyBucket() returns 0, which is not one of the STANDBY_BUCKET_* constants.
- ShortcutManager keeps dynamic/pinned shortcuts in static maps keyed by shortcut id only (no package), so equal ids from two packages collide.
- ServiceWorkerWebSettings defaults differ from API 29: allowFileAccess defaults to false (API 29: true) and blockNetworkLoads to false (true without INTERNET permission).

### questions
- Does BaseBundle in this tree provide a public writeToParcel? PersistableBundle declares 'implements Parcelable' and defines describeContents but no writeToParcel; if BaseBundle does not supply it, the class cannot compile or be parceled, and JobInfo/JobParameters carry it.
- What is System.getProperty("java.io.tmpdir") in an app process on this ROM? FontFamily writes every res/font font there (line 84) - if it is /data/local/tmp or /tmp the write fails for app uids and all res/font fonts are silently dropped to the system fallback.
- Is persist.jbr.camera2 enabled in shipped images? If not, most of the camera2 code in this batch is dead and only matters when the property is turned on.
- Does NetworkRequest.Builder.setNetworkSpecifier(null) throw in this tree, or does it silently create a match-anything Wi-Fi request? That decides whether WifiNetworkSpecifier.Builder.build() returning null is a crash or a wrong-network bug.

### needs
- android/os/BaseBundle.java (4.2.2/5.1) to settle the PersistableBundle writeToParcel question
- frameworks/base NetworkRequest.java / ConnectivityManager backport to judge the WifiNetworkSpecifier null impact
- libcore Camera.Parameters to confirm getSupportedPreviewSizes returns a fresh list (LegacyMetadataMapper sorts it in place)
