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
import android.os.Binder;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.Parcel;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.text.TextUtils;
import android.util.Log;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * jbr [compat API 21], hand-written: the session list comes from JbrMediaSessionService (jbr [AC208]). Without
 * MEDIA_CONTENT_CONTROL or an enabled notification listener an app gets its own sessions only (Android 10 throws here).
 * RemoteUserInfo is a real value class (the stub returned nulls).
 * @hide
 */
public final class MediaSessionManager {
    // jbr [AC208]: protocol of JbrMediaSessionService
    /** @hide Context.MEDIA_SESSION_SERVICE */ public static final String SERVICE_NAME = "media_session";
    /** @hide */ public static final String SERVICE_DESCRIPTOR = "android.media.session.jbr.service";
    /** @hide Token, String package, int state (STATE_*) */
    public static final int TRANSACT_UPDATE = IBinder.FIRST_CALL_TRANSACTION;
    /** @hide int hasComponent, [ComponentName] -> int n, n x (Token, String package) */
    public static final int TRANSACT_SESSIONS = IBinder.FIRST_CALL_TRANSACTION + 1;
    /** @hide binder, int on, int hasComponent, [ComponentName] */
    public static final int TRANSACT_LISTEN = IBinder.FIRST_CALL_TRANSACTION + 2;
    /** @hide system only: KeyEvent, String legacy receiver package, long time it was registered -> int taken */
    public static final int TRANSACT_KEY = IBinder.FIRST_CALL_TRANSACTION + 3;
    /** @hide to a listener */ public static final int TRANSACT_CHANGED = IBinder.FIRST_CALL_TRANSACTION;
    /** @hide */ public static final int STATE_ACTIVE = 1;
    /** @hide */ public static final int STATE_PLAYING = 2;
    /** @hide */ public static final int STATE_KEYS = 4;

    private static final ArrayList<Stub> sListeners = new ArrayList<Stub>();
    private final Context mContext;

    /** @hide */
    public MediaSessionManager(Context context) { mContext = context; }

    public List<MediaController> getActiveSessions(ComponentName notificationListener) {
        ArrayList<MediaController> out = new ArrayList<MediaController>();
        IBinder service = ServiceManager.getService(android.media.session.MediaSessionManager.SERVICE_NAME);
        if (service == null) {   // the service failed to start: this process only
            for (MediaSession s : MediaSession.activeSessions()) out.add(new MediaController(mContext, s.getSessionToken()));
            return out;
        }
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInterfaceToken(SERVICE_DESCRIPTOR);
            writeComponent(data, notificationListener);
            service.transact(TRANSACT_SESSIONS, data, reply, 0);
            reply.readException();
            for (int n = reply.readInt(); n > 0; n--) {
                MediaSession.Token token = MediaSession.Token.CREATOR.createFromParcel(reply);
                out.add(new MediaController(mContext, token, reply.readString()));
            }
        } catch (RemoteException e) {
            Log.w("MediaSessionManager", "session service: " + e);
        } finally {
            data.recycle();
            reply.recycle();
        }
        return out;
    }

    private static void writeComponent(Parcel data, ComponentName c) {
        data.writeInt(c == null ? 0 : 1);
        if (c != null) c.writeToParcel(data, 0);
    }

    /** a session of this process became active, inactive, started or stopped playing */
    static void publish(MediaSession.Token token, String packageName, int state) {
        IBinder service = ServiceManager.getService(android.media.session.MediaSessionManager.SERVICE_NAME);
        if (service == null) return;
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInterfaceToken(SERVICE_DESCRIPTOR);
            token.writeToParcel(data, 0);
            data.writeString(packageName);
            data.writeInt(state);
            service.transact(TRANSACT_UPDATE, data, reply, 0);
            reply.readException();
        } catch (RemoteException e) {
            Log.w("MediaSessionManager", "session service: " + e);
        } catch (RuntimeException e) {
            Log.w("MediaSessionManager", "session service: " + e);   // being listed is best effort
        } finally {
            data.recycle();
            reply.recycle();
        }
    }

    public void addOnActiveSessionsChangedListener(OnActiveSessionsChangedListener listener, ComponentName notificationListener) {
        addOnActiveSessionsChangedListener(listener, notificationListener, null);
    }

    public void addOnActiveSessionsChangedListener(OnActiveSessionsChangedListener listener, ComponentName notificationListener, Handler handler) {
        if (listener == null) throw new IllegalArgumentException("listener may not be null");
        if (handler == null) handler = new Handler(Looper.myLooper() != null ? Looper.myLooper() : Looper.getMainLooper());
        Stub stub;
        synchronized (sListeners) {
            for (Stub other : sListeners) if (other.mListener == listener) return;
            stub = new Stub(listener, handler, notificationListener);
            sListeners.add(stub);
        }
        stub.register(true);
    }

    public void removeOnActiveSessionsChangedListener(OnActiveSessionsChangedListener listener) {
        Stub stub = null;
        synchronized (sListeners) {
            for (int i = sListeners.size() - 1; i >= 0; i--) if (sListeners.get(i).mListener == listener) stub = sListeners.remove(i);
        }
        if (stub != null) stub.register(false);
    }

    private final class Stub extends Binder {
        final OnActiveSessionsChangedListener mListener;
        private final Handler mHandler;
        private final ComponentName mComponent;
        private volatile boolean mOn;

        Stub(OnActiveSessionsChangedListener listener, Handler handler, ComponentName component) {
            mListener = listener;
            mHandler = handler;
            mComponent = component;
        }

        void register(boolean on) {
            mOn = on;
            IBinder service = ServiceManager.getService(android.media.session.MediaSessionManager.SERVICE_NAME);
            if (service == null) return;
            Parcel data = Parcel.obtain();
            Parcel reply = Parcel.obtain();
            try {
                data.writeInterfaceToken(SERVICE_DESCRIPTOR);
                data.writeStrongBinder(this);
                data.writeInt(on ? 1 : 0);
                writeComponent(data, mComponent);
                service.transact(TRANSACT_LISTEN, data, reply, 0);
                reply.readException();
            } catch (RemoteException e) {
                Log.w("MediaSessionManager", "session service: " + e);
            } finally {
                data.recycle();
                reply.recycle();
            }
        }

        @Override
        protected boolean onTransact(int code, Parcel data, Parcel reply, int flags) throws RemoteException {
            if (code != TRANSACT_CHANGED) return super.onTransact(code, data, reply, flags);
            data.enforceInterface(SERVICE_DESCRIPTOR);
            mHandler.post(new Runnable() {
                public void run() { if (mOn) mListener.onActiveSessionsChanged(getActiveSessions(mComponent)); }
            });
            return true;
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
