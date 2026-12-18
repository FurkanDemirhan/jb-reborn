#!/usr/bin/env python3
"""A93 (aosp-art, on top of A79): installd passes `--profile-file=/data/dalvik-cache/profiles/<pkg> --top-k-profile-threshold=90` to dex2oat for /data apks when a USABLE ART-5.1 sampler profile exists
(first line total/null/boot with total >= persist.jbr.profopt.minsamples, default 2000) and persist.jbr.profopt=1.  <pkg> is derived from the apk name /data/app/<pkg>-N.apk.  dex2oat then compiles only the hot non-leaf methods
(+ all leaf methods): ChatGPT oat 300 MB -> 95 MB, compile 288 s -> 177 s, cold start 4.8 s -> 3.4 s (docs/OPTIMIZATION-LOG.md).  Without a usable profile the A79 policy is unchanged.  Idempotent."""
import os, re
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
p = T + "/frameworks/base/cmds/installd/commands.c"
s = open(p, encoding="utf-8").read()
if "jbr [A93]" in s: print("already"); raise SystemExit
m = re.search(r'        execl\("/system/bin/dex2oat", "dex2oat", zip_arg, zloc, oat_arg, oloc, "--instruction-set=arm", jbr_f, "--runtime-arg", "-Xms64m", "--runtime-arg", "-Xmx384m", "--runtime-arg", "-Xnorelocate", \(char\*\) NULL\);\n', s)
assert m, "A79 execl not found"
new = r'''        {   /* jbr [A93]: profile-guided compile when a usable sampler profile exists */
            char jbr_po[PROPERTY_VALUE_MAX], jbr_ms[PROPERTY_VALUE_MAX], jbr_pf[PKG_PATH_MAX + 40], jbr_parg[PKG_PATH_MAX + 60];
            const char* jbr_argv[24]; int jbr_n = 0;
            jbr_argv[jbr_n++] = "dex2oat"; jbr_argv[jbr_n++] = zip_arg; jbr_argv[jbr_n++] = zloc; jbr_argv[jbr_n++] = oat_arg; jbr_argv[jbr_n++] = oloc;
            jbr_argv[jbr_n++] = "--instruction-set=arm"; jbr_argv[jbr_n++] = jbr_f;
            jbr_argv[jbr_n++] = "--runtime-arg"; jbr_argv[jbr_n++] = "-Xms64m"; jbr_argv[jbr_n++] = "--runtime-arg"; jbr_argv[jbr_n++] = "-Xmx384m";
            jbr_argv[jbr_n++] = "--runtime-arg"; jbr_argv[jbr_n++] = "-Xnorelocate";
            property_get("persist.jbr.profopt", jbr_po, "0");
            property_get("persist.jbr.profopt.minsamples", jbr_ms, "2000");
            if (jbr_po[0] == '1' && strncmp(input_file_name, "/data/app/", 10) == 0 && strchr(input_file_name + 10, '/') == NULL) {
                char jbr_pkg[PKG_NAME_MAX + 1]; snprintf(jbr_pkg, sizeof(jbr_pkg), "%s", input_file_name + 10);
                char* jbr_dash = strrchr(jbr_pkg, '-'); if (jbr_dash) *jbr_dash = 0;
                snprintf(jbr_pf, sizeof(jbr_pf), "/data/dalvik-cache/profiles/%s", jbr_pkg);
                FILE* jbr_f1 = fopen(jbr_pf, "r"); unsigned long jbr_total = 0, jbr_a = 0, jbr_b = 0;
                if (jbr_f1) { char jbr_l[128]; if (fgets(jbr_l, sizeof(jbr_l), jbr_f1) && sscanf(jbr_l, "%lu/%lu/%lu", &jbr_total, &jbr_a, &jbr_b) == 3 && jbr_total >= (unsigned long) atol(jbr_ms)) {
                    snprintf(jbr_parg, sizeof(jbr_parg), "--profile-file=%s", jbr_pf);
                    jbr_argv[jbr_n++] = jbr_parg; jbr_argv[jbr_n++] = "--top-k-profile-threshold=90";
                    ALOGI("dexopt %s: profile-guided (%lu samples)", input_file_name, jbr_total);
                } fclose(jbr_f1); }
            }
            jbr_argv[jbr_n] = NULL;
            execv("/system/bin/dex2oat", (char* const*) jbr_argv);
        }
'''
open(p, "w", encoding="utf-8").write(s[:m.start()] + new + s[m.end():]); print("patched")
