#!/usr/bin/env python3
"""C37 (staged): hidden android.graphics.FontFamily + Typeface.createFromFamiliesWithDefault (AndroidX font resources on the
API 26/28 paths; Password Store on ac3x). NEW file FontFamily.java -> apply between builds."""
import os, shutil
ROOT = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
shutil.copy("/Volumes/Android-Source/overlay/jbr-compat-src/android/graphics/FontFamily.java",
            ROOT + "/aosp-4.2.2/frameworks/base/graphics/java/android/graphics/FontFamily.java")
p = ROOT + "/aosp-4.2.2/frameworks/base/graphics/java/android/graphics/Typeface.java"; s = open(p).read()
if "createFromFamiliesWithDefault" not in s:
    add = '''
    /**
     * jbr [compat, hidden API 26]: typeface from font families (AndroidX TypefaceCompatApi26Impl, via reflection). 4.2 has no
     * family typefaces: the closest font of the first family that has one is returned, else the default. C37.
     * @hide
     */
    public static Typeface createFromFamiliesWithDefault(FontFamily[] families, int weight, int italic) {
        if (families != null) {
            for (FontFamily f : families) {
                Typeface t = f == null ? null : f.jbrBest(weight, italic);
                if (t != null) return t;
            }
        }
        return DEFAULT;
    }

    /** jbr [compat, hidden API 28]: as above, the fallback name is ignored. @hide */
    public static Typeface createFromFamiliesWithDefault(FontFamily[] families, String fallbackName, int weight, int italic) {
        return createFromFamiliesWithDefault(families, weight, italic);
    }

    private Typeface(int ni) {'''
    assert "    private Typeface(int ni) {" in s
    s = s.replace("    private Typeface(int ni) {", add.lstrip("\n"), 1)
    open(p, "w").write(s)
print("C37 applied")
