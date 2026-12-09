#!/usr/bin/env python3
"""C39 (staged): more interface gaps of the C33/C38 kind — Menu.setGroupDividerEnabled (API 28, MenuCompat; 33 apps) and
InputConnection.commitContent (API 25, InputConnectionCompat; 36 apps), declared on the interfaces and implemented by every
framework implementor. Existing files only."""
import os
ROOT = os.environ.get("JBR_ROOT", "/Volumes/Android-Source"); F = ROOT + "/aosp-4.2.2/frameworks/base/core/java/"
def add_before_last_brace(rel, text, marker):
    p = F + rel; s = open(p).read()
    if marker in s: print("already:", rel); return
    i = s.rstrip().rfind("}"); s = s[:i] + text + "}\n"; open(p, "w").write(s); print("patched:", rel)
add_before_last_brace("android/view/Menu.java", '''
    /**
     * jbr [compat API 28]: declared because AndroidX MenuCompat calls it through the interface (C39).
     * @hide
     */
    public void setGroupDividerEnabled(boolean groupDividerEnabled);
''', "setGroupDividerEnabled")
add_before_last_brace("com/android/internal/view/menu/MenuBuilder.java", '''
    // jbr [compat API 28] (C39): group dividers are not drawn on this platform; the flag is kept for isGroupDividerEnabled()
    private boolean mJbrGroupDividerEnabled;
    /** @hide */ public void setGroupDividerEnabled(boolean enabled) { mJbrGroupDividerEnabled = enabled; }
    /** @hide */ public boolean isGroupDividerEnabled() { return mJbrGroupDividerEnabled; }
''', "mJbrGroupDividerEnabled")
add_before_last_brace("com/android/internal/view/menu/ActionMenu.java", '''
    /** jbr [compat API 28] (C39) @hide */ public void setGroupDividerEnabled(boolean enabled) { }
''', "setGroupDividerEnabled")
add_before_last_brace("android/view/inputmethod/InputConnection.java", '''
    /**
     * jbr [compat API 25]: declared because AndroidX InputConnectionCompat calls it through the interface (C39).
     * @hide
     */
    public boolean commitContent(InputContentInfo inputContentInfo, int flags, android.os.Bundle opts);
''', "commitContent")
add_before_last_brace("com/android/internal/view/InputConnectionWrapper.java", '''
    /** jbr [compat API 25] (C39): rich content is not supported by this platform's IME protocol. @hide */
    public boolean commitContent(android.view.inputmethod.InputContentInfo inputContentInfo, int flags, android.os.Bundle opts) {
        return false;
    }
''', "commitContent")
print("C39 applied")
