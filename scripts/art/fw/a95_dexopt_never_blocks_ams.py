#!/usr/bin/env python3
"""A95: performDexOpt() runs under the activity manager lock. For a system app it took mInstallLock, which a compile in the
background (or a package install) may hold for minutes: watchdog restart of system_server (r124, first start after a flash).
Now a system app also goes to the background queue while anything is being compiled. Bundled apps with their own library folder
(microG, stores) always do, and they are skipped by the boot-time pass. usage: a95_... [aosp-art]"""
import os, sys
R = sys.argv[1] if len(sys.argv) > 1 else os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../../aosp-art')
D = os.path.join(R, 'frameworks/base/services/java/com/android/server/pm/')

def edit(name, pairs, mark):
    s = open(D + name).read()
    if mark in s: print(name, 'already done'); return
    for a, b in pairs:
        if b in s: continue
        assert s.count(a) == 1, (name, s.count(a), a)
        s = s.replace(a, b)
    open(D + name, 'w').write(s); print(name, 'patched')

edit('Installer.java', [('''        builder.append(isPublic ? " 1" : " 0");
        return execute(builder.toString());
    }

    public int movedex''', '''        builder.append(isPublic ? " 1" : " 0");
        mJbrCompiling = true;
        try {
            return execute(builder.toString());
        } finally {
            mJbrCompiling = false;
        }
    }

    volatile boolean mJbrCompiling;   // jbr [A95]: dex2oat may run for minutes; the caller holds mInstallLock

    public int movedex''')], 'mJbrCompiling')

edit('PackageManagerService.java', [
('''        if ((p.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) == 0
                || jbrBundledLibDir(p.mScanPath) != null) {   // jbr [A25]: never compile under the AMS lock''',
 '''        boolean background = (p.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) == 0
                || jbrBundledLibDir(p.mScanPath) != null || mInstaller.mJbrCompiling;
        synchronized (mJbrDexQueued) {   // jbr [A95]: a queued job is about to take mInstallLock
            background |= !mJbrDexQueued.isEmpty();
        }
        if (background) {   // jbr [A25]: never compile, or wait for a compile, under the AMS lock'''),
('''                            synchronized (mInstallLock) { mInstaller.rmdex(fp.mScanPath); }
                            synchronized (mJbrDexQueued) { mJbrDexQueued.remove(fp.packageName); }
                            return;''', '''                            synchronized (mInstallLock) { mInstaller.rmdex(fp.mScanPath); }
                            return;'''),
('''                        synchronized (mJbrDexQueued) { mJbrDexQueued.remove(fp.packageName); }   // in-flight set only: later passes may queue it again
                    } catch (Throwable t) {
                        Slog.w(TAG, "background dexopt failed for " + fp.packageName, t);
                    }''', '''                    } catch (Throwable t) {
                        Slog.w(TAG, "background dexopt failed for " + fp.packageName, t);
                    } finally {   // in-flight set only: later passes may queue it again
                        synchronized (mJbrDexQueued) { mJbrDexQueued.remove(fp.packageName); }
                    }'''),
], 'jbr [A95]')
