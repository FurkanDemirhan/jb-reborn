#!/usr/bin/env python3
"""C56 (device report 2026-12-05 #4) -- blocks BOTH stores: F-Droid RepoUpdateWorker and Aurora DownloadWorker die on notifications.
frameworks/base core/java/android/app/Notification.java:
1. `extras` (API 19) public and never null (androidx NotificationCompat.getExtras reads the field -> IllegalAccessError).
2. `actions` (API 19) public; Notification.Action public (API 19) with getExtras()/getRemoteInputs().
3. Notification.Action.Builder (API 20) real: build() (was a stub without it -> NoSuchMethodError), addExtras/getExtras; the Icon
   constructor uses the icon's resource id (other icon types -> 0 = no icon).
4. Notification.Builder.addAction(Action) (API 20), getExtras() returns the live extras, addExtras() merges (were stubs).
Remote inputs / generated replies / semantic actions stay unsupported (ignored). Apply when no build runs; commit on jbr-dev."""
import os
p = os.environ.get("JBR_ROOT", "/Volumes/Android-Source") + "/aosp-4.2.2/frameworks/base/core/java/android/app/Notification.java"
s = open(p).read()
if "jbr [C56]" in s: raise SystemExit("already applied")
def rep(old, new):
    global s
    assert s.count(old) == 1, (old[:70], s.count(old)); s = s.replace(old, new)
rep("    private Bundle extras;\n", "    public Bundle extras = new Bundle();   // jbr [C56]: public since API 19, never null\n")
rep("""     * @hide
     */
    private static class Action implements Parcelable {""", """     * jbr [C56]: public since API 19.
     */
    public static class Action implements Parcelable {
        private Bundle mJbrExtras = new Bundle();
        /** API 20 */
        public Bundle getExtras() { return mJbrExtras; }
        /** API 20: remote inputs are not supported on this platform. */
        public RemoteInput[] getRemoteInputs() { return null; }""")
rep("""        public static final class Builder {
            public Builder(int p0, CharSequence p1, android.app.PendingIntent p2) { }
            public Builder(android.graphics.drawable.Icon p0, CharSequence p1, android.app.PendingIntent p2) { }
            public android.app.Notification.Action.Builder addExtras(android.os.Bundle p0) { return this; }
            public android.app.Notification.Action.Builder addRemoteInput(android.app.RemoteInput p0) { return this; }
            public android.app.Notification.Action.Builder extend(android.app.Notification.Action.Extender p0) { return this; }
            public android.os.Bundle getExtras() { return null; }""",
"""        public static final class Builder {   // jbr [C56]: real builder (API 20); remote inputs etc. ignored
            private final int mIcon;
            private final CharSequence mTitle;
            private final PendingIntent mIntent;
            private final Bundle mBuilderExtras = new Bundle();
            public Builder(int p0, CharSequence p1, android.app.PendingIntent p2) { mIcon = p0; mTitle = p1; mIntent = p2; }
            public Builder(android.graphics.drawable.Icon p0, CharSequence p1, android.app.PendingIntent p2) {
                this(p0 != null && p0.getType() == android.graphics.drawable.Icon.TYPE_RESOURCE ? p0.getResId() : 0, p1, p2);
            }
            public Builder(Action a) { this(a.icon, a.title, a.actionIntent); mBuilderExtras.putAll(a.getExtras()); }
            public android.app.Notification.Action build() {
                Action a = new Action(mIcon, mTitle, mIntent);
                a.mJbrExtras.putAll(mBuilderExtras);
                return a;
            }
            public android.app.Notification.Action.Builder addExtras(android.os.Bundle p0) { if (p0 != null) mBuilderExtras.putAll(p0); return this; }
            public android.app.Notification.Action.Builder addRemoteInput(android.app.RemoteInput p0) { return this; }
            public android.app.Notification.Action.Builder extend(android.app.Notification.Action.Extender p0) { return p0 != null ? p0.extend(this) : this; }
            public android.os.Bundle getExtras() { return mBuilderExtras; }""")
rep("    private Action[] actions;\n", "    public Action[] actions;   // jbr [C56]: public since API 19\n")
rep("""        public Builder addAction(int icon, CharSequence title, PendingIntent intent) {
            mActions.add(new Action(icon, title, intent));
            return this;
        }""", """        public Builder addAction(int icon, CharSequence title, PendingIntent intent) {
            mActions.add(new Action(icon, title, intent));
            return this;
        }

        /** jbr [C56]: API 20. */
        public Builder addAction(Action action) {
            if (action != null) mActions.add(action);
            return this;
        }""")
rep("            n.extras = mExtras != null ? new Bundle(mExtras) : null;", "            n.extras = mExtras != null ? new Bundle(mExtras) : new Bundle();   // jbr [C56]: never null")
rep("    public android.app.Notification.Builder addExtras(android.os.Bundle p0) { return this; }",
    """    public android.app.Notification.Builder addExtras(android.os.Bundle p0) {   // jbr [C56]
        if (p0 != null) { if (mExtras == null) mExtras = new Bundle(); mExtras.putAll(p0); }
        return this;
    }""")
i = s.index("    public android.app.Notification.Builder addExtras(android.os.Bundle p0) {   // jbr [C56]")
j = s.index("    public android.os.Bundle getExtras() { return null; }", i)
s = s[:j] + """    public android.os.Bundle getExtras() {   // jbr [C56]: the builder's live extras
        if (mExtras == null) mExtras = new Bundle();
        return mExtras;
    }""" + s[j + len("    public android.os.Bundle getExtras() { return null; }"):]
open(p, "w").write(s); print("C56 applied")
