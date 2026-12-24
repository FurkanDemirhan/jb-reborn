/* Copyright (C) The Android Open Source Project. Licensed under the Apache License, Version 2.0.
 * http://www.apache.org/licenses/LICENSE-2.0 */

package android.view;

import android.os.Handler;
import android.os.IBinder;
import android.os.Message;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.RemoteException;

import java.util.HashMap;

/**
 * jbr [AC203]: Android 10 WindowId, a token for one window that can follow its focus.
 * @hide
 */
public class WindowId implements Parcelable {
    private final IWindowId mToken;

    /**
     * jbr [AC203]. @hide
     */
    public static abstract class FocusObserver {
        final IWindowFocusObserver.Stub mIObserver = new IWindowFocusObserver.Stub() {
            public void focusGained(IBinder inputToken) {
                mHandler.sendMessage(mHandler.obtainMessage(1, find(inputToken)));
            }
            public void focusLost(IBinder inputToken) {
                mHandler.sendMessage(mHandler.obtainMessage(2, find(inputToken)));
            }
        };
        final HashMap<IBinder, WindowId> mRegistrations = new HashMap<IBinder, WindowId>();
        final Handler mHandler;

        public FocusObserver() {
            mHandler = new Handler() {
                @Override
                public void handleMessage(Message msg) {
                    if (msg.what == 1) {
                        onFocusGained((WindowId) msg.obj);
                    } else {
                        onFocusLost((WindowId) msg.obj);
                    }
                }
            };
        }

        WindowId find(IBinder token) {
            synchronized (mRegistrations) {
                return mRegistrations.get(token);
            }
        }

        public abstract void onFocusGained(WindowId token);

        public abstract void onFocusLost(WindowId token);
    }

    public boolean isFocused() {
        try {
            return mToken.isFocused();
        } catch (RemoteException e) {
            return false;
        }
    }

    public void registerFocusObserver(FocusObserver observer) {
        synchronized (observer.mRegistrations) {
            if (observer.mRegistrations.containsKey(mToken.asBinder())) {
                throw new IllegalStateException(
                        "Focus observer already registered with input token");
            }
            observer.mRegistrations.put(mToken.asBinder(), this);
            try {
                mToken.registerFocusObserver(observer.mIObserver);
            } catch (RemoteException e) {
            }
        }
    }

    public void unregisterFocusObserver(FocusObserver observer) {
        synchronized (observer.mRegistrations) {
            if (observer.mRegistrations.remove(mToken.asBinder()) == null) {
                throw new IllegalStateException("Focus observer not registered with input token");
            }
            try {
                mToken.unregisterFocusObserver(observer.mIObserver);
            } catch (RemoteException e) {
            }
        }
    }

    @Override
    public boolean equals(Object otherObj) {
        return otherObj instanceof WindowId
                && mToken.asBinder().equals(((WindowId) otherObj).mToken.asBinder());
    }

    @Override
    public int hashCode() {
        return mToken.asBinder().hashCode();
    }

    @Override
    public String toString() {
        return "WindowId{" + Integer.toHexString(System.identityHashCode(this)) + ": "
                + mToken.asBinder() + "}";
    }

    public int describeContents() {
        return 0;
    }

    public void writeToParcel(Parcel out, int flags) {
        out.writeStrongBinder(mToken.asBinder());
    }

    public static final Parcelable.Creator<WindowId> CREATOR = new Parcelable.Creator<WindowId>() {
        public WindowId createFromParcel(Parcel in) {
            IBinder target = in.readStrongBinder();
            return target != null ? new WindowId(target) : null;
        }

        public WindowId[] newArray(int size) {
            return new WindowId[size];
        }
    };

    /** @hide */
    public WindowId(IBinder target) {
        mToken = IWindowId.Stub.asInterface(target);
    }
}
