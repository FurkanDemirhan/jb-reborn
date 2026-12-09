#!/usr/bin/env python3
"""C38 (staged): MenuItem API 26 members (A10 default methods) declared on the interface and implemented by the framework's
MenuItemImpl/ActionMenuItem — AndroidX MenuItemCompat (minSdk >= 26 paths) calls setContentDescription/setTooltipText/
setIconTintList... through the framework interface on framework menu items -> NoSuchMethodError (89-90 corpus apps reference them)."""
import os
ROOT = os.environ.get("JBR_ROOT", "/Volumes/Android-Source"); F = ROOT + "/aosp-4.2.2/frameworks/base/core/java/"
DECL = [
 ("MenuItem setIconTintList(android.content.res.ColorStateList tint)", "mJbrIconTintList = tint; return this;"),
 ("android.content.res.ColorStateList getIconTintList()", "return mJbrIconTintList;"),
 ("MenuItem setIconTintMode(android.graphics.PorterDuff.Mode tintMode)", "mJbrIconTintMode = tintMode; return this;"),
 ("android.graphics.PorterDuff.Mode getIconTintMode()", "return mJbrIconTintMode;"),
 ("MenuItem setShortcut(char numericChar, char alphaChar, int numericModifiers, int alphaModifiers)", "mJbrNumericModifiers = numericModifiers; mJbrAlphaModifiers = alphaModifiers; return setShortcut(numericChar, alphaChar);"),
 ("MenuItem setNumericShortcut(char numericChar, int numericModifiers)", "mJbrNumericModifiers = numericModifiers; return setNumericShortcut(numericChar);"),
 ("int getNumericModifiers()", "return mJbrNumericModifiers;"),
 ("MenuItem setAlphabeticShortcut(char alphaChar, int alphaModifiers)", "mJbrAlphaModifiers = alphaModifiers; return setAlphabeticShortcut(alphaChar);"),
 ("int getAlphabeticModifiers()", "return mJbrAlphaModifiers;"),
 ("MenuItem setContentDescription(CharSequence contentDescription)", "mJbrContentDescription = contentDescription; return this;"),
 ("CharSequence getContentDescription()", "return mJbrContentDescription;"),
 ("MenuItem setTooltipText(CharSequence tooltipText)", "mJbrTooltipText = tooltipText; return this;"),
 ("CharSequence getTooltipText()", "return mJbrTooltipText;"),
]
FIELDS = '''    // jbr [compat API 26]: MenuItem members (C38); stored only (no tint/tooltip rendering on this platform)
    private android.content.res.ColorStateList mJbrIconTintList;
    private android.graphics.PorterDuff.Mode mJbrIconTintMode;
    private int mJbrNumericModifiers = android.view.KeyEvent.META_CTRL_ON;
    private int mJbrAlphaModifiers = android.view.KeyEvent.META_CTRL_ON;
    private CharSequence mJbrContentDescription;
    private CharSequence mJbrTooltipText;
'''
p = F + "android/view/MenuItem.java"; s = open(p).read()
if "setTooltipText" not in s:
    i = s.rstrip().rfind("}")
    s = s[:i] + "\n    // ---- jbr [compat API 26]: default methods on API 26+, declared here because AndroidX calls them through the interface (C38)\n" + \
        "".join("    /** @hide */\n    public %s;\n" % d for d, _ in DECL) + "}\n"
    open(p, "w").write(s); print("MenuItem: declared", len(DECL))
for rel in ("com/android/internal/view/menu/MenuItemImpl.java", "com/android/internal/view/menu/ActionMenuItem.java"):
    p = F + rel; s = open(p).read()
    if "mJbrTooltipText" in s: print("already:", rel); continue
    i = s.rstrip().rfind("}")
    body = "\n" + FIELDS + "".join("    /** @hide */\n    public %s { %s }\n" % (d, b) for d, b in DECL)
    s = s[:i] + body + "}\n"; open(p, "w").write(s); print("implemented:", rel)
print("C38 applied")
