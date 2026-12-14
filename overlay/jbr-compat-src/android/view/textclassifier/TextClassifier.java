/*
 * jbr [compat API 26], hand-written overlay of the generated stub (overlay wins over
 * scripts/api-stubgen-classes.py output). Licensed under the Apache License, Version 2.0.
 */

package android.view.textclassifier;

/**
 * jbr [compat API 26]: API surface only. This ROM has no text classifier service, so
 * suggestSelection() and classifyText() return null and isDestroyed() is false.
 * @hide
 */
public interface TextClassifier {
     String EXTRA_FROM_TEXT_CLASSIFIER = "android.view.textclassifier.extra.FROM_TEXT_CLASSIFIER";
     String HINT_TEXT_IS_EDITABLE = "android.text_is_editable";
     String HINT_TEXT_IS_NOT_EDITABLE = "android.text_is_not_editable";
     android.view.textclassifier.TextClassifier NO_OP = null;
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
     * jbr [compat API 26]: no text classifier on this ROM, always null.
     */
    android.view.textclassifier.TextSelection suggestSelection(java.lang.CharSequence p0, int p1, int p2, android.os.LocaleList p3);

    /**
     * jbr [compat API 26]: no text classifier on this ROM, always null.
     */
    android.view.textclassifier.TextClassification classifyText(java.lang.CharSequence p0, int p1, int p2, android.os.LocaleList p3);

    /**
     * jbr [compat API 26]: no classifier is ever created here, so nothing is destroyed.
     */
    boolean isDestroyed();

    /**
     * jbr [compat stub]: API 26-29 type, default behaviour only.
     * @hide
     */
    public static final class EntityConfig implements android.os.Parcelable {
        public static final android.os.Parcelable.Creator<android.view.textclassifier.TextClassifier.EntityConfig> CREATOR = null;
        public static android.view.textclassifier.TextClassifier.EntityConfig create(java.util.Collection<java.lang.String> p0, java.util.Collection<java.lang.String> p1, java.util.Collection<java.lang.String> p2) { return null; }
        public static android.view.textclassifier.TextClassifier.EntityConfig createWithExplicitEntityList(java.util.Collection<java.lang.String> p0) { return null; }
        public static android.view.textclassifier.TextClassifier.EntityConfig createWithHints(java.util.Collection<java.lang.String> p0) { return null; }
        public int describeContents() { return 0; }
        public java.util.Collection<java.lang.String> getHints() { return java.util.Collections.emptyList(); }
        public java.util.Collection<java.lang.String> resolveEntityListModifications(java.util.Collection<java.lang.String> p0) { return java.util.Collections.emptyList(); }
        public boolean shouldIncludeTypesFromTextClassifier() { return false; }
        public void writeToParcel(android.os.Parcel p0, int p1) {  }
        /**
         * jbr [compat stub]. @hide
         */
        public static final class Builder {
            public Builder() { }
            public android.view.textclassifier.TextClassifier.EntityConfig build() { return null; }
            public android.view.textclassifier.TextClassifier.EntityConfig.Builder includeTypesFromTextClassifier(boolean p0) { return this; }
            public android.view.textclassifier.TextClassifier.EntityConfig.Builder setExcludedTypes(java.util.Collection<java.lang.String> p0) { return this; }
            public android.view.textclassifier.TextClassifier.EntityConfig.Builder setHints(java.util.Collection<java.lang.String> p0) { return this; }
            public android.view.textclassifier.TextClassifier.EntityConfig.Builder setIncludedTypes(java.util.Collection<java.lang.String> p0) { return this; }
        }
    }
}
