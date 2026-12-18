# apiscan gap-g03
summary: 15 items (3 whole-class, 12 member lists; 212 member names, 3 of them scan artifacts); ADD-REAL 8 (H 0 / M 3 / L 5); ADD-STUB 6 (M 1 / L 5); SKIP 1

## ADD-REAL / ADD-STUB

### android.app.WallpaperManager -> frameworks/base/core/java/android/app/WallpaperManager.java   [M] ADD-REAL (constants)
Target is an AOSP 4.2.2 file, not an overlay: patch route (commit on jbr-dev, scripts/export-patches).
- constants:
```
public static final String ACTION_CROP_AND_SET_WALLPAPER = "android.service.wallpaper.CROP_AND_SET_WALLPAPER";
public static final int FLAG_SYSTEM = 1 << 0;
public static final int FLAG_LOCK = 1 << 1;
```
- note: getCropAndSetWallpaperIntent already returns null (WallpaperManager.java:974), so the action constant alone opens no crop screen. The `m:@RequiresPermission` entry is an annotation token, not a method.

### android.app.backup.BackupAgent -> frameworks/base/core/java/android/app/backup/BackupAgent.java   [L] ADD-REAL (constants)
- constants:
```
public static final int FLAG_CLIENT_SIDE_ENCRYPTION_ENABLED = 1;
public static final int FLAG_DEVICE_TO_DEVICE_TRANSFER = 2;
```
- note: these bits are only meant for getTransportFlags(), which returns 0 here (BackupDataOutput.java:190, FullBackupDataOutput.java:81), so they are never set.

### android.app.job.JobInfo -> frameworks/base/core/java/android/app/job/JobInfo.java   [L] ADD-REAL (methods)
Overlay-owned: edit overlay/jbr-compat-src/android/app/job/JobInfo.java and keep the tree copy in sync by hand (see Notes 2). Compat class (framework-compat.jar).
- methods:
  - `public static final long getMinPeriodMillis()` | L | the 15-minute floor the Builder already enforces; A10 source value `15 * 60 * 1000L`, same as our MIN_PERIOD_MILLIS | `public static final long getMinPeriodMillis() { return MIN_PERIOD_MILLIS; }`
  - `public static final long getMinFlexMillis()` | L | the 5-minute flex floor; A10 `5 * 60 * 1000L`, same as our MIN_FLEX_MILLIS | `public static final long getMinFlexMillis() { return MIN_FLEX_MILLIS; }`
  - `@Nullable public android.content.ClipData getClipData()` | L | ADD-STUB: no clip kept | `public android.content.ClipData getClipData() { return null; }`
  - `public int getClipGrantFlags()` | L | ADD-STUB | `public int getClipGrantFlags() { return 0; }`
  - `@Nullable public android.net.NetworkRequest getRequiredNetwork()` | L | ADD-REAL: keep the request that Builder.setRequiredNetwork currently drops | sketch:
    ```
    JobInfo field:      private final android.net.NetworkRequest requiredNetwork;   // in JobInfo(Builder b): requiredNetwork = b.mRequiredNetwork;
    Builder field:      private android.net.NetworkRequest mRequiredNetwork;        // setRequiredNetwork(r): mRequiredNetwork = r; keep the existing mNetworkType line
    public android.net.NetworkRequest getRequiredNetwork() { return requiredNetwork; }
    ```
    shortcut: the request is not parcelled (CREATOR rebuilds through Builder), so it reads null after a JobScheduler IPC round trip.

### android.app.job.JobInfo.Builder -> frameworks/base/core/java/android/app/job/JobInfo.java (overlay, same file as JobInfo)   [L] ADD-STUB
- methods:
  - `public android.app.job.JobInfo.Builder setClipData(@Nullable android.content.ClipData, int)` | L | accept and drop the clip, return this | `public Builder setClipData(android.content.ClipData clip, int grantFlags) { return this; }` (shortcut: no URI grant reaches the job)
- `m:@RequiresPermission` is a scan artifact; nothing to add.

### android.app.job.JobParameters -> frameworks/base/core/java/android/app/job/JobParameters.java (overlay: overlay/jbr-compat-src/android/app/job/JobParameters.java)   [L] ADD-STUB
- methods:
  - `@Nullable public android.content.ClipData getClipData()` | L | null, same pattern as getTriggeredContentUris() in our file | `public android.content.ClipData getClipData() { return null; }`
  - `public int getClipGrantFlags()` | L | 0 | `public int getClipGrantFlags() { return 0; }`

### android.app.slice.SliceManager -> NEW FILE frameworks/base/core/java/android/app/slice/SliceManager.java (write as overlay/jbr-compat-src/android/app/slice/SliceManager.java; add to jbr-compat-classes.list)   [L] ADD-STUB (+ constants)
- constants (A10 source values):
```
public static final String CATEGORY_SLICE = "android.app.slice.category.SLICE";
public static final String SLICE_METADATA_KEY = "android.metadata.SLICE_URI";
```
- methods, all stubs:
  - `@Nullable Slice bindSlice(@NonNull Uri, @NonNull Set<SliceSpec>)` | L | null | `return null;`
  - `@Nullable Slice bindSlice(@NonNull Intent, @NonNull Set<SliceSpec>)` | L | null | `return null;`
  - `int checkSlicePermission(@NonNull Uri, int, int)` | L | denied | `return PackageManager.PERMISSION_DENIED;` (-1, PackageManager.java:195)
  - `@NonNull List<Uri> getPinnedSlices()` | L | empty | `return Collections.<Uri>emptyList();`
  - `@NonNull Set<SliceSpec> getPinnedSpecs(Uri)` | L | empty | `return Collections.<SliceSpec>emptySet();`
  - `@NonNull Collection<Uri> getSliceDescendants(@NonNull Uri)` | L | empty | `return Collections.<Uri>emptyList();`
  - `void grantSlicePermission(@NonNull String, @NonNull Uri)` | L | no-op | `{ }`
  - `@Nullable Uri mapIntentToUri(@NonNull Intent)` | L | null | `return null;`
  - `void pinSlice(@NonNull Uri, @NonNull Set<SliceSpec>)` | L | no-op | `{ }`
  - `void revokeSlicePermission(@NonNull String, @NonNull Uri)` | L | no-op | `{ }`
  - `void unpinSlice(@NonNull Uri)` | L | no-op | `{ }`
- dependency: apps only reach this object through `getSystemService(SliceManager.class)`. Context.getSystemServiceName(Class) has no mapping for it, and ContextImpl.java has no slice registration, so apps get null and then throw NPE. Wiring needs: `public static final String SLICE_SERVICE = "slice";` (@hide in A10, so it is not in api/current.txt), a mapping `if (c.equals("android.app.slice.SliceManager")) return SLICE_SERVICE;` in Context, and a `registerService(SLICE_SERVICE, ...)` fetcher in ContextImpl like JOB_SCHEDULER_SERVICE (ContextImpl.java:289). Without that wiring the class is unreachable.

### android.app.slice.SliceMetrics -> NEW FILE frameworks/base/core/java/android/app/slice/SliceMetrics.java (overlay: overlay/jbr-compat-src/android/app/slice/SliceMetrics.java)   [L] ADD-STUB
- methods:
  - `public SliceMetrics(@NonNull android.content.Context, @NonNull android.net.Uri)` | L | no-op | `public SliceMetrics(Context context, Uri uri) { }`
  - `public void logHidden()` | L | no-op | `public void logHidden() { }`
  - `public void logTouch(int, @NonNull android.net.Uri)` | L | no-op | `public void logTouch(int action, Uri uri) { }`
  - `public void logVisible()` | L | no-op | `public void logVisible() { }`

### android.app.slice.SliceProvider -> NEW FILE frameworks/base/core/java/android/app/slice/SliceProvider.java (overlay: overlay/jbr-compat-src/android/app/slice/SliceProvider.java)   [M] ADD-STUB (+ constant)
Priority is M for a runtime reason, not popularity: a provider declared in an app manifest is instantiated when the app process starts. If its superclass is missing, the app dies at launch with NoClassDefFoundError.
- constant: `public static final String SLICE_TYPE = "vnd.android.slice";` (A10 source value)
- class: `public abstract class SliceProvider extends android.content.ContentProvider`; the five ContentProvider abstract methods must be implemented (ContentProvider.java:596, 686, 699, 743, 762).
- ctors:
  - `public SliceProvider(@NonNull java.lang.String...)` | M | `public SliceProvider(String... autoGrantPermissions) { }`
  - `public SliceProvider()` | M | `public SliceProvider() { }`
- methods:
  - `public final int delete(Uri, String, String[])` | M | `return 0;`
  - `public final String getType(Uri)` | M | `return null;`
  - `public final Uri insert(Uri, ContentValues)` | M | `return null;`
  - `public final Cursor query(Uri, String[], String, String[], String)` | M | `return null;`
  - `public final int update(Uri, ContentValues, String, String[])` | M | `return 0;`
  - `public Slice onBindSlice(Uri, Set<SliceSpec>)` | M | `return null;`
  - `@NonNull public PendingIntent onCreatePermissionRequest(Uri)` | M | `return null;`
  - `@NonNull public Collection<Uri> onGetSliceDescendants(@NonNull Uri)` | M | `return Collections.<Uri>emptyList();`
  - `@NonNull public Uri onMapIntentToUri(Intent)` | M | `return null;`
  - `public void onSlicePinned(Uri)` | M | `{ }`
  - `public void onSliceUnpinned(Uri)` | M | `{ }`

### android.app.slice.Slice -> frameworks/base/core/java/android/app/slice/Slice.java (overlay: overlay/jbr-compat-src/android/app/slice/Slice.java)   [L] ADD-REAL (constants) + ADD-STUB (CREATOR)
- constants (30; all values checked against A10 source and api/current.txt):
```
public static final String HINT_ACTIONS = "actions";
public static final String HINT_ERROR = "error";
public static final String HINT_HORIZONTAL = "horizontal";
public static final String HINT_KEYWORDS = "keywords";
public static final String HINT_LARGE = "large";
public static final String HINT_LAST_UPDATED = "last_updated";
public static final String HINT_LIST = "list";
public static final String HINT_LIST_ITEM = "list_item";
public static final String HINT_NO_TINT = "no_tint";
public static final String HINT_PARTIAL = "partial";
public static final String HINT_PERMISSION_REQUEST = "permission_request";
public static final String HINT_SEE_MORE = "see_more";
public static final String HINT_SELECTED = "selected";
public static final String HINT_SHORTCUT = "shortcut";
public static final String HINT_SUMMARY = "summary";
public static final String HINT_TITLE = "title";
public static final String HINT_TTL = "ttl";
public static final String SUBTYPE_COLOR = "color";
public static final String SUBTYPE_CONTENT_DESCRIPTION = "content_description";
public static final String SUBTYPE_LAYOUT_DIRECTION = "layout_direction";
public static final String SUBTYPE_MAX = "max";
public static final String SUBTYPE_MESSAGE = "message";
public static final String SUBTYPE_MILLIS = "millis";
public static final String SUBTYPE_PRIORITY = "priority";
public static final String SUBTYPE_RANGE = "range";
public static final String SUBTYPE_SOURCE = "source";
public static final String SUBTYPE_TOGGLE = "toggle";
public static final String SUBTYPE_VALUE = "value";
public static final String EXTRA_RANGE_VALUE = "android.app.slice.extra.RANGE_VALUE";
public static final String EXTRA_TOGGLE_STATE = "android.app.slice.extra.TOGGLE_STATE";
```
- CREATOR is the only non-constant member here: an app reading it gets NoSuchFieldError. It needs `implements android.os.Parcelable` plus:
  - `public int describeContents()` | L | `return 0;`
  - `public void writeToParcel(android.os.Parcel, int)` | L | `public void writeToParcel(android.os.Parcel out, int flags) { }`
  - `public static final android.os.Parcelable.Creator<android.app.slice.Slice> CREATOR` | L | `public static final android.os.Parcelable.Creator<Slice> CREATOR = new android.os.Parcelable.Creator<Slice>() { public Slice createFromParcel(android.os.Parcel in) { return null; } public Slice[] newArray(int size) { return new Slice[size]; } };`

### android.app.slice.Slice.Builder -> frameworks/base/core/java/android/app/slice/Slice.java (overlay, same file)   [L] ADD-STUB
Imports to add to the overlay: android.app.PendingIntent, android.app.RemoteInput, android.os.Bundle.
- methods:
  - `public android.app.slice.Slice.Builder addAction(@NonNull android.app.PendingIntent, @NonNull android.app.slice.Slice, @Nullable String)` | L | `public Builder addAction(PendingIntent action, Slice slice, String subType) { return this; }`
  - `public android.app.slice.Slice.Builder addBundle(android.os.Bundle, @Nullable String, java.util.List<java.lang.String>)` | L | `public Builder addBundle(Bundle b, String subType, List<String> hints) { return this; }`
  - `public android.app.slice.Slice.Builder addLong(long, @Nullable String, java.util.List<java.lang.String>)` | L | `public Builder addLong(long value, String subType, List<String> hints) { return this; }`
  - `public android.app.slice.Slice.Builder addRemoteInput(android.app.RemoteInput, @Nullable String, java.util.List<java.lang.String>)` | L | `public Builder addRemoteInput(RemoteInput input, String subType, List<String> hints) { return this; }`

### android.app.slice.SliceItem -> frameworks/base/core/java/android/app/slice/SliceItem.java (overlay: overlay/jbr-compat-src/android/app/slice/SliceItem.java)   [L] ADD-REAL (constants) + ADD-STUB (methods)
- constants (8; A10 source values):
```
public static final String FORMAT_SLICE = "slice";
public static final String FORMAT_TEXT = "text";
public static final String FORMAT_IMAGE = "image";
public static final String FORMAT_ACTION = "action";
public static final String FORMAT_INT = "int";
public static final String FORMAT_LONG = "long";
public static final String FORMAT_REMOTE_INPUT = "input";
public static final String FORMAT_BUNDLE = "bundle";
```
- methods (stubs in the same style as the existing getFormat/getSubType):
  - `public int describeContents()` | L | `return 0;`
  - `public android.app.PendingIntent getAction()` | L | `return null;`
  - `public android.os.Bundle getBundle()` | L | `return null;`
  - `public android.graphics.drawable.Icon getIcon()` | L | `return null;`
  - `public int getInt()` | L | `return 0;`
  - `public long getLong()` | L | `return 0L;`
  - `public android.app.RemoteInput getRemoteInput()` | L | `return null;`
  - `public android.app.slice.Slice getSlice()` | L | `return null;`
  - `public CharSequence getText()` | L | `return null;`
  - `public boolean hasHint(String)` | L | `return false;`
  - `public void writeToParcel(android.os.Parcel, int)` | L | `public void writeToParcel(android.os.Parcel out, int flags) { }`
- CREATOR (non-constant, same as Slice): needs `implements android.os.Parcelable`; `CREATOR` returns null / `new SliceItem[size]`. L.

### android.appwidget.AppWidgetManager -> frameworks/base/core/java/android/appwidget/AppWidgetManager.java   [M] ADD-REAL (constants)
Target is an AOSP 4.2.2 file: patch route. Two of these are two-line declarations in A10 source; values are the same as api/current.txt.
- constants:
```
public static final String ACTION_APPWIDGET_HOST_RESTORED = "android.appwidget.action.APPWIDGET_HOST_RESTORED";
public static final String ACTION_APPWIDGET_RESTORED = "android.appwidget.action.APPWIDGET_RESTORED";
public static final String EXTRA_APPWIDGET_OLD_IDS = "appWidgetOldIds";
public static final String EXTRA_APPWIDGET_PREVIEW = "appWidgetPreview";
public static final String EXTRA_APPWIDGET_PROVIDER_PROFILE = "appWidgetProviderProfile";
public static final String EXTRA_HOST_ID = "hostId";
```
- note: constants only. Nothing added here sends these broadcasts.

### android.appwidget.AppWidgetProviderInfo -> frameworks/base/core/java/android/appwidget/AppWidgetProviderInfo.java   [M] ADD-REAL (constants)
Patch route (AOSP 4.2.2 file). Our file already has WIDGET_CATEGORY_HOME_SCREEN = 1 and WIDGET_CATEGORY_KEYGUARD = 2.
- constants:
```
public static final int WIDGET_CATEGORY_SEARCHBOX = 4;
public static final int WIDGET_FEATURE_HIDE_FROM_PICKER = 2;
public static final int WIDGET_FEATURE_RECONFIGURABLE = 1;
```

### android.bluetooth.BluetoothAssignedNumbers -> frameworks/base/core/java/android/bluetooth/BluetoothAssignedNumbers.java   [L] ADD-REAL (constants)
Patch route (AOSP 4.2.2 file). None of the 130 names exist in our file. Hex values are copied from A10 source; all 130 were cross-checked against the decimal values in api/current.txt (0 mismatches). Append inside the class body.
```
public static final int AAMP_OF_AMERICA = 0x00BE;
public static final int ACE_SENSOR = 0x00BC;
public static final int ADIDAS = 0x00C3;
public static final int ADVANCED_PANMOBIL_SYSTEMS = 0x0091;
public static final int AIROHA_TECHNOLOGY = 0x0094;
public static final int ALPWISE = 0x009A;
public static final int AMICCOM_ELECTRONICS = 0x00C0;
public static final int APLIX = 0x00BD;
public static final int ARCHOS = 0x00CF;
public static final int ARP_DEVICES = 0x00A8;
public static final int AUSTCO_COMMUNICATION_SYSTEMS = 0x00D5;
public static final int AUTONET_MOBILE = 0x007F;
public static final int A_AND_D_ENGINEERING = 0x0069;
public static final int A_AND_R_CAMBRIDGE = 0x007C;
public static final int BAND_XI_INTERNATIONAL = 0x0064;
public static final int BDE_TECHNOLOGY = 0x00B4;
public static final int BEATS_ELECTRONICS = 0x00CC;
public static final int BEAUTIFUL_ENTERPRISE = 0x006C;
public static final int BEKEY = 0x00B2;
public static final int BINAURIC = 0x00CB;
public static final int BIOSENTRONICS = 0x00DB;
public static final int BLUERADIOS = 0x0085;
public static final int BLUETREK_TECHNOLOGIES = 0x0097;
public static final int BOSE = 0x009E;
public static final int BRIARTEK = 0x006D;
public static final int CAEN_RFID = 0x00AA;
public static final int CINETIX = 0x00AF;
public static final int CLARINOX_TECHNOLOGIES = 0x00B3;
public static final int COLORFY = 0x009C;
public static final int CONNECTBLUE = 0x0071;
public static final int CREATIVE_TECHNOLOGY = 0x0076;
public static final int DANLERS = 0x00E1;
public static final int DELORME_PUBLISHING_COMPANY = 0x0080;
public static final int DEXCOM = 0x00D0;
public static final int DIALOG_SEMICONDUCTOR = 0x00D2;
public static final int ECOTEST = 0x0088;
public static final int ELGATO_SYSTEMS = 0x00CE;
public static final int EQUINOX_AG = 0x0086;
public static final int EVLUMA = 0x00C9;
public static final int FUNAI_ELECTRIC = 0x0090;
public static final int GARMIN_INTERNATIONAL = 0x0087;
public static final int GELO = 0x00C8;
public static final int GENEQ = 0x00C2;
public static final int GENERAL_MOTORS = 0x0068;
public static final int GEOFORCE = 0x009D;
public static final int GIBSON_GUITARS = 0x0062;
public static final int GN_NETCOM = 0x0067;
public static final int GN_RESOUND = 0x0089;
public static final int GOOGLE = 0x00E0;
public static final int GREEN_THROTTLE_GAMES = 0x00AC;
public static final int GROUP_SENSE = 0x0073;
public static final int HANLYNN_TECHNOLOGIES = 0x007B;
public static final int HEWLETT_PACKARD = 0x0065;
public static final int HOSIDEN = 0x00DD;
public static final int INGENIEUR_SYSTEMGRUPPE_ZAHN = 0x00AB;
public static final int I_TECH_DYNAMIC_GLOBAL_DISTRIBUTION = 0x0099;
public static final int JAWBONE = 0x008A;
public static final int JIANGSU_TOPPOWER_AUTOMOTIVE_ELECTRONICS = 0x009B;
public static final int JOHNSON_CONTROLS = 0x00B9;
public static final int KAWANTECH = 0x00D4;
public static final int KENSINGTON_COMPUTER_PRODUCTS_GROUP = 0x00A0;
public static final int LAIRD_TECHNOLOGIES = 0x0077;
public static final int LESSWIRE = 0x0079;
public static final int LG_ELECTRONICS = 0x00C4;
public static final int LINAK = 0x00A4;
public static final int LUDUS_HELSINKI = 0x0084;
public static final int MAGNETI_MARELLI = 0x00A9;
public static final int MC10 = 0x00CA;
public static final int MESO_INTERNATIONAL = 0x00B6;
public static final int META_WATCH = 0x00A3;
public static final int MICOMMAND = 0x0063;
public static final int MICROCHIP_TECHNOLOGY = 0x00CD;
public static final int MINDTREE = 0x006A;
public static final int MISFIT_WEARABLES = 0x00DF;
public static final int MONSTER = 0x0070;
public static final int MSTAR_SEMICONDUCTOR = 0x007A;
public static final int MUZIK = 0x00DE;
public static final int NEC_LIGHTING = 0x0095;
public static final int NIKE = 0x0078;
public static final int NINE_SOLUTIONS = 0x0066;
public static final int ODM_TECHNOLOGY = 0x0096;
public static final int OMEGAWAVE = 0x00AE;
public static final int ONSET_COMPUTER = 0x00C5;
public static final int OTL_DYNAMICS = 0x00A5;
public static final int PANDA_OCEAN = 0x00A6;
public static final int PASSIF_SEMICONDUCTOR = 0x00B0;
public static final int PETER_SYSTEMTECHNIK = 0x00AD;
public static final int POLAR_ELECTRO = 0x006B;
public static final int POLAR_ELECTRO_EUROPE = 0x00D1;
public static final int PROCTER_AND_GAMBLE = 0x00DC;
public static final int QUALCOMM_CONNECTED_EXPERIENCES = 0x00D8;
public static final int QUALCOMM_INNOVATION_CENTER = 0x00B8;
public static final int QUALCOMM_LABS = 0x008C;
public static final int QUALCOMM_TECHNOLOGIES = 0x00D7;
public static final int QUINTIC = 0x008E;
public static final int QUUPPA = 0x00C7;
public static final int RDA_MICROELECTRONICS = 0x0061;
public static final int SAMSUNG_ELECTRONICS = 0x0075;
public static final int SARIS_CYCLING_GROUP = 0x00B1;
public static final int SEERS_TECHNOLOGY = 0x007D;
public static final int SELFLY = 0x00C6;
public static final int SEMILINK = 0x00E2;
public static final int SENNHEISER_COMMUNICATIONS = 0x0082;
public static final int SHANGHAI_SUPER_SMART_ELECTRONICS = 0x0072;
public static final int SHENZHEN_EXCELSECU_DATA_TECHNOLOGY = 0x00C1;
public static final int SOUND_ID = 0x006F;
public static final int SPORTS_TRACKING_TECHNOLOGIES = 0x007E;
public static final int SR_MEDIZINELEKTRONIK = 0x00A1;
public static final int STALMART_TECHNOLOGY = 0x00BF;
public static final int STARKEY_LABORATORIES = 0x00BA;
public static final int STOLLMAN_E_PLUS_V = 0x008F;
public static final int SUMMIT_DATA_COMMUNICATIONS = 0x006E;
public static final int SUUNTO = 0x009F;
public static final int SWIRL_NETWORKS = 0x00B5;
public static final int S_POWER_ELECTRONICS = 0x00BB;
public static final int TAIXINGBANG_TECHNOLOGY = 0x00D3;
public static final int THINKOPTICS = 0x0092;
public static final int TIMEKEEPING_SYSTEMS = 0x0083;
public static final int TIMEX_GROUP_USA = 0x00D6;
public static final int TOPCORN_POSITIONING_SYSTEMS = 0x008B;
public static final int TRELAB = 0x00B7;
public static final int TXTR = 0x00DA;
public static final int UNIVERSAL_ELECTRONICS = 0x0093;
public static final int VERTU = 0x00A2;
public static final int VISTEON = 0x00A7;
public static final int VOYETRA_TURTLE_BEACH = 0x00D9;
public static final int WUXI_VIMICRO = 0x0081;
public static final int ZER01_TV = 0x0098;
public static final int ZOMM = 0x0074;
public static final int ZSCAN_SOFTWARE = 0x008D;
```

## SKIP
- android.bluetooth.BluetoothAdapter: the only entry is `m:@RequiresPermission`, an annotation token from the name scan, not a member. Nothing to add. The same token appears under WallpaperManager and JobInfo.Builder and is ignored there.

## Notes
1. Premise correction (changes the priorities): javac inlines compile-time constants (static final primitives or Strings with a constant initializer) into the app's own dex. A missing constant therefore does not raise NoSuchFieldError at runtime. Only non-constant fields (the CREATOR fields here), methods and classes do. api-stubgen.py makes the same call: its field scan skips constants because "constants are inlined by app compilers". The constants above are still listed with verified values since they cost nothing, but their runtime value is low. The real gaps are JobInfo's getters, the SliceProvider superclass and the CREATOR fields.
2. Overlay ownership: JobInfo, JobParameters, Slice and SliceItem already have copies in overlay/jbr-compat-src/ (the aosp-art copies are identical, checked with cmp). Edit the overlay and keep the tree copy in sync by hand. scripts/apply-overlay excludes jbr-compat-src. New hand-written classes go into frameworks/base/jbr-compat-classes.list by hand (HANDOFF section 4b). Do not re-run api-stubgen.py or api-stubgen-classes.py with --apply: HANDOFF says that deletes hand-edited bodies.
3. android.app.slice is in the default --exclude list of scripts/api-stubgen-classes.py, so the slice stubs are hand-written on purpose, in line with the existing "API shape only" overlays.
4. Method cost: about 60 new methods, all in classes listed in jbr-compat-classes.list (framework-compat.jar). Constant-only entries add zero methods. WallpaperManager, BackupAgent, AppWidgetManager, AppWidgetProviderInfo and BluetoothAssignedNumbers get constants only.
5. Patch-route files (WallpaperManager, BackupAgent, AppWidgetManager, AppWidgetProviderInfo, BluetoothAssignedNumbers): commit on jbr-dev and run scripts/export-patches (CLAUDE.md rule 4). Add a docs/04 line for each, with cost 0 RAM and 0 methods.
6. Not built: this was a read-only scan. Every type the sketches use was checked to exist in aosp-art (PendingIntent, RemoteInput, Icon, ClipData, NetworkRequest, ContentProvider, ContentValues, Cursor, Bundle, Parcel, Parcelable, PackageManager, ContextImpl). Compilation was not run.
