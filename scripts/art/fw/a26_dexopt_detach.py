#!/usr/bin/env python3
"""A26 (aosp-art): installd dexopt for /data apks is detached + serialised + atomic (ART4 round 3 findings):
 - the oat is written to <oat>.tmp and renamed when dex2oat succeeded, so an app started meanwhile finds NO oat (falls back to the raw dex) instead of an empty/locked one (ClassNotFoundException);
 - for apks under /data/ the compile runs in a detached worker (double fork) behind a global flock, installd returns at once, so one 5-minute compile cannot block the single installd socket / AMS lock;
 - --compiler-filter=interpret-only only for /data/ apks > 3 MB (system apps get the full compile: Contacts cold start was 3.5 s vs 0.5 s on Dalvik). Idempotent."""
import os
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
p = T + "/frameworks/base/cmds/installd/commands.c"
s = open(p, encoding="utf-8").read()
if "jbr [A26]" in s:
    print("already")
else:
    # 1. filter only for /data apks
    old = "    if (stat(input_file_name, &jbr_st) == 0 && jbr_st.st_size > 3 * 1024 * 1024) {"
    new = "    if (strncmp(input_file_name, \"/data/\", 6) == 0 && stat(input_file_name, &jbr_st) == 0 && jbr_st.st_size > 3 * 1024 * 1024) {   /* jbr [A26] */"
    assert old in s; s = s.replace(old, new, 1)
    # 2. new dexopt tail
    a = s.index("    unlink(dex_path);\n    odex_fd = open(dex_path, O_RDWR | O_CREAT | O_EXCL, 0644);")
    b = s.index("fail:\n    if (odex_fd >= 0) {\n        close(odex_fd);\n        unlink(dex_path);", a)
    tail = r'''    /* jbr [A26]: write to <oat>.tmp, rename on success */
    char tmp_path[PKG_PATH_MAX + 8];
    snprintf(tmp_path, sizeof(tmp_path), "%s.tmp", dex_path);
    int jbr_bg = (strncmp(zip_path, "/data/", 6) == 0);
    unlink(dex_path);
    unlink(tmp_path);
    odex_fd = open(tmp_path, O_RDWR | O_CREAT | O_EXCL, 0644);
    if (odex_fd < 0) {
        ALOGE("dexopt cannot open '%s' for output\n", tmp_path);
        goto fail;
    }
    if (fchmod(odex_fd,
               S_IRUSR|S_IWUSR|S_IRGRP |
               (is_public ? S_IROTH : 0)) < 0) {
        ALOGE("dexopt cannot chmod '%s'\n", tmp_path);
        goto fail;
    }
    if (fchown(odex_fd, AID_SYSTEM, uid) < 0) {
        ALOGE("dexopt cannot chown '%s'\n", tmp_path);
        goto fail;
    }

    ut.actime = apk_stat.st_atime;
    ut.modtime = apk_stat.st_mtime;

    if (jbr_bg) {
        pid_t first = fork();
        if (first < 0) {
            goto fail;
        }
        if (first == 0) {
            if (fork() != 0) {
                _exit(0);
            }
            /* detached worker: serialise compiles, then run dex2oat as the app's gid, then publish the oat */
            setsid();
            int lk = open("/data/dalvik-cache/arm/.jbr-dex2oat.lock", O_RDWR | O_CREAT, 0600);
            if (lk >= 0) {
                flock(lk, LOCK_EX);
            }
            if (access(zip_path, F_OK) != 0) {   /* jbr C102: uninstalled while this compile waited on the lock: do not compile, do not publish */
                unlink(tmp_path);
                _exit(0);
            }
            pid_t c = fork();
            if (c == 0) {
                jbr_drop_privs(uid);
                run_dex2oat(zip_fd, odex_fd, zip_path, dex_path);
                _exit(68);
            }
            int st = 0;
            waitpid(c, &st, 0);
            if (WIFEXITED(st) && WEXITSTATUS(st) == 0) {
                if (access(zip_path, F_OK) != 0) {   /* jbr C102: uninstalled during the compile (the PackageManager rmdex ran before the oat existed): this was the 2.8 GB of orphan oats */
                    unlink(tmp_path);
                    _exit(0);
                }
                utime(tmp_path, &ut);
                rename(tmp_path, dex_path);
                if (access(zip_path, F_OK) != 0) {   /* uninstalled between the check and the rename */
                    unlink(dex_path);
                }
            } else {
                ALOGW("background dex2oat failed on '%s' status=0x%04x\n", zip_path, st);
                unlink(tmp_path);
            }
            _exit(0);
        }
        waitpid(first, NULL, 0);
        close(odex_fd);
        close(zip_fd);
        return 0;
    }

    ALOGV("DexInv: --- BEGIN '%s' ---\n", apk_path);

    pid_t pid;
    pid = fork();
    if (pid == 0) {
        jbr_drop_privs(uid);
        run_dex2oat(zip_fd, odex_fd, zip_path, dex_path);   /* jbr [A20] */
        (void) run_dexopt;
        exit(68);   /* only get here on exec failure */
    } else {
        res = wait_dexopt(pid, apk_path);
        if (res != 0) {
            ALOGE("dexopt failed on '%s' res = %d\n", dex_path, res);
            goto fail;
        }
    }

    utime(tmp_path, &ut);
    if (rename(tmp_path, dex_path) != 0) {
        ALOGE("dexopt cannot publish '%s'\n", dex_path);
        goto fail;
    }

    close(odex_fd);
    close(zip_fd);
    return 0;

'''
    s = s[:a] + tail + s[b:]
    s = s.replace("fail:\n    if (odex_fd >= 0) {\n        close(odex_fd);\n        unlink(dex_path);", "fail:\n    if (odex_fd >= 0) {\n        close(odex_fd);\n        unlink(tmp_path);", 1)
    # 3. helper before dexopt()
    helper = r'''/* jbr [A26]: shared child-side privilege drop for dexopt */
static void jbr_drop_privs(uid_t uid)
{
    if (setgid(uid) != 0) {
        ALOGE("setgid(%d) failed during dexopt\n", uid);
        _exit(64);
    }
    if (setuid(uid) != 0) {
        ALOGE("setuid(%d) during dexopt\n", uid);
        _exit(65);
    }
    struct __user_cap_header_struct capheader;
    struct __user_cap_data_struct capdata[2];
    memset(&capheader, 0, sizeof(capheader));
    memset(&capdata, 0, sizeof(capdata));
    capheader.version = _LINUX_CAPABILITY_VERSION_3;
    if (capset(&capheader, &capdata[0]) < 0) {
        ALOGE("capset failed: %s\n", strerror(errno));
        _exit(66);
    }
}

'''
    s = s.replace("int dexopt(const char *apk_path, uid_t uid, int is_public)\n{", helper + "int dexopt(const char *apk_path, uid_t uid, int is_public)\n{", 1)
    open(p, "w", encoding="utf-8").write(s); print("patched")
