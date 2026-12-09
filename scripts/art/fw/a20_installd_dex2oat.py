#!/usr/bin/env python3
"""A20 (aosp-art): installd optimises apps with ART's dex2oat instead of Dalvik's dexopt. Cache files live in /data/dalvik-cache/arm/ (ART's layout, same '@' naming);
"<apk>!classesN.dex" extra-dex requests (jbr multi-dex compat) are a no-op because dex2oat compiles every classes*.dex of the apk into one oat. Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
d = T + "/frameworks/base/cmds/installd/"

def edit(path, pairs):
    s = open(d + path, encoding="utf-8").read(); o = s
    for old, new in pairs:
        if new in s or ('static void run_dex2oat' in s and old.startswith('static void run_dexopt')) or ('run_dex2oat(zip_fd' in s and 'run_dexopt(zip_fd, odex_fd, apk_path' in old): continue
        assert old in s, (path, old[:60])
        s = s.replace(old, new, 1)
    if s != o: open(d + path, "w", encoding="utf-8").write(s); print("patched", path)
    else: print("already", path)

edit("installd.h", [('#define DALVIK_CACHE_PREFIX    "/data/dalvik-cache/"', '#define DALVIK_CACHE_PREFIX    "/data/dalvik-cache/arm/"   /* jbr [A20] ART layout */')])
edit("commands.c", [
 ("static void run_dexopt(int zip_fd, int odex_fd, const char* input_file_name,\n    const char* dexopt_flags)\n{\n    static const char* DEX_OPT_BIN = \"/system/bin/dexopt\";",
  "static void run_dex2oat(int zip_fd, int odex_fd, const char* input_file_name, const char* oat_path)\n{   /* jbr [A20] */\n"
  "    char zip_arg[PKG_PATH_MAX + 20], oat_arg[64], zloc[PKG_PATH_MAX + 20], oloc[PKG_PATH_MAX + 20];\n"
  "    snprintf(zip_arg, sizeof(zip_arg), \"--dex-file=%s\", input_file_name);\n    snprintf(oat_arg, sizeof(oat_arg), \"--oat-fd=%d\", odex_fd);\n"
  "    snprintf(zloc, sizeof(zloc), \"--dex-location=%s\", input_file_name);\n    snprintf(oloc, sizeof(oloc), \"--oat-location=%s\", oat_path);\n"
  "    execl(\"/system/bin/dex2oat\", \"dex2oat\", zip_arg, zloc, oat_arg, oloc, \"--instruction-set=arm\", \"--runtime-arg\", \"-Xms64m\", \"--runtime-arg\", \"-Xmx128m\", \"--runtime-arg\", \"-Xnorelocate\", (char*) NULL);\n"
  "    ALOGE(\"execl(dex2oat) failed: %s\\n\", strerror(errno));\n}\n\n"
  "static void run_dexopt(int zip_fd, int odex_fd, const char* input_file_name,\n    const char* dexopt_flags)\n{\n    static const char* DEX_OPT_BIN = \"/system/bin/dexopt\";"),
 ("        run_dexopt(zip_fd, odex_fd, apk_path, dexopt_flags);\n        exit(68);", "        run_dex2oat(zip_fd, odex_fd, zip_path, dex_path);   /* jbr [A20] */\n        (void) run_dexopt;\n        exit(68);"),
 ("    } else if (entry[0] == '\\0') {\n        return -1;\n    }\n\n    strcpy(dex_path, zip_path);",
  "    } else if (entry[0] == '\\0') {\n        return -1;\n    } else {\n        return 0;   /* jbr [A20]: dex2oat compiles all classes*.dex of the apk at once */\n    }\n\n    strcpy(dex_path, zip_path);"),
])
