# apiscan gap-g11
summary: 198 items (member names in gap-g11.json); ADD-REAL 184 (H 0 / M 53 / L 131); ADD-STUB 6; SKIP 8

## Notes

- Compile-time constants are inlined by javac (static final primitive/String with a constant initializer). An app built against A10 never reads these fields at runtime, so a missing constant cannot raise NoSuchFieldError. Adding the constants changes no app behaviour; it helps our own code and reflection. Priority is therefore driven by the methods and the one non-constant field below, not by the constants.
- Real runtime breakage in this batch: DocumentsContract.isChildDocument / getDocumentMetadata / createWebLinkIntent and AggregationSuggestions.Builder.addNameParameter (NoSuchMethodError when called), and CommonDataKinds.Callable.ENTERPRISE_CONTENT_FILTER_URI (the only non-constant field, NoSuchFieldError when read; fixed by the real A10 expression in its block). DocumentsProvider methods only matter when a provider calls super.
- Column-name constants (CallLog.Calls, ContactsColumns, ContactOptionsColumns, MediaColumns, PhoneLookupColumns) do not add the columns. Our call-log, contacts and media DBs lack most of them, so a query that projects one still fails in the provider. Adding the string is still harmless.
- H is empty on purpose: nothing here is in the popular-app set. The likeliest touches are M: dialer call-type and presentation ints, contacts index extras, media-player genre/playlist/artist_id, and MediaStore volume names.
- Overlaps checked: no class implements both AlbumColumns and AudioColumns, so ARTIST_ID is not ambiguous. MediaColumns is extended (not implemented) by ImageColumns, VideoColumns and AudioColumns, which redeclare the same names with the same values, so adding there is shadow-safe. PhoneLookup does not inherit RawContactsColumns, so CONTACT_ID in PhoneLookupColumns is not ambiguous. Five CommonDataKinds classes (GroupMembership, Identity, Note, Photo, StructuredName) do not implement CommonColumns and need their own EXTRA_ADDRESS_BOOK_INDEX lines; the other 11 could inherit from one CommonColumns insert instead.
- Values cross-checked: CallLog.Calls PRESENTATION_* (1/2/3/4) equal PhoneConstants.PRESENTATION_* in telephony/java (1/2/3/4).
- Observation, not in this batch: ContactsContract.java:1243-1252 (ContactCounts) already declares EXTRA_ADDRESS_BOOK_INDEX_TITLES/COUNTS with values "address_book_index_titles"/"address_book_index_counts", which differ from A10 ("android.provider.extra.ADDRESS_BOOK_INDEX_*"). Nothing was changed.
- Stub convention: ContactsContract.java is a jbr compat stub, and many Uri constants are `= null` (e.g. Contactables.CONTENT_URI, line 7144). Do not paste an A10 Uri expression where its base URI is null; Callable's URI chain is real here, so its A10 expression pastes as-is.

## ADD-REAL / ADD-STUB

### android.provider.AlarmClock -> frameworks/base/core/java/android/provider/AlarmClock.java   [M]
- constants (file: frameworks/base/core/java/android/provider/AlarmClock.java):
```java
public static final String ACTION_SET_TIMER = "android.intent.action.SET_TIMER"; // M
public static final String ACTION_SHOW_ALARMS = "android.intent.action.SHOW_ALARMS"; // M
public static final String ACTION_SHOW_TIMERS = "android.intent.action.SHOW_TIMERS"; // M
public static final String EXTRA_DAYS = "android.intent.extra.alarm.DAYS"; // M
public static final String EXTRA_IS_PM = "android.intent.extra.alarm.IS_PM"; // M
public static final String EXTRA_RINGTONE = "android.intent.extra.alarm.RINGTONE"; // M
public static final String EXTRA_VIBRATE = "android.intent.extra.alarm.VIBRATE"; // M
public static final String EXTRA_LENGTH = "android.intent.extra.alarm.LENGTH"; // M
public static final String ACTION_DISMISS_ALARM = "android.intent.action.DISMISS_ALARM"; // L
public static final String ACTION_DISMISS_TIMER = "android.intent.action.DISMISS_TIMER"; // L
public static final String ACTION_SNOOZE_ALARM = "android.intent.action.SNOOZE_ALARM"; // L
public static final String ALARM_SEARCH_MODE_ALL = "android.all"; // L
public static final String ALARM_SEARCH_MODE_LABEL = "android.label"; // L
public static final String ALARM_SEARCH_MODE_NEXT = "android.next"; // L
public static final String ALARM_SEARCH_MODE_TIME = "android.time"; // L
public static final String EXTRA_ALARM_SEARCH_MODE = "android.intent.extra.alarm.SEARCH_MODE"; // L
public static final String EXTRA_ALARM_SNOOZE_DURATION = "android.intent.extra.alarm.SNOOZE_DURATION"; // L
public static final String VALUE_RINGTONE_SILENT = "silent"; // L
```

### android.provider.CalendarContract -> frameworks/base/core/java/android/provider/CalendarContract.java   [L]
- constants (file: frameworks/base/core/java/android/provider/CalendarContract.java):
```java
public static final String EXTRA_EVENT_ID = "id"; // L
```

### android.provider.CalendarContract.SyncColumns -> frameworks/base/core/java/android/provider/CalendarContract.java   [L]
- constants (file: frameworks/base/core/java/android/provider/CalendarContract.java):
```java
public static final String MUTATORS = "mutators"; // L
```

### android.provider.CallLog.Calls -> frameworks/base/core/java/android/provider/CallLog.java   [M]
- constants (file: frameworks/base/core/java/android/provider/CallLog.java):
```java
public static final int BLOCKED_TYPE = 6; // M
public static final int REJECTED_TYPE = 5; // M
public static final String NUMBER_PRESENTATION = "presentation"; // M
public static final int PRESENTATION_ALLOWED = 1; // M
public static final int PRESENTATION_PAYPHONE = 4; // M
public static final int PRESENTATION_RESTRICTED = 2; // M
public static final int PRESENTATION_UNKNOWN = 3; // M
public static final int ANSWERED_EXTERNALLY_TYPE = 7; // L
public static final String BLOCK_REASON = "block_reason"; // L
public static final int BLOCK_REASON_BLOCKED_NUMBER = 3; // L
public static final int BLOCK_REASON_CALL_SCREENING_SERVICE = 1; // L
public static final int BLOCK_REASON_DIRECT_TO_VOICEMAIL = 2; // L
public static final int BLOCK_REASON_NOT_BLOCKED = 0; // L
public static final int BLOCK_REASON_NOT_IN_CONTACTS = 7; // L
public static final int BLOCK_REASON_PAY_PHONE = 6; // L
public static final int BLOCK_REASON_RESTRICTED_NUMBER = 5; // L
public static final int BLOCK_REASON_UNKNOWN_NUMBER = 4; // L
public static final String CACHED_PHOTO_URI = "photo_uri"; // L
public static final String CALL_SCREENING_APP_NAME = "call_screening_app_name"; // L
public static final String CALL_SCREENING_COMPONENT_NAME = "call_screening_component_name"; // L
public static final String DATA_USAGE = "data_usage"; // L
public static final String EXTRA_CALL_TYPE_FILTER = "android.provider.extra.CALL_TYPE_FILTER"; // L
public static final String FEATURES = "features"; // L
public static final int FEATURES_HD_CALL = 4; // L
public static final int FEATURES_PULLED_EXTERNALLY = 2; // L
public static final int FEATURES_RTT = 32; // L
public static final int FEATURES_VIDEO = 1; // L
public static final int FEATURES_WIFI = 8; // L
public static final String LAST_MODIFIED = "last_modified"; // L
public static final String PHONE_ACCOUNT_COMPONENT_NAME = "subscription_component_name"; // L
public static final String PHONE_ACCOUNT_ID = "subscription_id"; // L
public static final String POST_DIAL_DIGITS = "post_dial_digits"; // L
public static final String TRANSCRIPTION = "transcription"; // L
public static final String VIA_NUMBER = "via_number"; // L
```

### android.provider.ContactsContract.CommonDataKinds.Callable -> frameworks/base/core/java/android/provider/ContactsContract.java   [M]
- constants (file: frameworks/base/core/java/android/provider/ContactsContract.java):
```java
public static final Uri ENTERPRISE_CONTENT_FILTER_URI = Uri.withAppendedPath(CONTENT_URI, "filter_enterprise"); // L
public static final String EXTRA_ADDRESS_BOOK_INDEX = "android.provider.extra.ADDRESS_BOOK_INDEX"; // M
public static final String EXTRA_ADDRESS_BOOK_INDEX_COUNTS = "android.provider.extra.ADDRESS_BOOK_INDEX_COUNTS"; // M
public static final String EXTRA_ADDRESS_BOOK_INDEX_TITLES = "android.provider.extra.ADDRESS_BOOK_INDEX_TITLES"; // M
```
- note: ENTERPRISE_CONTENT_FILTER_URI is the only non-constant field in the batch (the one that can raise NoSuchFieldError). The A10 expression is the same as A10 source ContactsContract.java:7623-7624. Place it after CONTENT_URI (line 7102) so static init order holds; it works here because the URI chain AUTHORITY_URI -> Data.CONTENT_URI -> Callable.CONTENT_URI is real. The EXTRA_ADDRESS_BOOK_INDEX lines apply to every CommonDataKinds class listed above.

### android.provider.ContactsContract.CommonDataKinds.Email -> frameworks/base/core/java/android/provider/ContactsContract.java   [M]
- constants (file: frameworks/base/core/java/android/provider/ContactsContract.java):
```java
public static final String EXTRA_ADDRESS_BOOK_INDEX = "android.provider.extra.ADDRESS_BOOK_INDEX"; // M
public static final String EXTRA_ADDRESS_BOOK_INDEX_COUNTS = "android.provider.extra.ADDRESS_BOOK_INDEX_COUNTS"; // M
public static final String EXTRA_ADDRESS_BOOK_INDEX_TITLES = "android.provider.extra.ADDRESS_BOOK_INDEX_TITLES"; // M
```

### android.provider.ContactsContract.CommonDataKinds.Phone -> frameworks/base/core/java/android/provider/ContactsContract.java   [M]
- constants (file: frameworks/base/core/java/android/provider/ContactsContract.java):
```java
public static final String EXTRA_ADDRESS_BOOK_INDEX = "android.provider.extra.ADDRESS_BOOK_INDEX"; // M
public static final String EXTRA_ADDRESS_BOOK_INDEX_COUNTS = "android.provider.extra.ADDRESS_BOOK_INDEX_COUNTS"; // M
public static final String EXTRA_ADDRESS_BOOK_INDEX_TITLES = "android.provider.extra.ADDRESS_BOOK_INDEX_TITLES"; // M
```

### android.provider.ContactsContract.CommonDataKinds.Event -> frameworks/base/core/java/android/provider/ContactsContract.java   [L]
- constants (file: frameworks/base/core/java/android/provider/ContactsContract.java):
```java
public static final String EXTRA_ADDRESS_BOOK_INDEX = "android.provider.extra.ADDRESS_BOOK_INDEX"; // L
public static final String EXTRA_ADDRESS_BOOK_INDEX_COUNTS = "android.provider.extra.ADDRESS_BOOK_INDEX_COUNTS"; // L
public static final String EXTRA_ADDRESS_BOOK_INDEX_TITLES = "android.provider.extra.ADDRESS_BOOK_INDEX_TITLES"; // L
```

### android.provider.ContactsContract.CommonDataKinds.GroupMembership -> frameworks/base/core/java/android/provider/ContactsContract.java   [L]
- constants (file: frameworks/base/core/java/android/provider/ContactsContract.java):
```java
public static final String EXTRA_ADDRESS_BOOK_INDEX = "android.provider.extra.ADDRESS_BOOK_INDEX"; // L
public static final String EXTRA_ADDRESS_BOOK_INDEX_COUNTS = "android.provider.extra.ADDRESS_BOOK_INDEX_COUNTS"; // L
public static final String EXTRA_ADDRESS_BOOK_INDEX_TITLES = "android.provider.extra.ADDRESS_BOOK_INDEX_TITLES"; // L
```

### android.provider.ContactsContract.CommonDataKinds.Identity -> frameworks/base/core/java/android/provider/ContactsContract.java   [L]
- constants (file: frameworks/base/core/java/android/provider/ContactsContract.java):
```java
public static final String EXTRA_ADDRESS_BOOK_INDEX = "android.provider.extra.ADDRESS_BOOK_INDEX"; // L
public static final String EXTRA_ADDRESS_BOOK_INDEX_COUNTS = "android.provider.extra.ADDRESS_BOOK_INDEX_COUNTS"; // L
public static final String EXTRA_ADDRESS_BOOK_INDEX_TITLES = "android.provider.extra.ADDRESS_BOOK_INDEX_TITLES"; // L
```

### android.provider.ContactsContract.CommonDataKinds.Im -> frameworks/base/core/java/android/provider/ContactsContract.java   [L]
- constants (file: frameworks/base/core/java/android/provider/ContactsContract.java):
```java
public static final String EXTRA_ADDRESS_BOOK_INDEX = "android.provider.extra.ADDRESS_BOOK_INDEX"; // L
public static final String EXTRA_ADDRESS_BOOK_INDEX_COUNTS = "android.provider.extra.ADDRESS_BOOK_INDEX_COUNTS"; // L
public static final String EXTRA_ADDRESS_BOOK_INDEX_TITLES = "android.provider.extra.ADDRESS_BOOK_INDEX_TITLES"; // L
```

### android.provider.ContactsContract.CommonDataKinds.Nickname -> frameworks/base/core/java/android/provider/ContactsContract.java   [L]
- constants (file: frameworks/base/core/java/android/provider/ContactsContract.java):
```java
public static final String EXTRA_ADDRESS_BOOK_INDEX = "android.provider.extra.ADDRESS_BOOK_INDEX"; // L
public static final String EXTRA_ADDRESS_BOOK_INDEX_COUNTS = "android.provider.extra.ADDRESS_BOOK_INDEX_COUNTS"; // L
public static final String EXTRA_ADDRESS_BOOK_INDEX_TITLES = "android.provider.extra.ADDRESS_BOOK_INDEX_TITLES"; // L
```

### android.provider.ContactsContract.CommonDataKinds.Note -> frameworks/base/core/java/android/provider/ContactsContract.java   [L]
- constants (file: frameworks/base/core/java/android/provider/ContactsContract.java):
```java
public static final String EXTRA_ADDRESS_BOOK_INDEX = "android.provider.extra.ADDRESS_BOOK_INDEX"; // L
public static final String EXTRA_ADDRESS_BOOK_INDEX_COUNTS = "android.provider.extra.ADDRESS_BOOK_INDEX_COUNTS"; // L
public static final String EXTRA_ADDRESS_BOOK_INDEX_TITLES = "android.provider.extra.ADDRESS_BOOK_INDEX_TITLES"; // L
```

### android.provider.ContactsContract.CommonDataKinds.Organization -> frameworks/base/core/java/android/provider/ContactsContract.java   [L]
- constants (file: frameworks/base/core/java/android/provider/ContactsContract.java):
```java
public static final String EXTRA_ADDRESS_BOOK_INDEX = "android.provider.extra.ADDRESS_BOOK_INDEX"; // L
public static final String EXTRA_ADDRESS_BOOK_INDEX_COUNTS = "android.provider.extra.ADDRESS_BOOK_INDEX_COUNTS"; // L
public static final String EXTRA_ADDRESS_BOOK_INDEX_TITLES = "android.provider.extra.ADDRESS_BOOK_INDEX_TITLES"; // L
```

### android.provider.ContactsContract.CommonDataKinds.Photo -> frameworks/base/core/java/android/provider/ContactsContract.java   [L]
- constants (file: frameworks/base/core/java/android/provider/ContactsContract.java):
```java
public static final String EXTRA_ADDRESS_BOOK_INDEX = "android.provider.extra.ADDRESS_BOOK_INDEX"; // L
public static final String EXTRA_ADDRESS_BOOK_INDEX_COUNTS = "android.provider.extra.ADDRESS_BOOK_INDEX_COUNTS"; // L
public static final String EXTRA_ADDRESS_BOOK_INDEX_TITLES = "android.provider.extra.ADDRESS_BOOK_INDEX_TITLES"; // L
```

### android.provider.ContactsContract.CommonDataKinds.Relation -> frameworks/base/core/java/android/provider/ContactsContract.java   [L]
- constants (file: frameworks/base/core/java/android/provider/ContactsContract.java):
```java
public static final String EXTRA_ADDRESS_BOOK_INDEX = "android.provider.extra.ADDRESS_BOOK_INDEX"; // L
public static final String EXTRA_ADDRESS_BOOK_INDEX_COUNTS = "android.provider.extra.ADDRESS_BOOK_INDEX_COUNTS"; // L
public static final String EXTRA_ADDRESS_BOOK_INDEX_TITLES = "android.provider.extra.ADDRESS_BOOK_INDEX_TITLES"; // L
```

### android.provider.ContactsContract.CommonDataKinds.SipAddress -> frameworks/base/core/java/android/provider/ContactsContract.java   [L]
- constants (file: frameworks/base/core/java/android/provider/ContactsContract.java):
```java
public static final String EXTRA_ADDRESS_BOOK_INDEX = "android.provider.extra.ADDRESS_BOOK_INDEX"; // L
public static final String EXTRA_ADDRESS_BOOK_INDEX_COUNTS = "android.provider.extra.ADDRESS_BOOK_INDEX_COUNTS"; // L
public static final String EXTRA_ADDRESS_BOOK_INDEX_TITLES = "android.provider.extra.ADDRESS_BOOK_INDEX_TITLES"; // L
```

### android.provider.ContactsContract.CommonDataKinds.StructuredName -> frameworks/base/core/java/android/provider/ContactsContract.java   [L]
- constants (file: frameworks/base/core/java/android/provider/ContactsContract.java):
```java
public static final String EXTRA_ADDRESS_BOOK_INDEX = "android.provider.extra.ADDRESS_BOOK_INDEX"; // L
public static final String EXTRA_ADDRESS_BOOK_INDEX_COUNTS = "android.provider.extra.ADDRESS_BOOK_INDEX_COUNTS"; // L
public static final String EXTRA_ADDRESS_BOOK_INDEX_TITLES = "android.provider.extra.ADDRESS_BOOK_INDEX_TITLES"; // L
```

### android.provider.ContactsContract.CommonDataKinds.StructuredPostal -> frameworks/base/core/java/android/provider/ContactsContract.java   [L]
- constants (file: frameworks/base/core/java/android/provider/ContactsContract.java):
```java
public static final String EXTRA_ADDRESS_BOOK_INDEX = "android.provider.extra.ADDRESS_BOOK_INDEX"; // L
public static final String EXTRA_ADDRESS_BOOK_INDEX_COUNTS = "android.provider.extra.ADDRESS_BOOK_INDEX_COUNTS"; // L
public static final String EXTRA_ADDRESS_BOOK_INDEX_TITLES = "android.provider.extra.ADDRESS_BOOK_INDEX_TITLES"; // L
```

### android.provider.ContactsContract.CommonDataKinds.Website -> frameworks/base/core/java/android/provider/ContactsContract.java   [L]
- constants (file: frameworks/base/core/java/android/provider/ContactsContract.java):
```java
public static final String EXTRA_ADDRESS_BOOK_INDEX = "android.provider.extra.ADDRESS_BOOK_INDEX"; // L
public static final String EXTRA_ADDRESS_BOOK_INDEX_COUNTS = "android.provider.extra.ADDRESS_BOOK_INDEX_COUNTS"; // L
public static final String EXTRA_ADDRESS_BOOK_INDEX_TITLES = "android.provider.extra.ADDRESS_BOOK_INDEX_TITLES"; // L
```

### android.provider.ContactsContract.Contacts.AggregationSuggestions.Builder -> frameworks/base/core/java/android/provider/ContactsContract.java   [L]
- methods: `public Builder addNameParameter(String name)` | L | Adds a name search term. Same as the existing addParameter(PARAMETER_MATCH_NAME, name); A10 keeps empty strings, addParameter drops them (minor difference). | Builder at ContactsContract.java:1854 (inside AggregationSuggestions, line 1802)
```java
public Builder addNameParameter(String name) {
    return addParameter(PARAMETER_MATCH_NAME, name);
}
```

### android.provider.ContactsContract.Contacts -> frameworks/base/core/java/android/provider/ContactsContract.java   [M]
- constants (file: frameworks/base/core/java/android/provider/ContactsContract.java):
```java
public static final String EXTRA_ADDRESS_BOOK_INDEX = "android.provider.extra.ADDRESS_BOOK_INDEX"; // M
public static final String EXTRA_ADDRESS_BOOK_INDEX_COUNTS = "android.provider.extra.ADDRESS_BOOK_INDEX_COUNTS"; // M
public static final String EXTRA_ADDRESS_BOOK_INDEX_TITLES = "android.provider.extra.ADDRESS_BOOK_INDEX_TITLES"; // M
```

### android.provider.ContactsContract.Data -> frameworks/base/core/java/android/provider/ContactsContract.java   [M]
- constants (file: frameworks/base/core/java/android/provider/ContactsContract.java):
```java
public static final String EXTRA_ADDRESS_BOOK_INDEX = "android.provider.extra.ADDRESS_BOOK_INDEX"; // M
public static final String EXTRA_ADDRESS_BOOK_INDEX_COUNTS = "android.provider.extra.ADDRESS_BOOK_INDEX_COUNTS"; // M
public static final String EXTRA_ADDRESS_BOOK_INDEX_TITLES = "android.provider.extra.ADDRESS_BOOK_INDEX_TITLES"; // M
public static final String VISIBLE_CONTACTS_ONLY = "visible_contacts_only"; // M
```

### android.provider.ContactsContract.ContactsColumns -> frameworks/base/core/java/android/provider/ContactsContract.java   [L]
- constants (file: frameworks/base/core/java/android/provider/ContactsContract.java):
```java
public static final String CONTACT_LAST_UPDATED_TIMESTAMP = "contact_last_updated_timestamp"; // L
public static final String IN_DEFAULT_DIRECTORY = "in_default_directory"; // L
```

### android.provider.ContactsContract.ContactOptionsColumns -> frameworks/base/core/java/android/provider/ContactsContract.java   [L]
- constants (file: frameworks/base/core/java/android/provider/ContactsContract.java):
```java
public static final String PINNED = "pinned"; // L
```

### android.provider.ContactsContract.Directory -> frameworks/base/core/java/android/provider/ContactsContract.java   [L]
- constants (file: frameworks/base/core/java/android/provider/ContactsContract.java):
```java
public static final String CALLER_PACKAGE_PARAM_KEY = "callerPackage"; // L
```

### android.provider.ContactsContract.DisplayNameSources -> frameworks/base/core/java/android/provider/ContactsContract.java   [L]
- constants (file: frameworks/base/core/java/android/provider/ContactsContract.java):
```java
public static final int STRUCTURED_PHONETIC_NAME = 37; // L
```

### android.provider.ContactsContract.Intents -> frameworks/base/core/java/android/provider/ContactsContract.java   [M]
- constants (file: frameworks/base/core/java/android/provider/ContactsContract.java):
```java
public static final String ACTION_VOICE_SEND_MESSAGE_TO_CONTACTS = "android.provider.action.VOICE_SEND_MESSAGE_TO_CONTACTS"; // L
public static final String CONTACTS_DATABASE_CREATED = "android.provider.Contacts.DATABASE_CREATED"; // L
public static final String METADATA_ACCOUNT_TYPE = "android.provider.account_type"; // L
public static final String METADATA_MIMETYPE = "android.provider.mimetype"; // L
public static final String EXTRA_RECIPIENT_CONTACT_CHAT_ID = "android.provider.extra.RECIPIENT_CONTACT_CHAT_ID"; // M
public static final String EXTRA_RECIPIENT_CONTACT_NAME = "android.provider.extra.RECIPIENT_CONTACT_NAME"; // M
public static final String EXTRA_RECIPIENT_CONTACT_URI = "android.provider.extra.RECIPIENT_CONTACT_URI"; // M
```

### android.provider.ContactsContract.Intents.Insert -> frameworks/base/core/java/android/provider/ContactsContract.java   [L]
- constants (file: frameworks/base/core/java/android/provider/ContactsContract.java):
```java
public static final String EXTRA_ACCOUNT = "android.provider.extra.ACCOUNT"; // L
public static final String EXTRA_DATA_SET = "android.provider.extra.DATA_SET"; // L
```

### android.provider.ContactsContract.PhoneLookupColumns -> frameworks/base/core/java/android/provider/ContactsContract.java   [L]
- constants (file: frameworks/base/core/java/android/provider/ContactsContract.java):
```java
public static final String CONTACT_ID = "contact_id"; // L
public static final String DATA_ID = "data_id"; // L
```

### android.provider.ContactsContract.ProviderStatus -> frameworks/base/core/java/android/provider/ContactsContract.java   [L]
- constants (file: frameworks/base/core/java/android/provider/ContactsContract.java):
```java
public static final String DATABASE_CREATION_TIMESTAMP = "database_creation_timestamp"; // L
public static final int STATUS_BUSY = 1; // L
public static final int STATUS_EMPTY = 2; // L
```

### android.provider.ContactsContract.QuickContact -> frameworks/base/core/java/android/provider/ContactsContract.java   [L]
- constants (file: frameworks/base/core/java/android/provider/ContactsContract.java):
```java
public static final String EXTRA_PRIORITIZED_MIMETYPE = "android.provider.extra.PRIORITIZED_MIMETYPE"; // L
```

### android.provider.ContactsContract.RawContactsColumns -> frameworks/base/core/java/android/provider/ContactsContract.java   [L]
- constants (file: frameworks/base/core/java/android/provider/ContactsContract.java):
```java
public static final String BACKUP_ID = "backup_id"; // L
public static final String METADATA_DIRTY = "metadata_dirty"; // L
```

### android.provider.DocumentsContract -> frameworks/base/core/java/android/provider/DocumentsContract.java   [M]
- constants (file: frameworks/base/core/java/android/provider/DocumentsContract.java):
```java
public static final String ACTION_DOCUMENT_SETTINGS = "android.provider.action.DOCUMENT_SETTINGS"; // L
public static final String EXTRA_EXCLUDE_SELF = "android.provider.extra.EXCLUDE_SELF"; // L
public static final String EXTRA_PROMPT = "android.provider.extra.PROMPT"; // L
public static final String METADATA_EXIF = "android:documentExif"; // L
public static final String METADATA_TREE_COUNT = "android:metadataTreeCount"; // L
public static final String METADATA_TREE_SIZE = "android:metadataTreeSize"; // L
public static final String METADATA_TYPES = "android:documentMetadataTypes"; // L
public static final String QUERY_ARG_DISPLAY_NAME = "android:query-arg-display-name"; // L
public static final String QUERY_ARG_EXCLUDE_MEDIA = "android:query-arg-exclude-media"; // L
public static final String QUERY_ARG_FILE_SIZE_OVER = "android:query-arg-file-size-over"; // L
public static final String QUERY_ARG_LAST_MODIFIED_AFTER = "android:query-arg-last-modified-after"; // L
public static final String QUERY_ARG_MIME_TYPES = "android:query-arg-mime-types"; // L
public static final String EXTRA_INITIAL_URI = "android.provider.extra.INITIAL_URI"; // M
```
- methods: `@Nullable public static android.content.IntentSender createWebLinkIntent(@NonNull android.content.ContentResolver, @NonNull android.net.Uri, @Nullable android.os.Bundle) throws java.io.FileNotFoundException` | L | No web-link support in our DocumentsProvider; null is A10's @Nullable 'not available' answer. Needs `import android.content.IntentSender;` in DocumentsContract.java. | DocumentsContract.java, near the other static helpers (after buildDocumentUriUsingTree, ~line 630)
```java
public static IntentSender createWebLinkIntent(ContentResolver content, Uri documentUri, Bundle options)
        throws FileNotFoundException {
    return null; // shortcut: no provider dispatch for android:createWebLinkIntent, upgrade with DocumentsProvider.call()
}
```
- methods: `@Nullable public static android.os.Bundle getDocumentMetadata(@NonNull android.content.ContentResolver, @NonNull android.net.Uri) throws java.io.FileNotFoundException` | L | Returning null avoids the UnsupportedOperationException that our DocumentsProvider.call() throws for unknown android: methods. | DocumentsContract.java, same place as above
```java
public static Bundle getDocumentMetadata(ContentResolver content, Uri documentUri) throws FileNotFoundException {
    return null; // shortcut: no provider dispatch for android:getDocumentMetadata
}
```
- methods: `public static boolean isChildDocument(@NonNull android.content.ContentResolver, @NonNull android.net.Uri, @NonNull android.net.Uri) throws java.io.FileNotFoundException` | L | Real path, needs TWO edits: client (below) plus a server branch in DocumentsProvider.call() that answers METHOD_IS_CHILD_DOCUMENT with the existing isChildDocument(parentId, childId) hook (DocumentsProvider.java:189, returns false by default). Client alone would surface UnsupportedOperationException from the provider. | client: DocumentsContract.java static helpers (~line 630); server: DocumentsProvider.java call() at line 624, before the EXTRA_URI extraction
```java
// DocumentsContract.java (needs constant below)
public static final String METHOD_IS_CHILD_DOCUMENT = "android:isChildDocument"; // A10 DocumentsContract.java:828

public static boolean isChildDocument(ContentResolver content, Uri parentDocumentUri, Uri childDocumentUri)
        throws FileNotFoundException {
    final Bundle in = new Bundle();
    in.putParcelable(EXTRA_URI, parentDocumentUri);
    in.putParcelable(EXTRA_TARGET_URI, childDocumentUri);
    final Bundle out = content.call(parentDocumentUri, METHOD_IS_CHILD_DOCUMENT, null, in);
    return out != null && out.getBoolean(EXTRA_RESULT, false); // A10 throws RemoteException on null; we answer false
}
// DocumentsProvider.call(), before the EXTRA_URI extraction (check parent authority == mAuthority first, like the other branches):
// if (DocumentsContract.METHOD_IS_CHILD_DOCUMENT.equals(method)) {
//     Uri parent = extras.getParcelable(DocumentsContract.EXTRA_URI), child = extras.getParcelable(DocumentsContract.EXTRA_TARGET_URI);
//     Bundle r = new Bundle();
//     r.putBoolean(DocumentsContract.EXTRA_RESULT, isChildDocument(DocumentsContract.getDocumentId(parent), DocumentsContract.getDocumentId(child)));
//     return r;
// }
```

### android.provider.DocumentsContract.Document -> frameworks/base/core/java/android/provider/DocumentsContract.java   [M]
- constants (file: frameworks/base/core/java/android/provider/DocumentsContract.java):
```java
public static final int FLAG_PARTIAL = 8192; // M
public static final int FLAG_SUPPORTS_COPY = 128; // M
public static final int FLAG_SUPPORTS_METADATA = 16384; // M
public static final int FLAG_SUPPORTS_MOVE = 256; // M
public static final int FLAG_SUPPORTS_REMOVE = 1024; // M
public static final int FLAG_SUPPORTS_SETTINGS = 2048; // M
public static final int FLAG_VIRTUAL_DOCUMENT = 512; // M
public static final int FLAG_WEB_LINKABLE = 4096; // M
```

### android.provider.DocumentsContract.Root -> frameworks/base/core/java/android/provider/DocumentsContract.java   [L]
- constants (file: frameworks/base/core/java/android/provider/DocumentsContract.java):
```java
public static final String COLUMN_CAPACITY_BYTES = "capacity_bytes"; // L
public static final String COLUMN_QUERY_ARGS = "query_args"; // L
public static final int FLAG_SUPPORTS_EJECT = 32; // L
```

### android.provider.DocumentsProvider -> frameworks/base/core/java/android/provider/DocumentsProvider.java   [M]
- methods: `public android.content.IntentSender createWebLinkIntent(String, @Nullable android.os.Bundle) throws java.io.FileNotFoundException` | L | A10 default body, verbatim. Not dispatched by our call() either, so no change in behaviour. Needs `import android.content.IntentSender;`. | DocumentsProvider.java, next to createDocument/renameDocument (~line 223)
```java
public IntentSender createWebLinkIntent(String documentId, Bundle options) throws FileNotFoundException {
    throw new UnsupportedOperationException("createWebLink is not supported.");
}
```
- methods: `@Nullable public android.os.Bundle getDocumentMetadata(@NonNull String) throws java.io.FileNotFoundException` | L | A10 default body, verbatim. | DocumentsProvider.java, after getDocumentType (~line 407)
```java
public Bundle getDocumentMetadata(String documentId) throws FileNotFoundException {
    throw new UnsupportedOperationException("Metadata not supported");
}
```
- methods: `public String[] getDocumentStreamTypes(String, String)` | L | A10 default queries queryDocument() and returns the MIME type; the stub returns null, which is A10's own 'no streamable types' answer. Our framework does not route ContentProvider.getStreamTypes here, so nothing changes today. shortcut: returns no stream types, upgrade by copying A10 body (needs FLAG_VIRTUAL_DOCUMENT and MimeTypeFilter). | DocumentsProvider.java, after getDocumentType
```java
public String[] getDocumentStreamTypes(String documentId, String mimeTypeFilter) {
    return null; // shortcut: no typed streams; upgrade to A10 body
}
```
- methods: `public android.content.res.AssetFileDescriptor openTypedDocument(String, String, android.os.Bundle, android.os.CancellationSignal) throws java.io.FileNotFoundException` | M | A10 default body, verbatim. openTypedAssetFile() (line 848, final) does not call it, so providers that override it are not reached yet. shortcut: not wired to openTypedAssetFile. | DocumentsProvider.java, after openDocumentThumbnail (~line 463)
```java
public AssetFileDescriptor openTypedDocument(String documentId, String mimeTypeFilter, Bundle opts,
        CancellationSignal signal) throws FileNotFoundException {
    throw new FileNotFoundException("The requested MIME type is not supported.");
}
```

### android.provider.MediaStore -> frameworks/base/core/java/android/provider/MediaStore.java   [M]
- constants (file: frameworks/base/core/java/android/provider/MediaStore.java):
```java
public static final String ACTION_REVIEW = "android.provider.action.REVIEW"; // L
public static final String ACTION_REVIEW_SECURE = "android.provider.action.REVIEW_SECURE"; // L
public static final String EXTRA_BRIGHTNESS = "android.provider.extra.BRIGHTNESS"; // L
public static final String META_DATA_STILL_IMAGE_CAMERA_PREWARM_SERVICE = "android.media.still_image_camera_preview_service"; // L
public static final String EXTRA_MEDIA_GENRE = "android.intent.extra.genre"; // M
public static final String EXTRA_MEDIA_PLAYLIST = "android.intent.extra.playlist"; // M
public static final String EXTRA_MEDIA_RADIO_CHANNEL = "android.intent.extra.radio_channel"; // M
public static final String VOLUME_EXTERNAL = "external"; // M
public static final String VOLUME_EXTERNAL_PRIMARY = "external_primary"; // M
public static final String VOLUME_INTERNAL = "internal"; // M
```

### android.provider.MediaStore.Audio.AlbumColumns -> frameworks/base/core/java/android/provider/MediaStore.java   [M]
- constants (file: frameworks/base/core/java/android/provider/MediaStore.java):
```java
public static final String ARTIST_ID = "artist_id"; // M
```
- note: ARTIST_ID also exists in AudioColumns (line 1151); no class implements both, so no ambiguity.

### android.provider.MediaStore.Audio.AudioColumns -> frameworks/base/core/java/android/provider/MediaStore.java   [M]
- constants (file: frameworks/base/core/java/android/provider/MediaStore.java):
```java
public static final String IS_AUDIOBOOK = "is_audiobook"; // M
```

### android.provider.MediaStore.Audio.Media -> frameworks/base/core/java/android/provider/MediaStore.java   [L]
- constants (file: frameworks/base/core/java/android/provider/MediaStore.java):
```java
public static final String ENTRY_CONTENT_TYPE = "vnd.android.cursor.item/audio"; // L
```

### android.provider.MediaStore.MediaColumns -> frameworks/base/core/java/android/provider/MediaStore.java   [M]
- constants (file: frameworks/base/core/java/android/provider/MediaStore.java):
```java
public static final String IS_PENDING = "is_pending"; // M
public static final String RELATIVE_PATH = "relative_path"; // M
public static final String BUCKET_DISPLAY_NAME = "bucket_display_name"; // L
public static final String BUCKET_ID = "bucket_id"; // L
public static final String DATE_EXPIRES = "date_expires"; // L
public static final String DATE_TAKEN = "datetaken"; // L
public static final String DOCUMENT_ID = "document_id"; // L
public static final String DURATION = "duration"; // L
public static final String INSTANCE_ID = "instance_id"; // L
public static final String ORIENTATION = "orientation"; // L
public static final String ORIGINAL_DOCUMENT_ID = "original_document_id"; // L
public static final String OWNER_PACKAGE_NAME = "owner_package_name"; // L
public static final String VOLUME_NAME = "volume_name"; // L
```
- note: IS_PENDING, RELATIVE_PATH, DOCUMENT_ID, OWNER_PACKAGE_NAME and the other scoped-storage names do not exist in our MediaProvider DB; the constants only make the names visible. DATE_TAKEN, DURATION, ORIENTATION, BUCKET_* are already reachable through ImageColumns/VideoColumns/AudioColumns with the same values.

## SKIP (one line per class)

- android.provider.CalendarContract: ACTION_VIEW_MANAGED_PROFILE_CALENDAR_EVENT: managed-profile (work profile) cross-profile intent; work profiles do not exist in the 4.2.2 base.
- android.provider.ContactsContract.DataColumns: CARRIER_PRESENCE, CARRIER_PRESENCE_VT_CAPABLE, PREFERRED_PHONE_ACCOUNT_*: telephony carrier-privileged presence and SIM-preference columns; no SIM/carrier model in the 4.2.2 contacts DB.
- android.provider.ContactsContract.Directory: ENTERPRISE_DEFAULT, ENTERPRISE_LOCAL_INVISIBLE: work-profile enterprise directory ids; work profiles do not exist in the 4.2.2 base.
- android.provider.FontsContract.FontInfo: @IntRange: scanner artifact (an annotation read as a member), not API. Nothing to add.
