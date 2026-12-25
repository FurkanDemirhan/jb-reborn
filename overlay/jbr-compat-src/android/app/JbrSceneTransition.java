/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.app;

import android.animation.ValueAnimator;
import android.content.Intent;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.Handler;
import android.os.Parcelable;
import android.transition.ChangeBounds;
import android.transition.ChangeImageTransform;
import android.transition.Fade;
import android.transition.Transition;
import android.transition.TransitionManager;
import android.transition.TransitionSet;
import android.util.Log;
import android.util.Pair;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.view.ViewTreeObserver;
import android.view.Window;

import com.android.internal.R;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * jbr [AC209]: activity and fragment scene transitions without the Android 5 window machinery. The window manager
 * cross-fades the two windows; the arriving side moves its shared views from the caller's screen bounds with
 * android.transition. The caller is never touched and nothing waits for another process, so a failure of any kind
 * leaves an ordinary activity start.
 * shortcut: no translucent activities, so exit/reenter transitions of the caller are not run and on return the
 * shared view flies before (not while) the caller reappears.
 * @hide
 */
public final class JbrSceneTransition {
    private static final String TAG = "JbrSceneTransition";

    static final String KEY_OPTIONS = "android:jbrScene";
    private static final String EXTRA = "android:jbrScene";
    /** Private intent flag (unused up to Android 10): extras are only read for a transition start. */
    private static final int FLAG_SCENE = 0x00000400;

    /** A postponed transition that is not started by then runs anyway. */
    static final long POSTPONE_TIMEOUT_MS = 1000;
    private static final long MAX_RETURN_MS = 800;
    private static final long DEFAULT_MOVE_MS = 300;

    private final Activity mActivity;
    private final ArrayList<String> mNames;
    private final ArrayList<Rect> mBounds;
    private final int mScreenWidth;
    private final int mScreenHeight;
    private boolean mExpired;
    private boolean mReturning;

    private JbrSceneTransition(Activity activity, ArrayList<String> names, ArrayList<Rect> bounds, int width, int height) {
        mActivity = activity;
        mNames = names;
        mBounds = bounds;
        mScreenWidth = width;
        mScreenHeight = height;
    }

    // ---- caller side

    static void fill(ActivityOptions options, Activity activity, Pair<View, String>[] shared) {
        if (activity == null) return;
        LinkedHashMap<String, View> views = new LinkedHashMap<String, View>();
        if (shared != null) {
            for (Pair<View, String> pair : shared) {
                if (pair != null && pair.first != null && pair.second != null) views.put(pair.second, pair.first);
            }
        }
        ArrayList<String> names = new ArrayList<String>(views.keySet());
        if (activity.mJbrExitSharedElementCallback != null) {
            activity.mJbrExitSharedElementCallback.onMapSharedElements(names, views);
        }
        Bundle scene = new Bundle();
        put(scene, activity, names, views);
        options.jbrSetScene(scene, R.anim.jbr_scene_fade_in, R.anim.jbr_scene_hold);
    }

    private static void put(Bundle scene, Activity activity, List<String> names, Map<String, View> views) {
        ArrayList<String> found = new ArrayList<String>();
        ArrayList<Parcelable> bounds = new ArrayList<Parcelable>();
        for (String name : names) {
            View view = views.get(name);
            if (view == null || view.getWidth() <= 0 || view.getHeight() <= 0) continue;
            found.add(name);
            bounds.add(screenBounds(view));
        }
        scene.putStringArrayList("names", found);
        scene.putParcelableArrayList("bounds", bounds);
        scene.putInt("width", activity.getResources().getDisplayMetrics().widthPixels);
        scene.putInt("height", activity.getResources().getDisplayMetrics().heightPixels);
    }

    private static Rect screenBounds(View view) {
        int[] at = new int[2];
        view.getLocationOnScreen(at);
        return new Rect(at[0], at[1], at[0] + Math.round(view.getWidth() * view.getScaleX()),
                at[1] + Math.round(view.getHeight() * view.getScaleY()));
    }

    /** Instrumentation: a copy of the intent that carries the scene, when the options have one. */
    static Intent attach(Intent intent, Bundle options) {
        if (options == null || !options.containsKey(KEY_OPTIONS)) return intent;
        try {
            Intent copy = new Intent(intent);
            copy.putExtra(EXTRA, options.getBundle(KEY_OPTIONS));
            copy.addFlags(FLAG_SCENE);
            return copy;
        } catch (RuntimeException e) {   // forwarded extras of classes this app does not know cannot be read
            Log.w(TAG, "started without the scene", e);
            return intent;
        }
    }

    // ---- called activity

    /** After onCreate. Returns null for every ordinary start. */
    static JbrSceneTransition enter(Activity activity, boolean restored) {
        Intent intent = activity.getIntent();
        if (intent == null || (intent.getFlags() & FLAG_SCENE) == 0) return null;
        try {
            Bundle scene = intent.getBundleExtra(EXTRA);
            intent.removeExtra(EXTRA);
            intent.setFlags(intent.getFlags() & ~FLAG_SCENE);
            View decor = activity.getWindow().peekDecorView();
            if (restored || scene == null || decor == null || activity.isFinishing() || activity.getParent() != null) {
                return null;
            }
            ArrayList<String> names = scene.getStringArrayList("names");
            ArrayList<Rect> bounds = scene.getParcelableArrayList("bounds");
            if (names == null || bounds == null || names.size() != bounds.size()) return null;
            JbrSceneTransition result = new JbrSceneTransition(activity, names, bounds,
                    scene.getInt("width"), scene.getInt("height"));
            result.holdFirstFrame(decor);
            return result;
        } catch (RuntimeException e) {
            Log.w(TAG, "scene not read", e);
            return null;
        }
    }

    private void holdFirstFrame(final View decor) {
        final ViewTreeObserver.OnPreDrawListener listener = new ViewTreeObserver.OnPreDrawListener() {
            private boolean mTimerSet;

            public boolean onPreDraw() {
                if (mActivity.mJbrEnterPostponed && !mExpired) {
                    if (!mTimerSet) {
                        mTimerSet = true;
                        new Handler().postDelayed(new Runnable() {
                            public void run() {
                                mExpired = true;
                                decor.invalidate();
                            }
                        }, POSTPONE_TIMEOUT_MS);
                    }
                    return false;
                }
                decor.getViewTreeObserver().removeOnPreDrawListener(this);
                return !runEnter(decor);
            }
        };
        decor.getViewTreeObserver().addOnPreDrawListener(listener);
    }

    private boolean runEnter(View decor) {
        if (!sameScreen() || !(decor instanceof ViewGroup)) return false;
        LinkedHashMap<String, View> views = new LinkedHashMap<String, View>();
        findNamed(decor, views);
        SharedElementCallback callback = mActivity.mJbrEnterSharedElementCallback;
        Window window = mActivity.getWindow();
        return play((ViewGroup) decor, (ViewGroup) decor.findViewById(android.R.id.content), views, mNames, mBounds,
                callback, window.getSharedElementEnterTransition(), window.getEnterTransition());
    }

    private boolean sameScreen() {
        return mScreenWidth == mActivity.getResources().getDisplayMetrics().widthPixels
                && mScreenHeight == mActivity.getResources().getDisplayMetrics().heightPixels;
    }

    static void findNamed(View view, Map<String, View> out) {
        if (view.getVisibility() != View.VISIBLE) return;
        String name = view.getTransitionName();
        if (name != null && !out.containsKey(name)) out.put(name, view);
        if (view instanceof ViewGroup) {
            ViewGroup group = (ViewGroup) view;
            for (int i = 0; i < group.getChildCount(); i++) findNamed(group.getChildAt(i), out);
        }
    }

    /**
     * Moves the named views from the given screen bounds to where layout put them, and runs {@code content} (may be
     * null) on everything else below {@code contentRoot}. False if there is nothing to animate.
     */
    static boolean play(ViewGroup root, ViewGroup contentRoot, Map<String, View> views, List<String> names,
            List<Rect> bounds, final SharedElementCallback callback, Transition move, Transition content) {
        final ArrayList<String> found = new ArrayList<String>(names);
        if (callback != null) callback.onMapSharedElements(found, views);
        final ArrayList<View> shared = new ArrayList<View>();
        ArrayList<Rect> from = new ArrayList<Rect>();
        for (int i = found.size() - 1; i >= 0; i--) {
            View view = views.get(found.get(i));
            int index = names.indexOf(found.get(i));
            if (view == null || index < 0 || view.getWidth() <= 0 || view.getHeight() <= 0) {
                found.remove(i);
            } else {
                shared.add(0, view);
                from.add(0, bounds.get(index));
            }
        }
        ArrayList<View> others = new ArrayList<View>();
        if (content != null && contentRoot != null) collectOthers(contentRoot, shared, others);
        if (shared.isEmpty() && others.isEmpty()) return false;
        if (callback != null) callback.onSharedElementStart(found, shared, new ArrayList<View>());
        TransitionSet set = new TransitionSet();
        set.addTransition(moveTransition(move));
        if (!others.isEmpty()) set.addTransition(content.clone());
        final ArrayList<ViewGroup> unclipped = unclip(shared);
        for (int i = 0; i < shared.size(); i++) moveTo(shared.get(i), from.get(i));
        for (View view : others) view.setVisibility(View.INVISIBLE);
        // also on a timer, in case the transition does not run and so never ends
        root.postDelayed(new Runnable() {
            public void run() {
                for (ViewGroup group : unclipped) group.setClipChildren(true);
            }
        }, 2000);
        set.addListener(new Transition.TransitionListener() {
            public void onTransitionStart(Transition transition) { }
            public void onTransitionPause(Transition transition) { }
            public void onTransitionResume(Transition transition) { }
            public void onTransitionCancel(Transition transition) { }
            public void onTransitionEnd(Transition transition) {
                for (ViewGroup group : unclipped) group.setClipChildren(true);
                if (callback != null) callback.onSharedElementEnd(found, shared, new ArrayList<View>());
            }
        });
        TransitionManager.beginDelayedTransition(root, set);   // records the start state now
        // back to the real state; the next layout and frame are the end state
        for (View view : others) view.setVisibility(View.VISIBLE);
        for (View view : shared) view.requestLayout();
        root.invalidate();
        return true;
    }

    private static Transition moveTransition(Transition chosen) {
        return chosen != null ? chosen.clone() : defaultMove();
    }

    /** Android's default shared element transition, for Window.getSharedElementEnterTransition(). */
    public static Transition defaultMove() {
        TransitionSet move = new TransitionSet();
        move.addTransition(new ChangeBounds());
        move.addTransition(new ChangeImageTransform());
        move.setDuration(DEFAULT_MOVE_MS);
        return move;
    }

    /** Lays the view out over the given screen rectangle; its parent's next layout puts it back. */
    private static void moveTo(View view, Rect target) {
        Rect now = screenBounds(view);
        int left = view.getLeft() + target.left - now.left;
        int top = view.getTop() + target.top - now.top;
        view.layout(left, top, left + target.width(), top + target.height());
    }

    private static ArrayList<ViewGroup> unclip(List<View> views) {
        ArrayList<ViewGroup> changed = new ArrayList<ViewGroup>();
        for (View view : views) {
            for (ViewParent parent = view.getParent(); parent instanceof ViewGroup; parent = parent.getParent()) {
                ViewGroup group = (ViewGroup) parent;
                if (group.getClipChildren()) {
                    group.setClipChildren(false);
                    changed.add(group);
                }
            }
        }
        return changed;
    }

    private static void collectOthers(ViewGroup group, List<View> shared, List<View> out) {
        for (int i = 0; i < group.getChildCount(); i++) {
            View child = group.getChildAt(i);
            if (child.getVisibility() != View.VISIBLE || shared.contains(child)) continue;
            if (child instanceof ViewGroup && containsAny((ViewGroup) child, shared)) {
                collectOthers((ViewGroup) child, shared, out);
            } else {
                out.add(child);
            }
        }
    }

    private static boolean containsAny(ViewGroup group, List<View> views) {
        for (View view : views) {
            for (ViewParent parent = view.getParent(); parent != null; parent = parent.getParent()) {
                if (parent == group) return true;
            }
        }
        return false;
    }

    // ---- return

    /**
     * finishAfterTransition(): true if the shared views are flying back and finish() follows on a timer; false if the
     * caller has to finish at once.
     */
    boolean exit() {
        if (mReturning) return true;
        float scale = ValueAnimator.getDurationScale();
        View decor = mActivity.getWindow().peekDecorView();
        if (scale <= 0 || !(decor instanceof ViewGroup) || !mActivity.mResumed || !sameScreen()) return false;
        LinkedHashMap<String, View> views = new LinkedHashMap<String, View>();
        findNamed(decor, views);
        ArrayList<String> names = new ArrayList<String>(mNames);
        SharedElementCallback callback = mActivity.mJbrEnterSharedElementCallback;
        if (callback != null) callback.onMapSharedElements(names, views);
        ArrayList<View> shared = new ArrayList<View>();
        ArrayList<Rect> to = new ArrayList<Rect>();
        for (String name : names) {
            View view = views.get(name);
            int index = mNames.indexOf(name);
            if (view != null && index >= 0 && view.getWidth() > 0 && view.isShown()) {
                shared.add(view);
                to.add(mBounds.get(index));
            }
        }
        if (shared.isEmpty()) return false;
        Window window = mActivity.getWindow();
        Transition move = moveTransition(window.getSharedElementReturnTransition());
        Transition content = window.getReturnTransition();
        if (content == null) content = window.getEnterTransition();
        content = content != null ? content.clone() : new Fade();
        ArrayList<View> others = new ArrayList<View>();
        ViewGroup contentRoot = (ViewGroup) decor.findViewById(android.R.id.content);
        if (contentRoot != null) collectOthers(contentRoot, shared, others);
        final ArrayList<View> hidden = others;
        final ArrayList<View> flown = shared;
        long duration = move.getDuration() > 0 ? move.getDuration() : DEFAULT_MOVE_MS;
        duration = Math.min(duration, MAX_RETURN_MS);
        content.setDuration(duration);
        TransitionSet set = new TransitionSet();
        set.addTransition(move);
        set.addTransition(content);
        unclip(shared);   // the activity is going away: nothing to restore
        mReturning = true;
        TransitionManager.beginDelayedTransition((ViewGroup) decor, set);
        for (View view : others) view.setVisibility(View.INVISIBLE);
        for (int i = 0; i < shared.size(); i++) moveTo(shared.get(i), to.get(i));
        decor.invalidate();
        // a timer, not a transition listener: finish() must happen whatever becomes of the animation
        new Handler().postDelayed(new Runnable() {
            public void run() {
                mActivity.mJbrScene = null;   // an app's finish() may call finishAfterTransition()
                if (mActivity.isFinishing()) return;
                mActivity.finish();
                if (mActivity.isFinishing()) {
                    mActivity.overridePendingTransition(R.anim.jbr_scene_hold, R.anim.jbr_scene_fade_out);
                } else {
                    // the app's finish() did not finish: it must not stay with a blank page
                    for (View view : hidden) view.setVisibility(View.VISIBLE);
                    for (View view : flown) view.requestLayout();
                }
            }
        }, (long) (duration * scale));
        return true;
    }
}
