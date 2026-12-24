/* Hand-edited copy of the generated stub (overlay/jbr-compat-src wins). Licensed under the Apache License, Version 2.0. */

package android.content;

/**
 * jbr [compat stub]: Android API class added after 4.2.2, default behaviour only (see scripts/api-stubgen-classes.py).
 * @hide
 */
public class RestrictionsManager {
    public static final String ACTION_PERMISSION_RESPONSE_RECEIVED = "android.content.action.PERMISSION_RESPONSE_RECEIVED";
    public static final String ACTION_REQUEST_LOCAL_APPROVAL = "android.content.action.REQUEST_LOCAL_APPROVAL";
    public static final String ACTION_REQUEST_PERMISSION = "android.content.action.REQUEST_PERMISSION";
    public static final String EXTRA_PACKAGE_NAME = "android.content.extra.PACKAGE_NAME";
    public static final String EXTRA_REQUEST_BUNDLE = "android.content.extra.REQUEST_BUNDLE";
    public static final String EXTRA_REQUEST_ID = "android.content.extra.REQUEST_ID";
    public static final String EXTRA_REQUEST_TYPE = "android.content.extra.REQUEST_TYPE";
    public static final String EXTRA_RESPONSE_BUNDLE = "android.content.extra.RESPONSE_BUNDLE";
    public static final String META_DATA_APP_RESTRICTIONS = "android.content.APP_RESTRICTIONS";
    public static final String REQUEST_KEY_APPROVE_LABEL = "android.request.approve_label";
    public static final String REQUEST_KEY_DATA = "android.request.data";
    public static final String REQUEST_KEY_DENY_LABEL = "android.request.deny_label";
    public static final String REQUEST_KEY_ICON = "android.request.icon";
    public static final String REQUEST_KEY_ID = "android.request.id";
    public static final String REQUEST_KEY_MESSAGE = "android.request.mesg";
    public static final String REQUEST_KEY_NEW_REQUEST = "android.request.new_request";
    public static final String REQUEST_KEY_TITLE = "android.request.title";
    public static final String REQUEST_TYPE_APPROVAL = "android.request.type.approval";
    public static final String RESPONSE_KEY_ERROR_CODE = "android.response.errorcode";
    public static final String RESPONSE_KEY_MESSAGE = "android.response.msg";
    public static final String RESPONSE_KEY_RESPONSE_TIMESTAMP = "android.response.timestamp";
    public static final String RESPONSE_KEY_RESULT = "android.response.result";
    public static final int RESULT_APPROVED = 1;
    public static final int RESULT_DENIED = 2;
    public static final int RESULT_ERROR = 5;
    public static final int RESULT_ERROR_BAD_REQUEST = 1;
    public static final int RESULT_ERROR_INTERNAL = 3;
    public static final int RESULT_ERROR_NETWORK = 2;
    public static final int RESULT_NO_RESPONSE = 3;
    public static final int RESULT_UNKNOWN_REQUEST = 4;
    public static android.os.Bundle convertRestrictionsToBundle(java.util.List<android.content.RestrictionEntry> p0) {
        final android.os.Bundle bundle = new android.os.Bundle();
        if (p0 == null) return bundle;
        for (RestrictionEntry entry : p0) {
            final String key = entry.getKey();
            switch (entry.getType()) {
                case RestrictionEntry.TYPE_BOOLEAN:
                    bundle.putBoolean(key, entry.getSelectedState());
                    break;
                case RestrictionEntry.TYPE_CHOICE:
                case RestrictionEntry.TYPE_CHOICE_LEVEL:
                case RestrictionEntry.TYPE_MULTI_SELECT:
                    bundle.putStringArray(key, entry.getAllSelectedStrings());
                    break;
                case RestrictionEntry.TYPE_INTEGER:
                    bundle.putInt(key, entry.getIntValue());
                    break;
                case RestrictionEntry.TYPE_STRING:
                case RestrictionEntry.TYPE_NULL:
                    bundle.putString(key, entry.getSelectedString());
                    break;
                case RestrictionEntry.TYPE_BUNDLE:
                    bundle.putBundle(key, convertRestrictionsToBundle(entry.getRestrictions() == null
                            ? null : java.util.Arrays.asList(entry.getRestrictions())));
                    break;
                case RestrictionEntry.TYPE_BUNDLE_ARRAY:
                    final RestrictionEntry[] items = entry.getRestrictions();
                    final android.os.Bundle[] array =
                            new android.os.Bundle[items == null ? 0 : items.length];
                    for (int i = 0; i < array.length; i++) {
                        array[i] = items[i].getRestrictions() == null ? new android.os.Bundle()
                                : convertRestrictionsToBundle(
                                        java.util.Arrays.asList(items[i].getRestrictions()));
                    }
                    bundle.putParcelableArray(key, array);
                    break;
                default:   // Android 10 throws for an unknown type; skip it
                    break;
            }
        }
        return bundle;
    }
    public android.content.Intent createLocalApprovalIntent() { return null; }
    public android.os.Bundle getApplicationRestrictions() { return new android.os.Bundle(); }   // jbr: no restrictions provider on this platform
    public java.util.List<android.content.RestrictionEntry> getManifestRestrictions(String p0) { return java.util.Collections.emptyList(); }
    public boolean hasRestrictionsProvider() { return false; }
    public void notifyPermissionResponse(String p0, android.os.PersistableBundle p1) {  }
    public void requestPermission(String p0, String p1, android.os.PersistableBundle p2) {  }
}
