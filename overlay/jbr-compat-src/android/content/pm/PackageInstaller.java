/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package android.content.pm;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.IntentSender;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Handler;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.UserHandle;
import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * jbr [compat API 21], hand-written: the session install API on top of 4.2's install UI. A session stages APK files in the
 * caller's cache; commit() hands the (single) APK to the platform installer the way Android 5+ hands non-privileged installs to
 * the user: the status receiver gets STATUS_PENDING_USER_ACTION with the confirmation intent in Intent.EXTRA_INTENT, and later
 * STATUS_SUCCESS when the package appears (PACKAGE_ADDED/REPLACED). Split APKs cannot be installed on 4.2 (STATUS_FAILURE_INCOMPATIBLE).
 * Sessions live in the calling process (there is no installer service to persist them).
 */
public class PackageInstaller {
    private static final String TAG = "PackageInstaller";
    public static final String ACTION_SESSION_DETAILS = "android.content.pm.action.SESSION_DETAILS";
    public static final String ACTION_SESSION_COMMITTED = "android.content.pm.action.SESSION_COMMITTED";
    public static final String ACTION_SESSION_UPDATED = "android.content.pm.action.SESSION_UPDATED";
    public static final String EXTRA_SESSION_ID = "android.content.pm.extra.SESSION_ID";
    public static final String EXTRA_SESSION = "android.content.pm.extra.SESSION";
    public static final String EXTRA_STATUS = "android.content.pm.extra.STATUS";
    public static final String EXTRA_STATUS_MESSAGE = "android.content.pm.extra.STATUS_MESSAGE";
    public static final String EXTRA_OTHER_PACKAGE_NAME = "android.content.pm.extra.OTHER_PACKAGE_NAME";
    public static final String EXTRA_STORAGE_PATH = "android.content.pm.extra.STORAGE_PATH";
    public static final String EXTRA_PACKAGE_NAME = "android.content.pm.extra.PACKAGE_NAME";
    public static final int STATUS_PENDING_USER_ACTION = -1;
    public static final int STATUS_SUCCESS = 0;
    public static final int STATUS_FAILURE = 1;
    public static final int STATUS_FAILURE_BLOCKED = 2;
    public static final int STATUS_FAILURE_ABORTED = 3;
    public static final int STATUS_FAILURE_INVALID = 4;
    public static final int STATUS_FAILURE_CONFLICT = 5;
    public static final int STATUS_FAILURE_STORAGE = 6;
    public static final int STATUS_FAILURE_INCOMPATIBLE = 7;

    private static final Map<Integer, SessionState> sSessions = new HashMap<Integer, SessionState>();
    private static int sNextId = 1 + (int) (System.nanoTime() & 0xffff);
    private static final List<Object[]> sCallbacks = new ArrayList<Object[]>();   // {SessionCallback, Handler}

    private final Context mContext;

    /** @hide */
    public PackageInstaller(Context context) { mContext = context.getApplicationContext() != null ? context.getApplicationContext() : context; }

    private static final class SessionState {
        final int id; final SessionParams params; final File dir; boolean committed, active; float progress;
        SessionState(int id, SessionParams params, File dir) { this.id = id; this.params = params; this.dir = dir; }
    }

    public int createSession(SessionParams params) throws IOException {
        if (params.mStaged || params.mMultiPackage) throw new UnsupportedOperationException("staged / multi-package sessions are not supported");
        File dir;
        int id;
        synchronized (sSessions) {
            id = sNextId++;
            dir = new File(mContext.getCacheDir(), "jbr-install-sessions/" + id);
            sSessions.put(id, new SessionState(id, params, dir));
        }
        if (!dir.mkdirs() && !dir.isDirectory()) throw new IOException("Cannot create session directory " + dir);
        notifyCallbacks(id, 0, false, 0f);
        return id;
    }

    public Session openSession(int sessionId) throws IOException {
        SessionState s = state(sessionId);
        if (s == null || s.committed) throw new SecurityException("Caller has no access to session " + sessionId);
        s.active = true;
        notifyCallbacks(sessionId, 1, true, 0f);
        return new Session(this, s);
    }

    public void abandonSession(int sessionId) {
        SessionState s;
        synchronized (sSessions) { s = sSessions.remove(sessionId); }
        if (s != null) { deleteDir(s.dir); notifyCallbacks(sessionId, 3, false, 0f); }
    }

    public SessionInfo getSessionInfo(int sessionId) { SessionState s = state(sessionId); return s == null ? null : info(s); }
    public List<SessionInfo> getAllSessions() { return getMySessions(); }
    public List<SessionInfo> getMySessions() {
        List<SessionInfo> l = new ArrayList<SessionInfo>();
        synchronized (sSessions) { for (SessionState s : sSessions.values()) l.add(info(s)); }
        return l;
    }
    public List<SessionInfo> getStagedSessions() { return new ArrayList<SessionInfo>(); }
    public SessionInfo getActiveStagedSession() { return null; }

    public void uninstall(String packageName, IntentSender statusReceiver) {
        Intent confirm = new Intent(Intent.ACTION_DELETE, Uri.fromParts("package", packageName, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        sendStatus(statusReceiver, -1, packageName, STATUS_PENDING_USER_ACTION, null, confirm);
    }
    /**
     * jbr: VersionedPackage is a hidden (generated) type here.
     * @hide
     */
    public void uninstall(VersionedPackage versionedPackage, IntentSender statusReceiver) { uninstall(versionedPackage.getPackageName(), statusReceiver); }
    public void installExistingPackage(String packageName, int installReason, IntentSender statusReceiver) {
        sendStatus(statusReceiver, -1, packageName, STATUS_FAILURE_INCOMPATIBLE, "installExistingPackage is not supported on this platform", null);
    }

    public void registerSessionCallback(SessionCallback callback) { registerSessionCallback(callback, new Handler()); }
    public void registerSessionCallback(SessionCallback callback, Handler handler) {
        synchronized (sCallbacks) { sCallbacks.add(new Object[] { callback, handler != null ? handler : new Handler() }); }
    }
    public void unregisterSessionCallback(SessionCallback callback) {
        synchronized (sCallbacks) { for (int i = sCallbacks.size() - 1; i >= 0; i--) if (sCallbacks.get(i)[0] == callback) sCallbacks.remove(i); }
    }
    public void updateSessionAppIcon(int sessionId, Bitmap appIcon) { SessionState s = state(sessionId); if (s != null) s.params.mAppIcon = appIcon; }
    public void updateSessionAppLabel(int sessionId, CharSequence appLabel) { SessionState s = state(sessionId); if (s != null) s.params.mAppLabel = appLabel; }

    // ---------------------------------------------------------------- internals
    private static SessionState state(int id) { synchronized (sSessions) { return sSessions.get(id); } }

    private SessionInfo info(SessionState s) {
        SessionInfo i = new SessionInfo();
        i.sessionId = s.id; i.installerPackageName = mContext.getPackageName(); i.progress = s.progress; i.active = s.active; i.sealed = s.committed;
        i.mode = s.params.mMode; i.appPackageName = s.params.mAppPackageName; i.appIcon = s.params.mAppIcon; i.appLabel = s.params.mAppLabel;
        i.sizeBytes = s.params.mSize; i.installLocation = s.params.mInstallLocation; i.originatingUri = s.params.mOriginatingUri;
        i.referrerUri = s.params.mReferrerUri; i.updatedMillis = s.dir.lastModified();
        return i;
    }

    /** kind: 0 created, 1 active, 2 progress, 3 finished(success=flag) */
    private static void notifyCallbacks(final int id, final int kind, final boolean flag, final float progress) {
        List<Object[]> cbs;
        synchronized (sCallbacks) { cbs = new ArrayList<Object[]>(sCallbacks); }
        for (Object[] c : cbs) {
            final SessionCallback cb = (SessionCallback) c[0];
            ((Handler) c[1]).post(new Runnable() {
                public void run() {
                    switch (kind) {
                        case 0: cb.onCreated(id); break;
                        case 1: cb.onActiveChanged(id, flag); break;
                        case 2: cb.onProgressChanged(id, progress); break;
                        default: cb.onFinished(id, flag);
                    }
                }
            });
        }
    }

    void sendStatus(IntentSender target, int sessionId, String pkg, int status, String message, Intent confirm) {
        if (target == null) {
            if (confirm != null) mContext.startActivity(confirm);
            return;
        }
        Intent fill = new Intent();
        if (sessionId >= 0) fill.putExtra(EXTRA_SESSION_ID, sessionId);
        if (pkg != null) fill.putExtra(EXTRA_PACKAGE_NAME, pkg);
        fill.putExtra(EXTRA_STATUS, status);
        if (message != null) fill.putExtra(EXTRA_STATUS_MESSAGE, message);
        if (confirm != null) fill.putExtra(Intent.EXTRA_INTENT, confirm);
        try {
            target.sendIntent(mContext, 0, fill, null, null);
        } catch (IntentSender.SendIntentException e) {
            Log.w(TAG, "status receiver gone", e);
        }
    }

    void commit(final SessionState s, final IntentSender statusReceiver) {
        s.committed = true; s.active = false;
        File[] files = s.dir.listFiles();
        List<File> apks = new ArrayList<File>();
        if (files != null) for (File f : files) if (f.length() > 0) apks.add(f);
        if (apks.isEmpty()) {
            sendStatus(statusReceiver, s.id, s.params.mAppPackageName, STATUS_FAILURE_INVALID, "Session contains no APK", null);
            notifyCallbacks(s.id, 3, false, 0f);
            return;
        }
        // jbr [C60]: split APKs -- base = "base.apk" (else the largest); the others ride along in the install URI
        File apk = null;
        for (File f : apks) if (f.getName().equals("base.apk")) apk = f;
        if (apk == null) for (File f : apks) if (apk == null || f.length() > apk.length()) apk = f;
        StringBuilder splits = new StringBuilder();
        for (File f : apks) {
            if (f == apk) continue;
            f.setReadable(true, false);
            if (splits.length() > 0) splits.append(':');
            splits.append(f.getAbsolutePath());
        }
        // the platform installer runs as another uid: make the staged APK readable through the whole path
        apk.setReadable(true, false);
        for (File d = apk.getParentFile(); d != null && !d.equals(mContext.getFilesDir().getParentFile()); d = d.getParentFile()) {
            d.setExecutable(true, false);
        }
        mContext.getCacheDir().setExecutable(true, false);
        mContext.getCacheDir().getParentFile().setExecutable(true, false);
        final String pkg = s.params.mAppPackageName != null ? s.params.mAppPackageName : packageNameOf(apk);
        Uri apkUri = Uri.fromFile(apk);
        if (splits.length() > 0) apkUri = apkUri.buildUpon().appendQueryParameter("jbr_splits", splits.toString()).build();   // jbr [C60]
        Intent confirm = new Intent(Intent.ACTION_INSTALL_PACKAGE).setDataAndType(apkUri, "application/vnd.android.package-archive")
                .putExtra(Intent.EXTRA_RETURN_RESULT, false).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (pkg != null) {   // report success when the package (re)appears
            IntentFilter f = new IntentFilter(Intent.ACTION_PACKAGE_ADDED);
            f.addAction(Intent.ACTION_PACKAGE_REPLACED);
            f.addDataScheme("package");
            mContext.registerReceiver(new BroadcastReceiver() {
                @Override public void onReceive(Context c, Intent i) {
                    Uri d = i.getData();
                    if (d == null || !pkg.equals(d.getSchemeSpecificPart())) return;
                    if (Intent.ACTION_PACKAGE_ADDED.equals(i.getAction()) && i.getBooleanExtra(Intent.EXTRA_REPLACING, false)) return;   // REPLACED follows
                    try { c.unregisterReceiver(this); } catch (IllegalArgumentException ignored) { }
                    sendStatus(statusReceiver, s.id, pkg, STATUS_SUCCESS, null, null);
                    notifyCallbacks(s.id, 3, true, 1f);
                    synchronized (sSessions) { sSessions.remove(s.id); }
                }
            }, f);
        }
        sendStatus(statusReceiver, s.id, pkg, STATUS_PENDING_USER_ACTION, null, confirm);
    }

    private String packageNameOf(File apk) {
        try {
            PackageInfo pi = mContext.getPackageManager().getPackageArchiveInfo(apk.getPath(), 0);
            return pi != null ? pi.packageName : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    private static void deleteDir(File d) {
        File[] l = d.listFiles();
        if (l != null) for (File f : l) { if (f.isDirectory()) deleteDir(f); else f.delete(); }
        d.delete();
    }

    // ---------------------------------------------------------------- public nested types
    public static class Session implements java.io.Closeable {
        private final PackageInstaller mInstaller;
        private final SessionState mState;
        Session(PackageInstaller installer, SessionState state) { mInstaller = installer; mState = state; }

        public OutputStream openWrite(String name, long offsetBytes, long lengthBytes) throws IOException {
            if (mState.committed) throw new SecurityException("Session already committed");
            if (name.indexOf('/') >= 0 || name.length() == 0) throw new IllegalArgumentException("Invalid name: " + name);
            final RandomAccessFile raf = new RandomAccessFile(new File(mState.dir, name.endsWith(".apk") ? name : name + ".apk"), "rw");
            if (offsetBytes > 0) raf.seek(offsetBytes);
            return new OutputStream() {
                @Override public void write(int b) throws IOException { raf.write(b); }
                @Override public void write(byte[] b, int off, int len) throws IOException { raf.write(b, off, len); }
                @Override public void flush() throws IOException { raf.getFD().sync(); }
                @Override public void close() throws IOException { raf.close(); }
            };
        }
        public void fsync(OutputStream out) throws IOException { out.flush(); }
        public String[] getNames() throws IOException {
            String[] l = mState.dir.list();
            return l == null ? new String[0] : l;
        }
        public InputStream openRead(String name) throws IOException {
            File f = new File(mState.dir, name);
            if (!f.exists()) f = new File(mState.dir, name + ".apk");
            return new FileInputStream(f);
        }
        public void removeSplit(String splitName) throws IOException { new File(mState.dir, splitName + ".apk").delete(); }
        public void setStagingProgress(float progress) { mState.progress = progress; PackageInstaller.notifyCallbacks(mState.id, 2, false, progress); }
        public void commit(IntentSender statusReceiver) { mInstaller.commit(mState, statusReceiver); }
        public void transfer(String packageName) throws PackageManager.NameNotFoundException {
            throw new UnsupportedOperationException("Session transfer is not supported on this platform");
        }
        public void close() { mState.active = false; }
        public void abandon() { mInstaller.abandonSession(mState.id); }
        public boolean isMultiPackage() { return false; }
        public boolean isStaged() { return false; }
        public int getParentSessionId() { return SessionInfo.INVALID_ID; }
        public int[] getChildSessionIds() { return new int[0]; }
        public void addChildSessionId(int sessionId) { throw new UnsupportedOperationException(); }
        public void removeChildSessionId(int sessionId) { throw new UnsupportedOperationException(); }
    }

    public static abstract class SessionCallback {
        public SessionCallback() { }
        public abstract void onCreated(int sessionId);
        public abstract void onBadgingChanged(int sessionId);
        public abstract void onActiveChanged(int sessionId, boolean active);
        public abstract void onProgressChanged(int sessionId, float progress);
        public abstract void onFinished(int sessionId, boolean success);
    }

    public static class SessionParams implements Parcelable {
        public static final int MODE_FULL_INSTALL = 1;
        public static final int MODE_INHERIT_EXISTING = 2;
        public static final int UID_UNKNOWN = -1;
        /** @hide */
        public static final java.util.Set<String> RESTRICTED_PERMISSIONS_ALL =
                new java.util.HashSet<String>();
        int mMode = MODE_FULL_INSTALL, mInstallLocation = PackageInfo.INSTALL_LOCATION_INTERNAL_ONLY, mOriginatingUid = UID_UNKNOWN, mInstallReason;
        long mSize = -1;
        String mAppPackageName;
        Bitmap mAppIcon;
        CharSequence mAppLabel;
        Uri mOriginatingUri, mReferrerUri;
        boolean mStaged, mMultiPackage;

        public SessionParams(int mode) { mMode = mode; }
        public void setInstallLocation(int installLocation) { mInstallLocation = installLocation; }
        public void setSize(long sizeBytes) { mSize = sizeBytes; }
        public void setAppPackageName(String appPackageName) { mAppPackageName = appPackageName; }
        public void setAppIcon(Bitmap appIcon) { mAppIcon = appIcon; }
        public void setAppLabel(CharSequence appLabel) { mAppLabel = appLabel; }
        public void setOriginatingUri(Uri originatingUri) { mOriginatingUri = originatingUri; }
        public void setOriginatingUid(int originatingUid) { mOriginatingUid = originatingUid; }
        public void setReferrerUri(Uri referrerUri) { mReferrerUri = referrerUri; }
        public void setInstallReason(int installReason) { mInstallReason = installReason; }
        public void setMultiPackage() { mMultiPackage = true; }
        public void setStaged() { mStaged = true; }
        public void setInstallAsApex() { throw new UnsupportedOperationException("APEX is not supported"); }
        public void setWhitelistedRestrictedPermissions(java.util.Set<String> permissions) { }
        public void setAutoRevokePermissionsMode(boolean shouldAutoRevoke) { }
        public void setRequireUserAction(int requireUserAction) { }
        public void setInstallScenario(int installScenario) { }
        public void setPackageSource(int packageSource) { }
        public void setDontKillApp(boolean dontKillApp) { }
        public void setRequestUpdateOwnership(boolean enable) { }
        public void setApplicationEnabledSettingPersistent() { }

        public int describeContents() { return 0; }
        public void writeToParcel(Parcel dest, int flags) {
            dest.writeInt(mMode); dest.writeInt(mInstallLocation); dest.writeLong(mSize); dest.writeString(mAppPackageName);
            dest.writeParcelable(mAppIcon, flags); dest.writeString(mAppLabel != null ? mAppLabel.toString() : null);
            dest.writeParcelable(mOriginatingUri, flags); dest.writeInt(mOriginatingUid); dest.writeParcelable(mReferrerUri, flags); dest.writeInt(mInstallReason);
        }
        public static final Parcelable.Creator<SessionParams> CREATOR = new Parcelable.Creator<SessionParams>() {
            public SessionParams createFromParcel(Parcel in) {
                SessionParams p = new SessionParams(in.readInt());
                p.mInstallLocation = in.readInt(); p.mSize = in.readLong(); p.mAppPackageName = in.readString();
                p.mAppIcon = in.readParcelable(null); p.mAppLabel = in.readString(); p.mOriginatingUri = in.readParcelable(null);
                p.mOriginatingUid = in.readInt(); p.mReferrerUri = in.readParcelable(null); p.mInstallReason = in.readInt();
                return p;
            }
            public SessionParams[] newArray(int size) { return new SessionParams[size]; }
        };
    }

    public static class SessionInfo implements Parcelable {
        public static final int INVALID_ID = -1;
        int sessionId, mode, installLocation, installReason;   // Android 10 defaults: plain int fields (0)
        int originatingUid;
        String installerPackageName, appPackageName;
        float progress;
        boolean sealed, active;
        Bitmap appIcon;
        CharSequence appLabel;
        long sizeBytes, updatedMillis;
        Uri originatingUri, referrerUri;

        /** @hide */
        public SessionInfo() { }

        public int getSessionId() { return sessionId; }
        public String getInstallerPackageName() { return installerPackageName; }
        public float getProgress() { return progress; }
        public boolean isActive() { return active; }
        public boolean isSealed() { return sealed; }
        // jbr C97 (API 26/29): committed == sealed here; no staged (APEX) sessions on this platform
        public boolean isCommitted() { return sealed; }
        public boolean isStagedSessionApplied() { return false; }
        public boolean isStagedSessionFailed() { return false; }
        public boolean isStagedSessionReady() { return false; }
        public int getInstallReason() { return installReason; }
        public String getAppPackageName() { return appPackageName; }
        public Bitmap getAppIcon() { return appIcon; }
        public CharSequence getAppLabel() { return appLabel; }
        public int getMode() { return mode; }
        public int getInstallLocation() { return installLocation; }
        public long getSize() { return sizeBytes; }
        public Uri getOriginatingUri() { return originatingUri; }
        public int getOriginatingUid() { return originatingUid; }
        public Uri getReferrerUri() { return referrerUri; }
        public UserHandle getUser() { return android.os.Process.myUserHandle(); }
        public long getUpdatedMillis() { return updatedMillis; }
        public boolean isMultiPackage() { return false; }
        public boolean isStaged() { return false; }
        public int getParentSessionId() { return INVALID_ID; }
        public int[] getChildSessionIds() { return new int[0]; }
        public int getStagedSessionErrorCode() { return 0; }
        public String getStagedSessionErrorMessage() { return null; }
        public Intent createDetailsIntent() {
            return new Intent(ACTION_SESSION_DETAILS).putExtra(EXTRA_SESSION_ID, sessionId).setPackage(installerPackageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        }

        public int describeContents() { return 0; }
        public void writeToParcel(Parcel dest, int flags) {
            dest.writeInt(sessionId); dest.writeString(installerPackageName); dest.writeFloat(progress); dest.writeInt(sealed ? 1 : 0); dest.writeInt(active ? 1 : 0);
            dest.writeInt(mode); dest.writeInt(installReason); dest.writeLong(sizeBytes); dest.writeString(appPackageName);
            dest.writeParcelable(appIcon, flags); dest.writeString(appLabel != null ? appLabel.toString() : null);
            dest.writeInt(installLocation); dest.writeParcelable(originatingUri, flags); dest.writeParcelable(referrerUri, flags); dest.writeLong(updatedMillis);
        }
        public static final Parcelable.Creator<SessionInfo> CREATOR = new Parcelable.Creator<SessionInfo>() {
            public SessionInfo createFromParcel(Parcel in) {
                SessionInfo i = new SessionInfo();
                i.sessionId = in.readInt(); i.installerPackageName = in.readString(); i.progress = in.readFloat(); i.sealed = in.readInt() != 0; i.active = in.readInt() != 0;
                i.mode = in.readInt(); i.installReason = in.readInt(); i.sizeBytes = in.readLong(); i.appPackageName = in.readString();
                i.appIcon = in.readParcelable(null); i.appLabel = in.readString(); i.installLocation = in.readInt();
                i.originatingUri = in.readParcelable(null); i.referrerUri = in.readParcelable(null); i.updatedMillis = in.readLong();
                return i;
            }
            public SessionInfo[] newArray(int size) { return new SessionInfo[size]; }
        };
    }
}
