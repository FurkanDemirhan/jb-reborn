/*
 * jbr [compat API 26], hand-written overlay of the generated stub (overlay wins over
 * scripts/api-stubgen-classes.py output). Licensed under the Apache License, Version 2.0.
 */

package android.view.textclassifier;

import android.os.Parcel;
import android.os.Parcelable;

import com.android.internal.util.Preconditions;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * jbr [compat API 26]: API surface only. This ROM has no text classifier service: NO_OP suggests
 * the requested range and classifies to an empty result, and isDestroyed() is false.
 * @hide
 */
public interface TextClassifier {
     String EXTRA_FROM_TEXT_CLASSIFIER = "android.view.textclassifier.extra.FROM_TEXT_CLASSIFIER";
     String HINT_TEXT_IS_EDITABLE = "android.text_is_editable";
     String HINT_TEXT_IS_NOT_EDITABLE = "android.text_is_not_editable";
     android.view.textclassifier.TextClassifier NO_OP = new NoOpTextClassifier();
     String TYPE_ADDRESS = "address";
     String TYPE_DATE = "date";
     String TYPE_DATE_TIME = "datetime";
     String TYPE_EMAIL = "email";
     String TYPE_FLIGHT_NUMBER = "flight";
     String TYPE_OTHER = "other";
     String TYPE_PHONE = "phone";
     String TYPE_UNKNOWN = "";
     String TYPE_URL = "url";
     String WIDGET_TYPE_CUSTOM_EDITTEXT = "customedit";
     String WIDGET_TYPE_CUSTOM_TEXTVIEW = "customview";
     String WIDGET_TYPE_CUSTOM_UNSELECTABLE_TEXTVIEW = "nosel-customview";
     String WIDGET_TYPE_EDITTEXT = "edittext";
     String WIDGET_TYPE_EDIT_WEBVIEW = "edit-webview";
     String WIDGET_TYPE_NOTIFICATION = "notification";
     String WIDGET_TYPE_TEXTVIEW = "textview";
     String WIDGET_TYPE_UNKNOWN = "unknown";
     String WIDGET_TYPE_UNSELECTABLE_TEXTVIEW = "nosel-textview";
     String WIDGET_TYPE_WEBVIEW = "webview";

    /**
     * jbr [compat API 26]: NO_OP returns a selection spanning the requested range.
     * @hide
     */
    android.view.textclassifier.TextSelection suggestSelection(java.lang.CharSequence text, int startIndex, int endIndex, android.os.LocaleList defaultLocales);

    /**
     * jbr [compat API 26]: NO_OP returns an empty classification.
     * @hide
     */
    android.view.textclassifier.TextClassification classifyText(java.lang.CharSequence text, int startIndex, int endIndex, android.os.LocaleList defaultLocales);

    /**
     * jbr [compat API 26]: no classifier is ever created here, so nothing is destroyed.
     */
    boolean isDestroyed();

    /**
     * Android 10 public method (default Integer.MAX_VALUE). Declared abstract because this ROM is
     * Java 6 source (no default methods); the only implementation, NoOpTextClassifier, returns the default.
     */
    int getMaxGenerateLinksTextLength();

    /** jbr: Android 10 default methods; abstract here (Java 7), implemented by {@link #NO_OP}. */
    TextLinks generateLinks(TextLinks.Request request);
    TextLanguage detectLanguage(TextLanguage.Request request);
    ConversationActions suggestConversationActions(ConversationActions.Request request);
    void onSelectionEvent(SelectionEvent event);
    void onTextClassifierEvent(TextClassifierEvent event);
    void destroy();

    /**
     * Argument checks shared by the request builders (Android 10 TextClassifier.Utils).
     * @hide
     */
    final class Utils {
        static void checkArgument(CharSequence text, int startIndex, int endIndex) {
            Preconditions.checkArgument(text != null);
            Preconditions.checkArgument(startIndex >= 0);
            Preconditions.checkArgument(endIndex <= text.length());
            Preconditions.checkArgument(endIndex > startIndex);
        }
    }

    /**
     * Configures which entity types a request should classify (Android 10 EntityConfig).
     * @hide
     */
    public static final class EntityConfig implements Parcelable {
        private final List<String> mIncludedTypes;
        private final List<String> mExcludedTypes;
        private final List<String> mHints;
        private final boolean mIncludeTypesFromTextClassifier;

        private EntityConfig(
                List<String> includedEntityTypes,
                List<String> excludedEntityTypes,
                List<String> hints,
                boolean includeTypesFromTextClassifier) {
            mIncludedTypes = Preconditions.checkNotNull(includedEntityTypes);
            mExcludedTypes = Preconditions.checkNotNull(excludedEntityTypes);
            mHints = Preconditions.checkNotNull(hints);
            mIncludeTypesFromTextClassifier = includeTypesFromTextClassifier;
        }

        private EntityConfig(Parcel in) {
            mIncludedTypes = new ArrayList<String>();
            in.readStringList(mIncludedTypes);
            mExcludedTypes = new ArrayList<String>();
            in.readStringList(mExcludedTypes);
            List<String> tmpHints = new ArrayList<String>();
            in.readStringList(tmpHints);
            mHints = Collections.unmodifiableList(tmpHints);
            mIncludeTypesFromTextClassifier = in.readByte() != 0;
        }

        @Override
        public void writeToParcel(Parcel parcel, int flags) {
            parcel.writeStringList(mIncludedTypes);
            parcel.writeStringList(mExcludedTypes);
            parcel.writeStringList(mHints);
            parcel.writeByte((byte) (mIncludeTypesFromTextClassifier ? 1 : 0));
        }

        /**
         * @hide
         */
        @Deprecated
        public static EntityConfig createWithHints(Collection<String> hints) {
            return new EntityConfig.Builder()
                    .includeTypesFromTextClassifier(true)
                    .setHints(hints)
                    .build();
        }

        /**
         * @hide
         */
        @Deprecated
        public static EntityConfig create(
                Collection<String> hints,
                Collection<String> includedEntityTypes,
                Collection<String> excludedEntityTypes) {
            return new EntityConfig.Builder()
                    .setIncludedTypes(includedEntityTypes)
                    .setExcludedTypes(excludedEntityTypes)
                    .setHints(hints)
                    .includeTypesFromTextClassifier(true)
                    .build();
        }

        /**
         * @hide
         */
        @Deprecated
        public static EntityConfig createWithExplicitEntityList(Collection<String> entityTypes) {
            return new EntityConfig.Builder()
                    .setIncludedTypes(entityTypes)
                    .includeTypesFromTextClassifier(false)
                    .build();
        }

        /**
         * Returns the entity types to use: the given types (if included from the classifier),
         * plus the included types, minus the excluded types.
         * @hide
         */
        public Collection<String> resolveEntityListModifications(Collection<String> entityTypes) {
            final Set<String> finalSet = new HashSet<String>();
            if (mIncludeTypesFromTextClassifier) {
                finalSet.addAll(entityTypes);
            }
            finalSet.addAll(mIncludedTypes);
            finalSet.removeAll(mExcludedTypes);
            return finalSet;
        }

        /**
         * @hide
         */
        public Collection<String> getHints() {
            return mHints;
        }

        /**
         * @hide
         */
        public boolean shouldIncludeTypesFromTextClassifier() {
            return mIncludeTypesFromTextClassifier;
        }

        @Override
        public int describeContents() {
            return 0;
        }

        public static final Parcelable.Creator<EntityConfig> CREATOR =
                new Parcelable.Creator<EntityConfig>() {
                    @Override
                    public EntityConfig createFromParcel(Parcel in) {
                        return new EntityConfig(in);
                    }

                    @Override
                    public EntityConfig[] newArray(int size) {
                        return new EntityConfig[size];
                    }
                };

        /**
         * Builder class to construct the {@link EntityConfig} object.
         * @hide
         */
        public static final class Builder {
            private Collection<String> mIncludedTypes;
            private Collection<String> mExcludedTypes;
            private Collection<String> mHints;
            private boolean mIncludeTypesFromTextClassifier = true;

            public Builder() { }

            /**
             * @hide
             */
            public Builder setIncludedTypes(Collection<String> includedTypes) {
                mIncludedTypes = includedTypes;
                return this;
            }

            /**
             * @hide
             */
            public Builder setExcludedTypes(Collection<String> excludedTypes) {
                mExcludedTypes = excludedTypes;
                return this;
            }

            /**
             * @hide
             */
            public Builder includeTypesFromTextClassifier(boolean includeTypesFromTextClassifier) {
                mIncludeTypesFromTextClassifier = includeTypesFromTextClassifier;
                return this;
            }

            /**
             * @hide
             */
            public Builder setHints(Collection<String> hints) {
                mHints = hints;
                return this;
            }

            /**
             * Combines all of the options that have been set and returns a new EntityConfig.
             * @hide
             */
            public EntityConfig build() {
                return new EntityConfig(
                        mIncludedTypes == null
                                ? Collections.<String>emptyList()
                                : new ArrayList<String>(mIncludedTypes),
                        mExcludedTypes == null
                                ? Collections.<String>emptyList()
                                : new ArrayList<String>(mExcludedTypes),
                        mHints == null
                                ? Collections.<String>emptyList()
                                : Collections.unmodifiableList(new ArrayList<String>(mHints)),
                        mIncludeTypesFromTextClassifier);
            }
        }
    }
}
