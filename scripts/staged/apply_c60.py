#!/usr/bin/env python3
"""C60: split APK installs (Play Store apps via Aurora: base.apk + config.<abi>/<density>/<lang>.apk).
- PackageInstaller compat session (app side): a multi-APK session installs base.apk (named "base.apk", else the largest file) through the
  normal 4.2 install flow; the other APKs travel as a query parameter of the install URI ("file:///.../base.apk?jbr_splits=a:b").
- PackageManagerService.installPackageLI (on success): each split whose signer equals the base's is copied to
  /data/app/<pkg>-N.splits/ (0644) and its native libraries are extracted into the app's nativeLibraryDir; stale <pkg>-*.splits dirs go.
- ActivityThread.getTopLevelResources: every process adds <apk minus .apk>.splits/*.apk as extra asset paths (4.2's ResTable merges
  packages with the same id and picks the best config across them) -> density/language/ABI split resources resolve.
Limits (shortcut): no feature (dex) splits, ApplicationInfo.splitSourceDirs not filled, .splits dir left on uninstall.
Apply when no build runs; commit on jbr-dev in frameworks/base."""
import os
F = os.environ.get("JBR_ROOT", "/Volumes/Android-Source") + "/aosp-4.2.2/frameworks/base/"
def patch(rel, pairs, tag="jbr [C60]"):
    p = F + rel; s = open(p).read()
    if tag in s: print("already:", rel); return
    for old, new in pairs:
        assert s.count(old) == 1, (rel, old[:60], s.count(old)); s = s.replace(old, new)
    open(p, "w").write(s); print("patched:", rel)

patch("core/java/android/content/pm/PackageInstaller.java", [(
"""        if (apks.size() != 1) {
            String msg = apks.isEmpty() ? "Session contains no APK" : "Split APKs (" + apks.size() + " files) cannot be installed on this platform";
            sendStatus(statusReceiver, s.id, s.params.mAppPackageName, apks.isEmpty() ? STATUS_FAILURE_INVALID : STATUS_FAILURE_INCOMPATIBLE, msg, null);
            notifyCallbacks(s.id, 3, false, 0f);
            return;
        }
        File apk = apks.get(0);
        // the platform installer runs as another uid: make the staged APK readable through the whole path
        apk.setReadable(true, false);""",
"""        if (apks.isEmpty()) {
            sendStatus(statusReceiver, s.id, s.params.mAppPackageName, STATUS_FAILURE_INVALID, "Session contains no APK", null);
            notifyCallbacks(s.id, 3, false, 0f);
            return;
        }
        // jbr [C60]: split APKs -- base = "base.apk" (else the largest); the others ride along in the install URI
        File apk = null;
        for (File f : apks) if (f.getName().equals("base.apk")) apk = f;
        if (apk == null) for (File f : apks) if (apk == null || f.length() > apk.length()) apk = f;
        StringBuilder splits = new StringBuilder();
        for (File f : apks) {
            if (f == apk) continue;
            f.setReadable(true, false);
            if (splits.length() > 0) splits.append(':');
            splits.append(f.getAbsolutePath());
        }
        // the platform installer runs as another uid: make the staged APK readable through the whole path
        apk.setReadable(true, false);"""), (
"""        Intent confirm = new Intent(Intent.ACTION_INSTALL_PACKAGE).setDataAndType(Uri.fromFile(apk), "application/vnd.android.package-archive")""",
"""        Uri apkUri = Uri.fromFile(apk);
        if (splits.length() > 0) apkUri = apkUri.buildUpon().appendQueryParameter("jbr_splits", splits.toString()).build();   // jbr [C60]
        Intent confirm = new Intent(Intent.ACTION_INSTALL_PACKAGE).setDataAndType(apkUri, "application/vnd.android.package-archive")""")])

patch("services/java/com/android/server/pm/PackageManagerService.java", [(
"""                res.newUsers = ps.queryInstalledUsers(sUserManager.getUserIds(), true);
            }
        }
    }
""",
"""                res.newUsers = ps.queryInstalledUsers(sUserManager.getUserIds(), true);
            }
        }
        if (res.returnCode == PackageManager.INSTALL_SUCCEEDED) {
            jbrInstallSplits(args.packageURI, pkg);   // jbr [C60]
        }
    }

    /** jbr [C60]: split APKs listed in the install URI -> /data/app/<pkg>-N.splits/ + their native libraries. */
    private void jbrInstallSplits(Uri uri, PackageParser.Package pkg) {
        final String base = pkg.applicationInfo.sourceDir;
        if (base == null || !base.endsWith(".apk") || isForwardLocked(pkg) || isExternal(pkg)) return;
        final File dir = new File(base.substring(0, base.length() - 4) + ".splits");
        final File[] siblings = dir.getParentFile().listFiles();
        if (siblings != null) {
            for (File f : siblings) {   // stale splits of older installs of this package
                if (!f.equals(dir) && f.isDirectory() && f.getName().startsWith(pkg.packageName + "-")
                        && f.getName().endsWith(".splits")) {
                    jbrDeleteTree(f);
                }
            }
        }
        final String list = uri != null && "file".equals(uri.getScheme()) ? uri.getQueryParameter("jbr_splits") : null;
        if (list == null || list.length() == 0) return;
        jbrDeleteTree(dir);
        if (!dir.mkdirs()) {
            Slog.w(TAG, "jbr: cannot create " + dir);
            return;
        }
        FileUtils.setPermissions(dir.getPath(), 0755, -1, -1);
        final File libDir = pkg.applicationInfo.nativeLibraryDir != null ? new File(pkg.applicationInfo.nativeLibraryDir) : null;
        for (String path : list.split(":")) {
            final File src = new File(path);
            if (!src.isFile() || !path.endsWith(".apk")) continue;
            if (!jbrSplitSignedLikeBase(src, pkg)) {
                Slog.w(TAG, "jbr: split " + src.getName() + " of " + pkg.packageName + " skipped (signature differs / unreadable)");
                continue;
            }
            final File dst = new File(dir, src.getName());
            if (!FileUtils.copyFile(src, dst)) {
                Slog.w(TAG, "jbr: copying split " + src + " failed");
                continue;
            }
            FileUtils.setPermissions(dst.getPath(), 0644, -1, -1);
            if (libDir != null) {
                if (!libDir.isDirectory() && libDir.mkdirs()) FileUtils.setPermissions(libDir.getPath(), 0755, -1, -1);
                final int r = NativeLibraryHelper.copyNativeBinariesIfNeededLI(dst, libDir);
                if (r != PackageManager.INSTALL_SUCCEEDED) Slog.w(TAG, "jbr: native libs of split " + dst.getName() + ": " + r);
            }
            Slog.i(TAG, "jbr: installed split " + dst.getName() + " for " + pkg.packageName);
        }
    }

    private boolean jbrSplitSignedLikeBase(File f, PackageParser.Package pkg) {
        try {
            final PackageParser pp = new PackageParser(f.getPath());
            final PackageParser.Package sp = pp.parsePackage(f, f.getPath(), mMetrics, 0);
            if (sp == null || !pkg.packageName.equals(sp.packageName) || !pp.collectCertificates(sp, 0)) return false;
            return pkg.mSignatures != null && compareSignatures(pkg.mSignatures, sp.mSignatures) == PackageManager.SIGNATURE_MATCH;
        } catch (RuntimeException e) {
            Slog.w(TAG, "jbr: cannot verify split " + f, e);
            return false;
        }
    }

    private static void jbrDeleteTree(File f) {
        final File[] kids = f.listFiles();
        if (kids != null) for (File k : kids) jbrDeleteTree(k);
        f.delete();
    }
""")])

patch("core/java/android/app/ActivityThread.java", [(
"""        AssetManager assets = new AssetManager();
        if (assets.addAssetPath(resDir) == 0) {
            return null;
        }
""",
"""        AssetManager assets = new AssetManager();
        if (assets.addAssetPath(resDir) == 0) {
            return null;
        }
        if (resDir != null && resDir.endsWith(".apk")) {   // jbr [C60]: installed split APKs (density/language/ABI)
            final String[] splits = new java.io.File(resDir.substring(0, resDir.length() - 4) + ".splits").list();
            if (splits != null) {
                java.util.Arrays.sort(splits);
                for (String n : splits) {
                    if (n.endsWith(".apk")) assets.addAssetPath(resDir.substring(0, resDir.length() - 4) + ".splits/" + n);
                }
            }
        }
""")])
