#!/usr/bin/env python3
"""C93: Storage Access Framework, framework half 2: persistable URI permissions + tree (prefix) grants (API 19/21; docs/09 #9, docs/04 AC8). Needs C92.
- ContentResolver.takePersistableUriPermission / releasePersistableUriPermission / getPersistedUriPermissions / getOutgoingPersistedUriPermissions become real
  (were no-op stubs): three new IActivityManager transactions (+161..+163, proxy + native, appended at the end).
- ActivityManagerService: a persisted grant is an ordinary URI grant that is also "global" (survives the granting activity's end / process death) and is saved to
  /data/system/jbr-urigrants.txt (one line: package, user, mode, time, uri), reloaded in systemReady(); revoking by the provider also drops the persistence.
  Tree URIs (content://auth/tree/ID) and grants carrying FLAG_GRANT_PREFIX_URI_PERMISSION cover every URI below them (checkUriPermission prefix match), which is how
  ACTION_OPEN_DOCUMENT_TREE results reach .../tree/ID/document/CHILD.
Simplifications vs 4.4/5.1 (shortcut): takePersistable only requires a current grant that covers the requested mode (does not insist on FLAG_GRANT_PERSISTABLE_URI_PERMISSION having
been on the granting intent); getOutgoingPersistedUriPermissions returns empty; no per-app 128-grant cap. Cost: 0 unless used.
Apply when no build runs (after C92); commit on jbr-dev in frameworks/base."""
import os
R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
FB = R + "/aosp-4.2.2/frameworks/base/"
J = FB + "core/java/android/"
AM = FB + "services/java/com/android/server/am/"

def patch(path, pairs, marker):
    s = open(path).read()
    if marker in s:
        print("already:", os.path.basename(path)); return
    for old, new in pairs:
        assert s.count(old) == 1, (os.path.basename(path), old[:70], s.count(old))
        s = s.replace(old, new)
    open(path, "w").write(s)
    print("patched:", os.path.basename(path))

patch(J + "app/IActivityManager.java", [
    ("""    int GET_INTENT_FOR_INTENT_SENDER_TRANSACTION = IBinder.FIRST_CALL_TRANSACTION+160;
""",
     """    int GET_INTENT_FOR_INTENT_SENDER_TRANSACTION = IBinder.FIRST_CALL_TRANSACTION+160;
    // jbr [C93]: persistable URI permissions (API 19)
    int TAKE_PERSISTABLE_URI_PERMISSION_TRANSACTION = IBinder.FIRST_CALL_TRANSACTION+161;
    int RELEASE_PERSISTABLE_URI_PERMISSION_TRANSACTION = IBinder.FIRST_CALL_TRANSACTION+162;
    int GET_PERSISTED_URI_PERMISSIONS_TRANSACTION = IBinder.FIRST_CALL_TRANSACTION+163;
"""),
    ("""    public void revokeUriPermission(IApplicationThread caller, Uri uri,""",
     """    // jbr [C93]
    public void takePersistableUriPermission(Uri uri, int modeFlags) throws RemoteException;
    public void releasePersistableUriPermission(Uri uri, int modeFlags) throws RemoteException;
    public java.util.List<android.content.UriPermission> getPersistedUriPermissions(String packageName, boolean incoming) throws RemoteException;

    public void revokeUriPermission(IApplicationThread caller, Uri uri,"""),
], "jbr [C93]")

patch(J + "app/ActivityManagerNative.java", [
    ("""        case GET_INTENT_FOR_INTENT_SENDER_TRANSACTION: {""",
     """        case TAKE_PERSISTABLE_URI_PERMISSION_TRANSACTION: {   // jbr [C93]
            data.enforceInterface(IActivityManager.descriptor);
            Uri uri = Uri.CREATOR.createFromParcel(data);
            int mode = data.readInt();
            takePersistableUriPermission(uri, mode);
            reply.writeNoException();
            return true;
        }

        case RELEASE_PERSISTABLE_URI_PERMISSION_TRANSACTION: {   // jbr [C93]
            data.enforceInterface(IActivityManager.descriptor);
            Uri uri = Uri.CREATOR.createFromParcel(data);
            int mode = data.readInt();
            releasePersistableUriPermission(uri, mode);
            reply.writeNoException();
            return true;
        }

        case GET_PERSISTED_URI_PERMISSIONS_TRANSACTION: {   // jbr [C93]
            data.enforceInterface(IActivityManager.descriptor);
            String pkg = data.readString();
            boolean incoming = data.readInt() != 0;
            java.util.List<android.content.UriPermission> list = getPersistedUriPermissions(pkg, incoming);
            reply.writeNoException();
            reply.writeTypedList(list);
            return true;
        }

        case GET_INTENT_FOR_INTENT_SENDER_TRANSACTION: {"""),
    ("""    public ActivityManagerProxy(IBinder remote)
    {
        mRemote = remote;
    }
""",
     """    public ActivityManagerProxy(IBinder remote)
    {
        mRemote = remote;
    }

    // jbr [C93]: persistable URI permissions
    public void takePersistableUriPermission(Uri uri, int mode) throws RemoteException {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        data.writeInterfaceToken(IActivityManager.descriptor);
        uri.writeToParcel(data, 0);
        data.writeInt(mode);
        mRemote.transact(TAKE_PERSISTABLE_URI_PERMISSION_TRANSACTION, data, reply, 0);
        reply.readException();
        data.recycle();
        reply.recycle();
    }

    public void releasePersistableUriPermission(Uri uri, int mode) throws RemoteException {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        data.writeInterfaceToken(IActivityManager.descriptor);
        uri.writeToParcel(data, 0);
        data.writeInt(mode);
        mRemote.transact(RELEASE_PERSISTABLE_URI_PERMISSION_TRANSACTION, data, reply, 0);
        reply.readException();
        data.recycle();
        reply.recycle();
    }

    public java.util.List<android.content.UriPermission> getPersistedUriPermissions(String pkg, boolean incoming) throws RemoteException {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        data.writeInterfaceToken(IActivityManager.descriptor);
        data.writeString(pkg);
        data.writeInt(incoming ? 1 : 0);
        mRemote.transact(GET_PERSISTED_URI_PERMISSIONS_TRANSACTION, data, reply, 0);
        reply.readException();
        java.util.ArrayList<android.content.UriPermission> list = reply.createTypedArrayList(android.content.UriPermission.CREATOR);
        data.recycle();
        reply.recycle();
        return list;
    }
"""),
], "jbr [C93]")

patch(J + "content/ContentResolver.java", [
    ("""    public java.util.List<android.content.UriPermission> getOutgoingPersistedUriPermissions() { return java.util.Collections.emptyList(); }""",
     """    public java.util.List<android.content.UriPermission> getOutgoingPersistedUriPermissions() {   // jbr [C93]
        try {
            return android.app.ActivityManagerNative.getDefault().getPersistedUriPermissions(mContext.getPackageName(), false);
        } catch (android.os.RemoteException e) {
            return java.util.Collections.emptyList();
        }
    }"""),
    ("""    public java.util.List<android.content.UriPermission> getPersistedUriPermissions() { return java.util.Collections.emptyList(); }""",
     """    public java.util.List<android.content.UriPermission> getPersistedUriPermissions() {   // jbr [C93]
        try {
            return android.app.ActivityManagerNative.getDefault().getPersistedUriPermissions(mContext.getPackageName(), true);
        } catch (android.os.RemoteException e) {
            return java.util.Collections.emptyList();
        }
    }"""),
    ("""    public void releasePersistableUriPermission(android.net.Uri p0, int p1) {  }""",
     """    public void releasePersistableUriPermission(android.net.Uri uri, int modeFlags) {   // jbr [C93]
        try {
            android.app.ActivityManagerNative.getDefault().releasePersistableUriPermission(uri, modeFlags);
        } catch (android.os.RemoteException e) {
        }
    }"""),
    ("""    public void takePersistableUriPermission(android.net.Uri p0, int p1) {  }""",
     """    public void takePersistableUriPermission(android.net.Uri uri, int modeFlags) {   // jbr [C93]
        try {
            android.app.ActivityManagerNative.getDefault().takePersistableUriPermission(uri, modeFlags);
        } catch (android.os.RemoteException e) {
        }
    }"""),
], "jbr [C93]")

patch(AM + "UriPermission.java", [
    ("""    int globalModeFlags = 0;
""",
     """    int globalModeFlags = 0;
    // jbr [C93]
    int persistedModeFlags = 0;
    long persistedCreateTime = android.content.UriPermission.INVALID_TIME;
    boolean prefix = false;   // tree URI / FLAG_GRANT_PREFIX_URI_PERMISSION: also covers every URI below this one
"""),
    ("""            globalModeFlags &= ~Intent.FLAG_GRANT_READ_URI_PERMISSION;
            modeFlags &= ~Intent.FLAG_GRANT_READ_URI_PERMISSION;""",
     """            globalModeFlags &= ~Intent.FLAG_GRANT_READ_URI_PERMISSION;
            persistedModeFlags &= ~Intent.FLAG_GRANT_READ_URI_PERMISSION;   // jbr [C93]
            modeFlags &= ~Intent.FLAG_GRANT_READ_URI_PERMISSION;"""),
    ("""            globalModeFlags &= ~Intent.FLAG_GRANT_WRITE_URI_PERMISSION;
            modeFlags &= ~Intent.FLAG_GRANT_WRITE_URI_PERMISSION;""",
     """            globalModeFlags &= ~Intent.FLAG_GRANT_WRITE_URI_PERMISSION;
            persistedModeFlags &= ~Intent.FLAG_GRANT_WRITE_URI_PERMISSION;   // jbr [C93]
            modeFlags &= ~Intent.FLAG_GRANT_WRITE_URI_PERMISSION;"""),
], "jbr [C93]")

patch(AM + "ActivityManagerService.java", [
    # prefix-aware check
    ("""        UriPermission perm = perms.get(uri);
        if (perm == null) return false;
        return (modeFlags&perm.modeFlags) == modeFlags;
    }
""",
     """        UriPermission perm = perms.get(uri);
        if (perm != null && (modeFlags&perm.modeFlags) == modeFlags) return true;
        // jbr [C93]: tree / prefix grants cover everything below them
        for (UriPermission p : perms.values()) {
            if (p.prefix && (modeFlags&p.modeFlags) == modeFlags && jbrPrefixMatch(p.uri, uri)) return true;
        }
        return false;
    }

    // ---- jbr [C93]: persistable URI permissions (API 19) + tree grants (API 21) ----
    private static boolean jbrIsTreeUri(Uri uri) {
        final List<String> s = uri.getPathSegments();
        return s != null && s.size() == 2 && "tree".equals(s.get(0));
    }

    private static boolean jbrPrefixMatch(Uri base, Uri uri) {
        if (base.getAuthority() == null || !base.getAuthority().equals(uri.getAuthority())) return false;
        final String bp = base.getPath(), up = uri.getPath();
        return bp != null && up != null && (up.equals(bp) || up.startsWith(bp.endsWith("/") ? bp : bp + "/"));
    }

    private File jbrGrantFile() {
        return new File(Environment.getDataDirectory(), "system/jbr-urigrants.txt");
    }

    private String jbrPackageForUid(int uid) {
        try {
            final String[] pkgs = AppGlobals.getPackageManager().getPackagesForUid(uid);
            return pkgs != null && pkgs.length > 0 ? pkgs[0] : null;
        } catch (RemoteException e) {
            return null;
        }
    }

    /** caller holds the AMS lock */
    private void jbrWriteGrantsLocked() {
        final android.util.AtomicFile af = new android.util.AtomicFile(jbrGrantFile());
        java.io.FileOutputStream fos = null;
        try {
            fos = af.startWrite();
            final java.io.PrintWriter pw = new java.io.PrintWriter(new java.io.OutputStreamWriter(fos, "UTF-8"));
            for (int i = 0; i < mGrantedUriPermissions.size(); i++) {
                for (UriPermission p : mGrantedUriPermissions.valueAt(i).values()) {
                    if (p.persistedModeFlags == 0 || p.pkg == null) continue;
                    pw.println(p.pkg + "\\t" + UserHandle.getUserId(p.uid) + "\\t" + p.persistedModeFlags + "\\t" + p.persistedCreateTime + "\\t" + p.uri);
                }
            }
            pw.flush();
            af.finishWrite(fos);
        } catch (java.io.IOException e) {
            Slog.w(TAG, "Failed writing persisted URI grants", e);
            if (fos != null) af.failWrite(fos);
        }
    }

    /** caller holds the AMS lock; called once from systemReady() */
    private void jbrLoadGrantsLocked() {
        final File f = jbrGrantFile();
        if (!f.exists()) return;
        BufferedReader br = null;
        try {
            br = new BufferedReader(new java.io.InputStreamReader(new java.io.FileInputStream(f), "UTF-8"));
            String line;
            while ((line = br.readLine()) != null) {
                final String[] t = line.split("\\t", 5);
                if (t.length != 5) continue;
                try {
                    final int uid = AppGlobals.getPackageManager().getPackageUid(t[0], Integer.parseInt(t[1]));
                    if (uid < 0) continue;
                    final Uri uri = Uri.parse(t[4]);
                    final int mode = Integer.parseInt(t[2]) & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
                    if (mode == 0) continue;
                    HashMap<Uri, UriPermission> m = mGrantedUriPermissions.get(uid);
                    if (m == null) { m = new HashMap<Uri, UriPermission>(); mGrantedUriPermissions.put(uid, m); }
                    UriPermission p = m.get(uri);
                    if (p == null) { p = new UriPermission(uid, uri); m.put(uri, p); }
                    p.modeFlags |= mode; p.globalModeFlags |= mode; p.persistedModeFlags |= mode;
                    p.persistedCreateTime = Long.parseLong(t[3]); p.pkg = t[0]; p.prefix = jbrIsTreeUri(uri);
                } catch (Exception e) {
                    Slog.w(TAG, "Bad persisted URI grant line: " + line, e);
                }
            }
        } catch (java.io.IOException e) {
            Slog.w(TAG, "Failed reading persisted URI grants", e);
        } finally {
            if (br != null) try { br.close(); } catch (java.io.IOException ignored) { }
        }
    }

    public void takePersistableUriPermission(Uri uri, int modeFlags) {
        enforceNotIsolatedCaller("takePersistableUriPermission");
        modeFlags &= (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        if (modeFlags == 0) throw new IllegalArgumentException("Mode flags must include read and/or write");
        final int callingUid = Binder.getCallingUid();
        synchronized (this) {
            final HashMap<Uri, UriPermission> m = mGrantedUriPermissions.get(callingUid);
            UriPermission perm = m != null ? m.get(uri) : null;
            if (perm == null || (perm.modeFlags & modeFlags) != modeFlags) {
                // a tree grant also lets the app persist ... only the tree root itself; a child URI is not a grant of its own
                throw new SecurityException("No persistable permission grants found for UID " + callingUid + " and Uri " + uri.toSafeString());
            }
            perm.pkg = jbrPackageForUid(callingUid);
            if (perm.pkg == null) return;
            perm.globalModeFlags |= modeFlags;
            if (perm.persistedModeFlags == 0) perm.persistedCreateTime = System.currentTimeMillis();
            perm.persistedModeFlags |= modeFlags;
            jbrWriteGrantsLocked();
        }
    }

    public void releasePersistableUriPermission(Uri uri, int modeFlags) {
        enforceNotIsolatedCaller("releasePersistableUriPermission");
        modeFlags &= (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        if (modeFlags == 0) throw new IllegalArgumentException("Mode flags must include read and/or write");
        final int callingUid = Binder.getCallingUid();
        synchronized (this) {
            final HashMap<Uri, UriPermission> m = mGrantedUriPermissions.get(callingUid);
            final UriPermission perm = m != null ? m.get(uri) : null;
            if (perm == null || (perm.persistedModeFlags & modeFlags) == 0) return;
            perm.clearModes(modeFlags);
            if (perm.persistedModeFlags == 0) perm.persistedCreateTime = android.content.UriPermission.INVALID_TIME;
            removeUriPermissionIfNeededLocked(perm);
            jbrWriteGrantsLocked();
        }
    }

    public List<android.content.UriPermission> getPersistedUriPermissions(String packageName, boolean incoming) {
        enforceNotIsolatedCaller("getPersistedUriPermissions");
        final ArrayList<android.content.UriPermission> out = new ArrayList<android.content.UriPermission>();
        if (!incoming) return out;   // shortcut: outgoing grants (what a provider app has handed out) are not listed
        final int callingUid = Binder.getCallingUid();
        synchronized (this) {
            final HashMap<Uri, UriPermission> m = mGrantedUriPermissions.get(callingUid);
            if (m != null) {
                for (UriPermission p : m.values()) {
                    if (p.persistedModeFlags != 0) {
                        out.add(new android.content.UriPermission(p.uri, p.persistedModeFlags, p.persistedCreateTime));
                    }
                }
            }
        }
        return out;
    }
"""),
    # prefix flag at grant time
    ("""    void grantUriPermissionUncheckedLocked(int targetUid, String targetPkg,
            Uri uri, int modeFlags, UriPermissionOwner owner) {
        modeFlags &= (Intent.FLAG_GRANT_READ_URI_PERMISSION""",
     """    void grantUriPermissionUncheckedLocked(int targetUid, String targetPkg,
            Uri uri, int modeFlags, UriPermissionOwner owner) {
        final boolean jbrPrefix = (modeFlags & Intent.FLAG_GRANT_PREFIX_URI_PERMISSION) != 0 || jbrIsTreeUri(uri);   // jbr [C93]
        modeFlags &= (Intent.FLAG_GRANT_READ_URI_PERMISSION"""),
    ("""        perm.modeFlags |= modeFlags;
        if (owner == null) {
            perm.globalModeFlags |= modeFlags;""",
     """        perm.modeFlags |= modeFlags;
        if (jbrPrefix) perm.prefix = true;   // jbr [C93]
        if (owner == null) {
            perm.globalModeFlags |= modeFlags;"""),
    # load on boot
    ("""    public void systemReady(final Runnable goingCallback) {
        synchronized(this) {
            if (mSystemReady) {
                if (goingCallback != null) goingCallback.run();
                return;
            }
""",
     """    public void systemReady(final Runnable goingCallback) {
        synchronized(this) {
            if (mSystemReady) {
                if (goingCallback != null) goingCallback.run();
                return;
            }
            jbrLoadGrantsLocked();   // jbr [C93]
"""),
], "jbr [C93]")
# UriPermission.pkg field (separate patch: marker already used for the first edits)
s = open(AM + "UriPermission.java").read()
if "String pkg;" not in s:
    s = s.replace("    boolean prefix = false;", "    String pkg;               // package that holds the persisted grant (persistence key)\n    boolean prefix = false;", 1)
    open(AM + "UriPermission.java", "w").write(s)
    print("patched: UriPermission.java (pkg)")
