/* Licensed under the Apache License, Version 2.0. */

package android.app.assist;

import android.app.Activity;
import android.content.ComponentName;
import android.graphics.Matrix;
import android.graphics.Rect;
import android.os.Bundle;
import android.os.LocaleList;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.SystemClock;
import android.text.TextUtils;
import android.util.Pair;
import android.view.View;
import android.view.ViewStructure;
import android.view.WindowManager;
import android.view.autofill.AutofillId;
import android.view.autofill.AutofillValue;

import java.util.ArrayList;
import java.util.List;

/**
 * jbr [compat API 23]: the view hierarchy of an activity, filled in process from
 * View.onProvideStructure. There is no assistant session or autofill service on this platform to
 * receive one.
 * @hide
 */
public class AssistStructure implements Parcelable {
    public static final Parcelable.Creator<AssistStructure> CREATOR =
            new Parcelable.Creator<AssistStructure>() {
        public AssistStructure createFromParcel(Parcel in) { return new AssistStructure(in); }
        public AssistStructure[] newArray(int size) { return new AssistStructure[size]; }
    };

    private final ArrayList<WindowNode> mWindows = new ArrayList<WindowNode>();
    private ComponentName mActivityComponent;
    private boolean mHomeActivity;
    private long mAcquisitionStartTime;
    private long mAcquisitionEndTime;
    /** jbr: set by the autofill system service before sending: sensitive text and values are left out. */
    private boolean mSanitize;

    public AssistStructure() { }

    /**
     * jbr [compat API 26]: the window of the given root view, as autofill sees it.
     * @hide
     */
    public static AssistStructure jbrForAutofill(Activity activity, View root) {
        final AssistStructure structure = new AssistStructure();
        structure.mAcquisitionStartTime = SystemClock.uptimeMillis();
        structure.mActivityComponent = activity == null ? null : activity.getComponentName();
        final WindowNode window = new WindowNode();
        final int[] location = new int[2];
        root.getLocationOnScreen(location);
        window.mLeft = location[0];
        window.mTop = location[1];
        window.mWidth = root.getWidth();
        window.mHeight = root.getHeight();
        if (activity != null) {   // null only in tests
            window.mTitle = activity.getTitle();
            window.mDisplayId = activity.getWindowManager().getDefaultDisplay().getDisplayId();
        }
        window.mRoot = new ViewNode();
        root.dispatchProvideAutofillStructure(new Builder(window.mRoot), 0);
        structure.mWindows.add(window);
        structure.mAcquisitionEndTime = SystemClock.uptimeMillis();
        return structure;
    }

    /**
     * jbr [compat API 26]
     * @hide
     */
    public void jbrSetSanitize(boolean sanitize) { mSanitize = sanitize; }

    /**
     * jbr [compat API 26]: the system overrides what the app claimed.
     * @hide
     */
    public void jbrSetActivityComponent(ComponentName component) { mActivityComponent = component; }

    /**
     * Reads the activity's window; main thread only.
     * @hide
     */
    public AssistStructure(Activity activity) {
        mAcquisitionStartTime = SystemClock.uptimeMillis();
        mActivityComponent = activity.getComponentName();
        final android.content.Intent intent = activity.getIntent();
        mHomeActivity = intent != null && intent.hasCategory(android.content.Intent.CATEGORY_HOME);
        final View decor = activity.getWindow().peekDecorView();
        if (decor != null) {
            final WindowNode window = new WindowNode();
            final int[] location = new int[2];
            decor.getLocationOnScreen(location);
            window.mLeft = location[0];
            window.mTop = location[1];
            window.mWidth = decor.getWidth();
            window.mHeight = decor.getHeight();
            window.mTitle = activity.getTitle();
            window.mDisplayId = activity.getWindowManager().getDefaultDisplay().getDisplayId();
            window.mRoot = new ViewNode();
            // a secure window is not to be read by an assistant
            if ((activity.getWindow().getAttributes().flags
                    & WindowManager.LayoutParams.FLAG_SECURE) != 0) {
                window.mRoot.flag(1, true);
            } else {
                decor.dispatchProvideStructure(new Builder(window.mRoot));
            }
            mWindows.add(window);
        }
        mAcquisitionEndTime = SystemClock.uptimeMillis();
    }

    private AssistStructure(Parcel in) {
        mActivityComponent = ComponentName.readFromParcel(in);
        mHomeActivity = in.readInt() != 0;
        mAcquisitionStartTime = in.readLong();
        mAcquisitionEndTime = in.readLong();
        final int count = readCount(in);
        for (int i = 0; i < count; i++) {
            final WindowNode window = new WindowNode();
            window.mLeft = in.readInt();
            window.mTop = in.readInt();
            window.mWidth = in.readInt();
            window.mHeight = in.readInt();
            window.mDisplayId = in.readInt();
            window.mTitle = TextUtils.CHAR_SEQUENCE_CREATOR.createFromParcel(in);
            window.mRoot = new ViewNode();
            window.mRoot.read(in, 0);
            mWindows.add(window);
        }
    }

    public void writeToParcel(Parcel out, int flags) {
        ComponentName.writeToParcel(mActivityComponent, out);
        out.writeInt(mHomeActivity ? 1 : 0);
        out.writeLong(mAcquisitionStartTime);
        out.writeLong(mAcquisitionEndTime);
        out.writeInt(mWindows.size());
        for (int i = 0; i < mWindows.size(); i++) {
            final WindowNode window = mWindows.get(i);
            out.writeInt(window.mLeft);
            out.writeInt(window.mTop);
            out.writeInt(window.mWidth);
            out.writeInt(window.mHeight);
            out.writeInt(window.mDisplayId);
            TextUtils.writeToParcel(window.mTitle, out, flags);
            window.mRoot.write(out, flags, mSanitize);
        }
    }

    public int describeContents() { return 0; }
    public long getAcquisitionEndTime() { return mAcquisitionEndTime; }
    public long getAcquisitionStartTime() { return mAcquisitionStartTime; }
    public ComponentName getActivityComponent() { return mActivityComponent; }
    public WindowNode getWindowNodeAt(int index) { return mWindows.get(index); }
    public int getWindowNodeCount() { return mWindows.size(); }
    public boolean isHomeActivity() { return mHomeActivity; }

    /**
     * jbr [compat API 23]
     * @hide
     */
    // jbr: the system service reads structures written by apps: a count can never exceed the data left
    static int readCount(Parcel in) {
        final int count = in.readInt();
        if (count < 0 || count > in.dataAvail() / 4) {
            throw new IllegalArgumentException("bad count");
        }
        return count;
    }

    public static class WindowNode {
        int mLeft;
        int mTop;
        int mWidth;
        int mHeight;
        int mDisplayId;
        CharSequence mTitle;
        ViewNode mRoot;

        public int getDisplayId() { return mDisplayId; }
        public int getHeight() { return mHeight; }
        public int getLeft() { return mLeft; }
        public ViewNode getRootViewNode() { return mRoot; }
        public CharSequence getTitle() { return mTitle; }
        public int getTop() { return mTop; }
        public int getWidth() { return mWidth; }
    }

    /**
     * jbr [compat API 23]
     * @hide
     */
    public static class ViewNode {
        public static final int TEXT_COLOR_UNDEFINED = 1;
        public static final int TEXT_STYLE_BOLD = 1;
        public static final int TEXT_STYLE_ITALIC = 2;
        public static final int TEXT_STYLE_STRIKE_THRU = 8;
        public static final int TEXT_STYLE_UNDERLINE = 4;

        int mFlags;
        int mId = View.NO_ID;
        String mIdPackage;
        String mIdType;
        String mIdEntry;
        int mLeft;
        int mTop;
        int mScrollX;
        int mScrollY;
        int mWidth;
        int mHeight;
        Matrix mMatrix;
        float mElevation;
        float mAlpha = 1f;
        int mVisibility;
        String mClassName;
        CharSequence mContentDescription;
        CharSequence mText;
        int mSelectionStart = -1;
        int mSelectionEnd = -1;
        float mTextSize;
        int mTextColor = TEXT_COLOR_UNDEFINED;
        int mTextBackgroundColor = TEXT_COLOR_UNDEFINED;
        int mTextStyle;
        int[] mLineCharOffsets;
        int[] mLineBaselines;
        String mHint;
        Bundle mExtras;
        int mInputType;
        String mWebDomain;
        LocaleList mLocaleList;
        ViewStructure.HtmlInfo mHtmlInfo;
        AutofillId mAutofillId;
        int mAutofillType;
        String[] mAutofillHints;
        AutofillValue mAutofillValue;
        CharSequence[] mAutofillOptions;
        ViewNode[] mChildren = new ViewNode[0];
        boolean mSensitive = true;   // jbr: as Android 10, until the view says otherwise
        int mImportantForAutofill;
        String mTextIdEntry;

        /**
         * jbr [compat API 26]: the value the user agreed to save.
         * @hide
         */
        public void jbrSetValue(AutofillValue value) {
            mAutofillValue = value;
            if (value != null && value.isText()) mText = value.getTextValue();
        }

        void flag(int bit, boolean state) {
            mFlags = state ? mFlags | bit : mFlags & ~bit;
        }

        public float getAlpha() { return mAlpha; }
        public String[] getAutofillHints() { return mAutofillHints; }
        public AutofillId getAutofillId() { return mAutofillId; }
        public CharSequence[] getAutofillOptions() { return mAutofillOptions; }
        public int getAutofillType() { return mAutofillType; }
        public AutofillValue getAutofillValue() { return mAutofillValue; }
        public ViewNode getChildAt(int index) { return mChildren[index]; }
        public int getChildCount() { return mChildren.length; }
        public String getClassName() { return mClassName; }
        public CharSequence getContentDescription() { return mContentDescription; }
        public float getElevation() { return mElevation; }
        public Bundle getExtras() { return mExtras; }
        public int getHeight() { return mHeight; }
        public String getHint() { return mHint; }
        public ViewStructure.HtmlInfo getHtmlInfo() { return mHtmlInfo; }
        public int getId() { return mId; }
        public String getIdEntry() { return mIdEntry; }
        public String getIdPackage() { return mIdPackage; }
        public String getIdType() { return mIdType; }
        public int getImportantForAutofill() { return mImportantForAutofill; }
        public int getInputType() { return mInputType; }
        public int getLeft() { return mLeft; }
        public LocaleList getLocaleList() { return mLocaleList; }
        public int getMaxTextEms() { return -1; }
        public int getMaxTextLength() { return -1; }
        public int getMinTextEms() { return -1; }
        public int getScrollX() { return mScrollX; }
        public int getScrollY() { return mScrollY; }
        public CharSequence getText() { return mText; }
        public int getTextBackgroundColor() { return mTextBackgroundColor; }
        public int getTextColor() { return mTextColor; }
        public String getTextIdEntry() { return mTextIdEntry; }
        public int[] getTextLineBaselines() { return mLineBaselines; }
        public int[] getTextLineCharOffsets() { return mLineCharOffsets; }
        public int getTextSelectionEnd() { return mSelectionEnd; }
        public int getTextSelectionStart() { return mSelectionStart; }
        public float getTextSize() { return mTextSize; }
        public int getTextStyle() { return mTextStyle; }
        public int getTop() { return mTop; }
        public Matrix getTransformation() { return mMatrix; }
        public int getVisibility() { return mVisibility; }
        public String getWebDomain() { return mWebDomain; }
        public String getWebScheme() { return null; }
        public int getWidth() { return mWidth; }
        public boolean isAssistBlocked() { return (mFlags & 1) != 0; }
        public boolean isEnabled() { return (mFlags & 2) != 0; }
        public boolean isClickable() { return (mFlags & 4) != 0; }
        public boolean isLongClickable() { return (mFlags & 8) != 0; }
        public boolean isContextClickable() { return (mFlags & 16) != 0; }
        public boolean isFocusable() { return (mFlags & 32) != 0; }
        public boolean isFocused() { return (mFlags & 64) != 0; }
        public boolean isAccessibilityFocused() { return (mFlags & 128) != 0; }
        public boolean isCheckable() { return (mFlags & 256) != 0; }
        public boolean isChecked() { return (mFlags & 512) != 0; }
        public boolean isSelected() { return (mFlags & 1024) != 0; }
        public boolean isActivated() { return (mFlags & 2048) != 0; }
        public boolean isOpaque() { return (mFlags & 4096) != 0; }

        // shortcut: locales are kept in process only; no chunked transfer, so a screen with more than about
        // 1 MB of structure gets no autofill
        void write(Parcel out, int flags, boolean sanitize) {
            final boolean hide = sanitize && mSensitive;
            out.writeInt(mFlags);
            out.writeInt(mId);
            out.writeString(mIdPackage);
            out.writeString(mIdType);
            out.writeString(mIdEntry);
            out.writeInt(mLeft);
            out.writeInt(mTop);
            out.writeInt(mScrollX);
            out.writeInt(mScrollY);
            out.writeInt(mWidth);
            out.writeInt(mHeight);
            if (mMatrix != null) {
                final float[] values = new float[9];
                mMatrix.getValues(values);
                out.writeFloatArray(values);
            } else {
                out.writeFloatArray(null);
            }
            out.writeFloat(mElevation);
            out.writeFloat(mAlpha);
            out.writeInt(mVisibility);
            out.writeString(mClassName);
            TextUtils.writeToParcel(mContentDescription, out, flags);
            CharSequence text = hide ? null : mText;
            if (text != null && text.length() > 5000) text = text.subSequence(0, 5000);
            TextUtils.writeToParcel(text, out, flags);
            out.writeInt(mSelectionStart);
            out.writeInt(mSelectionEnd);
            out.writeFloat(mTextSize);
            out.writeInt(mTextColor);
            out.writeInt(mTextBackgroundColor);
            out.writeInt(mTextStyle);
            out.writeIntArray(mLineCharOffsets);
            out.writeIntArray(mLineBaselines);
            out.writeString(mHint);
            out.writeBundle(mExtras);
            out.writeInt(mInputType);
            out.writeString(mWebDomain);
            out.writeInt(mSensitive ? 1 : 0);
            out.writeInt(mImportantForAutofill);
            out.writeString(mTextIdEntry);
            out.writeParcelable(mAutofillId, flags);
            out.writeInt(mAutofillType);
            out.writeStringArray(mAutofillHints);
            out.writeParcelable(hide ? null : mAutofillValue, flags);
            out.writeInt(mAutofillOptions == null ? -1 : mAutofillOptions.length);
            if (mAutofillOptions != null) {
                for (int i = 0; i < mAutofillOptions.length; i++) {
                    TextUtils.writeToParcel(mAutofillOptions[i], out, flags);
                }
            }
            if (mHtmlInfo == null) {
                out.writeString(null);
            } else {
                out.writeString(String.valueOf(mHtmlInfo.getTag()));
                final List<Pair<String, String>> attributes = mHtmlInfo.getAttributes();
                out.writeInt(attributes == null ? 0 : attributes.size());
                if (attributes != null) {
                    for (int i = 0; i < attributes.size(); i++) {
                        out.writeString(attributes.get(i).first);
                        out.writeString(attributes.get(i).second);
                    }
                }
            }
            out.writeInt(mChildren.length);
            for (int i = 0; i < mChildren.length; i++) {
                mChildren[i].write(out, flags, sanitize);
            }
        }

        void read(Parcel in, int depth) {
            if (depth > 200) throw new IllegalArgumentException("structure too deep");
            mFlags = in.readInt();
            mId = in.readInt();
            mIdPackage = in.readString();
            mIdType = in.readString();
            mIdEntry = in.readString();
            mLeft = in.readInt();
            mTop = in.readInt();
            mScrollX = in.readInt();
            mScrollY = in.readInt();
            mWidth = in.readInt();
            mHeight = in.readInt();
            final float[] values = in.createFloatArray();
            if (values != null) {
                mMatrix = new Matrix();
                mMatrix.setValues(values);
            }
            mElevation = in.readFloat();
            mAlpha = in.readFloat();
            mVisibility = in.readInt();
            mClassName = in.readString();
            mContentDescription = TextUtils.CHAR_SEQUENCE_CREATOR.createFromParcel(in);
            mText = TextUtils.CHAR_SEQUENCE_CREATOR.createFromParcel(in);
            mSelectionStart = in.readInt();
            mSelectionEnd = in.readInt();
            mTextSize = in.readFloat();
            mTextColor = in.readInt();
            mTextBackgroundColor = in.readInt();
            mTextStyle = in.readInt();
            mLineCharOffsets = in.createIntArray();
            mLineBaselines = in.createIntArray();
            mHint = in.readString();
            mExtras = in.readBundle();
            mInputType = in.readInt();
            mWebDomain = in.readString();
            mSensitive = in.readInt() != 0;
            mImportantForAutofill = in.readInt();
            mTextIdEntry = in.readString();
            mAutofillId = in.readParcelable(null);
            mAutofillType = in.readInt();
            mAutofillHints = in.createStringArray();
            mAutofillValue = in.readParcelable(null);
            final int options = in.readInt();
            if (options >= 0) {
                if (options > in.dataAvail() / 4) throw new IllegalArgumentException("bad count");
                mAutofillOptions = new CharSequence[options];
                for (int i = 0; i < options; i++) {
                    mAutofillOptions[i] = TextUtils.CHAR_SEQUENCE_CREATOR.createFromParcel(in);
                }
            }
            final String tag = in.readString();
            if (tag != null) {
                final int count = readCount(in);
                final ArrayList<Pair<String, String>> attributes = new ArrayList<Pair<String, String>>();
                for (int i = 0; i < count; i++) {
                    attributes.add(new Pair<String, String>(in.readString(), in.readString()));
                }
                mHtmlInfo = htmlInfo(tag, attributes);
            }
            mChildren = new ViewNode[readCount(in)];
            for (int i = 0; i < mChildren.length; i++) {
                mChildren[i] = new ViewNode();
                mChildren[i].read(in, depth + 1);
            }
        }
    }

    /** The ViewStructure the views write into. */
    static ViewStructure.HtmlInfo htmlInfo(final String tagName,
            final ArrayList<Pair<String, String>> attributes) {
        return new ViewStructure.HtmlInfo() {
            @Override
            public String getTag() { return tagName; }
            @Override
            public List<Pair<String, String>> getAttributes() { return attributes; }
        };
    }

    private static final class Builder extends ViewStructure {
        private final ViewNode mNode;

        Builder(ViewNode node) {
            mNode = node;
        }

        @Override
        public void setAssistBlocked(boolean state) { mNode.flag(1, state); }
        @Override
        public void setEnabled(boolean state) { mNode.flag(2, state); }
        @Override
        public void setClickable(boolean state) { mNode.flag(4, state); }
        @Override
        public void setLongClickable(boolean state) { mNode.flag(8, state); }
        @Override
        public void setContextClickable(boolean state) { mNode.flag(16, state); }
        @Override
        public void setFocusable(boolean state) { mNode.flag(32, state); }
        @Override
        public void setFocused(boolean state) { mNode.flag(64, state); }
        @Override
        public void setAccessibilityFocused(boolean state) { mNode.flag(128, state); }
        @Override
        public void setCheckable(boolean state) { mNode.flag(256, state); }
        @Override
        public void setChecked(boolean state) { mNode.flag(512, state); }
        @Override
        public void setSelected(boolean state) { mNode.flag(1024, state); }
        @Override
        public void setActivated(boolean state) { mNode.flag(2048, state); }
        @Override
        public void setOpaque(boolean state) { mNode.flag(4096, state); }

        @Override
        public void setId(int id, String packageName, String typeName, String entryName) {
            mNode.mId = id;
            mNode.mIdPackage = packageName;
            mNode.mIdType = typeName;
            mNode.mIdEntry = entryName;
        }
        @Override
        public void setDimens(int left, int top, int scrollX, int scrollY, int width, int height) {
            mNode.mLeft = left;
            mNode.mTop = top;
            mNode.mScrollX = scrollX;
            mNode.mScrollY = scrollY;
            mNode.mWidth = width;
            mNode.mHeight = height;
        }
        @Override
        public void setTransformation(Matrix matrix) {
            mNode.mMatrix = matrix == null ? null : new Matrix(matrix);
        }
        @Override
        public void setElevation(float elevation) { mNode.mElevation = elevation; }
        @Override
        public void setAlpha(float alpha) { mNode.mAlpha = alpha; }
        @Override
        public void setVisibility(int visibility) { mNode.mVisibility = visibility; }
        @Override
        public void setClassName(String className) { mNode.mClassName = className; }
        @Override
        public void setContentDescription(CharSequence description) {
            mNode.mContentDescription = description;
        }
        @Override
        public void setText(CharSequence text) {
            setText(text, -1, -1);
        }
        @Override
        public void setText(CharSequence text, int selectionStart, int selectionEnd) {
            mNode.mText = text == null ? null : text.toString();
            mNode.mSelectionStart = selectionStart;
            mNode.mSelectionEnd = selectionEnd;
        }
        @Override
        public void setTextStyle(float size, int fgColor, int bgColor, int style) {
            mNode.mTextSize = size;
            mNode.mTextColor = fgColor;
            mNode.mTextBackgroundColor = bgColor;
            mNode.mTextStyle = style;
        }
        @Override
        public void setTextLines(int[] charOffsets, int[] baselines) {
            mNode.mLineCharOffsets = charOffsets;
            mNode.mLineBaselines = baselines;
        }
        @Override
        public void setHint(CharSequence hint) {
            mNode.mHint = hint == null ? null : hint.toString();
        }
        @Override
        public CharSequence getText() { return mNode.mText; }
        @Override
        public int getTextSelectionStart() { return mNode.mSelectionStart; }
        @Override
        public int getTextSelectionEnd() { return mNode.mSelectionEnd; }
        @Override
        public CharSequence getHint() { return mNode.mHint; }
        @Override
        public Bundle getExtras() {
            if (mNode.mExtras == null) {
                mNode.mExtras = new Bundle();
            }
            return mNode.mExtras;
        }
        @Override
        public boolean hasExtras() { return mNode.mExtras != null; }
        @Override
        public void setChildCount(int num) {
            mNode.mChildren = new ViewNode[num];
            for (int i = 0; i < num; i++) {
                mNode.mChildren[i] = new ViewNode();
            }
        }
        @Override
        public int addChildCount(int num) {
            final int old = mNode.mChildren.length;
            final ViewNode[] children = new ViewNode[old + num];
            System.arraycopy(mNode.mChildren, 0, children, 0, old);
            for (int i = old; i < children.length; i++) {
                children[i] = new ViewNode();
            }
            mNode.mChildren = children;
            return old;
        }
        @Override
        public int getChildCount() { return mNode.mChildren.length; }
        @Override
        public ViewStructure newChild(int index) { return new Builder(mNode.mChildren[index]); }
        // shortcut: filled synchronously, a child written later from another thread is still seen
        @Override
        public ViewStructure asyncNewChild(int index) { return newChild(index); }
        @Override
        public void asyncCommit() { }
        @Override
        public AutofillId getAutofillId() { return mNode.mAutofillId; }
        @Override
        public void setAutofillId(AutofillId id) { mNode.mAutofillId = id; }
        @Override
        public void setAutofillId(AutofillId parentId, int virtualId) {
            mNode.mAutofillId = new AutofillId(parentId, virtualId);
        }
        @Override
        public void setAutofillType(int type) { mNode.mAutofillType = type; }
        @Override
        public void setAutofillHints(String[] hints) { mNode.mAutofillHints = hints; }
        @Override
        public void setAutofillValue(AutofillValue value) { mNode.mAutofillValue = value; }
        @Override
        public void setAutofillOptions(CharSequence[] options) { mNode.mAutofillOptions = options; }
        @Override
        public void setInputType(int inputType) { mNode.mInputType = inputType; }
        @Override
        public void setDataIsSensitive(boolean sensitive) { mNode.mSensitive = sensitive; }
        @Override
        public void setImportantForAutofill(int mode) { mNode.mImportantForAutofill = mode; }
        @Override
        public void setTextIdEntry(String entryName) { mNode.mTextIdEntry = entryName; }
        @Override
        public Rect getTempRect() { return new Rect(); }
        @Override
        public void setWebDomain(String domain) { mNode.mWebDomain = domain; }
        @Override
        public void setLocaleList(LocaleList localeList) { mNode.mLocaleList = localeList; }
        @Override
        public ViewStructure.HtmlInfo.Builder newHtmlInfoBuilder(final String tagName) {
            final ArrayList<Pair<String, String>> attributes = new ArrayList<Pair<String, String>>();
            return new ViewStructure.HtmlInfo.Builder() {
                @Override
                public ViewStructure.HtmlInfo.Builder addAttribute(String name, String value) {
                    attributes.add(new Pair<String, String>(name, value));
                    return this;
                }
                @Override
                public ViewStructure.HtmlInfo build() {
                    return htmlInfo(tagName, attributes);
                }
            };
        }
        @Override
        public void setHtmlInfo(ViewStructure.HtmlInfo info) { mNode.mHtmlInfo = info; }
    }
}
