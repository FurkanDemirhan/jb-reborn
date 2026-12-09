/*
 * jbr [compat API 26], hand-written over StatFs and plain directory sizes (there is one storage volume per kind on this platform).
 */
package android.app.usage;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.os.Environment;
import android.os.StatFs;
import android.os.UserHandle;
import java.io.File;
import java.io.IOException;
import java.util.UUID;

/**
 * Query accurate storage statistics.
 * @hide
 */
public class StorageStatsManager {
    private final Context mContext;

    /** @hide */
    public StorageStatsManager() { mContext = null; }

    /** @hide */
    public StorageStatsManager(Context context) { mContext = context; }

    private static StatFs fs(UUID uuid) throws IOException {
        try {
            return new StatFs(Environment.getDataDirectory().getAbsolutePath());
        } catch (IllegalArgumentException e) {
            throw new IOException(e.getMessage());
        }
    }

    public long getTotalBytes(UUID storageUuid) throws IOException {
        StatFs s = fs(storageUuid);
        return s.getBlockCount() * (long) s.getBlockSize();
    }

    public long getFreeBytes(UUID storageUuid) throws IOException {
        StatFs s = fs(storageUuid);
        return s.getAvailableBlocks() * (long) s.getBlockSize();
    }

    private static long size(File f, int depth) {
        if (f == null || depth > 24) return 0;
        long n = 0;
        File[] list = f.listFiles();
        if (list == null) return f.length();
        for (File c : list) n += c.isDirectory() ? size(c, depth + 1) : c.length();
        return n;
    }

    public StorageStats queryStatsForPackage(UUID storageUuid, String packageName, UserHandle user)
            throws PackageManager.NameNotFoundException, IOException {
        if (mContext == null) throw new IOException("no context");
        ApplicationInfo ai = mContext.getPackageManager().getApplicationInfo(packageName, 0);
        StorageStats st = new StorageStats();
        st.codeBytes = new File(ai.sourceDir).length();
        File data = new File(ai.dataDir);
        long cache = size(new File(data, "cache"), 0);
        st.cacheBytes = cache;
        st.dataBytes = size(data, 0);   // like upstream: data includes the cache
        return st;
    }

    public StorageStats queryStatsForUid(UUID storageUuid, int uid) throws IOException {
        StorageStats total = new StorageStats();
        if (mContext == null) return total;
        String[] pkgs = mContext.getPackageManager().getPackagesForUid(uid);
        if (pkgs == null) return total;
        for (String p : pkgs) {
            try {
                StorageStats s = queryStatsForPackage(storageUuid, p, null);
                total.codeBytes += s.codeBytes; total.dataBytes += s.dataBytes; total.cacheBytes += s.cacheBytes;
            } catch (PackageManager.NameNotFoundException ignored) { }
        }
        return total;
    }

    public StorageStats queryStatsForUser(UUID storageUuid, UserHandle user) throws IOException {
        StorageStats total = new StorageStats();
        if (mContext == null) return total;
        for (ApplicationInfo ai : mContext.getPackageManager().getInstalledApplications(0)) {
            total.codeBytes += new File(ai.sourceDir).length();
            total.dataBytes += size(new File(ai.dataDir), 0);
            total.cacheBytes += size(new File(ai.dataDir, "cache"), 0);
        }
        return total;
    }

    public ExternalStorageStats queryExternalStatsForUser(UUID storageUuid, UserHandle user) throws IOException {
        ExternalStorageStats e = new ExternalStorageStats();
        File ext = Environment.getExternalStorageDirectory();
        e.totalBytes = size(ext, 0);
        return e;
    }
}
