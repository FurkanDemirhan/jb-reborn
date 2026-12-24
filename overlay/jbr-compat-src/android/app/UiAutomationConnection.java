/* Licensed under the Apache License, Version 2.0. */

package android.app;

import android.accessibilityservice.AccessibilityServiceInfo;
import android.accessibilityservice.IAccessibilityServiceClient;
import android.content.Context;
import android.graphics.Bitmap;
import android.hardware.input.InputManager;
import android.os.Binder;
import android.os.IBinder;
import android.os.Parcel;
import android.os.ParcelFileDescriptor;
import android.os.Process;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.util.Log;
import android.view.IWindowManager;
import android.view.InputEvent;
import android.view.Surface;
import android.view.accessibility.IAccessibilityManager;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;

/**
 * jbr [compat API 18]: the shell side of {@link UiAutomation}. {@code am instrument -w} creates it in
 * the shell process, so everything here runs with the permissions of the shell user; the binder is
 * handed to the instrumented process only. Hand written instead of AIDL.
 *
 * @hide
 */
public final class UiAutomationConnection extends Binder {
    /** Key of the binder in the instrumentation arguments; removed before the app sees them. */
    public static final String ARGUMENT_KEY = "android:jbrUiAutomation";

    private static final String TAG = "UiAutomationConnection";
    private static final String DESCRIPTOR = "android.app.IUiAutomationConnection";

    private static final int CONNECT = IBinder.FIRST_CALL_TRANSACTION;
    private static final int DISCONNECT = CONNECT + 1;
    private static final int INJECT = CONNECT + 2;
    private static final int ROTATE = CONNECT + 3;
    private static final int SCREENSHOT = CONNECT + 4;
    private static final int SHELL = CONNECT + 5;

    private int mOwnerUid = -1;
    private IAccessibilityServiceClient mClient;

    @Override
    protected boolean onTransact(int code, Parcel data, Parcel reply, int flags)
            throws RemoteException {
        if (code < CONNECT || code > SHELL) {
            return super.onTransact(code, data, reply, flags);
        }
        data.enforceInterface(DESCRIPTOR);
        final int uid = Binder.getCallingUid();
        synchronized (this) {
            // the first process to connect owns the connection
            if (mOwnerUid == -1 && code == CONNECT) {
                mOwnerUid = uid;
            }
            if (uid != mOwnerUid && uid != Process.SYSTEM_UID) {
                throw new SecurityException("Calling uid " + uid + " does not own the connection");
            }
        }
        final long identity = Binder.clearCallingIdentity();
        try {
            switch (code) {
                case CONNECT: {
                    final IAccessibilityServiceClient client =
                            IAccessibilityServiceClient.Stub.asInterface(data.readStrongBinder());
                    final AccessibilityServiceInfo info =
                            AccessibilityServiceInfo.CREATOR.createFromParcel(data);
                    manager().registerUiTestAutomationService(client, info);
                    synchronized (this) {
                        mClient = client;
                    }
                    reply.writeNoException();
                    return true;
                }
                case DISCONNECT: {
                    disconnect();
                    reply.writeNoException();
                    return true;
                }
                case INJECT: {
                    final InputEvent event = InputEvent.CREATOR.createFromParcel(data);
                    final boolean sync = data.readInt() != 0;
                    final boolean done = InputManager.getInstance().injectInputEvent(event,
                            sync ? InputManager.INJECT_INPUT_EVENT_MODE_WAIT_FOR_FINISH
                                    : InputManager.INJECT_INPUT_EVENT_MODE_ASYNC);
                    reply.writeNoException();
                    reply.writeInt(done ? 1 : 0);
                    return true;
                }
                case ROTATE: {
                    final int rotation = data.readInt();
                    final IWindowManager wm = IWindowManager.Stub.asInterface(
                            ServiceManager.getService(Context.WINDOW_SERVICE));
                    if (rotation == UiAutomation.ROTATION_UNFREEZE) {
                        wm.thawRotation();
                    } else {
                        wm.freezeRotation(rotation);
                    }
                    reply.writeNoException();
                    return true;
                }
                case SCREENSHOT: {
                    final Bitmap bitmap = Surface.screenshot(data.readInt(), data.readInt());
                    reply.writeNoException();
                    reply.writeInt(bitmap != null ? 1 : 0);
                    if (bitmap != null) {
                        bitmap.writeToParcel(reply, 0);
                    }
                    return true;
                }
                default: { // SHELL
                    final String command = data.readString();
                    run(command, ParcelFileDescriptor.CREATOR.createFromParcel(data));
                    reply.writeNoException();
                    return true;
                }
            }
        } finally {
            Binder.restoreCallingIdentity(identity);
        }
    }

    private static IAccessibilityManager manager() {
        return IAccessibilityManager.Stub.asInterface(
                ServiceManager.getService(Context.ACCESSIBILITY_SERVICE));
    }

    /** Called by am when the instrumentation is over. */
    public void disconnect() {
        final IAccessibilityServiceClient client;
        synchronized (this) {
            client = mClient;
            mClient = null;
        }
        if (client != null) {
            try {
                manager().unregisterUiTestAutomationService(client);
            } catch (RemoteException e) {
                Log.w(TAG, "cannot unregister", e);
            }
        }
    }

    private static void run(final String command, final ParcelFileDescriptor sink) {
        new Thread("UiAutomationShell") {
            @Override
            public void run() {
                java.lang.Process process = null;
                final OutputStream out = new ParcelFileDescriptor.AutoCloseOutputStream(sink);
                try {
                    process = Runtime.getRuntime().exec(command);
                    process.getOutputStream().close();
                    final InputStream in = process.getInputStream();
                    final byte[] buffer = new byte[4096];
                    int read;
                    while ((read = in.read(buffer)) > 0) {
                        out.write(buffer, 0, read);
                    }
                } catch (IOException e) {
                    Log.w(TAG, "command failed", e);
                } finally {
                    try {
                        out.close();
                    } catch (IOException e) {
                        // nothing left to do
                    }
                    if (process != null) {
                        process.destroy();
                    }
                }
            }
        }.start();
    }

    /** The instrumented process's end. */
    static final class Proxy {
        private final IBinder mRemote;

        Proxy(IBinder remote) {
            mRemote = remote;
        }

        private static Parcel data() {
            final Parcel data = Parcel.obtain();
            data.writeInterfaceToken(DESCRIPTOR);
            return data;
        }

        private Parcel call(int code, Parcel data) throws RemoteException {
            final Parcel reply = Parcel.obtain();
            try {
                mRemote.transact(code, data, reply, 0);
                reply.readException();
                return reply;
            } finally {
                data.recycle();
            }
        }

        void connect(IAccessibilityServiceClient client, AccessibilityServiceInfo info)
                throws RemoteException {
            final Parcel data = data();
            data.writeStrongBinder(client.asBinder());
            info.writeToParcel(data, 0);
            call(CONNECT, data).recycle();
        }

        void disconnect() throws RemoteException {
            call(DISCONNECT, data()).recycle();
        }

        boolean injectInputEvent(InputEvent event, boolean sync) throws RemoteException {
            final Parcel data = data();
            event.writeToParcel(data, 0);
            data.writeInt(sync ? 1 : 0);
            final Parcel reply = call(INJECT, data);
            final boolean done = reply.readInt() != 0;
            reply.recycle();
            return done;
        }

        void setRotation(int rotation) throws RemoteException {
            final Parcel data = data();
            data.writeInt(rotation);
            call(ROTATE, data).recycle();
        }

        Bitmap takeScreenshot(int width, int height) throws RemoteException {
            final Parcel data = data();
            data.writeInt(width);
            data.writeInt(height);
            final Parcel reply = call(SCREENSHOT, data);
            final Bitmap bitmap = reply.readInt() != 0 ? Bitmap.CREATOR.createFromParcel(reply) : null;
            reply.recycle();
            return bitmap;
        }

        void executeShellCommand(String command, ParcelFileDescriptor sink) throws RemoteException {
            final Parcel data = data();
            data.writeString(command);
            sink.writeToParcel(data, 0);
            call(SHELL, data).recycle();
        }
    }
}
