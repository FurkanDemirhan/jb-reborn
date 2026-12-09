/* jbr [compat API 21], hand-written: a launcher activity as listed by LauncherApps, over a PackageManager ResolveInfo. */
package android.content.pm;

/**
 * jbr [compat API 21]: launcher activity entry.
 * @hide
 */
public class LauncherActivityInfo {
    private final android.content.Context mContext;
    private final ResolveInfo mInfo;

    /** @hide */
    public LauncherActivityInfo(android.content.Context context, ResolveInfo info) { mContext = context; mInfo = info; }

    public android.content.ComponentName getComponentName() { return new android.content.ComponentName(mInfo.activityInfo.packageName, mInfo.activityInfo.name); }
    public android.os.UserHandle getUser() { return android.os.Process.myUserHandle(); }
    public CharSequence getLabel() { return mInfo.loadLabel(mContext.getPackageManager()); }
    public String getName() { return mInfo.activityInfo.name; }
    public ApplicationInfo getApplicationInfo() { return mInfo.activityInfo.applicationInfo; }
    public long getFirstInstallTime() {
        try { return mContext.getPackageManager().getPackageInfo(mInfo.activityInfo.packageName, 0).firstInstallTime; } catch (PackageManager.NameNotFoundException e) { return 0; }
    }
    public android.graphics.drawable.Drawable getIcon(int density) {
        int res = mInfo.activityInfo.getIconResource();
        if (density != 0 && res != 0) {
            try { return mContext.getPackageManager().getResourcesForApplication(mInfo.activityInfo.applicationInfo).getDrawableForDensity(res, density); }
            catch (PackageManager.NameNotFoundException e) { /* fall through */ } catch (android.content.res.Resources.NotFoundException e) { /* fall through */ }
        }
        return mInfo.loadIcon(mContext.getPackageManager());
    }
    public android.graphics.drawable.Drawable getBadgedIcon(int density) { return getIcon(density); }
}
