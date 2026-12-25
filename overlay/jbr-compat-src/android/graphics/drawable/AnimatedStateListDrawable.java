/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.graphics.drawable;

import android.animation.ValueAnimator;
import android.content.res.Resources;
import android.util.AttributeSet;
import android.util.Log;
import android.util.SparseIntArray;
import android.util.StateSet;

import com.android.internal.R;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserException;

import java.io.IOException;
import java.util.HashMap;

/**
 * jbr [AC209]: hand-written after Android 10. A StateListDrawable whose state changes can play an AnimationDrawable,
 * AnimatedVectorDrawable or other Animatable registered as a transition between two item ids.
 * @hide
 */
public class AnimatedStateListDrawable extends StateListDrawable {
    private static final String LOG_TAG = "AnimatedStateList";
    // a state spec no state can match: transition children live in the container but are never picked by state
    private static final int[] NEVER = { R.attr.state_pressed, -R.attr.state_pressed };
    // public ids of android:fromId/toId/reversible (core/res public.xml); R.attr of this build does not list them
    private static final int ATTR_TO_ID = 0x01010449;
    private static final int ATTR_FROM_ID = 0x0101044a;
    private static final int ATTR_REVERSIBLE = 0x0101044b;

    private SparseIntArray mIds = new SparseIntArray();                     // child index -> item id
    private HashMap<Long, int[]> mTransitions = new HashMap<Long, int[]>(); // (fromId, toId) -> {child index, reversed}
    private boolean mMutated;
    private AslState mState;  // kept: Resources holds constant states weakly
    private int mKey = -1;    // item the states select (where the running transition goes to)
    private int mFrom = -1;   // item the running transition comes from
    private Running mRunning;

    public AnimatedStateListDrawable() {
    }

    private AnimatedStateListDrawable(AslState state, Resources res) {
        super((StateListDrawable.StateListState) state.mBase, res);
        mIds = state.mIds;
        mTransitions = state.mTransitions;
        onStateChange(getState());
    }

    public void addState(int[] stateSet, Drawable drawable, int id) {
        if (drawable == null) return;
        jbrKeyframe(getStateListState().addStateSet(stateSet, drawable), id);
        onStateChange(getState());
    }

    public <T extends Drawable & Animatable> void addTransition(int fromId, int toId, T transition, boolean reversible) {
        if (transition != null) putTransition(fromId, toId, transition, reversible);
    }

    private void putTransition(int fromId, int toId, Drawable transition, boolean reversible) {
        int index = getStateListState().addStateSet(NEVER, transition);
        mTransitions.put(key(fromId, toId), new int[] { index, 0 });
        if (reversible) mTransitions.put(key(toId, fromId), new int[] { index, 1 });
    }

    private static Long key(int fromId, int toId) {
        return Long.valueOf(((long) fromId << 32) | (toId & 0xffffffffL));
    }

    @Override
    void jbrKeyframe(int index, int id) {
        if (id != 0) mIds.put(index, id);
    }

    @Override
    protected boolean onStateChange(int[] stateSet) {
        if (mIds == null) return false;   // called by the superclass constructor
        int target = getStateDrawableIndex(stateSet);
        if (target < 0) target = getStateDrawableIndex(StateSet.WILD_CARD);
        boolean changed = (target != mKey || target < 0) && select(target);
        Drawable current = getCurrent();
        if (current != null) changed |= current.setState(stateSet);
        return changed;
    }

    private boolean select(int target) {
        int from = mKey;
        mKey = target;
        if (mRunning != null) {
            if (target == mFrom && mRunning.reverse()) {   // toggled back half way: play on backwards
                mFrom = from;
                return true;
            }
            mRunning.stop();
            mRunning = null;
        }
        mFrom = from;
        if (from >= 0 && target >= 0 && mIds.get(from) != 0 && mIds.get(target) != 0) {
            int[] transition = mTransitions.get(key(mIds.get(from), mIds.get(target)));
            if (transition != null) {
                selectDrawable(transition[0]);
                Drawable d = getCurrent();
                if (d instanceof Animatable) {
                    mRunning = new Running(d);
                    mRunning.start(transition[1] != 0);
                    return true;
                }
            }
        }
        return selectDrawable(target);
    }

    @Override
    public void jumpToCurrentState() {
        if (mRunning != null) {
            mRunning.stop();
            mRunning = null;
            selectDrawable(mKey);
            Drawable current = getCurrent();
            if (current != null) current.setState(getState());
        }
        super.jumpToCurrentState();
    }

    @Override
    public boolean setVisible(boolean visible, boolean restart) {
        boolean changed = super.setVisible(visible, restart);
        if (mRunning != null && (changed || restart)) jumpToCurrentState();
        return changed;
    }

    @Override
    public Drawable mutate() {
        if (!mMutated && super.mutate() == this) {
            mIds = mIds.clone();
            mTransitions = new HashMap<Long, int[]>(mTransitions);
            mState = null;
            mMutated = true;
        }
        return this;
    }

    @Override
    public ConstantState getConstantState() {
        ConstantState base = super.getConstantState();
        if (base == null) return null;
        if (mState == null) mState = new AslState(base, mIds, mTransitions);
        return mState;
    }

    @Override
    void jbrInflateChild(Resources r, XmlPullParser parser, AttributeSet attrs) throws IOException {
        if (!"transition".equals(parser.getName())) return;
        int fromId = 0;
        int toId = 0;
        int drawableId = 0;
        boolean reversible = false;
        for (int i = 0; i < attrs.getAttributeCount(); i++) {
            int name = attrs.getAttributeNameResource(i);
            if (name == 0) {   // no android namespace: a build against this platform cannot name these attributes
                String plain = attrs.getAttributeName(i);
                name = "fromId".equals(plain) ? ATTR_FROM_ID : "toId".equals(plain) ? ATTR_TO_ID
                        : "reversible".equals(plain) ? ATTR_REVERSIBLE : 0;
            }
            if (name == ATTR_FROM_ID) fromId = attrs.getAttributeResourceValue(i, 0);
            else if (name == ATTR_TO_ID) toId = attrs.getAttributeResourceValue(i, 0);
            else if (name == R.attr.drawable) drawableId = attrs.getAttributeResourceValue(i, 0);
            else if (name == ATTR_REVERSIBLE) reversible = attrs.getAttributeBooleanValue(i, false);
        }
        // a transition this platform cannot read is left out: the state change is then immediate
        try {
            Drawable d = null;
            if (drawableId != 0) {
                d = r.getDrawable(drawableId);
            } else {
                int type;
                while ((type = parser.next()) == XmlPullParser.TEXT) {
                }
                if (type == XmlPullParser.START_TAG) d = Drawable.createFromXmlInner(r, parser, attrs);
            }
            if (d instanceof Animatable) putTransition(fromId, toId, d, reversible);
        } catch (XmlPullParserException e) {
            Log.w(LOG_TAG, "transition not read", e);
        } catch (RuntimeException e) {
            Log.w(LOG_TAG, "transition not read", e);
        }
    }

    /** One playing transition; the child is the current drawable of the container. */
    private static final class Running {
        private final Drawable mDrawable;
        private final ValueAnimator mFrames;   // drives an AnimationDrawable, whose own clock cannot run backwards

        Running(Drawable d) {
            mDrawable = d;
            mFrames = d instanceof AnimationDrawable ? frames((AnimationDrawable) d) : null;
        }

        private static ValueAnimator frames(final AnimationDrawable ad) {
            int sum = 0;
            for (int i = 0; i < ad.getNumberOfFrames(); i++) sum += Math.max(0, ad.getDuration(i));
            ValueAnimator animator = ValueAnimator.ofInt(0, sum);
            animator.setDuration(sum);
            animator.setInterpolator(null);
            animator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
                public void onAnimationUpdate(ValueAnimator animation) {
                    int left = ((Integer) animation.getAnimatedValue()).intValue();
                    int frame = 0;
                    while (frame < ad.getNumberOfFrames() - 1 && left >= ad.getDuration(frame)) left -= ad.getDuration(frame++);
                    ad.selectDrawable(frame);
                }
            });
            return animator;
        }

        void start(boolean reversed) {
            if (mFrames != null) {
                ((AnimationDrawable) mDrawable).stop();   // showing it scheduled its own playback
                ((AnimationDrawable) mDrawable).selectDrawable(reversed ? ((AnimationDrawable) mDrawable).getNumberOfFrames() - 1 : 0);
                if (reversed) mFrames.reverse();
                else mFrames.start();
            } else if (mDrawable instanceof AnimatedVectorDrawable) {
                AnimatedVectorDrawable avd = (AnimatedVectorDrawable) mDrawable;
                if (reversed && avd.canReverse()) {
                    avd.reverse();
                } else {
                    avd.reset();
                    avd.start();
                }
            } else {
                ((Animatable) mDrawable).start();
            }
        }

        /**
         * Turns around a transition that is still moving. A finished one is not replayed backwards: the transition
         * registered for that direction (reversed for reversible="true") is.
         */
        boolean reverse() {
            if (mFrames != null) {
                if (mFrames.getCurrentPlayTime() == 0) return false;   // no frame yet, or finished
                mFrames.reverse();
                return true;
            }
            if (!(mDrawable instanceof AnimatedVectorDrawable)) return false;
            AnimatedVectorDrawable avd = (AnimatedVectorDrawable) mDrawable;
            if (!avd.isRunning() || !avd.canReverse()) return false;
            avd.reverse();
            return true;
        }

        void stop() {
            if (mFrames == null) ((Animatable) mDrawable).stop();
            else if (mFrames.isStarted()) mFrames.end();
        }
    }

    private static final class AslState extends ConstantState {
        private final ConstantState mBase;
        private final SparseIntArray mIds;
        private final HashMap<Long, int[]> mTransitions;

        AslState(ConstantState base, SparseIntArray ids, HashMap<Long, int[]> transitions) {
            mBase = base;
            mIds = ids;
            mTransitions = transitions;
        }

        @Override
        public Drawable newDrawable() {
            return new AnimatedStateListDrawable(this, null);
        }

        @Override
        public Drawable newDrawable(Resources res) {
            return new AnimatedStateListDrawable(this, res);
        }

        @Override
        public int getChangingConfigurations() {
            return mBase.getChangingConfigurations();
        }
    }
}
