/*
 * jbr [compat API 28]: hand-written overlay (overlay wins over scripts/api-stubgen-classes.py output).
 * Licensed under the Apache License, Version 2.0.
 */

package android.app.slice;

import android.app.PendingIntent;
import android.app.RemoteInput;
import android.graphics.drawable.Icon;
import android.net.Uri;
import android.os.Bundle;
import android.os.Parcel;
import android.os.Parcelable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * jbr [compat API 28]: API shape only. This ROM has no slice host and no slice provider, so the
 * Builder keeps the uri, spec and hints but drops sub-items, text, icons and integers. getItems()
 * is always empty.
 * @hide
 */
public final class Slice implements Parcelable {
    public static final String HINT_ACTIONS = "actions";
    public static final String HINT_CALLER_NEEDED = "caller_needed";
    public static final String HINT_ERROR = "error";
    public static final String HINT_HORIZONTAL = "horizontal";
    public static final String HINT_KEYWORDS = "keywords";
    public static final String HINT_LARGE = "large";
    public static final String HINT_LAST_UPDATED = "last_updated";
    public static final String HINT_LIST = "list";
    public static final String HINT_LIST_ITEM = "list_item";
    public static final String HINT_NO_TINT = "no_tint";
    public static final String HINT_PARTIAL = "partial";
    public static final String HINT_PERMISSION_REQUEST = "permission_request";
    public static final String HINT_SEE_MORE = "see_more";
    public static final String HINT_SELECTED = "selected";
    public static final String HINT_SHORTCUT = "shortcut";
    public static final String HINT_SUMMARY = "summary";
    public static final String HINT_TITLE = "title";
    public static final String HINT_TTL = "ttl";
    public static final String SUBTYPE_COLOR = "color";
    public static final String SUBTYPE_CONTENT_DESCRIPTION = "content_description";
    public static final String SUBTYPE_LAYOUT_DIRECTION = "layout_direction";
    public static final String SUBTYPE_MAX = "max";
    public static final String SUBTYPE_MESSAGE = "message";
    public static final String SUBTYPE_MILLIS = "millis";
    public static final String SUBTYPE_PRIORITY = "priority";
    public static final String SUBTYPE_RANGE = "range";
    public static final String SUBTYPE_SOURCE = "source";
    public static final String SUBTYPE_TOGGLE = "toggle";
    public static final String SUBTYPE_VALUE = "value";
    public static final String EXTRA_RANGE_VALUE = "android.app.slice.extra.RANGE_VALUE";
    public static final String EXTRA_TOGGLE_STATE = "android.app.slice.extra.TOGGLE_STATE";

    private final Uri mUri;
    private final SliceSpec mSpec;
    private final List<String> mHints;

    private final List<SliceItem> mItems;

    private Slice(Uri uri, SliceSpec spec, List<String> hints, List<SliceItem> items) {
        mUri = uri;
        mSpec = spec;
        mHints = Collections.unmodifiableList(hints);
        mItems = Collections.unmodifiableList(items);
    }

    /** @hide */
    protected Slice(Parcel in) {
        List<String> hints = new ArrayList<String>();
        in.readStringList(hints);
        int n = in.readInt();
        List<SliceItem> items = new ArrayList<SliceItem>(n);
        for (int i = 0; i < n; i++) {
            items.add(SliceItem.CREATOR.createFromParcel(in));
        }
        Uri uri = in.readInt() != 0 ? Uri.CREATOR.createFromParcel(in) : null;
        SliceSpec spec = in.readInt() != 0 ? SliceSpec.CREATOR.createFromParcel(in) : null;
        mUri = uri;
        mSpec = spec;
        mHints = Collections.unmodifiableList(hints);
        mItems = Collections.unmodifiableList(items);
    }

    public SliceSpec getSpec() {
        return mSpec;
    }

    public Uri getUri() {
        return mUri;
    }

    /** Always empty on this ROM (see class comment). */
    public List<SliceItem> getItems() {
        return mItems;
    }

    public List<String> getHints() {
        return mHints;
    }

    public boolean hasHint(String hint) {
        return mHints.contains(hint);
    }

    public boolean isCallerNeeded() {
        return hasHint(HINT_CALLER_NEEDED);
    }

    @Override
    public int describeContents() {
        return 0;
    }

    @Override
    public void writeToParcel(Parcel out, int flags) {
        out.writeStringList(mHints);
        out.writeInt(mItems.size());
        for (int i = 0; i < mItems.size(); i++) {
            mItems.get(i).writeToParcel(out, flags);
        }
        out.writeInt(mUri != null ? 1 : 0);
        if (mUri != null) Uri.writeToParcel(out, mUri);
        out.writeInt(mSpec != null ? 1 : 0);
        if (mSpec != null) mSpec.writeToParcel(out, flags);
    }

    public static final Parcelable.Creator<Slice> CREATOR = new Parcelable.Creator<Slice>() {
        @Override
        public Slice createFromParcel(Parcel in) {
            return new Slice(in);
        }

        @Override
        public Slice[] newArray(int size) {
            return new Slice[size];
        }
    };

    /**
     * Builds a {@link Slice}.
     * @hide jbr [compat API 28]: stub, see the class comment.
     */
    public static class Builder {
        private final Uri mUri;
        private SliceSpec mSpec;
        private final List<String> mHints = new ArrayList<String>();
        private final List<SliceItem> mItems = new ArrayList<SliceItem>();

        public Builder(Uri uri) {
            mUri = uri;
        }

        public Builder(Uri uri, SliceSpec spec) {
            mUri = uri;
            mSpec = spec;
        }

        public Builder(Slice.Builder parent) {
            mUri = parent.mUri;
            mSpec = parent.mSpec;
            mHints.addAll(parent.mHints);
        }

        public Builder setCallerNeeded(boolean callerNeeded) {
            if (callerNeeded) {
                mHints.add(HINT_CALLER_NEEDED);
            } else {
                mHints.remove(HINT_CALLER_NEEDED);
            }
            return this;
        }

        public Builder addHints(List<String> hints) {
            if (hints != null) {
                mHints.addAll(hints);
            }
            return this;
        }

        public Builder setSpec(SliceSpec spec) {
            mSpec = spec;
            return this;
        }

        public Builder addSubSlice(Slice slice, String subType) {
            mItems.add(new SliceItem(slice, SliceItem.FORMAT_SLICE, subType, slice.getHints()));
            return this;
        }

        public Builder addAction(PendingIntent action, Slice slice, String subType) {
            mItems.add(new SliceItem(new android.util.Pair<PendingIntent, Slice>(action, slice),
                    SliceItem.FORMAT_ACTION, subType, slice.getHints()));
            return this;
        }

        public Builder addBundle(Bundle b, String subType, List<String> hints) {
            mItems.add(new SliceItem(b, SliceItem.FORMAT_BUNDLE, subType, hints));
            return this;
        }

        public Builder addLong(long value, String subType, List<String> hints) {
            mItems.add(new SliceItem(value, SliceItem.FORMAT_LONG, subType, hints));
            return this;
        }

        public Builder addRemoteInput(RemoteInput input, String subType, List<String> hints) {
            mItems.add(new SliceItem(input, SliceItem.FORMAT_REMOTE_INPUT, subType, hints));
            return this;
        }

        public Builder addText(CharSequence text, String subType, List<String> hints) {
            mItems.add(new SliceItem(text, SliceItem.FORMAT_TEXT, subType, hints));
            return this;
        }

        public Builder addIcon(Icon icon, String subType, List<String> hints) {
            mItems.add(new SliceItem(icon, SliceItem.FORMAT_IMAGE, subType, hints));
            return this;
        }

        public Builder addInt(int value, String subType, List<String> hints) {
            mItems.add(new SliceItem(value, SliceItem.FORMAT_INT, subType, hints));
            return this;
        }

        public Slice build() {
            return new Slice(mUri, mSpec, new ArrayList<String>(mHints),
                    new ArrayList<SliceItem>(mItems));
        }
    }
}
