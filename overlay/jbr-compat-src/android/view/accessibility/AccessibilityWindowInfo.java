/* Licensed under the Apache License, Version 2.0. */

package android.view.accessibility;

import android.graphics.Rect;
import android.os.Parcel;
import android.os.Parcelable;

import java.util.ArrayList;
import java.util.List;

/**
 * jbr [compat API 21]: a window on the screen, filled by AccessibilityManagerService for services
 * that retrieve window content and ask for interactive windows.
 * @hide
 */
public final class AccessibilityWindowInfo implements Parcelable {
    public static final int TYPE_APPLICATION = 1;
    public static final int TYPE_INPUT_METHOD = 2;
    public static final int TYPE_SYSTEM = 3;
    public static final int TYPE_ACCESSIBILITY_OVERLAY = 4;
    public static final int TYPE_SPLIT_SCREEN_DIVIDER = 5;

    private static final int UNDEFINED = -1;

    private int mType = UNDEFINED;
    private int mLayer = UNDEFINED;
    private int mId = UNDEFINED;
    private int mParentId = UNDEFINED;
    private boolean mActive;
    private boolean mFocused;
    private boolean mAccessibilityFocused;
    private final Rect mBounds = new Rect();
    private final ArrayList<Integer> mChildIds = new ArrayList<Integer>();
    private CharSequence mTitle;
    private int mConnectionId = UNDEFINED;

    private AccessibilityWindowInfo() {
    }

    public static AccessibilityWindowInfo obtain() {
        return new AccessibilityWindowInfo();
    }

    public static AccessibilityWindowInfo obtain(AccessibilityWindowInfo info) {
        final AccessibilityWindowInfo out = new AccessibilityWindowInfo();
        if (info != null) {
            out.mType = info.mType;
            out.mLayer = info.mLayer;
            out.mId = info.mId;
            out.mParentId = info.mParentId;
            out.mActive = info.mActive;
            out.mFocused = info.mFocused;
            out.mAccessibilityFocused = info.mAccessibilityFocused;
            out.mBounds.set(info.mBounds);
            out.mChildIds.addAll(info.mChildIds);
            out.mTitle = info.mTitle;
            out.mConnectionId = info.mConnectionId;
        }
        return out;
    }

    public void recycle() {
    }

    public int getType() {
        return mType;
    }

    /** @hide */
    public void setType(int type) {
        mType = type;
    }

    public int getLayer() {
        return mLayer;
    }

    /** @hide */
    public void setLayer(int layer) {
        mLayer = layer;
    }

    public int getId() {
        return mId;
    }

    /** @hide */
    public void setId(int id) {
        mId = id;
    }

    /** @hide */
    public void setParentId(int id) {
        mParentId = id;
    }

    /** @hide */
    public void addChildId(int id) {
        mChildIds.add(id);
    }

    public boolean isActive() {
        return mActive;
    }

    /** @hide */
    public void setActive(boolean active) {
        mActive = active;
    }

    public boolean isFocused() {
        return mFocused;
    }

    /** @hide */
    public void setFocused(boolean focused) {
        mFocused = focused;
    }

    public boolean isAccessibilityFocused() {
        return mAccessibilityFocused;
    }

    /** @hide */
    public void setAccessibilityFocused(boolean focused) {
        mAccessibilityFocused = focused;
    }

    public CharSequence getTitle() {
        return mTitle;
    }

    /** @hide */
    public void setTitle(CharSequence title) {
        mTitle = title;
    }

    /** @hide */
    public void setConnectionId(int connectionId) {
        mConnectionId = connectionId;
    }

    public void getBoundsInScreen(Rect outBounds) {
        outBounds.set(mBounds);
    }

    /** @hide */
    public void setBoundsInScreen(Rect bounds) {
        mBounds.set(bounds);
    }

    public int getChildCount() {
        return mChildIds.size();
    }

    public AccessibilityWindowInfo getChild(int index) {
        return find(mChildIds.get(index).intValue());
    }

    public AccessibilityWindowInfo getParent() {
        return mParentId == UNDEFINED ? null : find(mParentId);
    }

    public AccessibilityNodeInfo getAnchor() {
        return null;
    }

    public boolean isInPictureInPictureMode() {
        return false;
    }

    public AccessibilityNodeInfo getRoot() {
        if (mConnectionId == UNDEFINED) {
            return null;
        }
        return AccessibilityInteractionClient.getInstance().findAccessibilityNodeInfoByAccessibilityId(
                mConnectionId, mId, AccessibilityNodeInfo.ROOT_NODE_ID,
                AccessibilityNodeInfo.FLAG_PREFETCH_DESCENDANTS);
    }

    private AccessibilityWindowInfo find(int id) {
        if (mConnectionId == UNDEFINED) {
            return null;
        }
        final List<AccessibilityWindowInfo> windows =
                AccessibilityInteractionClient.getInstance().getWindows(mConnectionId);
        final int count = windows.size();
        for (int i = 0; i < count; i++) {
            if (windows.get(i).mId == id) {
                return windows.get(i);
            }
        }
        return null;
    }

    public int describeContents() {
        return 0;
    }

    public void writeToParcel(Parcel out, int flags) {
        out.writeInt(mType);
        out.writeInt(mLayer);
        out.writeInt(mId);
        out.writeInt(mParentId);
        out.writeInt(mActive ? 1 : 0);
        out.writeInt(mFocused ? 1 : 0);
        out.writeInt(mAccessibilityFocused ? 1 : 0);
        mBounds.writeToParcel(out, flags);
        out.writeInt(mChildIds.size());
        for (int i = 0; i < mChildIds.size(); i++) {
            out.writeInt(mChildIds.get(i).intValue());
        }
        android.text.TextUtils.writeToParcel(mTitle, out, flags);
    }

    public static final Parcelable.Creator<AccessibilityWindowInfo> CREATOR =
            new Parcelable.Creator<AccessibilityWindowInfo>() {
        public AccessibilityWindowInfo createFromParcel(Parcel in) {
            final AccessibilityWindowInfo info = new AccessibilityWindowInfo();
            info.mType = in.readInt();
            info.mLayer = in.readInt();
            info.mId = in.readInt();
            info.mParentId = in.readInt();
            info.mActive = in.readInt() != 0;
            info.mFocused = in.readInt() != 0;
            info.mAccessibilityFocused = in.readInt() != 0;
            info.mBounds.readFromParcel(in);
            final int children = in.readInt();
            for (int i = 0; i < children; i++) {
                info.mChildIds.add(in.readInt());
            }
            info.mTitle = android.text.TextUtils.CHAR_SEQUENCE_CREATOR.createFromParcel(in);
            return info;
        }

        public AccessibilityWindowInfo[] newArray(int size) {
            return new AccessibilityWindowInfo[size];
        }
    };

    // Same as Android 10: identity is the window id.
    @Override
    public int hashCode() {
        return mId;
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (obj == null || getClass() != obj.getClass()) return false;
        return mId == ((AccessibilityWindowInfo) obj).mId;
    }

    @Override
    public String toString() {
        return "AccessibilityWindowInfo[id=" + mId + ", type=" + mType + ", layer=" + mLayer
                + ", bounds=" + mBounds + ", active=" + mActive + ", focused=" + mFocused
                + ", title=" + mTitle + "]";
    }
}
