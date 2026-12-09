# diff-reviewer — ok

do not build until F1/F3 are checked: the new SAF helpers call an API-24-only ContentProviderClient.releaseQuietly and declare an unqualified FileNotFoundException; the boot log screen also has no init.rc permission change in the diff, so logcat will not be readable. The rest is semantics/robustness on the compat stubs.

## BLOCKER [F1] frameworks/base/core/java/android/provider/DocumentsContract.java:998
`ContentProviderClient.releaseQuietly(client);`
- fact: The five new SAF helpers (copyDocument, moveDocument, removeDocument, ejectRoot, findDocumentPath) all end with `finally { ContentProviderClient.releaseQuietly(client); }`.
- why: A compile error in framework.jar stops the whole image build. I could only verify it against the 4.2.2 source, not against this tree.
- impact: Build failure of framework.jar (5 call sites, all in the new block starting at line 998). (confidence 0.7, trap None)
```
sketch:
} finally {
    if (client != null) {
        try { client.release(); } catch (Exception ignored) { }
    }
}
```
- verify: grep -n releaseQuietly frameworks/base/core/java/android/content/ContentProviderClient.java

## BLOCKER [F3] frameworks/base/core/java/android/provider/DocumentsContract.java:998
`throws FileNotFoundException {`
- fact: copyDocument, moveDocument, removeDocument and findDocumentPath declare `throws FileNotFoundException` unqualified, while the nested Path class uses fully-qualified types (android.os.Parcel, java.util.List).
- why: One missing import fails the build, and it is a one-line check.
- impact: Build failure of framework.jar if the import is absent. (confidence 0.5, trap None)
```
sketch:
import java.io.FileNotFoundException;
```
- verify: grep -n 'import java.io.FileNotFoundException' frameworks/base/core/java/android/provider/DocumentsContract.java

## IMPORTANT [F2] frameworks/base/cmds/bootanimation/BootLog.cpp:82
`execl("/system/bin/logcat", "logcat", "-v", "brief", (char*) NULL);`
- fact: The boot log forks /system/bin/logcat and reads its stdout; the supplied diff contains no init.rc change.
- why: The intent line says 'init.rc group log', but no init.rc hunk is in the diff, so the permission is probably missing.
- impact: The feature silently shows one error line on every boot; no crash, no boot failure. (confidence 0.6, trap None)
```
sketch (system/core/rootdir/init.rc):
service bootanim /system/bin/bootanimation
    class main
    user graphics
    group graphics log
    disabled
    oneshot
```
- verify: grep -n -A6 'service bootanim' system/core/rootdir/init.rc

## IMPORTANT [F4] core/java/android/app/Notification.java:2726
`public android.graphics.drawable.Icon getLargeIcon() { return largeIcon == null ? null : android.graphics.drawable.Icon.createWithBitmap(largeIcon); }`
- fact: The method is added directly above an existing 'jbr [compat stub]: API 18-29 method, default behaviour only.' block; the same add-without-removing pattern is in AppOpsManager.unsafeCheckOp*, StorageVolume.getState/getUuid, BulletSpan.getColor and MediaMetadataRetriever.close().
- why: Generators are not safe to re-run and their stubs are not visible in the diff hunks.
- impact: Build failure in up to 5 files; if no stub exists, no impact. (confidence 0.5, trap T6)
- verify: for f in Notification AppOpsManager StorageVolume BulletSpan MediaMetadataRetriever; do grep -n 'getLargeIcon\|unsafeCheckOp\|getState()\|getUuid()\|getColor()\|void close()' <file>; done and check whether the hit is inside jbr-stubgen begin/end

## IMPORTANT [F5] core/java/android/os/storage/StorageVolume.java:92
`return isPrimary() ? android.os.Environment.getExternalStorageState() : android.os.Environment.MEDIA_MOUNTED;`
- fact: getState() calls isPrimary().
- why: The 4.2.2 StorageVolume is small (mostly getPath/getDescription/isRemovable/isEmulated).
- impact: Build failure of framework.jar, or a duplicate-method error. (confidence 0.5, trap None)
- verify: grep -n 'isPrimary\|getState\|mState' frameworks/base/core/java/android/os/storage/StorageVolume.java

## MINOR [F6] core/java/android/os/storage/StorageVolume.java:96
`public String getUuid() { return null; }`
- fact: getUuid() always returns null and getState() returns MEDIA_MOUNTED for every non-primary volume.
- why: For the primary volume the values match A10; only the secondary volume is lied about.
- impact: Wrong state for a second volume; no crash. (confidence 0.6, trap T8)
- verify: check whether StorageManager exposes more than one StorageVolume on this device

## MINOR [F7] core/java/android/provider/DocumentsContract.java:998
`Log.w(TAG, "Failed to copy document", e);`
- fact: The new helpers catch Exception and return null/false.
- why: Only the catch is wrong, the happy path matches A10.
- impact: Harder debugging for apps; no crash. (confidence 0.7, trap None)
- verify: compare with ref/android-10 DocumentsContract.copyDocument

## MINOR [F8] core/java/android/provider/DocumentsProvider.java:631
`ejectRoot(rootUri.getPathSegments().get(1));`
- fact: The root id is taken as path segment 1 without checking the segment count or that the URI is a root URI.
- why: The rest of the eject branch (authority check, MANAGE_DOCUMENTS) matches A10.
- impact: Provider crash on a malformed call only. (confidence 0.8, trap None)
- verify: read the eject branch and compare with DocumentsContract.isRootUri

## MINOR [F9] core/java/android/provider/DocumentsContract.java:998
`public Path createFromParcel(android.os.Parcel in) { return new Path(in.readString(), in.createStringArrayList()); }`
- fact: Path stores the caller's List directly and its constructor rejects a null/empty list.
- why: A10's Path copies nothing either, but does not throw from the parcel path in the same way.
- impact: Rare IllegalArgumentException on unparcel; aliasing bug for callers. (confidence 0.6, trap None)
- verify: write a small parcel round-trip test for Path

## MINOR [F10] frameworks/base/cmds/bootanimation/bootanimation_main.cpp:53
`if (!noBootAnimation && atoi(bootlog)) return jbrRunBootLog();`
- fact: jbrRunBootLog() returns 1 on any SurfaceComposerClient/display/surface/pipe error and main returns immediately.
- why: No fallback path is in the diff.
- impact: Cosmetic (black boot screen), bootanim is oneshot and the system still boots. (confidence 0.7, trap None)
```
sketch:
if (!noBootAnimation && atoi(bootlog)) {
    if (jbrRunBootLog() == 0) return 0;
}
```
- verify: force persist.jbr.bootlog=1 with a broken display and watch the screen

## MINOR [F11] core/java/android/os/storage/StorageVolume.java:99
`return new android.content.Intent(android.content.Intent.ACTION_OPEN_DOCUMENT_TREE);`
- fact: createOpenDocumentTreeIntent() ignores the volume and createAccessIntent() always returns null.
- why: Benign for the primary volume, wrong for a second one.
- impact: Picker opens at the wrong root on a multi-volume device. (confidence 0.6, trap None)
- verify: compare with ref/android-10 StorageVolume.createOpenDocumentTreeIntent

### observations
- getUuid() returning null is correct for the primary volume in A10; only a removable volume needs the real UUID.
- The boot log draws raw logcat lines of every tag on screen - it can show user data (accounts, URLs) during boot; filtering tags would be safer.
- The new methods are placed outside the jbr-stubgen blocks, which is the right place if no stub with the same signature exists.

### questions
- Is the change mirrored into the other tree? The supplied diff is from one tree only; T5 requires the same framework/libcore edits in aosp-4.2.2 and aosp-art.
- Is there a docs/04 row with a cost for A55 (boot log) and for each SAF/StorageVolume/AppOps/Notification/MediaMetadataRetriever backport (T16)?
- Does the 4.2.2 DocumentsProvider have a mAuthority field (used by the new eject branch)?
- Was init.rc changed to give the bootanim service group log?

### needs
- frameworks/base/core/java/android/provider/DocumentsContract.java:1-40 (imports) and the full new text
- frameworks/base/core/java/android/content/ContentProviderClient.java (is releaseQuietly backported?)
- frameworks/base/core/java/android/provider/DocumentsProvider.java around call() and the mAuthority field
- core/java/android/os/storage/StorageVolume.java full text (isPrimary? existing getState/getUuid?)
- system/core/rootdir/init.rc bootanim service
- the mirror of every changed file between aosp-4.2.2 and aosp-art
