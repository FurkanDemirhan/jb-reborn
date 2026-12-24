package android.app;

import android.accessibilityservice.AccessibilityService;
import android.accessibilityservice.AccessibilityService.Callbacks;
import android.accessibilityservice.AccessibilityService.IAccessibilityServiceClientWrapper;
import android.accessibilityservice.AccessibilityServiceInfo;
import android.accessibilityservice.IAccessibilityServiceConnection;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Point;
import android.hardware.display.DisplayManagerGlobal;
import android.os.HandlerThread;
import android.os.IBinder;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.os.RemoteException;
import android.os.SystemClock;
import android.util.Log;
import android.view.Display;
import android.view.Surface;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityInteractionClient;
import android.view.accessibility.AccessibilityNodeInfo;

import java.util.ArrayList;
import java.util.concurrent.TimeoutException;

/**
 * jbr [compat API 18]: the Android 4.3 test automation, over {@link UiAutomationConnection}. Only
 * instrumentation started by {@code am instrument -w} from a shell gets one.
 * Window frame statistics and permission changes are not available.
 * @hide
 */
public final class UiAutomation {
    public static final int FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES = 1;
    public static final int ROTATION_FREEZE_0 = 0;
    public static final int ROTATION_FREEZE_180 = 2;
    public static final int ROTATION_FREEZE_270 = 3;
    public static final int ROTATION_FREEZE_90 = 1;
    public static final int ROTATION_FREEZE_CURRENT = -1;
    public static final int ROTATION_UNFREEZE = -2;
    public void adoptShellPermissionIdentity() {  }
    public void adoptShellPermissionIdentity(String... permissions) { adoptShellPermissionIdentity(); }   // jbr [compat API 29]: no-op, as the stub above
    public void clearWindowAnimationFrameStats() {  }
    public boolean clearWindowContentFrameStats(int p0) { return false; }
    public void dropShellPermissionIdentity() {  }
    private static final String TAG = "UiAutomation";
    private static final int CONNECT_TIMEOUT = 5000;

    private final Object mLock = new Object();
    private final ArrayList<AccessibilityEvent> mQueue = new ArrayList<AccessibilityEvent>();
    private UiAutomationConnection.Proxy mConnection;
    private IAccessibilityServiceClientWrapper mClient;
    private HandlerThread mThread;
    private int mConnectionId = AccessibilityInteractionClient.NO_ID;
    private long mLastEventTime;
    private boolean mWaiting;
    private OnAccessibilityEventListener mListener;

    UiAutomation(IBinder connection) {
        mConnection = new UiAutomationConnection.Proxy(connection);
    }

    void connect() {
        mThread = new HandlerThread(TAG);
        mThread.start();
        mClient = new IAccessibilityServiceClientWrapper(null, mThread.getLooper(), new Callbacks() {
            public void onServiceConnected() {
            }

            public void onInterrupt() {
            }

            public boolean onGesture(int gestureId) {
                return false;
            }

            public boolean onKeyEvent(android.view.KeyEvent event) {
                return false;
            }

            public void onPerformGestureResult(int sequence, boolean completed) {
            }

            public void onMagnificationChanged(float scale, float centerX, float centerY) {
            }

            public void onSetConnectionId(int connectionId) {
                synchronized (mLock) {
                    mConnectionId = connectionId;
                    mLock.notifyAll();
                }
            }

            public void onAccessibilityEvent(AccessibilityEvent event) {
                final OnAccessibilityEventListener listener;
                synchronized (mLock) {
                    mLastEventTime = SystemClock.uptimeMillis();
                    if (mWaiting) {
                        mQueue.add(AccessibilityEvent.obtain(event));
                    }
                    listener = mListener;
                    mLock.notifyAll();
                }
                if (listener != null) {
                    listener.onAccessibilityEvent(AccessibilityEvent.obtain(event));
                }
            }
        });
        final AccessibilityServiceInfo info = new AccessibilityServiceInfo();
        info.eventTypes = AccessibilityEvent.TYPES_ALL_MASK;
        info.feedbackType = AccessibilityServiceInfo.FEEDBACK_GENERIC;
        info.flags = AccessibilityServiceInfo.FLAG_INCLUDE_NOT_IMPORTANT_VIEWS;
        try {
            mConnection.connect(mClient, info);
        } catch (RemoteException e) {
            throw new IllegalStateException("Could not connect UiAutomation", e);
        }
        final long end = SystemClock.uptimeMillis() + CONNECT_TIMEOUT;
        synchronized (mLock) {
            while (mConnectionId == AccessibilityInteractionClient.NO_ID) {
                final long left = end - SystemClock.uptimeMillis();
                if (left <= 0) {
                    throw new IllegalStateException("Could not connect UiAutomation");
                }
                waitLocked(left);
            }
        }
    }

    void disconnect() {
        synchronized (mLock) {
            mConnectionId = AccessibilityInteractionClient.NO_ID;
        }
        try {
            mConnection.disconnect();
        } catch (RemoteException e) {
            Log.w(TAG, "Error while disconnecting", e);
        }
        mThread.quit();
    }

    private void waitLocked(long millis) {
        try {
            mLock.wait(millis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted", e);
        }
    }

    private int connectionId() {
        synchronized (mLock) {
            if (mConnectionId == AccessibilityInteractionClient.NO_ID) {
                throw new IllegalStateException("UiAutomation not connected!");
            }
            return mConnectionId;
        }
    }

    private IAccessibilityServiceConnection service() {
        return AccessibilityInteractionClient.getInstance().getConnection(connectionId());
    }

    public AccessibilityEvent executeAndWaitForEvent(Runnable p0, android.app.UiAutomation.AccessibilityEventFilter p1, long p2) throws TimeoutException {
        connectionId();
        synchronized (mLock) {
            mQueue.clear();
            mWaiting = true;
        }
        try {
            p0.run();
            final long end = SystemClock.uptimeMillis() + p2;
            while (true) {
                final AccessibilityEvent event;
                synchronized (mLock) {
                    if (mQueue.isEmpty()) {
                        final long left = end - SystemClock.uptimeMillis();
                        if (left <= 0) {
                            throw new TimeoutException("Expected event not received within: "
                                    + p2 + " ms.");
                        }
                        waitLocked(left);
                        continue;
                    }
                    event = mQueue.remove(0);
                }
                if (p1.accept(event)) {
                    return event;
                }
                event.recycle();
            }
        } finally {
            synchronized (mLock) {
                mWaiting = false;
                mQueue.clear();
            }
        }
    }

    public ParcelFileDescriptor executeShellCommand(String p0) {
        connectionId();
        try {
            final ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createPipe();
            try {
                mConnection.executeShellCommand(p0, pipe[1]);
            } finally {
                pipe[1].close();
            }
            return pipe[0];
        } catch (java.io.IOException e) {
            Log.w(TAG, "Error executing " + p0, e);
        } catch (RemoteException e) {
            Log.w(TAG, "Error executing " + p0, e);
        }
        return null;
    }

    public AccessibilityNodeInfo findFocus(int p0) {
        return AccessibilityInteractionClient.getInstance().findFocus(connectionId(),
                AccessibilityNodeInfo.ACTIVE_WINDOW_ID, AccessibilityNodeInfo.ROOT_NODE_ID, p0);
    }

    public AccessibilityNodeInfo getRootInActiveWindow() {
        return AccessibilityInteractionClient.getInstance().getRootInActiveWindow(connectionId());
    }

    public AccessibilityServiceInfo getServiceInfo() {
        try {
            return service().getServiceInfo();
        } catch (RemoteException e) {
            Log.w(TAG, "Error while getting AccessibilityServiceInfo", e);
            return null;
        }
    }
    public android.view.WindowAnimationFrameStats getWindowAnimationFrameStats() { return null; }
    public android.view.WindowContentFrameStats getWindowContentFrameStats(int p0) { return null; }
    public java.util.List<android.view.accessibility.AccessibilityWindowInfo> getWindows() {
        return AccessibilityInteractionClient.getInstance().getWindows(connectionId());
    }
    public void grantRuntimePermission(String p0, String p1) {  }
    public void grantRuntimePermissionAsUser(String p0, String p1, android.os.UserHandle p2) {  }
    public boolean injectInputEvent(android.view.InputEvent p0, boolean p1) {
        connectionId();
        try {
            return mConnection.injectInputEvent(p0, p1);
        } catch (RemoteException e) {
            Log.w(TAG, "Error while injecting input event", e);
            return false;
        }
    }
    public boolean performGlobalAction(int p0) {
        try {
            return service().performGlobalAction(p0);
        } catch (RemoteException e) {
            Log.w(TAG, "Error while calling performGlobalAction", e);
            return false;
        }
    }
    public void revokeRuntimePermission(String p0, String p1) {  }
    public void revokeRuntimePermissionAsUser(String p0, String p1, android.os.UserHandle p2) {  }
    public void setOnAccessibilityEventListener(android.app.UiAutomation.OnAccessibilityEventListener p0) {
        synchronized (mLock) {
            mListener = p0;
        }
    }
    public boolean setRotation(int p0) {
        connectionId();
        if (p0 < ROTATION_UNFREEZE || p0 > ROTATION_FREEZE_270) {
            throw new IllegalArgumentException("Invalid rotation.");
        }
        try {
            mConnection.setRotation(p0);
            return true;
        } catch (RemoteException e) {
            Log.w(TAG, "Error while setting rotation", e);
            return false;
        }
    }
    public void setRunAsMonkey(boolean p0) {  }
    public void setServiceInfo(android.accessibilityservice.AccessibilityServiceInfo p0) {
        AccessibilityInteractionClient.getInstance().clearCache();
        try {
            service().setServiceInfo(p0);
        } catch (RemoteException e) {
            Log.w(TAG, "Error while setting AccessibilityServiceInfo", e);
        }
    }
    public Bitmap takeScreenshot() {
        connectionId();
        final Display display = DisplayManagerGlobal.getInstance()
                .getRealDisplay(Display.DEFAULT_DISPLAY);
        final Point size = new Point();
        display.getRealSize(size);
        final int rotation = display.getRotation();
        // the frame buffer is in the natural orientation of the panel
        final boolean sideways = rotation == Surface.ROTATION_90 || rotation == Surface.ROTATION_270;
        final int width = sideways ? size.y : size.x;
        final int height = sideways ? size.x : size.y;
        Bitmap bitmap = null;
        try {
            bitmap = mConnection.takeScreenshot(width, height);
        } catch (RemoteException e) {
            Log.w(TAG, "Error while taking screenshot", e);
        }
        if (bitmap == null || rotation == Surface.ROTATION_0) {
            return bitmap;
        }
        final Bitmap rotated = Bitmap.createBitmap(size.x, size.y, Bitmap.Config.ARGB_8888);
        final Canvas canvas = new Canvas(rotated);
        canvas.translate(size.x / 2f, size.y / 2f);
        canvas.rotate(rotation == Surface.ROTATION_90 ? 270
                : rotation == Surface.ROTATION_180 ? 180 : 90);
        canvas.translate(-width / 2f, -height / 2f);
        canvas.drawBitmap(bitmap, 0, 0, null);
        bitmap.recycle();
        return rotated;
    }
    public void waitForIdle(long p0, long p1) throws TimeoutException {
        connectionId();
        final long end = SystemClock.uptimeMillis() + p1;
        synchronized (mLock) {
            if (mLastEventTime == 0) {
                mLastEventTime = SystemClock.uptimeMillis();
            }
            while (true) {
                final long now = SystemClock.uptimeMillis();
                final long quiet = now - mLastEventTime;
                if (quiet >= p0) {
                    return;
                }
                if (now >= end) {
                    throw new TimeoutException("No idle state with idle timeout: " + p0
                            + " within global timeout: " + p1);
                }
                waitLocked(Math.min(p0 - quiet, end - now));
            }
        }
    }
    /**
     * jbr [compat stub]. @hide
     */
    public interface AccessibilityEventFilter {
        boolean accept(android.view.accessibility.AccessibilityEvent p0);
    }
    /**
     * jbr [compat stub]. @hide
     */
    public interface OnAccessibilityEventListener {
        void onAccessibilityEvent(android.view.accessibility.AccessibilityEvent p0);
    }
}
