/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.view.autofill;

import android.app.Activity;
import android.app.ActivityManagerNative;
import android.app.ActivityThread;
import android.app.IApplicationThread;
import android.app.assist.AssistStructure;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentSender;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.Parcelable;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.util.Log;
import android.util.SparseArray;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewTreeObserver;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;

/**
 * jbr [compat API 26], hand-written: the app side of autofill. The system service (JbrAutofillService) shows the fill
 * and save UI; this side sends it the structure of the window and value changes, and writes the chosen values back.
 * Only activities take part. All state is used on the main thread. Without a chosen service View.sJbrAutofill is false
 * after the first question and no view hook does anything more.
 */
public final class AutofillManager {
    public static final int FLAG_ADD_CLIENT_ENABLED = 0x1;
    public static final String EXTRA_ASSIST_STRUCTURE = "android.view.autofill.extra.ASSIST_STRUCTURE";
    public static final String EXTRA_AUTHENTICATION_RESULT = "android.view.autofill.extra.AUTHENTICATION_RESULT";
    public static final String EXTRA_CLIENT_STATE = "android.view.autofill.extra.CLIENT_STATE";

    /** @hide */
    public static final String JBR_AUTH_WHO = "@android:autofill";
    /** @hide */
    public static final int ACTION_ENTER = 1;
    /** @hide */
    public static final int ACTION_EXIT = 2;
    /** @hide */
    public static final int ACTION_VALUE = 3;
    /** @hide */
    public static final int ACTION_BOUNDS = 4;
    /** @hide */
    public static final int FLAG_MANUAL = 0x1;

    private static final String TAG = "AutofillManager";

    private static boolean sLooked;
    private static IAutoFillManager sService;
    private static volatile boolean sEnabled;
    private static IAutoFillManagerClient sClient;
    private static final SparseArray<WeakReference<AutofillManager>> sSessions =
            new SparseArray<WeakReference<AutofillManager>>();

    private final Context mContext;
    private int mSessionId;
    private final HashSet<AutofillId> mKnownIds = new HashSet<AutofillId>();
    private AutofillId mEnteredId;
    private WeakReference<View> mEnteredView;
    private WeakReference<View> mRootView;
    private Tracker mTracker;
    private final Rect mAnchor = new Rect();
    private final Rect mVisible = new Rect();
    private final int[] mLocation = new int[2];
    private boolean mSaveOnStop;
    private boolean mAuthPending;
    private ArrayList<AutofillCallback> mCallbacks;

    /** @hide */
    public AutofillManager(Context context) { mContext = context; }

    private static synchronized IAutoFillManager service() {
        if (!sLooked) {
            sLooked = true;
            final IAutoFillManager service =
                    IAutoFillManager.Stub.asInterface(ServiceManager.getService("autofill"));
            if (service != null) {
                try {
                    sClient = new Client();
                    sEnabled = service.addClient(sClient);
                    sService = service;
                } catch (RemoteException e) {
                    // the system is gone
                } catch (SecurityException e) {
                    // isolated process
                }
            }
            View.sJbrAutofill = sEnabled;
        }
        return sService;
    }

    public boolean isEnabled() { return service() != null && sEnabled; }

    public boolean isAutofillSupported() { return service() != null; }

    public boolean hasEnabledAutofillServices() {
        try {
            return service() != null && sService.isOwnService();
        } catch (RemoteException e) {
            return false;
        }
    }

    public ComponentName getAutofillServiceComponentName() {
        try {
            return service() == null ? null : sService.getServiceComponentName();
        } catch (RemoteException e) {
            return null;
        }
    }

    public void disableAutofillServices() {
        try {
            if (service() != null) sService.disableOwnedServices();
        } catch (RemoteException e) {
            // the system is gone
        }
    }

    public void requestAutofill(View view) { enter(view, -1, null, true); }

    public void requestAutofill(View view, int virtualId, Rect absBounds) { enter(view, virtualId, absBounds, true); }

    public void notifyViewEntered(View view) { enter(view, -1, null, false); }

    public void notifyViewEntered(View view, int virtualId, Rect absBounds) {
        enter(view, virtualId, absBounds, false);
    }

    public void notifyViewExited(View view) { exit(view, -1); }

    public void notifyViewExited(View view, int virtualId) { exit(view, virtualId); }

    public void notifyViewVisibilityChanged(View view, boolean isVisible) {
        if (!isVisible) exit(view, -1);
    }

    public void notifyViewVisibilityChanged(View view, int virtualId, boolean isVisible) {
        if (!isVisible) exit(view, virtualId);
    }

    public void notifyValueChanged(View view) {
        if (mSessionId != 0 && view != null) valueChanged(view.getAutofillId(), view.getAutofillValue());
    }

    /** @hide */
    public void notifyValueChanged(View view, int virtualId, AutofillValue value) {
        if (mSessionId != 0 && view != null) valueChanged(new AutofillId(view.getAutofillId(), virtualId), value);
    }

    public void commit() { finish(false); }

    public void cancel() {
        if (mSessionId != 0) {
            try {
                sService.cancelSession(mSessionId);
            } catch (RemoteException e) {
                // the system is gone
            }
            reset();
        }
    }

    /**
     * jbr: from Activity.performPause.
     * @hide
     */
    public void jbrActivityPaused(boolean finishing) {
        if (finishing) finish(true);
    }

    /**
     * jbr: from Activity.performStop; SaveInfo.FLAG_SAVE_ON_ALL_VIEWS_INVISIBLE.
     * @hide
     */
    public void jbrActivityStopped() {
        if (mSaveOnStop && !mAuthPending) finish(false);
    }

    private void finish(boolean activityFinishing) {
        if (mSessionId != 0) {
            try {
                sService.finishSession(mSessionId, activityFinishing);
            } catch (RemoteException e) {
                // the system is gone
            }
            reset();
        }
    }

    private Activity activity() {
        return mContext instanceof Activity ? (Activity) mContext : null;
    }

    private void enter(View view, int virtualId, Rect bounds, boolean manual) {
        final Activity activity = activity();
        if (activity == null || view == null || !isEnabled()) return;
        if (view.getWindowToken() == null) return;
        if (!manual && virtualId == -1 && !view.isImportantForAutofill()) return;
        final AutofillId id = virtualId == -1 ? view.getAutofillId()
                : new AutofillId(view.getAutofillId(), virtualId);
        untrack();
        mEnteredId = id;
        mEnteredView = new WeakReference<View>(view);
        mRootView = new WeakReference<View>(view.getRootView());
        // the system places the popup relative to the app's window
        if (bounds != null) {
            view.getRootView().getLocationOnScreen(mLocation);
            mAnchor.set(bounds);   // absolute screen coordinates, as the API says
            mAnchor.offset(-mLocation[0], -mLocation[1]);
        } else {
            windowBounds(view, mAnchor);
        }
        visibleBounds(view, mVisible);
        final AutofillValue value = virtualId == -1 ? view.getAutofillValue() : null;
        try {
            if (mSessionId == 0 || manual || !mKnownIds.contains(id)) {
                final AssistStructure structure = AssistStructure.jbrForAutofill(activity, view.getRootView());
                if (mSessionId == 0) mKnownIds.clear();
                collectIds(structure.getWindowNodeAt(0).getRootViewNode(), mKnownIds);
                mKnownIds.add(id);
                setSession(sService.startSession(activity.getActivityToken(), sClient, structure, id, value,
                        mAnchor, mVisible, view.getWindowToken(), manual ? FLAG_MANUAL : 0));
            } else {
                sService.updateSession(mSessionId, ACTION_ENTER, id, value, mAnchor, mVisible,
                        view.getWindowToken());
            }
        } catch (RemoteException e) {
            Log.w(TAG, "autofill request failed: " + e.getClass().getSimpleName());
        } catch (RuntimeException e) {
            // an app's own onProvide...Structure or an oversized parcel must not take the app down
            Log.w(TAG, "autofill request failed: " + e.getClass().getSimpleName());
        }
        if (mSessionId != 0 && virtualId == -1) track(view);
    }

    private static void collectIds(AssistStructure.ViewNode node, HashSet<AutofillId> into) {
        if (node.getAutofillId() != null) into.add(node.getAutofillId());
        for (int i = 0; i < node.getChildCount(); i++) collectIds(node.getChildAt(i), into);
    }

    private void exit(View view, int virtualId) {
        if (mSessionId == 0 || view == null || mEnteredId == null) return;
        final AutofillId id = virtualId == -1 ? view.getAutofillId()
                : new AutofillId(view.getAutofillId(), virtualId);
        if (!id.equals(mEnteredId)) return;
        untrack();
        mEnteredId = null;
        update(ACTION_EXIT, id, null, null, null, null);
    }

    private void valueChanged(AutofillId id, AutofillValue value) {
        if (value != null && mKnownIds.contains(id)) update(ACTION_VALUE, id, value, null, null, null);
    }

    private void update(int action, AutofillId id, AutofillValue value, Rect anchor, Rect visible,
            android.os.IBinder window) {
        try {
            sService.updateSession(mSessionId, action, id, value, anchor, visible, window);
        } catch (RemoteException e) {
            // the system is gone
        }
    }

    private void windowBounds(View view, Rect out) {
        view.getLocationInWindow(mLocation);
        out.set(mLocation[0], mLocation[1], mLocation[0] + view.getWidth(), mLocation[1] + view.getHeight());
    }

    // above the keyboard; a binder call, so not asked on every frame
    private void visibleBounds(View view, Rect out) {
        view.getWindowVisibleDisplayFrame(out);
        view.getRootView().getLocationOnScreen(mLocation);
        out.offset(-mLocation[0], -mLocation[1]);
    }

    // the popup follows the field (keyboard, panning, scrolling); only while a field of a session has the focus
    private final class Tracker implements ViewTreeObserver.OnPreDrawListener,
            ViewTreeObserver.OnGlobalLayoutListener {
        private boolean mLaidOut;
        private final Rect mBounds = new Rect();
        private final Rect mFrame = new Rect();

        public void onGlobalLayout() { mLaidOut = true; }

        public boolean onPreDraw() {
            final View view = mEnteredView == null ? null : mEnteredView.get();
            if (view == null || mSessionId == 0 || mEnteredId == null) return true;
            windowBounds(view, mBounds);
            if (!mLaidOut && mBounds.equals(mAnchor)) return true;
            mLaidOut = false;
            visibleBounds(view, mFrame);
            if (!mBounds.equals(mAnchor) || !mFrame.equals(mVisible)) {
                mAnchor.set(mBounds);
                mVisible.set(mFrame);
                update(ACTION_BOUNDS, mEnteredId, null, mAnchor, mVisible, view.getWindowToken());
            }
            return true;
        }
    }

    private void track(View view) {
        mTracker = new Tracker();
        view.getViewTreeObserver().addOnPreDrawListener(mTracker);
        view.getViewTreeObserver().addOnGlobalLayoutListener(mTracker);
    }

    private void untrack() {
        final View view = mEnteredView == null ? null : mEnteredView.get();
        if (view != null && mTracker != null) {
            view.getViewTreeObserver().removeOnPreDrawListener(mTracker);
            view.getViewTreeObserver().removeGlobalOnLayoutListener(mTracker);
        }
        mTracker = null;
    }

    private void setSession(int sessionId) {
        if (mSessionId != 0 && mSessionId != sessionId) sSessions.remove(mSessionId);
        mSessionId = sessionId;
        if (sessionId != 0) sSessions.put(sessionId, new WeakReference<AutofillManager>(this));
    }

    private void reset() {
        untrack();
        setSession(0);
        mKnownIds.clear();
        mEnteredId = null;
        mSaveOnStop = false;
        mAuthPending = false;
    }

    private View findView(int viewId) {
        final Activity activity = activity();
        View found = null;
        if (activity != null) found = find(activity.getWindow().peekDecorView(), viewId);
        if (found == null && mRootView != null) found = find(mRootView.get(), viewId);
        return found;
    }

    private static View find(View view, int viewId) {
        if (view == null) return null;
        if (view.getAutofillId().getViewId() == viewId) return view;
        if (view instanceof ViewGroup) {
            final ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) {
                final View found = find(group.getChildAt(i), viewId);
                if (found != null) return found;
            }
        }
        return null;
    }

    private void autofill(List<AutofillId> ids, List<AutofillValue> values) {
        final ArrayList<View> virtualViews = new ArrayList<View>();
        final ArrayList<SparseArray<AutofillValue>> virtualValues = new ArrayList<SparseArray<AutofillValue>>();
        for (int i = 0; i < ids.size() && i < values.size(); i++) {
            final AutofillId id = ids.get(i);
            final View view = findView(id.getViewId());
            if (view == null || values.get(i) == null) continue;
            if (!id.isVirtual()) {
                view.autofill(values.get(i));
                continue;
            }
            int index = virtualViews.indexOf(view);
            if (index < 0) {
                index = virtualViews.size();
                virtualViews.add(view);
                virtualValues.add(new SparseArray<AutofillValue>());
            }
            virtualValues.get(index).put(id.getVirtualChildIntId(), values.get(i));
        }
        for (int i = 0; i < virtualViews.size(); i++) virtualViews.get(i).autofill(virtualValues.get(i));
    }

    // the service's own activity (unlock, pick an entry), started for a result that comes back through this activity
    private void authenticate(int authenticationId, IntentSender intent, Intent fillInIntent) {
        final Activity activity = activity();
        if (activity == null) return;
        try {
            fillInIntent.setAllowFds(false);
            final IApplicationThread thread = ActivityThread.currentActivityThread().getApplicationThread();
            mAuthPending = true;
            ActivityManagerNative.getDefault().startActivityIntentSender(thread, intent, fillInIntent,
                    fillInIntent.resolveTypeIfNeeded(activity.getContentResolver()), activity.getActivityToken(),
                    JBR_AUTH_WHO, authenticationId, 0, 0, null);
        } catch (RemoteException e) {
            mAuthPending = false;
        } catch (RuntimeException e) {
            mAuthPending = false;
            Log.w(TAG, "cannot start authentication: " + e.getClass().getSimpleName());
        }
    }

    /**
     * jbr: from Activity.dispatchActivityResult.
     * @hide
     */
    public void jbrOnAuthenticationResult(int authenticationId, int resultCode, Intent data) {
        mAuthPending = false;
        if (mSessionId == 0) return;
        try {
            Bundle out = null;
            if (resultCode == Activity.RESULT_OK && data != null) {
                out = new Bundle();
                final Parcelable result = data.getParcelableExtra(EXTRA_AUTHENTICATION_RESULT);
                if (result != null) out.putParcelable(EXTRA_AUTHENTICATION_RESULT, result);
                final Bundle state = data.getBundleExtra(EXTRA_CLIENT_STATE);
                if (state != null) out.putBundle(EXTRA_CLIENT_STATE, state);
            }
            sService.setAuthenticationResult(mSessionId, authenticationId, out);
        } catch (RemoteException e) {
            // the system is gone
        } catch (RuntimeException e) {
            Log.w(TAG, "bad authentication result: " + e.getClass().getSimpleName());
        }
    }

    private void fillUiEvent(AutofillId id, int event) {
        if (mCallbacks == null) return;
        final View view = findView(id.getViewId());
        if (view == null) return;
        for (int i = 0; i < mCallbacks.size(); i++) {
            if (id.isVirtual()) {
                mCallbacks.get(i).onAutofillEvent(view, id.getVirtualChildIntId(), event);
            } else {
                mCallbacks.get(i).onAutofillEvent(view, event);
            }
        }
    }

    public void registerCallback(AutofillCallback callback) {
        if (callback == null) return;
        if (mCallbacks == null) mCallbacks = new ArrayList<AutofillCallback>();
        mCallbacks.add(callback);
    }

    public void unregisterCallback(AutofillCallback callback) {
        if (mCallbacks != null) mCallbacks.remove(callback);
    }

    // binder thread -> main thread
    private static final class Client extends IAutoFillManagerClient.Stub {
        private final Handler mHandler = new Handler(Looper.getMainLooper());

        private static AutofillManager session(int sessionId) {
            final WeakReference<AutofillManager> reference = sSessions.get(sessionId);
            final AutofillManager manager = reference == null ? null : reference.get();
            return manager != null && manager.mSessionId == sessionId ? manager : null;
        }

        public void setState(final boolean enabled) {
            mHandler.post(new Runnable() {
                public void run() {
                    sEnabled = enabled;
                    View.sJbrAutofill = enabled;
                    if (!enabled) {
                        for (int i = sSessions.size() - 1; i >= 0; i--) {
                            final AutofillManager manager = sSessions.valueAt(i).get();
                            if (manager != null) manager.reset();
                        }
                        sSessions.clear();
                    }
                }
            });
        }

        public void autofill(final int sessionId, final List ids, final List values) {
            mHandler.post(new Runnable() {
                @SuppressWarnings("unchecked")
                public void run() {
                    final AutofillManager manager = session(sessionId);
                    if (manager != null) manager.autofill((List<AutofillId>) ids, (List<AutofillValue>) values);
                }
            });
        }

        public void authenticate(final int sessionId, final int authenticationId, final IntentSender intent,
                final Intent fillInIntent) {
            mHandler.post(new Runnable() {
                public void run() {
                    final AutofillManager manager = session(sessionId);
                    if (manager != null) manager.authenticate(authenticationId, intent, fillInIntent);
                }
            });
        }

        public void setSaveOnStop(final int sessionId, final boolean saveOnStop) {
            mHandler.post(new Runnable() {
                public void run() {
                    final AutofillManager manager = session(sessionId);
                    if (manager != null) manager.mSaveOnStop = saveOnStop;
                }
            });
        }

        public void onFillUi(final int sessionId, final AutofillId id, final int event) {
            mHandler.post(new Runnable() {
                public void run() {
                    final AutofillManager manager = session(sessionId);
                    if (manager != null) manager.fillUiEvent(id, event);
                }
            });
        }

        public void sessionGone(final int sessionId) {
            mHandler.post(new Runnable() {
                public void run() {
                    final AutofillManager manager = session(sessionId);
                    if (manager != null) manager.reset();
                }
            });
        }
    }

    public CharSequence getUserDataId() { return null; }
    /** @hide */
    public android.service.autofill.UserData getUserData() { return null; }
    /** @hide */
    public void setUserData(android.service.autofill.UserData userData) { }
    public java.util.List<String> getAvailableFieldClassificationAlgorithms() { return null; }
    public String getDefaultFieldClassificationAlgorithm() { return null; }
    public boolean isFieldClassificationEnabled() { return false; }
    public void notifyViewClicked(View view) { }
    public void notifyViewClicked(View view, int virtualId) { }
    /** @hide */
    public AutofillId getNextAutofillId() {
        // same id space as views, so it cannot collide with a real one
        return new AutofillId(View.generateViewId());
    }

    /** Callback for autofill related events. */
    public abstract static class AutofillCallback {
        public static final int EVENT_INPUT_SHOWN = 1;
        public static final int EVENT_INPUT_HIDDEN = 2;
        public static final int EVENT_INPUT_UNAVAILABLE = 3;
        public void onAutofillEvent(View view, int event) { }
        public void onAutofillEvent(View view, int virtualId, int event) { }
    }
}
