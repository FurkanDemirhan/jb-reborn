#!/usr/bin/env python3
"""C58 (device report 2026-12-05 #5). frameworks/base.
1. Build fix for C56: DroidDoc error 110 (Action.getRemoteInputs returns the @hide type RemoteInput). The C56 additions are marked
   @hide (doc/API-stub level only -- apps still see and call them at runtime, like every other jbr compat API).
2. Bundle.getBinder/putBinder (API 18) were stubs (null / no-op): Media3 MediaSession <-> MediaController handshake passes an
   in-process binder in a Bundle -> ConnectionState.fromBundle NPE -> "Session rejected the connection request" (LibreTube player
   never starts). Now stored in the map; Parcel already writes IBinder values (VAL_IBINDER).
Apply after C56, when no build runs; commit on jbr-dev in frameworks/base."""
import os
J = os.environ.get("JBR_ROOT", "/Volumes/Android-Source") + "/aosp-4.2.2/frameworks/base/core/java/android/"
def patch(rel, pairs, tag="jbr [C58]"):
    p = J + rel; s = open(p).read()
    if tag in s: print("already:", rel); return
    for old, new in pairs:
        assert s.count(old) == 1, (rel, old[:60], s.count(old)); s = s.replace(old, new)
    open(p, "w").write(s); print("patched:", rel)
patch("app/Notification.java", [
("    public Bundle extras = new Bundle();   // jbr [C56]: public since API 19, never null\n",
 "    /** jbr [C58]: @hide at doc level only (runtime-visible). @hide */\n    public Bundle extras = new Bundle();   // jbr [C56]: public since API 19, never null\n"),
("     * jbr [C56]: public since API 19.\n     */\n    public static class Action",
 "     * jbr [C56]: public since API 19.\n     * @hide\n     */\n    public static class Action"),
("        /** API 20 */\n        public Bundle getExtras() { return mJbrExtras; }\n        /** API 20: remote inputs are not supported on this platform. */",
 "        /** API 20. @hide */\n        public Bundle getExtras() { return mJbrExtras; }\n        /** API 20: remote inputs are not supported on this platform. @hide */"),
("    public Action[] actions;   // jbr [C56]: public since API 19\n",
 "    /** @hide */\n    public Action[] actions;   // jbr [C56]: public since API 19\n"),
("        /** jbr [C56]: API 20. */", "        /** jbr [C56]: API 20. @hide */")])
patch("os/Bundle.java", [
("    public android.os.IBinder getBinder(String p0) { return null; }",
 """    public android.os.IBinder getBinder(String p0) {   // jbr [C58]: real (API 18)
        unparcel();
        Object o = mMap.get(p0);
        return o instanceof android.os.IBinder ? (android.os.IBinder) o : null;
    }"""),
("    public void putBinder(String p0, android.os.IBinder p1) {  }",
 """    public void putBinder(String p0, android.os.IBinder p1) {   // jbr [C58]: real (API 18)
        unparcel();
        mMap.put(p0, p1);
    }""")])
