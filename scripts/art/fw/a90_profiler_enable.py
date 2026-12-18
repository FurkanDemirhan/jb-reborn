#!/usr/bin/env python3
"""A90 (aosp-art, experiment hook for profile-guided AOT, docs/subagents/reviews/profile-guided-aot.md): ART 5.1's runtime sampler is dormant in our tree.  (1) AndroidRuntime.startVm maps the dalvik.vm.profiler* properties to
-Xenable-profiler/-Xprofile-* (same table as AOSP 5.1), default OFF; (2) ActivityThread.handleBindApplication calls VMRuntime.registerAppInfo for non-system main processes, which starts the sampler only when -Xenable-profiler is on.
The sampler writes /data/dalvik-cache/profiles/<pkg> (the file must pre-exist, owner system, group = shared app gid; installd creates it in the full design).  Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
p = T + "/frameworks/base/core/jni/AndroidRuntime.cpp"
s = open(p, encoding="utf-8").read()
if "jbr [A90]" not in s:
    a = "    initArgs.version = JNI_VERSION_1_4;\n    initArgs.options = mOptions.editArray();"
    assert s.count(a) == 1
    code = r'''    // jbr [A90]: profile-guided AOT experiment: dalvik.vm.profiler=1 turns the ART 5.1 method sampler on (default off)
    char jbrProfEnable[PROPERTY_VALUE_MAX], jbrProfV[8][sizeof("-Xprofile-backoff:") + PROPERTY_VALUE_MAX];
    property_get("dalvik.vm.profiler", jbrProfEnable, "0");
    if (strcmp(jbrProfEnable, "1") == 0) {
        static const struct { const char* prop; const char* fmt; } jbrPO[] = {
            {"dalvik.vm.profile.period-secs", "-Xprofile-period:%s"}, {"dalvik.vm.profile.duration-secs", "-Xprofile-duration:%s"},
            {"dalvik.vm.profile.interval-us", "-Xprofile-interval:%s"}, {"dalvik.vm.profile.backoff-coeff", "-Xprofile-backoff:%s"},
            {"dalvik.vm.profile.top-k-thr", "-Xprofile-top-k-threshold:%s"}, {"dalvik.vm.profile.top-k-ch-thr", "-Xprofile-top-k-change-threshold:%s"}};
        opt.optionString = "-Xenable-profiler"; mOptions.add(opt);
        char jbrPV[PROPERTY_VALUE_MAX];
        property_get("dalvik.vm.profile.start-immed", jbrPV, "");
        if (strcmp(jbrPV, "true") == 0 || strcmp(jbrPV, "1") == 0) { opt.optionString = "-Xprofile-start-immediately"; mOptions.add(opt); }
        for (int i = 0; i < 6; i++) {
            property_get(jbrPO[i].prop, jbrPV, "");
            if (jbrPV[0]) { snprintf(jbrProfV[i], sizeof(jbrProfV[i]), jbrPO[i].fmt, jbrPV); opt.optionString = jbrProfV[i]; mOptions.add(opt); }
        }
    }

'''
    open(p, "w", encoding="utf-8").write(s.replace(a, code + a, 1)); print("runtime patched")
p = T + "/frameworks/base/core/java/android/app/ActivityThread.java"
s = open(p, encoding="utf-8").read()
if "jbr [A90]" not in s:
    a = "        mBoundApplication = data;\n"
    assert s.count(a) == 1
    code = a + """        // jbr [A90]: profile-guided AOT: start the ART method sampler (only active with dalvik.vm.profiler=1) for non-system main processes
        if ((data.appInfo.flags & ApplicationInfo.FLAG_SYSTEM) == 0 && data.processName != null && data.processName.equals(data.appInfo.packageName)) {
            try { dalvik.system.VMRuntime.registerAppInfo(data.appInfo.packageName, data.appInfo.dataDir, data.processName); } catch (Throwable t) { }
        }
"""
    open(p, "w", encoding="utf-8").write(s.replace(a, code, 1)); print("activitythread patched")
