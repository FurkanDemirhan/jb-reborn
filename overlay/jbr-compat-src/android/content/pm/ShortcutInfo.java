/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */
package android.content.pm;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Icon;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.PersistableBundle;
import android.os.UserHandle;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/**
 * jbr [compat API 25], hand-written (the generated Builder.build() returned null): a launcher shortcut. Published through
 * ShortcutManager, which turns pin requests into the launcher's legacy INSTALL_SHORTCUT broadcast.
 */
public final class ShortcutInfo implements Parcelable {
    public static final int DISABLED_REASON_NOT_DISABLED = 0, DISABLED_REASON_BY_APP = 1, DISABLED_REASON_APP_CHANGED = 2, DISABLED_REASON_UNKNOWN = 3,
            DISABLED_REASON_VERSION_LOWER = 100, DISABLED_REASON_BACKUP_NOT_SUPPORTED = 101, DISABLED_REASON_SIGNATURE_MISMATCH = 102,
            DISABLED_REASON_OTHER_RESTORE_ISSUE = 103;
    public static final String SHORTCUT_CATEGORY_CONVERSATION = "android.shortcut.conversation";

    String mId, mPackage;
    ComponentName mActivity;
    Icon mIcon;
    CharSequence mShortLabel, mLongLabel, mDisabledMessage;
    Intent[] mIntents;
    Set<String> mCategories;
    PersistableBundle mExtras;
    int mRank;
    boolean mDynamic, mPinned, mEnabled = true, mManifest;   // jbr [compat API 25]: mManifest
    long mLastChanged = System.currentTimeMillis();

    private ShortcutInfo() { }

    public String getId() { return mId; }
    public String getPackage() { return mPackage; }
    public ComponentName getActivity() { return mActivity; }
    /** @hide */
    public Icon getIcon() { return mIcon; }
    public CharSequence getShortLabel() { return mShortLabel; }
    public CharSequence getLongLabel() { return mLongLabel; }
    public CharSequence getDisabledMessage() { return mDisabledMessage; }
    public int getDisabledReason() { return mEnabled ? DISABLED_REASON_NOT_DISABLED : DISABLED_REASON_BY_APP; }
    public Set<String> getCategories() { return mCategories; }
    public Intent getIntent() { return mIntents == null || mIntents.length == 0 ? null : new Intent(mIntents[mIntents.length - 1]); }
    public Intent[] getIntents() { if (mIntents == null) return new Intent[0]; Intent[] r = new Intent[mIntents.length]; for (int i = 0; i < r.length; i++) r[i] = new Intent(mIntents[i]); return r; }
    /**
     * jbr: PersistableBundle is a hidden type in this platform's API.
     * @hide
     */
    public PersistableBundle getExtras() { return mExtras; }
    public int getRank() { return mRank; }
    public UserHandle getUserHandle() { return android.os.Process.myUserHandle(); }
    /**
     * jbr: hidden type in this platform's API. shortcut: Builder.setLocusId is a no-op, so no locus is stored and this
     * returns null; store it in setLocusId and build() to make it real.
     * @hide
     */
    public android.content.LocusId getLocusId() { return null; }
    public long getLastChangedTimestamp() { return mLastChanged; }
    public boolean isDynamic() { return mDynamic; }
    public boolean isPinned() { return mPinned; }
    public boolean isDeclaredInManifest() { return mManifest; }   // jbr [compat API 25]: set by the shortcut service
    public boolean isImmutable() { return mManifest; }
    public boolean isEnabled() { return mEnabled; }
    public boolean hasKeyFieldsOnly() { return false; }

    @Override public String toString() { return "ShortcutInfo {id=" + mId + ", package=" + mPackage + ", shortLabel=" + mShortLabel + "}"; }

    /**
     * jbr [compat API 25]: a copy for the system shortcut service. flags: 1 dynamic, 2 pinned, 4 enabled, 8 manifest.
     * A lastChanged of 0 keeps this object's time.
     * @hide
     */
    public ShortcutInfo jbrCopy(String pkg, ComponentName activity, Icon icon, boolean intents, int flags, long lastChanged) {
        ShortcutInfo s = new ShortcutInfo();
        s.mId = mId; s.mPackage = pkg; s.mActivity = activity; s.mIcon = icon; s.mShortLabel = mShortLabel;
        s.mLongLabel = mLongLabel; s.mDisabledMessage = mDisabledMessage; s.mCategories = mCategories; s.mIntents = intents ? mIntents : null;
        s.mExtras = mExtras; s.mRank = mRank; s.mLastChanged = lastChanged != 0 ? lastChanged : mLastChanged;
        s.setFlags(flags);
        return s;
    }

    private void setFlags(int f) { mDynamic = (f & 1) != 0; mPinned = (f & 2) != 0; mEnabled = (f & 4) != 0; mManifest = (f & 8) != 0; }

    public static class Builder {
        private final ShortcutInfo mInfo = new ShortcutInfo();
        public Builder(Context context, String id) {
            if (id == null || id.length() == 0) throw new IllegalArgumentException("id cannot be empty");
            mInfo.mId = id; mInfo.mPackage = context.getPackageName();
        }
        public Builder setActivity(ComponentName activity) { mInfo.mActivity = activity; return this; }
        public Builder setIcon(Icon icon) { mInfo.mIcon = icon; return this; }
        public Builder setShortLabel(CharSequence shortLabel) {
            if (shortLabel == null || shortLabel.length() == 0) throw new IllegalArgumentException("shortLabel cannot be empty");
            mInfo.mShortLabel = shortLabel; return this;
        }
        public Builder setLongLabel(CharSequence longLabel) { mInfo.mLongLabel = longLabel; return this; }
        public Builder setDisabledMessage(CharSequence disabledMessage) { mInfo.mDisabledMessage = disabledMessage; return this; }
        public Builder setCategories(Set<String> categories) { mInfo.mCategories = categories == null ? null : Collections.unmodifiableSet(new HashSet<String>(categories)); return this; }
        public Builder setIntent(Intent intent) { return setIntents(new Intent[] { intent }); }
        public Builder setIntents(Intent[] intents) {
            if (intents == null || intents.length == 0) throw new IllegalArgumentException("intents cannot be empty");
            for (Intent i : intents) { if (i == null) throw new NullPointerException("intents cannot contain null"); if (i.getAction() == null) throw new IllegalArgumentException("intent's action must be set"); }
            mInfo.mIntents = intents.clone(); return this;
        }
        /**
         * jbr: PersistableBundle is a hidden type in this platform's API.
         * @hide
         */
        public Builder setExtras(PersistableBundle extras) { mInfo.mExtras = extras; return this; }
        public Builder setRank(int rank) { mInfo.mRank = rank; return this; }
        public Builder setLongLived(boolean longLived) { return this; }
        /**
         * jbr: hidden type in this platform's API.
         * @hide
         */
        public Builder setLocusId(android.content.LocusId locusId) { return this; }
        /**
         * jbr: hidden type in this platform's API.
         * @hide
         */
        public Builder setPerson(android.app.Person person) { return this; }
        /**
         * jbr: hidden type in this platform's API.
         * @hide
         */
        public Builder setPersons(android.app.Person[] persons) { return this; }
        public ShortcutInfo build() {
            ShortcutInfo s = new ShortcutInfo();
            s.mId = mInfo.mId; s.mPackage = mInfo.mPackage; s.mActivity = mInfo.mActivity; s.mIcon = mInfo.mIcon; s.mShortLabel = mInfo.mShortLabel;
            s.mLongLabel = mInfo.mLongLabel; s.mDisabledMessage = mInfo.mDisabledMessage; s.mCategories = mInfo.mCategories; s.mIntents = mInfo.mIntents;
            s.mExtras = mInfo.mExtras; s.mRank = mInfo.mRank;
            return s;
        }
    }

    public int describeContents() { return 0; }
    public void writeToParcel(Parcel dest, int flags) {
        dest.writeString(mId); dest.writeString(mPackage); dest.writeParcelable(mActivity, flags); dest.writeParcelable(mIcon, flags);
        dest.writeString(mShortLabel == null ? null : mShortLabel.toString()); dest.writeString(mLongLabel == null ? null : mLongLabel.toString());
        dest.writeTypedArray(mIntents, flags); dest.writeInt(mRank); dest.writeInt((mDynamic ? 1 : 0) | (mPinned ? 2 : 0) | (mEnabled ? 4 : 0) | (mManifest ? 8 : 0));
        // jbr [compat API 25]: the fields the shortcut service has to carry
        dest.writeString(mDisabledMessage == null ? null : mDisabledMessage.toString());
        dest.writeStringList(mCategories == null ? null : new java.util.ArrayList<String>(mCategories));
        dest.writeParcelable(mExtras, flags); dest.writeLong(mLastChanged);
    }
    public static final Parcelable.Creator<ShortcutInfo> CREATOR = new Parcelable.Creator<ShortcutInfo>() {
        public ShortcutInfo createFromParcel(Parcel in) {
            ShortcutInfo s = new ShortcutInfo();
            s.mId = in.readString(); s.mPackage = in.readString(); s.mActivity = in.readParcelable(null); s.mIcon = in.readParcelable(null);
            s.mShortLabel = in.readString(); s.mLongLabel = in.readString(); s.mIntents = in.createTypedArray(Intent.CREATOR); s.mRank = in.readInt();
            s.setFlags(in.readInt());
            s.mDisabledMessage = in.readString();
            java.util.ArrayList<String> categories = in.createStringArrayList();
            s.mCategories = categories == null ? null : Collections.unmodifiableSet(new HashSet<String>(categories));
            s.mExtras = in.readParcelable(null); s.mLastChanged = in.readLong();
            return s;
        }
        public ShortcutInfo[] newArray(int size) { return new ShortcutInfo[size]; }
    };
}
