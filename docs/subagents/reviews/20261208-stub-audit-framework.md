# stub-auditor — ok

Audited the 341-class stub digest for P/S/E stubs that silently answer wrong. The highest-risk groups are Parcel read/write pairs, MediaFormat getters, Color value/valueOf, Path geometry, AudioTrack/AudioRecord I/O, SQLiteQueryBuilder mutations and text/span state.

## IMPORTANT [F1] core/java/android/os/Parcel.java:2980
`public boolean readBoolean() { return false; }`
- fact: readBoolean always returns false and writeBoolean (digest line 2987) is a no-op; Size, SizeF, PersistableBundle, typed object/list/map/sparse read/write pairs are also stubs.
- why: Class P/S: the result depends only on the parcel contents and the class already has native read/write primitives. This is silent data loss on IPC, not a benign absent feature.
- impact: All apps using these Parcel APIs for Binder/Parcelable state; failures are silent and often surface later as NPEs. (confidence 0.95, trap None)
```
sketch (Parcel):
public boolean readBoolean() { return readInt() != 0; }
public void writeBoolean(boolean v) { writeInt(v ? 1 : 0); }
public Size readSize() { return new Size(readInt(), readInt()); }
public void writeSize(Size s) { writeInt(s.getWidth()); writeInt(s.getHeight()); }
// Typed values: read/write the underlying Parcelable via the supplied Creator.
// impl: android.os.Parcel#readBoolean()	return readInt() != 0;
// impl: android.os.Parcel#writeBoolean(boolean)	writeInt(p0 ? 1 : 0);
```
- verify: sed -n '2980p;2987p' artifacts/scratch/fw-stub-digest.txt

## IMPORTANT [F2] media/java/android/media/MediaFormat.java:3837
`public int getInteger(String p0, int p1) { return 0; }`
- fact: getInteger ignores both the key and the default; getString returns null, getLong/getFloat return 0, getKeys is empty and removeKey is a no-op despite mMap being the state.
- why: Class S/P: mMap holds everything and these are pure lookups. Wrong values silently misconfigure decoders/encoders.
- impact: Any media app using MediaFormat to inspect or copy track formats; very common in ExoPlayer/MediaCodec code. (confidence 0.95, trap None)
```
sketch:
public int getInteger(String key, int def) { Object v = mMap.get(key); return v instanceof Integer ? ((Integer) v).intValue() : def; }
public String getString(String key, String def) { Object v = mMap.get(key); return v instanceof String ? (String) v : def; }
public Set<String> getKeys() { return mMap.keySet(); }
// impl: android.media.MediaFormat#getInteger(java.lang.String,int)	Object v = mMap.get(p0); return v instanceof Integer ? ((Integer) v).intValue() : p1;
```
- verify: sed -n '3828,3846p' artifacts/scratch/fw-stub-digest.txt

## IMPORTANT [F3] graphics/java/android/graphics/Color.java:3558
`public static android.graphics.Color valueOf(int p0) { return null; }`
- fact: valueOf returns null, and instance methods alpha()/red()/green()/blue()/toArgb()/pack()/getComponents() return 0 or empty; the static component helpers are real.
- why: Class P: the answer is fully computable from the packed color. Returning null for an @NonNull factory is a crash source.
- impact: Any app using android.graphics.Color instances for palettes, tints or animation; widespread in UI code. (confidence 0.9, trap None)
```
sketch:
private long mColor;
public static Color valueOf(int argb) { Color c = new Color(); c.mColor = pack(argb); return c; }
public int toArgb() { return toArgb(mColor); }
public float red() { return red(mColor); }
public float alpha() { return alpha(mColor); }
// impl: android.graphics.Color#valueOf(int)	Color c = new Color(); c.mColor = pack(p0); return c;
```
- verify: sed -n '3516,3564p' artifacts/scratch/fw-stub-digest.txt

## IMPORTANT [F4] graphics/java/android/graphics/Path.java:3360
`public void addArc(float p0, float p1, float p2, float p3, float p4, float p5) {  }`
- fact: addArc and addOval are no-ops; approximate returns an empty array; other overloads delegate to RectF versions.
- why: Class P: geometry depends only on arguments and existing Path operations. arcTo(..., true) is the same operation and already exists.
- impact: Any custom View, chart, progress indicator or game drawing arcs/ovals with Path. (confidence 0.95, trap None)
```
sketch:
public void addArc(float l, float t, float r, float b, float start, float sweep) {
  arcTo(new RectF(l, t, r, b), start, sweep, true);
}
public void addOval(float l, float t, float r, float b, Direction d) {
  addRoundRect(l, t, r, b, (r - l) / 2, (b - t) / 2, d);
}
// impl: android.graphics.Path#addArc(float,float,float,float,float,float)	arcTo(new RectF(p0, p1, p2, p3), p4, p5, true);
```
- verify: sed -n '3356,3365p' artifacts/scratch/fw-stub-digest.txt

## IMPORTANT [F5] media/java/android/media/AudioTrack.java:3812
`public int write(java.nio.ByteBuffer p0, int p1, int p2) { return 0; }`
- fact: All write overloads return 0 without writing; getFormat/getAudioAttributes and buffer getters return null or 0.
- why: Class S: AudioTrack holds native playback state. Returning 0 is not a benign default for an operation that should consume audio.
- impact: Apps doing low-latency playback, sound synthesis or audio streaming directly through AudioTrack. (confidence 0.86, trap None)
- verify: sed -n '3782,3813p' artifacts/scratch/fw-stub-digest.txt

## IMPORTANT [F6] media/java/android/media/AudioRecord.java:3931
`public int read(byte[] p0, int p1, int p2, int p3) { return 0; }`
- fact: All read overloads return 0 without reading; getFormat/getTimestamp/getActiveMicrophones and routing getters are stubs.
- why: Class S: AudioRecord holds native recording state. A 0 return is indistinguishable from 'no data yet' and loses all captured audio.
- impact: Voice recorders, tuners and any app reading PCM from AudioRecord. (confidence 0.86, trap None)
- verify: sed -n '3918,3940p' artifacts/scratch/fw-stub-digest.txt

## IMPORTANT [F7] core/java/android/database/sqlite/SQLiteQueryBuilder.java:104
`public int delete(android.database.sqlite.SQLiteDatabase p0, String p1, String[] p2) { return 0; }`
- fact: delete/update return 0 without touching the database; appendWhereStandalone is a no-op; getProjectionMap/isDistinct/isStrict ignore mProjectionMap/mDistinct/mStrict.
- why: Class S: the builder holds tables, where clause, projection and flags. This is silent data loss/corruption, not an absent hardware feature.
- impact: Apps using SQLiteQueryBuilder for content providers or bulk DB work; data appears not to change. (confidence 0.92, trap None)
```
sketch:
public void appendWhereStandalone(CharSequence in) {
  if (mWhereClause == null) mWhereClause = new StringBuilder();
  else mWhereClause.append(" AND ");
  mWhereClause.append('(').append(in).append(')');
}
public int delete(SQLiteDatabase db, String where, String[] args) {
  String w = mWhereClause == null ? where : mWhereClause + (where == null ? "" : " AND " + where);
  return db.delete(mTables, w, args);
}
// impl: android.database.sqlite.SQLiteQueryBuilder#appendWhereStandalone(java.lang.CharSequence)	if (mWhereClause == null) mWhereClause = new StringBuilder(); else mWhereClause.append(" AND "); mWhereClause.append('(').append(p0).append(')');
```
- verify: sed -n '99,110p' artifacts/scratch/fw-stub-digest.txt

## IMPORTANT [F8] core/java/android/text/SpannableStringBuilder.java:3040
`public android.text.SpannableStringBuilder append(CharSequence p0, Object p1, int p2) { return this; }`
- fact: This overload returns this without appending the text or the span.
- why: Class P/S: text and span are arguments and the class already implements span storage. The correct body is a few lines.
- impact: Apps building styled text (editors, chat, syntax highlighting) silently lose content. (confidence 0.95, trap None)
```
sketch:
public SpannableStringBuilder append(CharSequence text, Object what, int flags) {
  int start = length();
  append(text);
  setSpan(what, start, length(), flags);
  return this;
}
// impl: android.text.SpannableStringBuilder#append(java.lang.CharSequence,java.lang.Object,int)	int start = length(); append(p0); setSpan(p1, start, length(), p2); return this;
```
- verify: sed -n '3036,3042p' artifacts/scratch/fw-stub-digest.txt

## IMPORTANT [F9] media/java/android/media/ExifInterface.java:3824
`public boolean hasAttribute(String p0) { return false; }`
- fact: hasAttribute ignores mAttributes, which is populated by the constructor and setAttribute; thumbnail getters return empty/null.
- why: Class S: the map is the state and hasAttribute is a pure lookup. This silently hides real metadata.
- impact: Gallery, camera and image-editing apps that inspect EXIF before reading or rewriting it. (confidence 0.95, trap None)
```
sketch:
public boolean hasAttribute(String key) { return mAttributes != null && mAttributes.containsKey(key); }
// impl: android.media.ExifInterface#hasAttribute(java.lang.String)	return mAttributes != null && mAttributes.containsKey(p0);
```
- verify: sed -n '3815,3825p' artifacts/scratch/fw-stub-digest.txt

## IMPORTANT [F10] media/java/android/media/MediaRecorder.java:3870
`public void setOutputFile(java.io.File p0) {  }`
- fact: The File overload is a no-op; pause/resume, setNextOutputFile and audio-recording callbacks are also stubs.
- why: Class S: the recorder must remember the output target. Existing String/FileDescriptor overloads can be delegated to.
- impact: Recording apps that pass a File (common on API 26+) silently record to the wrong place. (confidence 0.9, trap None)
```
sketch:
public void setOutputFile(File file) { setOutputFile(file.getAbsolutePath()); }
// impl: android.media.MediaRecorder#setOutputFile(java.io.File)	setOutputFile(p0.getAbsolutePath());
```
- verify: sed -n '3854,3875p' artifacts/scratch/fw-stub-digest.txt

## IMPORTANT [F11] core/java/android/app/DatePickerDialog.java:470
`public void setOnDateSetListener(android.app.DatePickerDialog.OnDateSetListener p0) {  }`
- fact: The dialog has mCallBack but the setter discards the listener.
- why: Class S: listener registration must be stored. This is a small, exact fix.
- impact: Apps that construct a DatePickerDialog and later attach the listener; the callback silently never fires. (confidence 0.95, trap None)
```
sketch:
public void setOnDateSetListener(OnDateSetListener listener) { mCallBack = listener; }
// impl: android.app.DatePickerDialog#setOnDateSetListener(android.app.DatePickerDialog.OnDateSetListener)	mCallBack = p0;
```
- verify: sed -n '466,471p' artifacts/scratch/fw-stub-digest.txt

## IMPORTANT [F12] core/java/android/view/accessibility/AccessibilityNodeInfo.java:2728
`public void setError(CharSequence p0) {  }`
- fact: setError, setPaneTitle, setHintText, setRangeInfo, setTextSelection, setTooltipText and many other setters are no-ops; matching getters return null/0/false, and addAction/removeAction do nothing.
- why: Class S/E: AccessibilityNodeInfo is a state object and these properties are delivered to services. The class has the fields/slots to store them.
- impact: Accessibility services, screen readers and apps that build node info for custom views. (confidence 0.9, trap None)
```
sketch:
private CharSequence mError;
public void setError(CharSequence e) { mError = e; }
public CharSequence getError() { return mError; }
// Repeat for paneTitle, hintText, tooltipText, rangeInfo, textSelectionStart/End.
// impl: android.view.accessibility.AccessibilityNodeInfo#setError(java.lang.CharSequence)	mError = p0;
```
- verify: sed -n '2676,2749p' artifacts/scratch/fw-stub-digest.txt

## IMPORTANT [F13] core/java/android/webkit/WebResourceResponse.java:207
`public void setStatusCodeAndReasonPhrase(int p0, String p1) {  }`
- fact: Status/reason/headers setters discard values; getStatusCode returns 0, getReasonPhrase null and getResponseHeaders empty.
- why: Class S: the response metadata is stored state used by WebView clients. Wrong status can break error handling and caching.
- impact: Apps intercepting WebView requests or building custom responses. (confidence 0.92, trap None)
```
sketch:
private int mStatusCode = 200;
private String mReasonPhrase;
private Map<String, String> mResponseHeaders;
public void setStatusCodeAndReasonPhrase(int code, String reason) { mStatusCode = code; mReasonPhrase = reason; }
public int getStatusCode() { return mStatusCode; }
public String getReasonPhrase() { return mReasonPhrase; }
// impl: android.webkit.WebResourceResponse#setStatusCodeAndReasonPhrase(int,java.lang.String)	mStatusCode = p0; mReasonPhrase = p1;
```
- verify: sed -n '199,207p' artifacts/scratch/fw-stub-digest.txt

## IMPORTANT [F14] core/java/android/webkit/CookieManager.java:129
`public void setCookie(String p0, String p1, android.webkit.ValueCallback<java.lang.Boolean> p2) {  }`
- fact: The callback overload drops the cookie and never invokes the callback.
- why: Class E/P: it can delegate to the existing setCookie and must deliver the callback result.
- impact: Apps doing WebView login/session management with the async cookie API. (confidence 0.9, trap None)
```
sketch:
public void setCookie(String url, String value, ValueCallback<Boolean> cb) {
  setCookie(url, value);
  if (cb != null) cb.onReceiveValue(true);
}
// impl: android.webkit.CookieManager#setCookie(java.lang.String,java.lang.String,android.webkit.ValueCallback<java.lang.Boolean>)	setCookie(p0, p1); if (p2 != null) p2.onReceiveValue(Boolean.TRUE);
```
- verify: sed -n '125,130p' artifacts/scratch/fw-stub-digest.txt

## IMPORTANT [F15] core/java/android/provider/MediaStore.java:1616
`public static final android.net.Uri AUTHORITY_URI = null;`
- fact: AUTHORITY_URI is null and getVolumeName/getMediaUri/getDocumentUri/setIncludePending/setRequireOriginal return null.
- why: Class P: the authority URI and volume name are derivable from constants and the URI itself. Null for a @NonNull constant is a crash source.
- impact: Gallery, file and media apps that construct or inspect MediaStore URIs. (confidence 0.9, trap None)
```
sketch:
public static final Uri AUTHORITY_URI = Uri.parse("content://media");
public static String getVolumeName(Uri uri) { return uri.getPathSegments().get(0); }
// impl: android.provider.MediaStore#getVolumeName(android.net.Uri)	return p0.getPathSegments().get(0);
```
- verify: sed -n '1605,1617p' artifacts/scratch/fw-stub-digest.txt

## IMPORTANT [F16] core/java/android/os/UserHandle.java:2827
`public static android.os.UserHandle getUserHandleForUid(int p0) { return null; }`
- fact: Returns null although a UserHandle is just the user id and mHandle is the state.
- why: Class P: the answer is computable from the uid. Android 10 annotates this @NonNull.
- impact: Apps and framework code mapping a uid to a user handle (sharing, broadcasts, per-user services). (confidence 0.9, trap None)
```
sketch:
public static UserHandle getUserHandleForUid(int uid) {
  return new UserHandle(uid / 100000); // PER_USER_RANGE
}
// impl: android.os.UserHandle#getUserHandleForUid(int)	return new UserHandle(p0 / 100000);
```
- verify: sed -n '2823,2828p' artifacts/scratch/fw-stub-digest.txt

## IMPORTANT [F17] graphics/java/android/graphics/NinePatch.java:3378
`public android.graphics.Bitmap getBitmap() { return null; }`
- fact: getBitmap/getName/getPaint return null although mBitmap, mSrcName and mPaint are fields.
- why: Class S: these are plain getters of stored state.
- impact: Any app drawing or inspecting 9-patch drawables; common in button/background code. (confidence 0.97, trap None)
```
sketch:
public Bitmap getBitmap() { return mBitmap; }
public String getName() { return mSrcName; }
public Paint getPaint() { return mPaint; }
// impl: android.graphics.NinePatch#getBitmap()	return mBitmap;
```
- verify: sed -n '3374,3381p' artifacts/scratch/fw-stub-digest.txt

## IMPORTANT [F18] core/java/android/widget/TextView.java:1045
`public float getLetterSpacing() { return 0; }`
- fact: setLetterSpacing, setFontFeatureSettings, setElegantTextHeight, setBreakStrategy, setHyphenationFrequency and many other text-layout setters are no-ops; matching getters return 0/null/false.
- why: Class S/P: TextView holds the layout state and the getters should return what was set. Silent visual mismatch.
- impact: Apps styling text, custom text widgets and editors. (confidence 0.9, trap None)
```
sketch:
private float mLetterSpacing;
public float getLetterSpacing() { return mLetterSpacing; }
public void setLetterSpacing(float s) { mLetterSpacing = s; }
// impl: android.widget.TextView#getLetterSpacing()	return mLetterSpacing;
```
- verify: sed -n '1024,1088p' artifacts/scratch/fw-stub-digest.txt

## IMPORTANT [F19] core/java/android/util/SparseArray.java:1546
`public void removeAtRange(int p0, int p1) {  }`
- fact: SparseArray.removeAtRange, SparseIntArray.setValueAt and SparseBooleanArray.removeAt/setValueAt are no-ops although each class stores parallel key/value arrays.
- why: Class S: the containers hold arrays and these mutators must update them. Silent stale data.
- impact: Apps using SparseArray/SparseIntArray/SparseBooleanArray for caches, adapters or tags; grouped across core/java/android/util/SparseArray.java, SparseIntArray.java and SparseBooleanArray.java. (confidence 0.95, trap None)
```
sketch:
public void removeAtRange(int index, int size) {
  size = Math.min(size, mSize - index);
  System.arraycopy(mKeys, index + size, mKeys, index, mSize - index - size);
  System.arraycopy(mValues, index + size, mValues, index, mSize - index - size);
  mSize -= size;
}
// impl: android.util.SparseArray#removeAtRange(int,int)	size = Math.min(p1, mSize - p0); System.arraycopy(mKeys, p0 + size, mKeys, p0, mSize - p0 - size); System.arraycopy(mValues, p0 + size, mValues, p0, mSize - p0 - size); mSize -= size;
```
- verify: sed -n '1542,1586p' artifacts/scratch/fw-stub-digest.txt

## IMPORTANT [F20] core/java/android/os/Binder.java:2894
`public static int getCallingUidOrThrow() { return 0; }`
- fact: getCallingUidOrThrow returns 0; the work-source get/set/clear methods also return 0 and do nothing.
- why: Class P: the calling uid is available from the existing Binder.getCallingUid(). Returning 0 is a security-relevant lie.
- impact: Apps and services doing IPC permission checks or work-source attribution. (confidence 0.9, trap None)
```
sketch:
public static int getCallingUidOrThrow() { return getCallingUid(); }
// impl: android.os.Binder#getCallingUidOrThrow()	return getCallingUid();
```
- verify: sed -n '2889,2898p' artifacts/scratch/fw-stub-digest.txt

## IMPORTANT [F21] graphics/java/android/graphics/Paint.java:3474
`public float getTextRunAdvances(char[] p0, int p1, int p2, int p3, int p4, boolean p5, float[] p6, int p7) { return 0; }`
- fact: Run advance/offset/cursor getters return 0; letter/word spacing and font settings setters are no-ops.
- why: Class P: text measurement depends only on the paint and arguments, and measureText is already available.
- impact: Editors, custom text views, span-heavy apps and any code doing manual text layout. (confidence 0.85, trap None)
```
sketch:
public float getTextRunAdvances(char[] text, int index, int count, int contextIndex, int contextCount, boolean isRtl, float[] advances, int advancesIndex) {
  float w = measureText(text, index, count);
  if (advances != null) advances[advancesIndex] = w;
  return w;
}
// impl: android.graphics.Paint#getTextRunAdvances(char[],int,int,int,int,boolean,float[],int)	float w = measureText(p0, p1, p2); if (p6 != null) p6[p7] = w; return w;
```
- verify: sed -n '3449,3492p' artifacts/scratch/fw-stub-digest.txt

## IMPORTANT [F22] core/java/android/util/DisplayMetrics.java:1558
`public static final int DENSITY_DEVICE_STABLE = 0;`
- fact: The stable device density is hard-coded to 0.
- why: Class P: the density is obtainable from the build/display configuration. A zero @NonNull density is not a benign absent feature.
- impact: Apps doing manual pixel/dp conversion, image scaling or layout math; wide but usually visible rather than crashing. (confidence 0.8, trap None)
```
sketch:
public static final int DENSITY_DEVICE_STABLE = SystemProperties.getInt("ro.sf.lcd_density", DENSITY_MEDIUM);
// or initialise from the same source as DENSITY_DEVICE so both agree
// impl: android.util.DisplayMetrics#<clinit>	DENSITY_DEVICE_STABLE = SystemProperties.getInt("ro.sf.lcd_density", DENSITY_MEDIUM);
```
- verify: sed -n '1554,1559p' artifacts/scratch/fw-stub-digest.txt

## IMPORTANT [F23] core/java/android/os/ParcelFileDescriptor.java:2916
`public static android.os.ParcelFileDescriptor[] createSocketPair() throws java.io.IOException { return new android.os.ParcelFileDescriptor[0]; }`
- fact: createSocketPair/createReliablePipe/createReliableSocketPair return an empty array instead of two descriptors; canDetectErrors is false and checkError/closeWithError are no-ops.
- why: Class P: socketpair/pipe are platform primitives and the method contract is exactly two descriptors. Empty is not a benign default.
- impact: Apps using ParcelFileDescriptor for local IPC, media pipes or process communication. (confidence 0.82, trap None)
```
sketch:
public static ParcelFileDescriptor[] createSocketPair() throws IOException {
  // create a Unix socket pair via android.system.Os.socketpair and wrap both fds
  ParcelFileDescriptor[] fds = new ParcelFileDescriptor[2];
  // fds[0] = adoptFd(...); fds[1] = adoptFd(...);
  return fds;
}
// impl: android.os.ParcelFileDescriptor#createSocketPair()	return Os.socketpair(...);
```
- verify: sed -n '2907,2919p' artifacts/scratch/fw-stub-digest.txt

## MINOR [F24] core/java/android/widget/LinearLayout.java:1259
`public int getGravity() { return 0; }`
- fact: LinearLayout stores mGravity (initialised to START|TOP) but getGravity returns 0.
- why: Class S/P: it is a getter of a field.
- impact: Custom layouts and code that reads LinearLayout gravity. (confidence 0.97, trap None)
```
sketch:
public int getGravity() { return mGravity; }
// impl: android.widget.LinearLayout#getGravity()	return mGravity;
```
- verify: sed -n '1255,1260p' artifacts/scratch/fw-stub-digest.txt

## MINOR [F25] core/java/android/database/CursorWrapper.java:82
`public android.net.Uri getNotificationUri() { return null; }`
- fact: The wrapper has mCursor but getNotificationUri returns null and setExtras is a no-op.
- why: Class P/S: the wrapper should delegate to mCursor.
- impact: Apps wrapping cursors for content providers or loaders. (confidence 0.9, trap None)
```
sketch:
public Uri getNotificationUri() { return mCursor.getNotificationUri(); }
public void setExtras(Bundle extras) { mCursor.setExtras(extras); }
// impl: android.database.CursorWrapper#getNotificationUri()	return mCursor.getNotificationUri();
```
- verify: sed -n '78,83p' artifacts/scratch/fw-stub-digest.txt

## MINOR [F26] core/java/android/widget/ProgressBar.java:1451
`public int getMin() { return 0; }`
- fact: setMin is a no-op and getMin returns 0; min/max width/height and the progress tint setter/getter pairs are also stubs.
- why: Class S: ProgressBar holds the progress state; the minimum must be stored and returned.
- impact: Apps using determinate progress with a minimum or custom tints. (confidence 0.9, trap None)
```
sketch:
private int mMin;
public int getMin() { return mMin; }
public void setMin(int min) { mMin = min; }
// impl: android.widget.ProgressBar#getMin()	return mMin;
```
- verify: sed -n '1442,1482p' artifacts/scratch/fw-stub-digest.txt

## MINOR [F27] media/java/android/media/MediaExtractor.java:3953
`public void setDataSource(android.content.res.AssetFileDescriptor p0) throws java.io.IOException, java.lang.IllegalArgumentException, java.lang.IllegalStateException {  }`
- fact: The AssetFileDescriptor overload does nothing; other setDataSource overloads exist on the class.
- why: Class S: the extractor must remember the source. The existing fd/offset/length overload can be delegated to.
- impact: Media apps extracting from assets or content providers that return AssetFileDescriptor. (confidence 0.85, trap None)
```
sketch:
public void setDataSource(AssetFileDescriptor afd) throws IOException {
  setDataSource(afd.getFileDescriptor(), afd.getStartOffset(), afd.getLength());
}
// impl: android.media.MediaExtractor#setDataSource(android.content.res.AssetFileDescriptor)	setDataSource(p0.getFileDescriptor(), p0.getStartOffset(), p0.getLength());
```
- verify: sed -n '3942,3954p' artifacts/scratch/fw-stub-digest.txt

## MINOR [F28] core/java/android/os/MessageQueue.java:2904
`public boolean isIdle() { return false; }`
- fact: mMessages is a field but isIdle always returns false; add/remove file-descriptor listeners are no-ops.
- why: Class P/E: idleness is computable from the queue head, and fd listeners are event delivery the class is meant to support.
- impact: Code using IdleHandler-like checks or fd event listeners, including some I/O and test frameworks. (confidence 0.85, trap None)
```
sketch:
public boolean isIdle() {
  return mMessages == null || SystemClock.uptimeMillis() < mMessages.when;
}
// impl: android.os.MessageQueue#isIdle()	return mMessages == null || SystemClock.uptimeMillis() < mMessages.when;
```
- verify: sed -n '2899,2905p' artifacts/scratch/fw-stub-digest.txt

## MINOR [F29] media/java/android/media/AudioManager.java:3988
`public int generateAudioSessionId() { return 0; }`
- fact: Returns 0 instead of a new unique session id; getStreamMinVolume returns 0 and active playback/recording lists are empty.
- why: Class P: a session id is just a unique positive integer. Zero is not a valid session.
- impact: Apps using audio effects, Visualizer or equalizers. (confidence 0.85, trap None)
```
sketch:
private static final AtomicInteger sNextAudioSession = new AtomicInteger(1);
public int generateAudioSessionId() { return sNextAudioSession.getAndIncrement(); }
// impl: android.media.AudioManager#generateAudioSessionId()	return sNextAudioSession.getAndIncrement();
```
- verify: sed -n '3982,3996p' artifacts/scratch/fw-stub-digest.txt

## MINOR [F30] core/java/android/text/InputFilter.java:3047
`public int getMax() { return 0; }`
- fact: LengthFilter stores mMax but getMax returns 0.
- why: Class P/S: it is a getter of a stored field.
- impact: Apps applying or inspecting InputFilter.LengthFilter on EditTexts. (confidence 0.95, trap None)
```
sketch:
public int getMax() { return mMax; }
// impl: android.text.InputFilter.LengthFilter#getMax()	return mMax;
```
- verify: sed -n '3043,3048p' artifacts/scratch/fw-stub-digest.txt

## MINOR [F31] core/java/android/util/TypedValue.java:1564
`public int getComplexUnit() { return 0; }`
- fact: getComplexUnit and isColorType ignore the typed value's type/data.
- why: Class P: both answers are pure functions of the TypedValue type.
- impact: Custom view attribute parsing and theme code. (confidence 0.85, trap None)
```
sketch:
public int getComplexUnit() { return ComplexUnitHolder.getComplexUnit(type); }
public boolean isColorType() { return type >= TYPE_FIRST_COLOR_INT && type <= TYPE_LAST_COLOR_INT; }
// impl: android.util.TypedValue#getComplexUnit()	return ComplexUnitHolder.getComplexUnit(type);
```
- verify: sed -n '1560,1565p' artifacts/scratch/fw-stub-digest.txt

## MINOR [F32] core/java/android/widget/Switch.java:1096
`public android.graphics.BlendMode getThumbTintBlendMode() { return null; }`
- fact: Tint and drawable setter/getter pairs are no-ops/null across Switch (thumb/track), AbsSeekBar (thumb/tick), CompoundButton (button), CheckedTextView (check mark), ProgressBar and TextView (compound drawables).
- why: Class S: each widget must store what the setter was given. Grouped because it is one repeated pattern across many widgets.
- impact: Themed UI code; file list: core/java/android/widget/Switch.java, AbsSeekBar.java, CompoundButton.java, CheckedTextView.java, ProgressBar.java, TextView.java. (confidence 0.9, trap None)
```
sketch (per widget):
private ColorStateList mThumbTintList;
public ColorStateList getThumbTintList() { return mThumbTintList; }
public void setThumbTintList(ColorStateList t) { mThumbTintList = t; }
// repeat for track/button/checkMark/progress tints
```
- verify: grep -n 'TintList\|TintBlendMode\|TintMode' artifacts/scratch/fw-stub-digest.txt | head -40

### observations
- Many digest entries are benign hardware/service stubs (fingerprint, TV, MBMS, NFC card emulation, MTP, USB) and were not reported.
- Some WebViewClient default-overload behaviour is uncertain without the Android 10 source excerpt, so it was left out of findings.
- Digest line numbers are used in findings because the digest, not the source, is the supplied evidence.

### questions
- Should digest line numbers be mapped back to source line numbers before patching?
- Does WebViewClient.shouldInterceptRequest(WebResourceRequest) delegate to the String overload in Android 10? If yes, the null stub is also a finding.
