#!/usr/bin/env python3
"""C51 (device report 2026-12-05): native fixes.
1. frameworks/base libs/androidfw ResourceTypes.cpp: ResTable_config::getLocale() copied the raw language/country bytes. APKs built with
   modern aapt2 carry 3-letter languages / 3-digit regions in the PACKED form (high bit set, e.g. "fil", "419"); those bytes are not
   UTF-8 -> AssetManager.getLocales() NewStringUTF -> CheckJNI abort (Aurora Store "Anonymous" login). 4.2 cannot express such locales
   (char[6] "ll_RR"), so packed languages are skipped (empty = default) and packed regions dropped (language only).
2. frameworks/av libstagefright CameraSource.cpp: map the Marvell video-frame formats added in C40 ("yuv420p-i420", "yuv422i-uyvy",
   "yuv422p") to OMX colour formats instead of CHECK(!"Unknown color format") (mediaserver SIGSEGV when recording video).
Apply when no build runs; commit on jbr-dev in frameworks/base and frameworks/av."""
import os
A = os.environ.get("JBR_ROOT", "/Volumes/Android-Source") + "/aosp-4.2.2/"
def patch(rel, old, new, tag):
    p = A + rel; s = open(p).read()
    if tag in s: print("already:", rel); return
    assert s.count(old) == 1, rel; open(p, "w").write(s.replace(old, new)); print("patched:", rel)
patch("frameworks/base/libs/androidfw/ResourceTypes.cpp", """    memset(str, 0, 6);
    if (language[0]) {
        str[0] = language[0];
        str[1] = language[1];
        if (country[0]) {""", """    memset(str, 0, 6);
    // jbr [C51]: packed 3-letter language / 3-digit region (high bit set) is not representable here and not UTF-8
    if (language[0] && !(language[0] & 0x80)) {
        str[0] = language[0];
        str[1] = language[1];
        if (country[0] && !(country[0] & 0x80)) {""", "jbr [C51]")
patch("frameworks/av/media/libstagefright/CameraSource.cpp", """    ALOGE("Uknown color format (%s), please add it to \"""", """    // jbr [C51]: Marvell camera HAL (camera.mrvl.so) video frame formats, constants from C40
    if (!strcmp(colorFormat, CameraParameters::PIXEL_FORMAT_YUV420P_I420)) {
        return OMX_COLOR_FormatYUV420Planar;
    }
    if (!strcmp(colorFormat, CameraParameters::PIXEL_FORMAT_YUV422I_UYVY)) {
        return OMX_COLOR_FormatCbYCrY;
    }
    if (!strcmp(colorFormat, CameraParameters::PIXEL_FORMAT_YUV422P)) {
        return OMX_COLOR_FormatYUV422Planar;
    }

    ALOGE("Uknown color format (%s), please add it to \"""", "jbr [C51]")
