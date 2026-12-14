/*
 * jbr [compat API 28]: hand-written overlay (overlay wins over scripts/api-stubgen-classes.py output).
 * Licensed under the Apache License, Version 2.0.
 */

package android.app.slice;

import android.graphics.drawable.Icon;
import android.net.Uri;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * jbr [compat API 28]: API shape only. This ROM has no slice host and no slice provider, so the
 * Builder keeps the uri, spec and hints but drops sub-items, text, icons and integers. getItems()
 * is always empty.
 * @hide
 */
public final class Slice {
    private final Uri mUri;
    private final SliceSpec mSpec;
    private final List<String> mHints;

    private Slice(Uri uri, SliceSpec spec, List<String> hints) {
        mUri = uri;
        mSpec = spec;
        mHints = Collections.unmodifiableList(hints);
    }

    public SliceSpec getSpec() {
        return mSpec;
    }

    public Uri getUri() {
        return mUri;
    }

    /** Always empty on this ROM (see class comment). */
    public List<SliceItem> getItems() {
        return Collections.emptyList();
    }

    public List<String> getHints() {
        return mHints;
    }

    public boolean hasHint(String hint) {
        return mHints.contains(hint);
    }

    /** Always false on this ROM (no slice host asks for callers). */
    public boolean isCallerNeeded() {
        return false;
    }

    /**
     * Builds a {@link Slice}.
     * @hide jbr [compat API 28]: stub, see the class comment.
     */
    public static class Builder {
        private final Uri mUri;
        private SliceSpec mSpec;
        private final List<String> mHints = new ArrayList<String>();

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
            return this;
        }

        public Builder addText(CharSequence text, String subType, List<String> hints) {
            return this;
        }

        public Builder addIcon(Icon icon, String subType, List<String> hints) {
            return this;
        }

        public Builder addInt(int value, String subType, List<String> hints) {
            return this;
        }

        public Slice build() {
            return new Slice(mUri, mSpec, new ArrayList<String>(mHints));
        }
    }
}
