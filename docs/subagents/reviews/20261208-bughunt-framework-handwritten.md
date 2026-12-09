# bug-hunter — ok

The most serious problems are in the hand-written Notification/backport glue (Notification.clone() NPEs when no actions were set), in Fragment (the API 23 onAttach(Context) is never called because 4.2's onAttach(Activity) does not forward, and requestPermissions never answers), and in TelephonyManager stubs that contradict sibling real getters (getPhoneCount()=0, getImei()=null while getDeviceId() works). | Three most important problems: Parcel's serialization stubs (readBoolean/writeBoolean, PersistableBundle, typed objects, Size) silently lose or corrupt IPC data; the API-21+ TextToSpeech overloads return SUCCESS without speaking, so apps on the modern API get no speech and no callback; MediaFormat's getters with defaults return 0/null instead of the stored value or the caller's default, which breaks media apps reading width/height/mime. | 1) jbr [C81] makes Instrumentation.validateNotAppThread() throw on every background thread. 2) WebViewClient's API 24+ overloads return false/null instead of delegating to the legacy overloads, so apps that override only the legacy methods stop working. 3) ContentProviderClient's API 19+ wrappers silently drop work (applyBatch) or return null instead of delegating.

## IMPORTANT [F1] aosp-art/frameworks/base/core/java/android/app/Notification.java:764
`that.actions = new Action[this.actions.length];`
- fact: actions has no initializer (line 603) and buildUnstyled() only fills it when mActions.size() > 0, so a Notification built without actions has actions == null; clone() dereferences it unconditionally (line 764-766), while the neighbouring extras block is null-guarded (line 759).
- why: The null default and the unguarded dereference are both visible in the same file. Android 10 only copies actions when present.
- impact: Crash (NPE) in the caller of Notification.clone(); every notification without action buttons is affected. (confidence 0.8, trap None)
```
// Notification.clone()
if (this.actions != null) {
    that.actions = new Action[this.actions.length];
    for (int i = 0; i < this.actions.length; i++) {
        that.actions[i] = this.actions[i] != null ? this.actions[i].clone() : null;
    }
}
```
- verify: grep -n "actions" aosp-art/frameworks/base/core/java/android/app/Notification.java ; or a tiny test: new Notification.Builder(ctx).build().clone()

## IMPORTANT [F2] aosp-art/frameworks/base/core/java/android/app/Fragment.java:1166
`    public void onAttach(Activity activity) {
        mCalled = true;
    }`
- fact: The 4.2 entry point onAttach(Activity) does not forward to the API 23 onAttach(Context), whose stub body (line 2022) is empty, and nothing in the file calls onAttach(Context).
- why: The missing forward is visible; only the caller (FragmentManagerImpl) is outside the material.
- impact: Fragment fields normally set in onAttach(Context) stay null: silent missing setup or NPE later (e.g. listener not registered). (confidence 0.65, trap None)
```
// Fragment.onAttach(Activity)
public void onAttach(Activity activity) {
    onAttach((android.content.Context) activity);
}

// onAttach(Context) stub body (real body via api-stubgen.impl, T6):
public void onAttach(android.content.Context p0) {
    mCalled = true;
}
```
- verify: grep -n "onAttach" aosp-art/frameworks/base/core/java/android/app/FragmentManagerImpl.java (expect onAttach(mActivity))

## IMPORTANT [F3] aosp-art/frameworks/base/core/java/android/app/Fragment.java:2072
`public void requestPermissions(String[] p0, int p1) {  }`
- fact: Fragment.requestPermissions is an empty stub and onRequestPermissionsResult (line 2062) is never invoked from anywhere in the file; Activity.requestPermissions (Activity.java:5332) in the same tree does compute grant results and call onRequestPermissionsResult.
- why: Same tree, two implementations of the same contract, one real and one dead. Permissions are install-time here so the result can be computed synchronously.
- impact: Feature deadlock in any app using android.app.Fragment.requestPermissions. (confidence 0.7, trap None)
```
public void requestPermissions(String[] permissions, int requestCode) {
    if (mActivity == null) return;
    int[] results = new int[permissions == null ? 0 : permissions.length];
    for (int i = 0; i < results.length; i++) {
        results[i] = mActivity.checkPermission(permissions[i],
                android.os.Process.myPid(), android.os.Process.myUid());
    }
    onRequestPermissionsResult(requestCode, permissions, results);
}
```
- verify: grep -n "requestPermissions" aosp-art/frameworks/base/core/java/android/app/Fragment.java aosp-art/frameworks/base/core/java/android/app/Activity.java

## IMPORTANT [F1] aosp-art/frameworks/base/core/java/android/os/Parcel.java:2337  (UNVERIFIED)
`public boolean readBoolean() { return false; }`
- fact: The API 29 serialization helpers are stubs: readBoolean() returns false while writeBoolean(boolean) is a no-op (line 2372); readSize()/readSizeF() return null while writeSize()/writeSizeF() write nothing (2357, 2362, 2387, 2392); readPersistableBundle()/readPersistableBundle(ClassLoader) return null while writePersistableBundle() writes nothing (2347, 2352, 2382); readTypedObject()/readParcelableList()/createTypedArrayMap()/createTypedSparseArray() return null/empty and the matching write methods drop their data (2367, 2342, 2327, 2332, 2377, 2402, 2397, 2407).
- why: These are exactly the T8 case: pure serialization functions that answer a constant. They are cheap to implement symmetrically on top of the existing writeInt/readInt, writeParcelable and Bundle framing.
- impact: Apps and framework code using PersistableBundle, Size, readBoolean or typed objects over Binder get silent data loss or NPE. (confidence 0.85, trap T8)
```
// sketch (Parcel.java)
public void writeBoolean(boolean v) { writeInt(v ? 1 : 0); }
public boolean readBoolean() { return readInt() != 0; }

public void writeSize(Size v) { writeInt(v.getWidth()); writeInt(v.getHeight()); }
public Size readSize() { return new Size(readInt(), readInt()); }

public <T extends Parcelable> void writeTypedObject(T v, int flags) {
    if (v == null) { writeInt(0); } else { writeInt(1); v.writeToParcel(this, flags); }
}
public <T> T readTypedObject(Parcelable.Creator<T> c) {
    return readInt() != 0 ? c.createFromParcel(this) : null;
}
// writePersistableBundle/readPersistableBundle: mirror Bundle (writeInt(-1) for null,
// else writeToParcel and rebuild from the (Parcel,int) constructor).
```
- verify: grep -n "readBoolean\|writePersistableBundle\|readSize" frameworks/base/core/java/android/os/Parcel.java

## IMPORTANT [F2] aosp-art/frameworks/base/media/java/android/media/TextToSpeech.java:1517
`public int speak(CharSequence p0, int p1, android.os.Bundle p2, String p3) { return 0; }`
- fact: speak(CharSequence, int, Bundle, String) returns SUCCESS (0) without contacting the engine; synthesizeToFile(CharSequence, Bundle, File, String) also returns 0 doing nothing (1522), addSpeech(CharSequence, String, int) returns 0 without adding (1457), addSpeech(CharSequence, File) returns 0 (1462) and addEarcon(String, File) returns 0 (1452). The legacy overloads they replace - speak(String, int, HashMap), synthesizeToFile(String, HashMap, String), addSpeech(String, String, int), addEarcon(String, String) - are implemented in this same file.
- why: Returning a success code for work that was not done is worse than an error code, and the working implementation is one delegation away (Bundle keys are the same strings getParams() already parses).
- impact: Every app using the API 21 TTS overloads: silent TTS, callbacks never delivered. (confidence 0.85, trap None)
```
// sketch
public int speak(CharSequence p0, int p1, Bundle p2, String p3) {
    HashMap<String, String> params = new HashMap<String, String>();
    if (p2 != null) {
        for (String key : p2.keySet()) {
            Object v = p2.get(key);
            if (v != null) params.put(key, v.toString());
        }
    }
    if (p3 != null) params.put(Engine.KEY_PARAM_UTTERANCE_ID, p3);
    return speak(p0.toString(), p1, params);
}
public int synthesizeToFile(CharSequence p0, Bundle p1, File p2, String p3) {
    HashMap<String, String> params = new HashMap<String, String>();
    if (p1 != null) { for (String key : p1.keySet()) { Object v = p1.get(key); if (v != null) params.put(key, v.toString()); } }
    if (p3 != null) params.put(Engine.KEY_PARAM_UTTERANCE_ID, p3);
    return synthesizeToFile(p0.toString(), params, p2.getAbsolutePath());
}
public int addSpeech(CharSequence p0, String p1, int p2) { return addSpeech(p0.toString(), p1, p2); }
public int addSpeech(CharSequence p0, File p1) { return addSpeech(p0.toString(), p1.getPath()); }
public int addEarcon(String p0, File p1) { return addEarcon(p0, p1.getPath()); }
```
- verify: grep -n "public int speak\|public int synthesizeToFile\|public int addSpeech\|public int addEarcon" frameworks/base/media/java/android/media/TextToSpeech.java

## IMPORTANT [F3] aosp-art/frameworks/base/media/java/android/media/TextToSpeech.java:1482
`public static int getMaxSpeechInputLength() { return 0; }`
- fact: The constant answers 0; Android returns 4000, the maximum text length accepted by a TTS engine.
- why: A wrong constant for a pure function that is documented to be 4000, with a hang as consequence.
- impact: Any app chunking text for TTS (long articles, e-book readers) can hang. (confidence 0.7, trap T8)
```
// sketch
public static int getMaxSpeechInputLength() { return 4000; }
```
- verify: grep -n "getMaxSpeechInputLength" frameworks/base/media/java/android/media/TextToSpeech.java

## IMPORTANT [F4] aosp-art/frameworks/base/media/java/android/media/MediaFormat.java:385  (UNVERIFIED)
`public int getInteger(String p0, int p1) { return 0; }`
- fact: The defaulting getters ignore both mMap and the caller's default: getInteger(name, def) returns 0 (385), getLong(name, def) returns 0 (395), getFloat(name, def) returns 0 (380), getString(name, def) returns null (410), getNumber(name[, def]) returns null (400, 405) and getKeys() returns an empty set (390) although mMap holds the values (the non-defaulting getInteger/getString read mMap correctly).
- why: The value and the default are both available; returning a constant is the T8 'stub of a pure function' failure and media code hits it on the normal path.
- impact: Media players, editors and thumbnailers using the defaulting getters. (confidence 0.85, trap T8)
```
// sketch
public int getInteger(String name, int def) {
    Object v = mMap.get(name);
    return v instanceof Integer ? (Integer) v : def;
}
public long getLong(String name, long def) {
    Object v = mMap.get(name);
    return v instanceof Long ? (Long) v : (v instanceof Integer ? ((Integer) v).longValue() : def);
}
public float getFloat(String name, float def) {
    Object v = mMap.get(name);
    return v instanceof Float ? (Float) v : (v instanceof Integer ? ((Integer) v).floatValue() : def);
}
public String getString(String name, String def) {
    Object v = mMap.get(name);
    return v instanceof String ? (String) v : def;
}
```
- verify: grep -n "getInteger(String p0, int p1)\|getString(String p0, String p1)" frameworks/base/media/java/android/media/MediaFormat.java

## IMPORTANT [F5] aosp-art/frameworks/base/media/java/android/media/AudioRecord.java:1009
`public int read(byte[] p0, int p1, int p2, int p3) { return 0; }`
- fact: The readMode overloads return 0 without reading: read(byte[], int, int, int) (1009), read(short[], int, int, int) (1014), read(float[], int, int, int) (1019) and read(ByteBuffer, int, int) (1024). The legacy read(byte[], int, int), read(short[], int, int) and read(ByteBuffer, int) are implemented natively.
- why: Blocking reads that return 0 forever are a hang, not a graceful 'feature absent'; the byte/short cases can simply delegate to the blocking legacy read and the float case can convert from short.
- impact: Audio recording apps using the readMode/float/ByteBuffer APIs. (confidence 0.75, trap None)
```
// sketch (1 == READ_NON_BLOCKING)
public int read(byte[] p0, int p1, int p2, int p3) {
    return p3 == 1 ? 0 : read(p0, p1, p2);
}
public int read(short[] p0, int p1, int p2, int p3) {
    return p3 == 1 ? 0 : read(p0, p1, p2);
}
public int read(float[] p0, int p1, int p2, int p3) {
    short[] tmp = new short[p2];
    int n = p3 == 1 ? 0 : read(tmp, 0, p2);
    for (int i = 0; i < n; i++) p0[p1 + i] = tmp[i] / 32768f;
    return n;
}
public int read(ByteBuffer p0, int p1, int p2) {
    return p2 == 1 ? 0 : read(p0, p1);
}
```
- verify: grep -n "public int read(" frameworks/base/media/java/android/media/AudioRecord.java

## IMPORTANT [F1] aosp-art/frameworks/base/core/java/android/app/Instrumentation.java:1718
`if (ActivityThread.currentActivityThread() != null) {`
- fact: validateNotAppThread() treats any non-null currentActivityThread() as the app main thread.
- why: The check relied on 4.2's ThreadLocal semantics; C81 changed that contract without updating this caller. Both sides of the failing path are visible in the supplied text.
- impact: App crash for any app using Instrumentation helpers from a non-main thread. (confidence 0.92, trap None)
```
sketch:
private final void validateNotAppThread() {
    if (Looper.myLooper() == Looper.getMainLooper()) {
        throw new RuntimeException(
            "This method can not be called from the main application thread");
    }
}
```
- verify: grep -n "currentActivityThread" -A3 aosp-art/frameworks/base/core/java/android/app/ActivityThread.java; grep -n "validateNotAppThread" -A5 aosp-art/frameworks/base/core/java/android/app/Instrumentation.java

## IMPORTANT [F2] aosp-art/frameworks/base/core/java/android/webkit/WebViewClient.java:370
`public boolean shouldOverrideUrlLoading(android.webkit.WebView p0, android.webkit.WebResourceRequest p1) { return false; }`
- fact: The API 24 overload returns false without consulting the older shouldOverrideUrlLoading(WebView, String). The shouldInterceptRequest(WebView, WebResourceRequest) stub at line 365 returns null in the same way.
- why: The new overloads are the ones WebView calls on modern content, and their default behaviour is a delegation contract, not an empty answer.
- impact: URL handling and resource interception break in browser-like apps and in-app WebViews that use the legacy overrides. (confidence 0.86, trap None)
```
sketch:
@Override
public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
    return shouldOverrideUrlLoading(view, request.getUrl().toString());
}
@Override
public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
    return shouldInterceptRequest(view, request.getUrl().toString());
}
```
- verify: Compare with ref/android-10/frameworks/base/core/java/android/webkit/WebViewClient.java; grep -n "shouldOverrideUrlLoading\|shouldInterceptRequest" aosp-art/frameworks/base/core/java/android/webkit/WebViewClient.java

## IMPORTANT [F3] aosp-art/frameworks/base/core/java/android/content/ContentProviderClient.java:346
`public android.content.ContentProviderResult[] applyBatch(String p0, java.util.ArrayList<android.content.ContentProviderOperation> p1) throws android.content.OperationApplicationException, android.os.`
- fact: applyBatch(String, ArrayList) returns an empty result array without calling the provider. The same pattern appears at lines 351, 366, 371, 376 and 381: call(String,String,String,Bundle), openFile(...,CancellationSignal), openAssetFile(...,CancellationSignal), openTypedAssetFile(...,CancellationSignal) and openTypedAssetFileDescriptor(...,CancellationSignal) return null or do nothing instead of delegating to the older overloads.
- why: These are compatibility wrappers around existing working methods; returning defaults drops the side effects the caller asked for.
- impact: Silent data loss for applyBatch callers; null-pointer or file-not-found failures for the open* callers. (confidence 0.9, trap None)
```
sketch:
public ContentProviderResult[] applyBatch(String authority,
        ArrayList<ContentProviderOperation> operations)
        throws OperationApplicationException, RemoteException {
    return applyBatch(operations);
}
public AssetFileDescriptor openAssetFile(Uri uri, String mode,
        CancellationSignal signal) throws FileNotFoundException, RemoteException {
    return openAssetFile(uri, mode);
}
public Bundle call(String authority, String method, String arg, Bundle extras)
        throws RemoteException {
    return call(method, arg, extras);
}
```
- verify: grep -n "applyBatch\|openAssetFile\|openTypedAssetFile" aosp-art/frameworks/base/core/java/android/content/ContentProviderClient.java

## IMPORTANT [F4] aosp-art/frameworks/base/core/java/android/os/ParcelFileDescriptor.java:560
`public static android.os.ParcelFileDescriptor[] createReliablePipe() throws java.io.IOException { return new android.os.ParcelFileDescriptor[0]; }`
- fact: createReliablePipe() returns an empty array. createSocketPair() (line 570) and createReliableSocketPair() (line 565) do the same.
- why: This is not a benign hardware default: the API's primary contract is to return two usable descriptors.
- impact: Immediate crash or silent failure for apps using reliable pipes or socket pairs (file transfer, media, inter-process helpers). (confidence 0.95, trap None)
```
sketch:
public static ParcelFileDescriptor[] createReliablePipe() throws IOException {
    // best available fallback: a normal pipe (no error reporting)
    return createPipe();
}
```
- verify: grep -n "createReliablePipe\|createSocketPair" aosp-art/frameworks/base/core/java/android/os/ParcelFileDescriptor.java

## IMPORTANT [F5] aosp-art/frameworks/base/core/java/android/content/pm/PackageInfo.java:355
`public long getLongVersionCode() { return 0; }`
- fact: getLongVersionCode() always returns 0; setLongVersionCode(long) at line 360 is a no-op.
- why: This is a pure function with a computable answer, exactly the T8 case where a default stub is wrong.
- impact: Wrong version decisions in apps that use PackageInfo.getLongVersionCode(). (confidence 0.95, trap T8)
```
sketch:
public long getLongVersionCode() {
    return ((long) versionCode) & 0xffffffffL;
}
public void setLongVersionCode(long code) {
    versionCode = (int) code;
}
```
- verify: grep -n "getLongVersionCode\|setLongVersionCode" aosp-art/frameworks/base/core/java/android/content/pm/PackageInfo.java

## IMPORTANT [F6] aosp-art/frameworks/base/telephony/java/android/telephony/PhoneNumberUtils.java:2626
`public static boolean isLocalEmergencyNumber(android.content.Context p0, String p1) { return false; }`
- fact: The API 29 overload returns false instead of using the existing isLocalEmergencyNumber(String, Context) implementation at line 1746.
- why: The older implementation is present in the same file; the new overload is a pure delegation that was stubbed out.
- impact: Emergency-number detection is wrong for apps that use the API 29 overload. (confidence 0.9, trap None)
```
sketch:
public static boolean isLocalEmergencyNumber(Context context, String number) {
    return isLocalEmergencyNumber(number, context);
}
```
- verify: grep -n "isLocalEmergencyNumber" aosp-art/frameworks/base/telephony/java/android/telephony/PhoneNumberUtils.java

## IMPORTANT [F7] aosp-art/frameworks/base/core/java/android/os/Environment.java:725
`public static boolean isExternalStorageLegacy() { return false; }`
- fact: isExternalStorageLegacy() and isExternalStorageLegacy(File) (line 730) always return false, and getExternalStorageState(File) (line 710) returns null.
- why: The value is not hardware-dependent; it follows from the platform's storage model, which is legacy on this ROM.
- impact: Apps may refuse to use external storage, show the wrong picker, or crash on the null state. (confidence 0.8, trap None)
```
sketch:
public static boolean isExternalStorageLegacy() {
    return true;
}
public static boolean isExternalStorageLegacy(File file) {
    return true;
}
public static String getExternalStorageState(File file) {
    return getExternalStorageState();
}
```
- verify: grep -n "isExternalStorageLegacy\|getExternalStorageState(java.io.File" aosp-art/frameworks/base/core/java/android/os/Environment.java

## IMPORTANT [F8] aosp-art/frameworks/base/graphics/java/android/graphics/Path.java:739
`            if (path1.isEmpty() || path2.isEmpty() || !RectF.intersects(b1, b2)) {
                reset();
                return true;`
- fact: The empty-intersection early exit clears this path and returns true; the final return at line 815 is also unconditional true.
- why: The return value is part of the API contract and is independent of the rasterisation approximation.
- impact: Wrong intersection decisions in drawing, hit-testing and geometry code. (confidence 0.86, trap None)
```
sketch:
if (path1.isEmpty() || path2.isEmpty() || !RectF.intersects(b1, b2)) {
    reset();
    return false;
}
...
set(out);
return !isEmpty();
```
- verify: Write a small test: p1.addRect(0,0,10,10); p2.addRect(20,20,30,30); assert p1.op(p2, Op.INTERSECT) == false

## IMPORTANT [F9] aosp-art/frameworks/base/core/java/android/app/ActivityThread.java:4210
`int level = android.os.SystemProperties.getInt("persist.jbr.store_sdk_level", 27);`
- fact: The store SDK override defaults to 27. The method's own comment at line 4203 says the default is 29, and the project's compatibility ceiling is 29.
- why: The code and its documentation disagree, and the lower value directly reduces app compatibility.
- impact: F-Droid/Obtainium-style clients filter out valid API 28-29 apps by default. (confidence 0.78, trap None)
```
sketch:
int level = android.os.SystemProperties.getInt("persist.jbr.store_sdk_level", 29);
```
- verify: grep -n "persist.jbr.store_sdk_level" aosp-art/frameworks/base/core/java/android/app/ActivityThread.java

## IMPORTANT [F10] aosp-art/frameworks/base/core/java/android/content/Intent.java:6999
`public void removeFlags(int p0) {  }`
- fact: removeFlags(int) does nothing.
- why: This is a pure state mutation with an obvious implementation; the no-op is not a hardware default.
- impact: Unexpected URI grants or activity/task flags in apps that use removeFlags. (confidence 0.96, trap T8)
```
sketch:
public void removeFlags(int flags) {
    mFlags &= ~flags;
}
```
- verify: grep -n "removeFlags" aosp-art/frameworks/base/core/java/android/content/Intent.java

## IMPORTANT [F11] aosp-art/frameworks/base/core/java/android/app/Dialog.java:832
`mActionBar.dispatchMenuVisibilityChanged(true);`
- fact: onMenuOpened() calls mActionBar without a null check; the jbr-compat catch in show() (lines 269-273) explicitly leaves mActionBar null when an AppCompat/Material theme requests an action bar that the 4.2 decor cannot provide. onPanelClosed() at line 849 has the same call.
- why: The new catch introduced a null state that the surrounding original code did not expect.
- impact: Dialog crash on menu open/close with action-bar-requesting compat themes. (confidence 0.62, trap None)
```
sketch:
if (mActionBar != null) {
    mActionBar.dispatchMenuVisibilityChanged(true);
}
...
if (mActionBar != null) {
    mActionBar.dispatchMenuVisibilityChanged(false);
}
```
- verify: grep -n "mActionBar" aosp-art/frameworks/base/core/java/android/app/Dialog.java

## MINOR [F4] aosp-art/frameworks/base/telephony/java/android/telephony/TelephonyManager.java:1507
`public int getPhoneCount() { return 0; }`
- fact: Generated stubs return impossible or contradictory values: getPhoneCount()=0 (line 1507), getImei()/getMeid() return null (1457, 1477) although getDeviceId() (line 202) queries the real phone service, getDataNetworkType()=0 (1422) while getNetworkType() (line 581) is real, getSimState(int)=0 (1547) while getSimState() (736) is real.
- why: The real data is available in the same object for the sibling getters, so the constants are not a hardware-absence default.
- impact: Phone/SIM features silently disabled, device-id based licence or analytics code sees 'no device'. (confidence 0.75, trap None)
```
// bodies via api-stubgen.impl (T6)
public int getPhoneCount() { return 1; }
public String getImei() { return getDeviceId(); }
public String getMeid() { return getDeviceId(); }
public int getDataNetworkType() { return getNetworkType(); }
```
- verify: grep -n "getPhoneCount\|getImei\|getDataNetworkType" aosp-art/frameworks/base/telephony/java/android/telephony/TelephonyManager.java

## MINOR [F5] aosp-art/frameworks/base/core/java/android/view/View.java:14114
`    public void setBackgroundTintList(android.content.res.ColorStateList tint) {
        mJbrBackgroundTint = tint;
        applyJbrBackgroundTint();
    }`
- fact: The tint is applied once as a ColorFilter computed from the current drawable state (applyJbrBackgroundTint, line 14125) and only from setBackgroundTintList/setBackgroundTintMode; setBackgroundDrawable (14668) and drawableStateChanged do not re-apply it.
- why: Two call sites only, and the state that the filter was computed from changes constantly afterwards.
- impact: Visual only: pressed/disabled feedback and post-setBackground tint are lost (e.g. Material-ish buttons). (confidence 0.6, trap None)
```
@Override
protected void drawableStateChanged() {
    super.drawableStateChanged();
    applyJbrBackgroundTint();
}

// at the end of setBackgroundDrawable(...) after mBackground = background;
applyJbrBackgroundTint();
```
- verify: grep -n "applyJbrBackgroundTint" aosp-art/frameworks/base/core/java/android/view/View.java

## MINOR [F6] aosp-art/frameworks/base/media/java/android/media/MediaPlayer.java:2761
`public void setDataSource(android.content.res.AssetFileDescriptor p0) throws java.io.IOException, java.lang.IllegalArgumentException, java.lang.IllegalStateException {  }`
- fact: The AssetFileDescriptor overload is a no-op, although the 4.2 fd overload setDataSource(FileDescriptor, long, long) exists in the same class (line 989).
- why: The real 4.2 primitive is right there, so this is a fixable stub, not an absent feature.
- impact: Apps playing raw resources or content-provider fds through this API fail to play. (confidence 0.7, trap None)
```
public void setDataSource(android.content.res.AssetFileDescriptor afd)
        throws java.io.IOException, java.lang.IllegalArgumentException, java.lang.IllegalStateException {
    if (afd == null) throw new IllegalArgumentException("afd is null");
    long len = afd.getDeclaredLength();
    setDataSource(afd.getFileDescriptor(), afd.getStartOffset(),
            len < 0 ? 0x7ffffffffffffffL : len);
}
```
- verify: grep -n "AssetFileDescriptor" aosp-art/frameworks/base/media/java/android/media/MediaPlayer.java

## MINOR [F7] aosp-art/frameworks/base/media/java/android/media/MediaCodec.java:919
`public void releaseOutputBuffer(int p0, long p1) {  }`
- fact: The API 21 timestamp overload does nothing, while the boolean overload (line 573) is native and returns the buffer to the codec.
- why: Release is a resource hand-back, not a feature-absent query, so a no-op is the worst possible default.
- impact: Stall/deadlock of playback for apps that use the timestamp variant. (confidence 0.55, trap None)
```
public void releaseOutputBuffer(int p0, long p1) {
    releaseOutputBuffer(p0, true);   // timestamp is only a hint; render now
}
```
- verify: grep the decompiled corpus apps for releaseOutputBuffer with a long argument; drop if none use it

## MINOR [F8] aosp-art/frameworks/base/core/java/android/app/Notification.java:1738
`n.category = n.extras.getString("jbr.category");   // jbr [C91]`
- fact: category is assigned only here; writeToParcel/Notification(Parcel) (lines 782-868 and 651-705) do not carry it and clone() (708-773) does not copy it.
- why: The C91 filter presumably runs in the system process on the unparcelled notification, where the field is freshly defaulted.
- impact: Category-based notification filtering silently does nothing unless the consumer reads extras. (confidence 0.55, trap None)
```
// writeToParcel:   parcel.writeString(category);
// Notification(Parcel):   category = parcel.readString();
// clone():   that.category = this.category;
```
- verify: grep -n "category" aosp-art/frameworks/base/services/java/com/android/server/NotificationManagerService.java

## MINOR [F6] aosp-art/frameworks/base/core/java/android/hardware/SensorManager.java:1511
`public boolean registerListener(android.hardware.SensorEventListener p0, android.hardware.Sensor p1, int p2, int p3, android.os.Handler p4) { return false; }`
- fact: registerListener(listener, sensor, rate, maxLatency, handler) returns false (1511) and registerListener(listener, sensor, rate, maxLatency) returns false (1506), while registerListener(listener, sensor, rate, handler) is implemented (621). getDefaultSensor(int, boolean) returns null (1481) although getDefaultSensor(int) is implemented (427).
- why: The working implementations exist next door; ignoring the batching hint is exactly what the 4.2.2 HAL does anyway.
- impact: Sensor-driven apps using the API 19/21 overloads. (confidence 0.7, trap None)
```
// sketch
public boolean registerListener(SensorEventListener l, Sensor s, int rate, int maxLatency, Handler h) {
    return registerListener(l, s, rate, h);   // batching is not supported
}
public boolean registerListener(SensorEventListener l, Sensor s, int rate, int maxLatency) {
    return registerListener(l, s, rate, null);
}
public Sensor getDefaultSensor(int type, boolean wakeUp) {
    return getDefaultSensor(type);   // no wake-up variants on this HAL
}
```
- verify: grep -n "registerListener(android.hardware.SensorEventListener p0, android.hardware.Sensor p1, int p2, int p3" frameworks/base/core/java/android/hardware/SensorManager.java

## MINOR [F7] aosp-art/frameworks/base/core/java/android/content/res/Resources.java:708
`public int getColor(int id, Theme theme) throws NotFoundException { return getColor(id); }`
- fact: getColor(int, Theme) drops the theme and calls getColor(int), which reads a string-valued colour with loadColorStateList(mTmpValue, id) (line 814) - not the jbrLoadColorStateList wrapper used by getColorStateList(int) (841) and getColorStateList(int, Theme) (717).
- why: Two entry points for the same resource behave differently; delegating to the themed ColorStateList is one line and matches Android 23+.
- impact: Apps inflating themed colour resources through getColor(). (confidence 0.65, trap None)
```
// sketch
public int getColor(int id, Theme theme) throws NotFoundException {
    return getColorStateList(id, theme).getDefaultColor();
}
public int getColor(int id) throws NotFoundException {
    synchronized (mTmpValue) {
        TypedValue value = mTmpValue;
        getValue(id, value, true);
        if (value.type >= TypedValue.TYPE_FIRST_INT && value.type <= TypedValue.TYPE_LAST_INT) return value.data;
        if (value.type == TypedValue.TYPE_STRING) return jbrLoadColorStateList(value, id, null).getDefaultColor();
        throw new NotFoundException("Resource ID #0x" + Integer.toHexString(id) + " type #0x" + Integer.toHexString(value.type) + " is not valid");
    }
}
```
- verify: grep -n "getColor(int id, Theme theme)\|loadColorStateList(mTmpValue, id)" frameworks/base/core/java/android/content/res/Resources.java

## MINOR [F8] aosp-art/frameworks/base/graphics/java/android/graphics/drawable/Drawable.java:610
`private void applyJbrTint() {`
- fact: setTint/setTintList/setTintMode resolve the ColorStateList once with getColorForState(getState(), ...) and install a PorterDuffColorFilter (610-617). setState (464) only calls onStateChange; nothing re-runs applyJbrTint, and no drawable on this platform overrides onStateChange to re-tint.
- why: The tint is cached at set time instead of being derived from the current state at draw/state-change time; overriding setState (or onStateChange) in Drawable fixes every subclass at once.
- impact: Any app using Drawable.setTintList with a state list (buttons, checkable items, AndroidX widgets). (confidence 0.6, trap None)
```
// sketch (Drawable.java)
@Override
public boolean setState(int[] stateSet) {
    boolean changed = super.setState(stateSet);
    if (mJbrTintList != null) applyJbrTint();
    return changed;
}
```
- verify: grep -n "applyJbrTint\|setState(final int\[\] stateSet)" frameworks/base/graphics/java/android/graphics/drawable/Drawable.java

## MINOR [F9] aosp-art/frameworks/base/graphics/java/android/graphics/drawable/GradientDrawable.java:1399
`public int getShape() { return 0; }`
- fact: Getters answer constants although mGradientState holds the values: getShape() 0 (1399), getGradientType() 0 (1384), getCornerRadius() 0 (1364), getCornerRadii() empty (1359), getColors() empty (1354), getGradientCenterX/Y() 0 (1369, 1374), getGradientRadius() 0 (1379), getInnerRadius()/Ratio() 0 (1389, 1394), getThickness()/Ratio() 0 (1404, 1409), getUseLevel() false (1414). setColors(int[], float[]) is a no-op (1424) and setStroke(int, ColorStateList) / setPadding(int...) do nothing (1444, 1439).
- why: The state is in the same object; these are pure getters/setters that answer wrong. setColors(int[], float[]) can be implemented with the existing GradientState fields.
- impact: Apps that inspect or programmatically rebuild shape drawables. (confidence 0.7, trap T8)
```
// sketch
public int getShape() { return mGradientState.mShape; }
public int getGradientType() { return mGradientState.mGradient; }
public float getCornerRadius() { return mGradientState.mRadius; }
public float[] getCornerRadii() { return mGradientState.mRadiusArray; }
public int[] getColors() { return mGradientState.mColors; }
public float getGradientCenterX() { return mGradientState.mCenterX; }
public float getGradientCenterY() { return mGradientState.mCenterY; }
public void setColors(int[] c, float[] pos) {
    mGradientState.setColors(c);
    mGradientState.mPositions = pos;
    mRectIsDirty = true;
    invalidateSelf();
}
```
- verify: grep -n "public int getShape()\|public void setColors(int\[\] p0, float\[\] p1)" frameworks/base/graphics/java/android/graphics/drawable/GradientDrawable.java

## MINOR [F10] aosp-art/frameworks/base/media/java/android/media/MediaRecorder.java:1162  (UNVERIFIED)
`public void setOutputFile(java.io.File p0) {  }`
- fact: setOutputFile(File) (API 26) does nothing, so mPath and mFd stay null and prepare() throws IOException("No valid output file") (line 673). getMetrics() returns null (1112) while Android returns a (possibly empty) PersistableBundle, and MetricsConstants is present in the same file.
- why: The File overload is a one-line delegation to the working String overload, and getMetrics can return an empty bundle instead of null.
- impact: Recording apps using the File overload or metrics. (confidence 0.75, trap None)
```
// sketch
public void setOutputFile(File p0) { setOutputFile(p0.getAbsolutePath()); }
public PersistableBundle getMetrics() { return new PersistableBundle(); }
```
- verify: grep -n "setOutputFile(java.io.File p0)\|public android.os.PersistableBundle getMetrics" frameworks/base/media/java/android/media/MediaRecorder.java

## MINOR [F11] aosp-art/frameworks/base/core/java/android/accessibilityservice/AccessibilityService.java:773
`public android.accessibilityservice.AccessibilityService.MagnificationController getMagnificationController() { return null; }`
- fact: getMagnificationController() and getSoftKeyboardController() (778) return null, although the no-op controller classes MagnificationController and SoftKeyboardController are defined in the same file (707, 728). getAccessibilityButtonController()/getFingerprintGestureController() also return null (763, 768).
- why: The classes already exist; returning a cached instance is two lines and matches the Android nullability contract.
- impact: Accessibility services (TalkBack-like apps) and any app subclassing AccessibilityService. (confidence 0.7, trap None)
```
// sketch
private MagnificationController mMagnificationController;
private SoftKeyboardController mSoftKeyboardController;
public MagnificationController getMagnificationController() {
    if (mMagnificationController == null) mMagnificationController = new MagnificationController();
    return mMagnificationController;
}
public SoftKeyboardController getSoftKeyboardController() {
    if (mSoftKeyboardController == null) mSoftKeyboardController = new SoftKeyboardController();
    return mSoftKeyboardController;
}
```
- verify: grep -n "getMagnificationController\|getSoftKeyboardController" frameworks/base/core/java/android/accessibilityservice/AccessibilityService.java

## MINOR [F12] aosp-art/frameworks/base/core/java/android/os/storage/StorageManager.java:753
`public static final java.util.UUID UUID_DEFAULT = null;`
- fact: UUID_DEFAULT is null, yet getUuidForPath(File) in the same file returns UUID.fromString("41217664-9172-527a-b3d5-edabb50a7d69") with a comment naming it StorageManager.UUID_DEFAULT (713). getPrimaryStorageVolume() also returns null (693) although getPrimaryVolume() is implemented (599).
- why: The real values are already computed in the same class, so the constants contradict the code next to them.
- impact: Apps dealing with volumes, OBBs or per-volume paths. (confidence 0.6, trap T8)
```
// sketch
public static final java.util.UUID UUID_DEFAULT =
        java.util.UUID.fromString("41217664-9172-527a-b3d5-edabb50a7d69");
public StorageVolume getPrimaryStorageVolume() { return getPrimaryVolume(); }
```
- verify: grep -n "UUID_DEFAULT\|getPrimaryStorageVolume" frameworks/base/core/java/android/os/storage/StorageManager.java

## MINOR [F13] aosp-art/frameworks/base/core/java/android/os/UserManager.java:506
`public boolean isSystemUser() { return false; }`
- fact: isSystemUser() is false on the only user (user 0), and getUserProfiles() returns an empty list (476) although the current user always exists.
- why: Both answers can be computed from getUserHandle()/Process.myUserHandle().
- impact: Apps with profile-aware features (settings, contacts, backup). (confidence 0.6, trap T8)
```
// sketch
public boolean isSystemUser() { return getUserHandle() == 0; }
public java.util.List<UserHandle> getUserProfiles() {
    return java.util.Collections.singletonList(Process.myUserHandle());
}
```
- verify: grep -n "isSystemUser\|getUserProfiles" frameworks/base/core/java/android/os/UserManager.java

## MINOR [F14] aosp-art/frameworks/base/core/java/android/content/ContentResolver.java:2109
`String sort = p2 == null ? null : p2.getString("android:query-arg-sql-sort-order"); if (p2 != null && p2.containsKey("android:query-arg-limit")) sort = (sort == null ? "" : sort) + " LIMIT " + p2.getI`
- fact: query(Uri, String[], Bundle, CancellationSignal) folds QUERY_ARG_LIMIT/OFFSET into the sortOrder string, producing " LIMIT 10" when no sort order was supplied, and ignores QUERY_ARG_SORT_COLUMNS / QUERY_ARG_SORT_DIRECTION / QUERY_ARG_GROUP_COLUMNS entirely.
- why: LIMIT is only valid after an ORDER BY in the string form, and the sort-columns arguments can be mapped to an ORDER BY instead of being dropped.
- impact: Apps querying with a Bundle (ContentResolver.query with queryArgs) against SQLite providers. (confidence 0.7, trap None)
```
// sketch
if (p2 != null && p2.containsKey("android:query-arg-limit")) {
    int limit = p2.getInt("android:query-arg-limit");
    int offset = p2.containsKey("android:query-arg-offset") ? p2.getInt("android:query-arg-offset") : 0;
    if (sort != null) {
        sort = sort + " LIMIT " + limit + (offset > 0 ? " OFFSET " + offset : "");
    }
    // no sort order: the provider cannot express LIMIT, ignore it instead of emitting " LIMIT n"
}
// also map QUERY_ARG_SORT_COLUMNS / QUERY_ARG_SORT_DIRECTION to an ORDER BY
```
- verify: grep -n "android:query-arg-limit" frameworks/base/core/java/android/content/ContentResolver.java

## MINOR [F15] aosp-art/frameworks/base/core/java/android/content/ContentResolver.java:2084
`public android.content.res.AssetFileDescriptor openAssetFileDescriptor(android.net.Uri p0, String p1, android.os.CancellationSignal p2) throws java.io.FileNotFoundException { return null; }`
- fact: The CancellationSignal overloads return null instead of delegating: openAssetFileDescriptor (2084), openTypedAssetFileDescriptor (2104), openAssetFile (2079), openTypedAssetFile (2099), openFile (2089). In the same block openFileDescriptor(Uri, String, CancellationSignal) does delegate to openFileDescriptor(p0, p1) (2094).
- why: One overload already shows the intended pattern; cancellation is best-effort on this platform, so delegating is correct and trivial.
- impact: Apps opening assets/files with a CancellationSignal (photo pickers, download managers). (confidence 0.75, trap None)
```
// sketch
public AssetFileDescriptor openAssetFileDescriptor(Uri p0, String p1, CancellationSignal p2)
        throws FileNotFoundException {
    return openAssetFileDescriptor(p0, p1);   // cancellation stays best-effort
}
public AssetFileDescriptor openTypedAssetFileDescriptor(Uri p0, String p1, Bundle p2,
        CancellationSignal p3) throws FileNotFoundException {
    return openTypedAssetFileDescriptor(p0, p1, p2);
}
```
- verify: grep -n "CancellationSignal p2) throws java.io.FileNotFoundException\|CancellationSignal p3) throws java.io.FileNotFoundException" frameworks/base/core/java/android/content/ContentResolver.java

## MINOR [F16] aosp-art/frameworks/base/core/java/android/content/ContentProvider.java:1247
`public android.content.ContentProviderResult[] applyBatch(String p0, java.util.ArrayList<android.content.ContentProviderOperation> p1) throws android.content.OperationApplicationException { return new`
- fact: applyBatch(authority, operations) returns a zero-length array without running the operations, while applyBatch(ArrayList) is implemented (1092). query(uri, projection, Bundle, CancellationSignal) returns null (1287) while the 6-arg query delegates to the implemented 5-arg one. call(authority, method, arg, extras) returns null (1252) instead of delegating to call(method, arg, extras) (1113).
- why: All three have a working legacy implementation in the same class; the authority-based batch is the API 29 form that Apps using ContentProviderClient.call/applyBatch can reach.
- impact: Apps using the authority-based provider APIs or Bundle queries. (confidence 0.65, trap None)
```
// sketch
public ContentProviderResult[] applyBatch(String p0, ArrayList<ContentProviderOperation> p1)
        throws OperationApplicationException {
    return applyBatch(p1);
}
public Cursor query(Uri p0, String[] p1, Bundle p2, CancellationSignal p3) {
    if (p2 == null) return query(p0, p1, null, null, null, p3);
    String sel = p2.getString("android:query-arg-sql-selection");
    String[] args = p2.getStringArray("android:query-arg-sql-selection-args");
    String sort = p2.getString("android:query-arg-sql-sort-order");
    return query(p0, p1, sel, args, sort, p3);
}
```
- verify: grep -n "applyBatch(String p0" frameworks/base/core/java/android/content/ContentProvider.java

## MINOR [F17] aosp-art/frameworks/base/core/java/android/provider/ContactsContract.java:6717
`public static CharSequence getTypeLabel(android.content.res.Resources p0, int p1, CharSequence p2) { return null; }`
- fact: CommonDataKinds.Event.getTypeLabel returns null although Event.getTypeResource(Integer) returning the string resource is implemented in the same class (6651).
- why: The resource lookup needed for the real answer is already there; this is a pure function answering a constant.
- impact: Contacts/calendar apps rendering contact event rows. (confidence 0.6, trap T8)
```
// sketch
public static CharSequence getTypeLabel(Resources p0, int p1, CharSequence p2) {
    if (p1 == TYPE_CUSTOM && !TextUtils.isEmpty(p2)) return p2;
    return p0.getText(getTypeResource(p1));
}
```
- verify: grep -n "getTypeLabel(android.content.res.Resources p0, int p1" frameworks/base/core/java/android/provider/ContactsContract.java

## MINOR [F12] aosp-art/frameworks/base/core/java/android/provider/MediaStore.java:2347  (UNVERIFIED)
`public static final android.net.Uri AUTHORITY_URI = null;`
- fact: MediaStore.AUTHORITY_URI is null; Downloads.EXTERNAL_CONTENT_URI and Downloads.INTERNAL_CONTENT_URI (lines 2301-2302) are also null.
- why: These are constants with a known value, not hardware-dependent capabilities.
- impact: NullPointerException in media/download apps that use the API 29 constants. (confidence 0.86, trap T8)
```
sketch:
public static final android.net.Uri AUTHORITY_URI =
        android.net.Uri.parse("content://" + AUTHORITY);
// Downloads:
public static final android.net.Uri EXTERNAL_CONTENT_URI =
        getContentUri("external");
```
- verify: grep -n "AUTHORITY_URI\|EXTERNAL_CONTENT_URI" aosp-art/frameworks/base/core/java/android/provider/MediaStore.java

## MINOR [F13] aosp-art/frameworks/base/core/java/android/view/InputDevice.java:913
`public boolean supportsSource(int p0) { return false; }`
- fact: supportsSource(int) always returns false; MotionRange.isFromSource(int) at line 742 also returns false.
- why: The source mask is already stored in the object, so the answer is computable.
- impact: Mouse/stylus/gamepad handling is disabled in apps that query these methods. (confidence 0.9, trap T8)
```
sketch:
public boolean supportsSource(int source) {
    return (mSources & source) == source;
}
// MotionRange:
public boolean isFromSource(int source) {
    return (mSource & source) == source;
}
```
- verify: grep -n "supportsSource\|isFromSource" aosp-art/frameworks/base/core/java/android/view/InputDevice.java

## MINOR [F14] aosp-art/frameworks/base/core/java/android/app/AlarmManager.java:379
`public void setAlarmClock(AlarmClockInfo info, android.app.PendingIntent operation) { set(RTC_WAKEUP, info.getTriggerTime(), operation); }`
- fact: The public setAlarmClock() schedules the alarm but never assigns mJbrNextAlarmClock. The hand-written jbrSetAlarmClock() at line 354 does assign it.
- why: Two implementations of the same concept drifted: one stores the info, the generated one does not.
- impact: Wrong next-alarm display/state for apps that set an alarm clock and read it back. (confidence 0.9, trap None)
```
sketch:
public void setAlarmClock(AlarmClockInfo info, PendingIntent operation) {
    jbrSetAlarmClock(info, operation);
}
```
- verify: grep -n "setAlarmClock\|mJbrNextAlarmClock" aosp-art/frameworks/base/core/java/android/app/AlarmManager.java

## MINOR [F15] aosp-art/frameworks/base/core/java/android/view/accessibility/AccessibilityManager.java:558
`public int getRecommendedTimeoutMillis(int p0, int p1) { return 0; }`
- fact: getRecommendedTimeoutMillis(originalTimeout, uiContentFlags) always returns 0.
- why: With accessibility disabled the correct answer is exactly the input; returning a constant is a pure-function stub error.
- impact: Immediate timeouts or hidden UI in apps that use the recommended timeout. (confidence 0.88, trap T8)
```
sketch:
public int getRecommendedTimeoutMillis(int originalTimeout, int uiContentFlags) {
    return originalTimeout;
}
```
- verify: grep -n "getRecommendedTimeoutMillis" aosp-art/frameworks/base/core/java/android/view/accessibility/AccessibilityManager.java

## MINOR [F16] aosp-art/frameworks/base/wifi/java/android/net/wifi/WifiConfiguration.java:809
`public android.net.wifi.WifiEnterpriseConfig enterpriseConfig;`
- fact: enterpriseConfig (and allowedGroupManagementCiphers/allowedSuiteBCiphers at lines 799/804) are stub fields; the WifiConfiguration constructor at line 402 does not initialise them.
- why: The field is part of the normal object state, not an absent hardware capability.
- impact: Crash when configuring EAP/enterprise Wi-Fi through WifiConfiguration. (confidence 0.8, trap None)
```
sketch:
// in WifiConfiguration()
enterpriseConfig = new WifiEnterpriseConfig();
allowedGroupManagementCiphers = new BitSet();
allowedSuiteBCiphers = new BitSet();
```
- verify: grep -n "enterpriseConfig\|allowedGroupManagementCiphers" aosp-art/frameworks/base/wifi/java/android/net/wifi/WifiConfiguration.java

### observations
- AccessibilityNodeInfo.getTraversalAfter()/getTraversalBefore() return this instead of null, so an app following traversal links loops forever.
- Notification.Action extras (mJbrExtras) are neither written by Action.writeToParcel nor read by Action(Parcel): they are lost over IPC and in Action.clone().
- AccessibilityNodeInfo.mJbrExtras is neither parcelled nor copied by init(), so extras set by an app vanish in obtain(info) and over IPC.
- MediaCodec.reset() has no Java state guard: release() followed by reset() re-enters native_release()/native_setup() and relies on the JNI layer being idempotent (Android 10 throws IllegalStateException).
- AudioTrack(AudioAttributes, AudioFormat, ...) throws NullPointerException for null attributes or format; Android 10 throws IllegalArgumentException.
- Window.Callback gained two abstract methods (onProvideKeyboardShortcuts, onPointerCaptureChanged): every implementor must implement them (T9) - Dialog.java was not supplied to check.
- ProgressBar setters such as setMaxHeight/setMinWidth are no-ops while their getters return 0, so the values are not even stored.
- View.dispatchApplyWindowInsets and View.fitSystemWindows both call mJbrInsetsListener; the mJbrInInsetsListener guard only covers the fitSystemWindows path.
- Resources.loadDrawable still caches themed drawables by (assetCookie,data) only, so a drawable inflated under theme A is handed out under theme B (line 2123).
- ConnectivityManager.getNetworkInfo(Network) and getLinkProperties(Network) ignore their Network argument and answer for the active network (966, 1193).
- ContentResolver.notifyChange(Uri, ContentObserver, int flags) is a no-op although the boolean overload is implemented (2074).
- DeviceAdminReceiver's UserHandle overloads are no-ops; an app overriding only the API-24 variants never hears from the 4.2.2 DevicePolicyService that calls the 2-arg ones (412).
- BluetoothAdapter.getBluetoothLeScanner()/getBluetoothLeAdvertiser() allocate a new instance per call (Android returns a singleton) and never return null when Bluetooth is off (1490).
- ViewGroup.getOverlay() returns a ViewGroupOverlay that is not tied to the ViewGroup (89).
- MediaCodecInfo.CodecCapabilities.getMimeType() is null unless getCapabilitiesForType() ran first on that exact instance (183), and isFormatSupported() always answers false (203).
- Canvas.drawTextWithEmoji advances x left-to-right while native RTL runs are drawn right-to-left, so RTL text with emoji and CENTER/RIGHT align can overlap (1340).
- Parcel.readByteArray() NPEs when the written array was null (pre-existing 4.2.2 code, not jbr): line 1593.
- TextLine.draw advances an Emoji 18.0 sprite by +side (line 254) while TextLine.measure uses mDir * width (line 376); RTL emoji may therefore draw and measure differently (needs EmojiSprites.java and a bidi test).
- WifiP2pManager.Channel.close() is a no-op (line 958); on Android 10 it disconnects the AsyncChannel, so this leaks a handler/service connection per channel.
- Location's accuracy/uncertainty setters are no-ops and the getters return 0 (lines 992-1052), so set-then-read does not round-trip.
- ViewConfiguration caches sHasPermanentMenuKey per density; the jbr_menu_key_recents setting is read once and will not refresh until the cached ViewConfiguration is recreated.
- ContextImpl registers many new services; I could not verify the Context.getSystemServiceName table because Context.java was not supplied.

### questions
- Does FragmentManagerImpl call only onAttach(Activity) (needed to be sure of F2)?
- Does WindowInsets.getSystemWindowInsetsRect() hand out its internal Rect? View.onApplyWindowInsets passes it to fitSystemWindows, which can mutate it in the listener path.
- Which STUB-AUDIT M-items, if any, cover the no-op bodies of setDataSource(AssetFileDescriptor), releaseOutputBuffer(int,long), requestPermissions and onAttach(Context)?
- Is ViewGroupOverlay in overlay/jbr-compat-src constructible without arguments, and does it actually draw onto the owning ViewGroup?
- Should audio capture (AudioRecord.getFormat/read overloads) be implemented, or is it out of scope on this device?
- Is 4000 the right getMaxSpeechInputLength for the bundled TTS engine?
- Should the themed-drawable cache (cache key without theme) be addressed or is it accepted?
- persist.jbr.store_sdk_level: should the default be 29 (comment and policy ceiling) or 27 (code)?
- Does EmojiSprites.startsAt() guarantee a non-null bitmap? TextLine.measure assumes it does, TextLine.draw checks bitmap() != null.
- Is WifiConfiguration.enterpriseConfig expected to be non-null after construction? The generated stub leaves it null.

### needs
- aosp-art/frameworks/base/core/java/android/view/WindowInsets.java (getSystemWindowInsetsRect, consumeSystemWindowInsets)
- aosp-art/frameworks/base/core/java/android/app/FragmentManagerImpl.java (the onAttach call)
- aosp-art/frameworks/base/services/java/com/android/server/NotificationManagerService.java (category/zen handling)
- aosp-art/frameworks/base/media/java/android/media/JbrSurfaceInput.java (MediaCodec surface input state)
- overlay/jbr-compat-src/.../ViewGroupOverlay.java (constructor, drawing behaviour)
- frameworks/base/media/java/android/media/AudioFormat.java (constructors available for getFormat()/read(float[]) fixes)
- docs/04 rows for C92/C93 (intended behaviour of the persisted-URI and file-open APIs)
- aosp-art/frameworks/base/core/java/android/content/res/Resources.java lines that read ColorStateList.mJbrThemed
- aosp-art/frameworks/base/core/java/android/text/EmojiSprites.java
- aosp-art/frameworks/base/core/java/android/content/Context.java getSystemServiceName table
- scripts/api-stubgen.impl entries for the stubs reported here
