# apiscan stub-g03
summary: 216 items; IMPL 18 (H 0 / M 14 / L 4); OK 103; SKIP 95

Paths: our files are relative to `aosp-art/`; A10 refs are relative to `ref/android-10/`. Sketches are not compiled; every member they use was grepped in `aosp-art/`.

## IMPL
### frameworks/base/core/java/android/app/backup/BackupAgent.java :: BackupAgent (per-method)
- `public void onRestore(BackupDataInput, long, ParcelFileDescriptor)` | M | stub drops restore work for apps overriding the long overload | A10: frameworks/base/core/java/android/app/backup/BackupAgent.java:323 (system passes long: :1018) | sketch: `{ onRestore(data, (int) appVersionCode, newState); }` keep `throws IOException`. Ship with the call-site change in our `doRestore` (BackupAgent.java:517): call `onRestore(input, (long) appVersionCode, newState)`. Stub first: the call-site change alone turns every restore into a no-op.

### frameworks/base/core/java/android/app/backup/BackupDataOutput.java :: BackupDataOutput (per-method)
- `public long getQuota()` | L | 4.2.2 passes no quota; A10 fd-only ctor reports -1 (unknown) | A10: frameworks/base/core/java/android/app/backup/BackupDataOutput.java:79-81, :106 | sketch: `public long getQuota() { return -1; }`

### frameworks/base/core/java/android/app/backup/FullBackupDataOutput.java :: FullBackupDataOutput (per-method)
- `public long getQuota()` | L | same unknown-quota case as BackupDataOutput | A10: frameworks/base/core/java/android/app/backup/FullBackupDataOutput.java:25 | sketch: `public long getQuota() { return -1; }`

### frameworks/base/core/java/android/app/usage/NetworkStatsManager.java :: NetworkStatsManager (per-method)
Prerequisite, outside this list: ContextImpl registers no NETWORK_STATS_SERVICE ("netstats", Context.java:2143), so `getSystemService` returns null and these methods are unreachable until it does. Register with `new NetworkStatsManager()` (no explicit ctor in our class). Lead decision: zeros are silently wrong data; null-to-empty only prevents NPEs.
- `queryDetails(int, String, long, long)` | M | null crashes callers; A10 never returns null | A10: frameworks/base/core/java/android/app/usage/NetworkStatsManager.java:401 | sketch: `return new NetworkStats();` (empty cursor)
- `queryDetailsForUid(int, String, long, long, int)` | M | same | A10: frameworks/base/core/java/android/app/usage/NetworkStatsManager.java:299 | sketch: `return new NetworkStats();`
- `queryDetailsForUidTag(int, String, long, long, int, int)` | M | same | A10: frameworks/base/core/java/android/app/usage/NetworkStatsManager.java:317 | sketch: `return new NetworkStats();`
- `queryDetailsForUidTagState(int, String, long, long, int, int, int)` | M | same | A10: frameworks/base/core/java/android/app/usage/NetworkStatsManager.java:351 | sketch: `return new NetworkStats();`
- `querySummary(int, String, long, long)` | M | same | A10: frameworks/base/core/java/android/app/usage/NetworkStatsManager.java:271 | sketch: `return new NetworkStats();`
- `querySummaryForDevice(int, String, long, long)` | M | Bucket is never null in A10 | A10: frameworks/base/core/java/android/app/usage/NetworkStatsManager.java:201 | sketch: `return new NetworkStats.Bucket();` (zeros)
- `querySummaryForUser(int, String, long, long)` | M | same | A10: frameworks/base/core/java/android/app/usage/NetworkStatsManager.java:234 | sketch: `return new NetworkStats.Bucket();` (zeros)

### frameworks/base/core/java/android/appwidget/AppWidgetHost.java :: AppWidgetHost (per-method)
- `startAppWidgetConfigureActivityForResult(Activity, int, int, int, Bundle)` | M | config activity never starts; host waits forever | A10: frameworks/base/core/java/android/appwidget/AppWidgetHost.java:283-302 | sketch: IAppWidgetService has no createAppWidgetConfigIntentSender, so go through getAppWidgetInfo. Needs Intent and ActivityNotFoundException imports (check).
```
AppWidgetProviderInfo info = AppWidgetManager.getInstance(activity).getAppWidgetInfo(appWidgetId);
if (info == null || info.configure == null) throw new android.content.ActivityNotFoundException();
activity.startActivityForResult(new Intent(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE)
        .setComponent(info.configure).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
        .addFlags(intentFlags), requestCode, options);
```

### frameworks/base/core/java/android/appwidget/AppWidgetManager.java :: AppWidgetManager (per-method)
Imports: add `import java.util.ArrayList;` (ours imports only List and WeakHashMap).
- `bindAppWidgetIdIfAllowed(int, UserHandle, ComponentName, Bundle)` | M | always false, so programmatic binds fail | A10: frameworks/base/core/java/android/appwidget/AppWidgetManager.java:1000-1006 | sketch: `return user != null && user.getIdentifier() == UserHandle.myUserId() && bindAppWidgetIdIfAllowed(appWidgetId, provider, options);` (3-arg overload is ours at :693)
- `getInstalledProvidersForPackage(String, UserHandle)` | M | empty list hides the app's widgets from pickers | A10: frameworks/base/core/java/android/appwidget/AppWidgetManager.java:784-794 | sketch:
```
if (user != null && user.getIdentifier() != UserHandle.myUserId()) return new ArrayList<AppWidgetProviderInfo>();
ArrayList<AppWidgetProviderInfo> out = new ArrayList<AppWidgetProviderInfo>();
for (AppWidgetProviderInfo info : getInstalledProviders(AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN))
    if (packageName.equals(info.provider.getPackageName())) out.add(info);
return out;
```
- `getInstalledProvidersForProfile(UserHandle)` | M | empty list hides all widgets | A10: frameworks/base/core/java/android/appwidget/AppWidgetManager.java:758-766 | sketch: `if (user != null && user.getIdentifier() != UserHandle.myUserId()) return java.util.Collections.<AppWidgetProviderInfo>emptyList(); return getInstalledProviders(AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN);` (explicit type witness needed under javac 7)

### frameworks/base/core/java/android/appwidget/AppWidgetProviderInfo.java :: AppWidgetProviderInfo (per-method)
- `getProfile()` | M | null: apps that compare or print it throw | A10: frameworks/base/core/java/android/appwidget/AppWidgetProviderInfo.java:364-366 | sketch: `return android.os.Process.myUserHandle();` shortcut: assumes the provider sits in the caller's user, true on 4.2.2 (no work profile).
- `loadLabel(PackageManager)` | M | null label breaks widget pickers | A10: frameworks/base/core/java/android/appwidget/AppWidgetProviderInfo.java:311-317 | sketch: `return label == null ? null : label.trim();` (`label` is filled by frameworks/base/services/java/com/android/server/AppWidgetServiceImpl.java:1458)
- `loadPreviewImage(Context, int)` | L | no preview drawable | A10: frameworks/base/core/java/android/appwidget/AppWidgetProviderInfo.java:355-357 | sketch: `return previewImage == 0 ? null : context.getPackageManager().getDrawable(provider.getPackageName(), previewImage, null);` (density ignored, as in our `loadIcon`)

### frameworks/base/core/java/android/bluetooth/BluetoothDevice.java :: BluetoothDevice (per-method)
- `getType()` | L | always UNKNOWN; the 4.2.2 Java API exposes no LE scan, so reported devices are classic | A10: frameworks/base/core/java/android/bluetooth/BluetoothDevice.java:322-337 (constants), :1033 | sketch: add the new field `public static final int DEVICE_TYPE_CLASSIC = 1;` (ours has no DEVICE_TYPE_* constants) and `public int getType() { return DEVICE_TYPE_CLASSIC; }`

## OK / SKIP
- AssistStructure: OK (73) feature absent: nothing sends EXTRA_ASSIST_STRUCTURE (AutofillManager.java:22 is only the constant), so the class is unreachable. Generated Parcelable with CREATOR = null (a Parcel read would NPE; unreachable today). A10 is 2455 lines, so REPLACE-CLASS is not worth it.
- BackupAgent: OK (2) onQuotaExceeded (A10 :533) and onRestoreFinished (A10 :949) are empty A10 hooks.
- BackupDataOutput: OK (1) getTransportFlags; A10 default is 0 (:81).
- FullBackupDataOutput: OK (1) getTransportFlags; 0 as in A10.
- BackupManager: OK (1) getUserForAncestralSerialNumber. Neither IBackupManager.aidl nor BackupManagerService has the method; work profile absent; null is A10's @Nullable "no such profile" answer.
- JobScheduler: OK (1) ctor is a no-op on purpose; the working scheduler is JbrJobScheduler (ContextImpl JOB_SCHEDULER_SERVICE, hand-written AlarmManager shortcut). This input omits JobScheduler's six abstract methods (cancel, schedule, ...); not in my scope.
- JobServiceEngine: OK (3) JobService.java:33-34 and JbrJobScheduler call jobFinished directly; nothing uses the engine's binder.
- RoleManager: OK (3) isRoleAvailable and isRoleHeld false are correct (roles are an Android 10 service). createRequestRoleIntent returns a bare Intent (A10 :201 sets ACTION_REQUEST_ROLE); starting it throws ActivityNotFoundException, so apps must check isRoleAvailable first.
- NetworkStatsManager: OK (1) UsageCallback ctor. SKIP (3) registerUsageCallback x2 and unregisterUsageCallback: A10 (:418-492) registers byte thresholds with the network stats service; no threshold events without that service.
- NetworkStats: SKIP (16) real buckets need INetworkStatsService wiring and the A10 cursor (717 lines). The empty cursor from the IMPL above is the no-data answer.
- UsageEvents: SKIP (12) needs a usage-stats service port (IUsageStats.aidl exists but is not wired to UsageStatsManager) and a PACKAGE_USAGE_STATS grant. USAGE_STATS_SERVICE is not registered, so unreachable today.
- UsageStats: SKIP (13) same reason; a data holder with no producer.
- AppWidgetHostView: OK (2) setExecutor is only an async-inflation hint (sync inflation gives the same result). setOnLightBackground stores a flag that matters only through RemoteViews.setLightBackgroundLayoutId, itself a no-op in our tree (frameworks/base/core/java/android/widget/RemoteViews.java:2505).
- AppWidgetManager: OK (2) isRequestPinAppWidgetSupported and requestPinAppWidget return false (pin-widget feature absent; apps check support first). SKIP (1) updateAppWidgetProviderInfo (A10 :702) re-reads provider meta-data in the service; our IAppWidgetService.aidl has no such call.
- AppWidgetProvider: OK (1) onRestored is an empty A10 hook (:209-210).
- BluetoothAdapter: OK (9) eight LE/offload capability flags return false/0 (no LE or offload API on 4.2.2); stopLeScan no-op is consistent with startLeScan false. SKIP (4) startLeScan x2 (A10 :2906, :2925): the Java LE scanner layer is absent. listenUsingL2capChannel and listenUsingInsecureL2capChannel return null: L2CAP needs stack support that is not exposed; null is an NPE risk.
- BluetoothDevice: SKIP (6) connectGatt x4 and createL2capChannel / createInsecureL2capChannel return null (NPE risk in apps). Native GATT code exists (external/bluetooth/bluedroid/stack/gatt), but IBluetoothGatt and the Java layer are not in our tree; the service port is too big.
- BluetoothGatt: SKIP (24) generated class; no IBluetoothGatt in tree; connectGatt returns null, so these never run. REPLACE-CLASS is not feasible without the service port.
- BluetoothGattServer: SKIP (15) same reason.
- BluetoothHeadset: SKIP (1) sendVendorSpecificResultCode needs HFP vendor AT support in the stack, not exposed on 4.2.2.
- BluetoothHearingAid: OK (3) the hearing-aid profile is absent; no proxy is ever delivered, so empty and 0 answers are right.

## Notes for the lead
1. BackupAgent: the onRestore(long) stub body and the doRestore call-site change must land together (see the IMPL entry).
2. NetworkStatsManager and UsageStatsManager are not registered in ContextImpl, so getSystemService returns null and apps NPE on them. The null-to-empty fix only helps after registration.
3. The most likely NPE source in this group is the factory methods that return null for BLE/L2CAP (connectGatt x4, createL2capChannel x2, listenUsingL2capChannel x2). Fail-fast versus silent is the lead's call.
4. Not checked: the A10 bodies of the BluetoothAdapter capability flags and of the NetworkStatsManager query overloads (only signatures and line numbers were read). Sketches were not compiled.
