- "build failure: method/import may not exist" claims about code that the task says passed the precheck (e.g. ContentProviderClient.releaseQuietly, FileNotFoundException import, StorageVolume.isPrimary, a method added next to a stubgen block): when the task states the framework precheck passed, javac-level doubts are false positives; only report compile problems you can prove from the text.
- "the diff contains no init.rc change": other projects (system/core, bootanimation) are committed separately and are not in a frameworks/base diff; ask for the missing diff in `needs` instead of reporting a missing change.
- Findings with confidence <= 0.5 that only say "could not verify against this tree" are not findings.
- frameworks/base/core/java/android/provider/DocumentsContract.java (ContentProviderClient.releaseQuietly(client);): unverifiable 'build failure' claims; the precheck compiled them
- frameworks/base/core/java/android/provider/DocumentsContract.java (throws FileNotFoundException {): unverifiable 'build failure' claims; the precheck compiled them
- core/java/android/app/Notification.java (public android.graphics.drawable.Icon getLargeIcon() { retur): unverifiable 'build failure' claims; the precheck compiled them
- core/java/android/os/storage/StorageVolume.java (return isPrimary() ? android.os.Environment.getExternalStora): unverifiable 'build failure' claims; the precheck compiled them
- frameworks/base/cmds/bootanimation/BootLog.cpp (execl("/system/bin/logcat", "logcat", "-v", "brief", (char*)): init.rc change is in system/core, a separate commit
- frameworks/base/core/java/android/app/ContextImpl.java (registerService("appwidget", new ServiceFetcher() {
        ): AppWidgetManager.getInstance(Context) is a plain static factory in 4.2.2, not re-entrant into getSystemService
