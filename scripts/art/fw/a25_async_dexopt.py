#!/usr/bin/env python3
"""A25 (aosp-art): ART4 round 2 (Gemini, phone): AMS.attachApplication -> ensurePackageDexOpt -> PMS.performDexOpt ran dex2oat synchronously under the global AMS lock;
WhatsApp took ~340 s (interpret-only, 293 MB) and the Watchdog killed system_server. Now performDexOpt() of a NON-system package is queued on one background thread
(app starts at once; ART falls back to the raw dex when the oat is missing and the app cannot write dalvik-cache; the oat is used from the next process start) and dex2oat
runs at nice 10. System apps keep the synchronous first-boot path. Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
p = T + "/frameworks/base/services/java/com/android/server/pm/PackageManagerService.java"
s = open(p, encoding="utf-8").read()
if "jbr [A25]" in s:
    print("already pms")
else:
    old = """        synchronized (mInstallLock) {
            return performDexOptLI(p, false, false) == DEX_OPT_PERFORMED;
        }
    }

    static final int DEX_OPT_SKIPPED = 0;"""
    new = """        if ((p.applicationInfo.flags & ApplicationInfo.FLAG_SYSTEM) == 0) {   // jbr [A25]: never compile under the AMS lock
            final PackageParser.Package fp = p;
            synchronized (mJbrDexQueued) {
                if (!mJbrDexQueued.add(packageName)) {
                    return false;
                }
            }
            mJbrDexExecutor.execute(new Runnable() {
                public void run() {
                    try {
                        synchronized (mInstallLock) {
                            performDexOptLI(fp, false, false);
                        }
                    } catch (Throwable t) {
                        Slog.w(TAG, "background dexopt failed for " + fp.packageName, t);
                    }
                }
            });
            return false;
        }
        synchronized (mInstallLock) {
            return performDexOptLI(p, false, false) == DEX_OPT_PERFORMED;
        }
    }

    private final java.util.HashSet<String> mJbrDexQueued = new java.util.HashSet<String>();   // jbr [A25]
    private final java.util.concurrent.ExecutorService mJbrDexExecutor =
            java.util.concurrent.Executors.newSingleThreadExecutor();

    static final int DEX_OPT_SKIPPED = 0;"""
    assert old in s
    open(p, "w", encoding="utf-8").write(s.replace(old, new, 1)); print("patched pms")
c = T + "/frameworks/base/cmds/installd/commands.c"
t = open(c, encoding="utf-8").read()
if "jbr [A25]" in t:
    print("already installd")
else:
    old = "    struct stat jbr_st;   /* jbr [A24] */\n"
    assert old in t
    t = t.replace(old, "    setpriority(PRIO_PROCESS, 0, 10);   /* jbr [A25]: background compile */\n" + old, 1)
    if "#include <sys/resource.h>" not in t:
        t = t.replace('#include "installd.h"', '#include "installd.h"\n#include <sys/resource.h>', 1)
    open(c, "w", encoding="utf-8").write(t); print("patched installd")
