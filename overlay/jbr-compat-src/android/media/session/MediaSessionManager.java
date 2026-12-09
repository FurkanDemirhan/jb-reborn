/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package android.media.session;

import android.content.ComponentName;
import android.content.Context;
import android.media.Session2Token;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * jbr [compat API 21], hand-written: the session list is the IN-PROCESS one of {@link MediaSession} (no system session
 * service on 4.2), so an app sees its own active sessions; RemoteUserInfo is a real value class (the stub returned nulls).
 * @hide
 */
public final class MediaSessionManager {
    private static final ArrayList<Object[]> sListeners = new ArrayList<Object[]>();   // {listener, handler, context}
    private final Context mContext;

    /** @hide */
    public MediaSessionManager(Context context) { mContext = context; }

    public List<MediaController> getActiveSessions(ComponentName notificationListener) {
        ArrayList<MediaController> out = new ArrayList<MediaController>();
        for (MediaSession s : MediaSession.activeSessions()) out.add(new MediaController(mContext, s.getSessionToken()));
        return out;
    }

    public void addOnActiveSessionsChangedListener(OnActiveSessionsChangedListener listener, ComponentName notificationListener) {
        addOnActiveSessionsChangedListener(listener, notificationListener, null);
    }

    public void addOnActiveSessionsChangedListener(OnActiveSessionsChangedListener listener, ComponentName notificationListener, Handler handler) {
        if (listener == null) throw new IllegalArgumentException("listener may not be null");
        if (handler == null) handler = new Handler(Looper.myLooper() != null ? Looper.myLooper() : Looper.getMainLooper());
        synchronized (sListeners) { sListeners.add(new Object[] { listener, handler, mContext }); }
    }

    public void removeOnActiveSessionsChangedListener(OnActiveSessionsChangedListener listener) {
        synchronized (sListeners) {
            for (int i = sListeners.size() - 1; i >= 0; i--) if (sListeners.get(i)[0] == listener) sListeners.remove(i);
        }
    }

    static void notifyActiveSessionsChanged() {
        ArrayList<Object[]> ls;
        synchronized (sListeners) { ls = new ArrayList<Object[]>(sListeners); }
        for (Object[] e : ls) {
            final OnActiveSessionsChangedListener l = (OnActiveSessionsChangedListener) e[0];
            final Context c = (Context) e[2];
            ((Handler) e[1]).post(new Runnable() {
                public void run() { l.onActiveSessionsChanged(new MediaSessionManager(c).getActiveSessions(null)); }
            });
        }
    }

    public List<Session2Token> getSession2Tokens() { return Collections.emptyList(); }
    public void notifySession2Created(Session2Token token) { }
    public void addOnSession2TokensChangedListener(OnSession2TokensChangedListener listener) { }
    public void addOnSession2TokensChangedListener(OnSession2TokensChangedListener listener, Handler handler) { }
    public void removeOnSession2TokensChangedListener(OnSession2TokensChangedListener listener) { }

    public boolean isTrustedForMediaControl(RemoteUserInfo userInfo) {
        return userInfo != null && TextUtils.equals(userInfo.getPackageName(), mContext.getPackageName());
    }

    public interface OnActiveSessionsChangedListener {
        void onActiveSessionsChanged(List<MediaController> controllers);
    }

    public interface OnSession2TokensChangedListener {
        void onSession2TokensChanged(List<Session2Token> tokens);
    }

    public static final class RemoteUserInfo {
        private final String mPackageName;
        private final int mPid, mUid;

        public RemoteUserInfo(String packageName, int pid, int uid) { mPackageName = packageName; mPid = pid; mUid = uid; }

        public String getPackageName() { return mPackageName; }
        public int getPid() { return mPid; }
        public int getUid() { return mUid; }

        @Override public boolean equals(Object obj) {
            if (!(obj instanceof RemoteUserInfo)) return false;
            RemoteUserInfo o = (RemoteUserInfo) obj;
            return TextUtils.equals(mPackageName, o.mPackageName) && mPid == o.mPid && mUid == o.mUid;
        }

        @Override public int hashCode() { return (mPackageName == null ? 0 : mPackageName.hashCode()) * 31 + mPid * 7 + mUid; }
    }
}
