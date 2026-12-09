package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import android.content.ClipData;
import android.content.ComponentName;
import android.content.ContentValues;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.UriMatcher;
import android.net.Uri;
import android.os.Bundle;
import android.os.Parcel;
import android.provider.DocumentsContract;
import android.provider.MediaStore;

import java.util.ArrayList;

public class ContentIntentEdgeTests {

    public ContentIntentEdgeTests() {
    }

    // ------------------------------------------------------------------
    // Intent: data/type/action/component/flags/categories
    // ------------------------------------------------------------------

    public void testIntentSetDataClearsType() {
        Intent intent = new Intent("ACTION");
        intent.setType("text/plain");
        intent.setData(Uri.parse("content://authority/document/1"));

        assertNull("setData must clear type", intent.getType());
        assertEquals("data kept", "content://authority/document/1", intent.getDataString());
    }

    public void testIntentSetTypeClearsData() {
        Intent intent = new Intent("ACTION");
        intent.setData(Uri.parse("content://authority/document/1"));
        intent.setType("image/png");

        assertNull("setType must clear data", intent.getData());
        assertNull("data string is null", intent.getDataString());
        assertEquals("type kept", "image/png", intent.getType());
    }

    public void testIntentSetDataAndTypeKeepsBoth() {
        Uri uri = Uri.parse("content://authority/document/1");
        Intent intent = new Intent("ACTION");
        intent.setDataAndType(uri, "text/plain");

        assertEquals("data kept", uri, intent.getData());
        assertEquals("type kept", "text/plain", intent.getType());
    }

    public void testIntentFlagsAddAndSet() {
        Intent intent = new Intent();

        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        int both = Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_GRANT_READ_URI_PERMISSION;
        assertEquals("addFlags ORs flags", both, intent.getFlags());

        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        assertEquals("setFlags replaces flags", Intent.FLAG_ACTIVITY_NEW_TASK, intent.getFlags());

        intent.setFlags(0);
        assertEquals("setFlags(0) clears", 0, intent.getFlags());
    }

    public void testIntentCategoriesAddRemove() {
        Intent intent = new Intent("ACTION");

        intent.addCategory("com.example.CAT_A");
        intent.addCategory("com.example.CAT_B");
        assertTrue("category A present", intent.hasCategory("com.example.CAT_A"));
        assertTrue("category B present", intent.hasCategory("com.example.CAT_B"));
        assertEquals("two categories", 2, intent.getCategories().size());

        intent.removeCategory("com.example.CAT_A");
        assertFalse("category A removed", intent.hasCategory("com.example.CAT_A"));
        assertEquals("one category left", 1, intent.getCategories().size());
    }

    public void testIntentComponentAndPackage() {
        ComponentName component = new ComponentName("com.example.app", "com.example.app.Main");
        Intent intent = new Intent("ACTION");

        intent.setComponent(component);
        assertEquals("component set", component, intent.getComponent());

        intent.setPackage("com.example.other");
        assertEquals("package set", "com.example.other", intent.getPackage());
    }

    public void testIntentDataStringAndScheme() {
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("content://authority/document/1"));

        assertEquals("data string", "content://authority/document/1", intent.getDataString());
        assertEquals("scheme", "content", intent.getScheme());
    }

    // ------------------------------------------------------------------
    // Intent: extras
    // ------------------------------------------------------------------

    public void testIntentExtrasPrimitiveDefaults() {
        Intent intent = new Intent();

        intent.putExtra("s", "value");
        intent.putExtra("i", 7);
        intent.putExtra("l", 9L);
        intent.putExtra("f", 1.5f);
        intent.putExtra("d", 2.5d);
        intent.putExtra("b", true);

        assertEquals("string extra", "value", intent.getStringExtra("s"));
        assertEquals("int extra", 7, intent.getIntExtra("i", -1));
        assertEquals("long extra", 9L, intent.getLongExtra("l", -1L));
        assertEquals("float extra", 1.5f, intent.getFloatExtra("f", -1f), 0.0001);
        assertEquals("double extra", 2.5d, intent.getDoubleExtra("d", -1d), 0.0001);
        assertTrue("boolean extra", intent.getBooleanExtra("b", false));

        assertNull("missing string", intent.getStringExtra("missing"));
        assertEquals("missing int default", -1, intent.getIntExtra("missing", -1));
        assertEquals("missing long default", -2L, intent.getLongExtra("missing", -2L));
        assertEquals("missing boolean default", false, intent.getBooleanExtra("missing", false));
    }

    public void testIntentExtrasStringArray() {
        Intent intent = new Intent();
        intent.putExtra("arr", new String[] { "a", "b" });

        String[] out = intent.getStringArrayExtra("arr");
        assertNotNull("array extra present", out);
        assertEquals("array length", 2, out.length);
        assertEquals("array element", "b", out[1]);
        assertNull("missing array", intent.getStringArrayExtra("missing"));
    }

    public void testIntentExtrasStringArrayList() {
        Intent intent = new Intent();
        ArrayList<String> list = new ArrayList<String>();
        list.add("one");
        list.add("two");
        intent.putStringArrayListExtra("list", list);

        ArrayList<String> out = intent.getStringArrayListExtra("list");
        assertNotNull("list extra present", out);
        assertEquals("list size", 2, out.size());
        assertEquals("list element", "two", out.get(1));
        assertNull("missing list", intent.getStringArrayListExtra("missing"));
    }

    public void testIntentExtrasParcelableAndBundle() {
        Intent intent = new Intent();
        ComponentName component = new ComponentName("com.example.app", "com.example.app.Main");
        Bundle bundle = new Bundle();
        bundle.putString("bundle-key", "bundle-value");

        intent.putExtra("component", component);
        intent.putExtra("bundle", bundle);

        assertEquals("parcelable extra", component, intent.getParcelableExtra("component"));
        assertEquals("bundle extra", "bundle-value",
                intent.getBundleExtra("bundle").getString("bundle-key"));
        assertNull("missing parcelable", intent.getParcelableExtra("missing"));
    }

    public void testIntentExtrasCharSequence() {
        Intent intent = new Intent();
        intent.putExtra("cs", (CharSequence) "hello");

        assertEquals("char sequence extra", "hello", intent.getCharSequenceExtra("cs"));
        assertNull("missing char sequence", intent.getCharSequenceExtra("missing"));
    }

    public void testIntentHasExtraAndRemoveExtra() {
        Intent intent = new Intent();
        intent.putExtra("k", "v");

        assertTrue("has extra", intent.hasExtra("k"));
        intent.removeExtra("k");
        assertFalse("removed extra", intent.hasExtra("k"));
        assertNull("removed value", intent.getStringExtra("k"));
    }

    public void testIntentPutExtraOverwrites() {
        Intent intent = new Intent();
        intent.putExtra("k", "first");
        intent.putExtra("k", "second");

        assertEquals("second value wins", "second", intent.getStringExtra("k"));
    }

    public void testIntentReplaceExtras() {
        Intent intent = new Intent();
        intent.putExtra("old", "old-value");

        Bundle replacement = new Bundle();
        replacement.putString("new", "new-value");
        intent.replaceExtras(replacement);

        assertFalse("old extra gone", intent.hasExtra("old"));
        assertEquals("new extra", "new-value", intent.getStringExtra("new"));

        intent.replaceExtras((Bundle) null);
        assertNull("extras cleared", intent.getExtras());
    }

    public void testIntentPutExtrasFromIntent() {
        Intent source = new Intent();
        source.putExtra("a", "1");
        source.putExtra("b", 2);

        Intent target = new Intent();
        target.putExtras(source);

        assertEquals("copied string", "1", target.getStringExtra("a"));
        assertEquals("copied int", 2, target.getIntExtra("b", -1));
    }

    public void testIntentGetExtrasNullWhenEmpty() {
        Intent intent = new Intent();
        assertNull("empty intent has no extras", intent.getExtras());

        intent.putExtra("k", "v");
        assertNotNull("extras after put", intent.getExtras());
        assertEquals("extras value", "v", intent.getExtras().getString("k"));
    }

    public void testIntentCloneCopiesState() {
        Intent original = new Intent("ACTION");
        original.setData(Uri.parse("content://authority/document/1"));
        original.addCategory("CAT");
        original.putExtra("k", "v");

        Intent copy = (Intent) original.clone();
        assertTrue("clone filterEquals", copy.filterEquals(original));
        assertEquals("clone extra", "v", copy.getStringExtra("k"));

        copy.putExtra("only-copy", "x");
        assertFalse("clone extras are independent", original.hasExtra("only-copy"));
    }

    // ------------------------------------------------------------------
    // Intent: filterEquals / fillIn / parseUri / toUri / ClipData
    // ------------------------------------------------------------------

    public void testIntentFilterEqualsIgnoresExtras() {
        Intent a = new Intent("ACTION");
        Intent b = new Intent("ACTION");
        a.putExtra("k", "a");
        b.putExtra("k", "b");

        assertTrue("extras ignored by filterEquals", a.filterEquals(b));
    }

    public void testIntentFilterEqualsComparesDataAndType() {
        Intent a = new Intent("ACTION", Uri.parse("content://authority/document/1"));
        Intent b = new Intent("ACTION", Uri.parse("content://authority/document/2"));
        assertFalse("different data", a.filterEquals(b));

        b.setData(Uri.parse("content://authority/document/1"));
        b.setType("text/plain");
        assertFalse("different type", a.filterEquals(b));
    }

    public void testIntentFilterEqualsCategoryOrder() {
        Intent a = new Intent("ACTION");
        a.addCategory("CAT_A");
        a.addCategory("CAT_B");

        Intent b = new Intent("ACTION");
        b.addCategory("CAT_B");
        b.addCategory("CAT_A");

        assertTrue("category order does not matter", a.filterEquals(b));
    }

    public void testIntentFilterHashCodeAgrees() {
        Intent a = new Intent("ACTION", Uri.parse("content://authority/document/1"));
        Intent b = new Intent("ACTION", Uri.parse("content://authority/document/1"));

        assertEquals("equal intents have equal hashes", a.filterHashCode(), b.filterHashCode());
    }

    public void testIntentFillInAction() {
        Intent target = new Intent();
        Intent source = new Intent("SOURCE_ACTION");

        target.fillIn(source, Intent.FILL_IN_ACTION);
        assertEquals("action filled", "SOURCE_ACTION", target.getAction());
    }

    public void testIntentFillInKeepsExistingAction() {
        Intent target = new Intent("TARGET_ACTION");
        Intent source = new Intent("SOURCE_ACTION");

        target.fillIn(source, Intent.FILL_IN_ACTION);
        assertEquals("target action kept", "TARGET_ACTION", target.getAction());
    }

    public void testIntentFillInExtrasTargetWins() {
        Intent target = new Intent();
        target.putExtra("shared", "target");
        target.putExtra("only-target", "t");

        Intent source = new Intent();
        source.putExtra("shared", "source");
        source.putExtra("only-source", "s");

        target.fillIn(source, Intent.FILL_IN_ACTION);
        assertEquals("target extra wins", "target", target.getStringExtra("shared"));
        assertEquals("target-only extra kept", "t", target.getStringExtra("only-target"));
        assertEquals("source-only extra added", "s", target.getStringExtra("only-source"));
    }

    public void testIntentParseUriAction() throws Exception {
        Intent intent = Intent.parseUri("intent:#Intent;action=android.intent.action.VIEW;end", 0);
        assertEquals("parsed action", "android.intent.action.VIEW", intent.getAction());
    }

    public void testIntentParseUriData() throws Exception {
        Intent intent = Intent.parseUri(
                "intent:content://authority/document/1#Intent;action=android.intent.action.VIEW;end", 0);
        assertEquals("parsed action", "android.intent.action.VIEW", intent.getAction());
        assertEquals("parsed data", "content://authority/document/1", intent.getDataString());
    }

    public void testIntentToUriRoundTrip() throws Exception {
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse("content://authority/document/1"));
        intent.setType("text/plain");
        intent.addCategory("com.example.CAT");

        String encoded = intent.toUri(Intent.URI_INTENT_SCHEME);
        Intent out = Intent.parseUri(encoded, Intent.URI_INTENT_SCHEME);

        assertTrue("round trip filterEquals", out.filterEquals(intent));
        assertTrue("round trip category", out.hasCategory("com.example.CAT"));
    }

    public void testIntentToUriRoundTripWithExtras() throws Exception {
        Intent intent = new Intent("ACTION");
        intent.putExtra("s", "value");
        intent.putExtra("n", 42);

        Intent out = Intent.parseUri(intent.toUri(Intent.URI_INTENT_SCHEME),
                Intent.URI_INTENT_SCHEME);
        assertEquals("string extra round trip", "value", out.getStringExtra("s"));
        assertEquals("int extra round trip", 42, out.getIntExtra("n", -1));
    }

    public void testIntentClipDataAccessors() {
        Intent intent = new Intent();
        ClipData clip = ClipData.newPlainText("label", "text");

        intent.setClipData(clip);
        assertEquals("clip label", "label", intent.getClipData().getDescription().getLabel());
        assertEquals("clip item text", "text", intent.getClipData().getItemAt(0).getText());
    }

    // ------------------------------------------------------------------
    // IntentFilter
    // ------------------------------------------------------------------












    public void testFilterInvalidDataTypeThrows() {
        assertThrows("addDataType rejects type without slash",
                IntentFilter.MalformedMimeTypeException.class, new Block() {
                    public void run() throws Throwable {
                        new IntentFilter().addDataType("text");
                    }
                });
    }



    public void testFilterHasActionAndCategory() {
        IntentFilter filter = new IntentFilter();
        filter.addAction("ACTION");
        filter.addCategory("CAT");

        assertTrue("has action", filter.hasAction("ACTION"));
        assertFalse("missing action", filter.hasAction("OTHER"));
        assertTrue("has category", filter.hasCategory("CAT"));
    }

    // ------------------------------------------------------------------
    // ComponentName
    // ------------------------------------------------------------------

    public void testComponentNameAccessors() {
        ComponentName component = new ComponentName("com.example.app", "com.example.app.Main");

        assertEquals("package name", "com.example.app", component.getPackageName());
        assertEquals("class name", "com.example.app.Main", component.getClassName());
    }

    public void testComponentNameEqualsAndHashCode() {
        ComponentName a = new ComponentName("pkg", "pkg.A");
        ComponentName b = new ComponentName("pkg", "pkg.A");
        ComponentName c = new ComponentName("pkg", "pkg.B");

        assertTrue("equal components", a.equals(b));
        assertEquals("equal hashes", a.hashCode(), b.hashCode());
        assertFalse("different class", a.equals(c));
    }

    public void testComponentNameFlattenRoundTrip() {
        ComponentName component = new ComponentName("com.example.app", "com.example.app.Main");
        String flat = component.flattenToString();

        assertEquals("flatten round trip", component, ComponentName.unflattenFromString(flat));
    }

    public void testComponentNameShortFlattenRoundTrip() {
        ComponentName component = new ComponentName("com.example.app", "com.example.app.Main");
        String shortFlat = component.flattenToShortString();

        assertEquals("short flatten round trip", component,
                ComponentName.unflattenFromString(shortFlat));
    }

    public void testComponentNameUnflattenInvalid() {
        assertNull("no slash is invalid", ComponentName.unflattenFromString("com.example.app"));
        assertNull("null is invalid", ComponentName.unflattenFromString(null));
    }

    public void testComponentNameParcelRoundTrip() {
        ComponentName component = new ComponentName("com.example.app", "com.example.app.Main");
        Parcel parcel = Parcel.obtain();
        try {
            component.writeToParcel(parcel, 0);
            parcel.setDataPosition(0);
            ComponentName out = ComponentName.CREATOR.createFromParcel(parcel);
            assertEquals("parcel round trip", component, out);
        } finally {
            parcel.recycle();
        }
    }

    // ------------------------------------------------------------------
    // ContentValues
    // ------------------------------------------------------------------

    public void testContentValuesPutString() {
        ContentValues values = new ContentValues();
        values.put("key", "value");

        assertEquals("string value", "value", values.getAsString("key"));
        assertEquals("typed get", "value", values.get("key"));
    }

    public void testContentValuesTypedGetters() {
        ContentValues values = new ContentValues();
        values.put("i", 7);
        values.put("l", 9L);
        values.put("f", 1.5f);
        values.put("d", 2.5d);
        values.put("b", true);

        assertEquals("integer getter", 7, values.getAsInteger("i").intValue());
        assertEquals("long getter", 9L, values.getAsLong("l").longValue());
        assertEquals("float getter", 1.5f, values.getAsFloat("f").floatValue(), 0.0001);
        assertEquals("double getter", 2.5d, values.getAsDouble("d").doubleValue(), 0.0001);
        assertTrue("boolean getter", values.getAsBoolean("b"));
    }

    public void testContentValuesGetAsStringConverts() {
        ContentValues values = new ContentValues();
        values.put("n", 42);
        values.put("b", true);

        assertEquals("int to string", "42", values.getAsString("n"));
        assertEquals("boolean to string", "true", values.getAsString("b"));
    }

    public void testContentValuesMissingGetters() {
        ContentValues values = new ContentValues();

        assertNull("missing string", values.getAsString("missing"));
        assertNull("missing integer", values.getAsInteger("missing"));
        assertNull("missing long", values.getAsLong("missing"));
        assertNull("missing double", values.getAsDouble("missing"));
    }

    public void testContentValuesContainsRemoveSize() {
        ContentValues values = new ContentValues();
        values.put("a", "1");
        values.put("b", "2");

        assertTrue("contains a", values.containsKey("a"));
        assertEquals("size before remove", 2, values.size());

        values.remove("a");
        assertFalse("a removed", values.containsKey("a"));
        assertEquals("size after remove", 1, values.size());
    }

    public void testContentValuesPutAll() {
        ContentValues source = new ContentValues();
        source.put("a", "1");
        source.put("b", "2");

        ContentValues target = new ContentValues();
        target.put("b", "old");
        target.putAll(source);

        assertEquals("putAll adds", "1", target.getAsString("a"));
        assertEquals("putAll overwrites", "2", target.getAsString("b"));
    }

    public void testContentValuesEqualsAndHashCode() {
        ContentValues a = new ContentValues();
        a.put("k", "v");
        ContentValues b = new ContentValues();
        b.put("k", "v");
        ContentValues c = new ContentValues();
        c.put("k", "other");

        assertTrue("equal values", a.equals(b));
        assertEquals("equal hashes", a.hashCode(), b.hashCode());
        assertFalse("different values", a.equals(c));
    }

    public void testContentValuesParcelRoundTrip() {
        ContentValues values = new ContentValues();
        values.put("s", "text");
        values.put("i", 7);

        Parcel parcel = Parcel.obtain();
        try {
            values.writeToParcel(parcel, 0);
            parcel.setDataPosition(0);
            ContentValues out = ContentValues.CREATOR.createFromParcel(parcel);
            assertEquals("string round trip", "text", out.getAsString("s"));
            assertEquals("int round trip", 7, out.getAsInteger("i").intValue());
        } finally {
            parcel.recycle();
        }
    }

    public void testContentValuesGetAsLongWrongTypeThrows() {
        final ContentValues values = new ContentValues();
        values.put("i", 7);

        assertThrows("getAsLong on Integer throws ClassCastException",
                ClassCastException.class, new Block() {
                    public void run() {
                        values.getAsLong("i");
                    }
                });
    }

    public void testContentValuesPutNull() {
        ContentValues values = new ContentValues();
        values.putNull("k");

        assertTrue("null key exists", values.containsKey("k"));
        assertNull("null value", values.get("k"));
        assertNull("null as string", values.getAsString("k"));
    }

    public void testContentValuesKeySetAndValueSet() {
        ContentValues values = new ContentValues();
        values.put("a", "1");
        values.put("b", "2");

        assertEquals("key set size", 2, values.keySet().size());
        assertTrue("key set contains a", values.keySet().contains("a"));
        assertEquals("value set size", 2, values.valueSet().size());
    }

    public void testContentValuesClear() {
        ContentValues values = new ContentValues();
        values.put("a", "1");
        values.clear();

        assertEquals("cleared size", 0, values.size());
        assertFalse("cleared key", values.containsKey("a"));
    }

    // ------------------------------------------------------------------
    // UriMatcher
    // ------------------------------------------------------------------

    public void testUriMatcherExact() {
        UriMatcher matcher = new UriMatcher(UriMatcher.NO_MATCH);
        matcher.addURI("authority", "people", 1);

        assertEquals("exact match", 1, matcher.match(Uri.parse("content://authority/people")));
    }

    public void testUriMatcherTextWildcard() {
        UriMatcher matcher = new UriMatcher(UriMatcher.NO_MATCH);
        matcher.addURI("authority", "people/#", 2);

        assertEquals("text wildcard", 2, matcher.match(Uri.parse("content://authority/people/12")));
        assertEquals("missing segment", UriMatcher.NO_MATCH,
                matcher.match(Uri.parse("content://authority/people")));
    }

    public void testUriMatcherNoMatch() {
        UriMatcher matcher = new UriMatcher(UriMatcher.NO_MATCH);
        matcher.addURI("authority", "people", 1);

        assertEquals("other authority", UriMatcher.NO_MATCH,
                matcher.match(Uri.parse("content://other/people")));
        assertEquals("other path", UriMatcher.NO_MATCH,
                matcher.match(Uri.parse("content://authority/other")));
    }

    public void testUriMatcherAddUriInvalidPathThrows() {
        final UriMatcher matcher = new UriMatcher(UriMatcher.NO_MATCH);
        assertThrows("path must start with slash", IllegalArgumentException.class,
                new Block() {
                    public void run() {
                        matcher.addURI("authority", "people", 1);
                    }
                });
    }

    public void testUriMatcherAuthorityMismatch() {
        UriMatcher matcher = new UriMatcher(UriMatcher.NO_MATCH);
        matcher.addURI("authority", "people", 1);

        assertEquals("authority is case-sensitive in matcher input",
                UriMatcher.NO_MATCH, matcher.match(Uri.parse("content://AUTHORITY/people")));
    }

    public void testUriMatcherMultipleCodes() {
        UriMatcher matcher = new UriMatcher(UriMatcher.NO_MATCH);
        matcher.addURI("authority", "people", 1);
        matcher.addURI("authority", "people/#", 2);
        matcher.addURI("authority", "other", 3);

        assertEquals("exact code", 1, matcher.match(Uri.parse("content://authority/people")));
        assertEquals("wildcard code", 2, matcher.match(Uri.parse("content://authority/people/7")));
        assertEquals("other code", 3, matcher.match(Uri.parse("content://authority/other")));
    }

    // ------------------------------------------------------------------
    // DocumentsContract
    // ------------------------------------------------------------------

    public void testDocumentsBuildDocumentUri() {
        Uri uri = DocumentsContract.buildDocumentUri("authority", "12");

        assertEquals("scheme", "content", uri.getScheme());
        assertEquals("authority", "authority", uri.getAuthority());
        assertEquals("path segments", 2, uri.getPathSegments().size());
        assertEquals("document id", "12", DocumentsContract.getDocumentId(uri));
    }

    public void testDocumentsBuildTreeDocumentUri() {
        Uri uri = DocumentsContract.buildTreeDocumentUri("authority", "12");

        assertEquals("tree document id", "12", DocumentsContract.getTreeDocumentId(uri));
        assertThrows("tree root is not a document URI", IllegalArgumentException.class,
                new Block() {
                    public void run() {
                        DocumentsContract.getDocumentId(
                                DocumentsContract.buildTreeDocumentUri("authority", "12"));
                    }
                });
    }

    public void testDocumentsBuildDocumentUriUsingTree() {
        Uri tree = DocumentsContract.buildTreeDocumentUri("authority", "12");
        Uri uri = DocumentsContract.buildDocumentUriUsingTree(tree, "24");

        assertEquals("tree id", "12", DocumentsContract.getTreeDocumentId(uri));
        assertEquals("document id", "24", DocumentsContract.getDocumentId(uri));
        assertTrue("is tree uri", DocumentsContract.isTreeUri(uri));
    }

    public void testDocumentsBuildChildDocumentsUri() {
        Uri uri = DocumentsContract.buildChildDocumentsUri("authority", "12");

        assertEquals("child document id", "12", DocumentsContract.getDocumentId(uri));
        assertEquals("child path size", 3, uri.getPathSegments().size());
    }

    public void testDocumentsBuildChildDocumentsUriUsingTree() {
        Uri tree = DocumentsContract.buildTreeDocumentUri("authority", "12");
        Uri uri = DocumentsContract.buildChildDocumentsUriUsingTree(tree, "24");

        assertEquals("tree id", "12", DocumentsContract.getTreeDocumentId(uri));
        assertEquals("document id", "24", DocumentsContract.getDocumentId(uri));
    }

    public void testDocumentsGetDocumentIdInvalidThrows() {
        assertThrows("root URI has no document id", IllegalArgumentException.class,
                new Block() {
                    public void run() {
                        DocumentsContract.getDocumentId(
                                Uri.parse("content://authority/root/1"));
                    }
                });
    }

    public void testDocumentsGetTreeDocumentIdInvalidThrows() {
        assertThrows("document URI has no tree id", IllegalArgumentException.class,
                new Block() {
                    public void run() {
                        DocumentsContract.getTreeDocumentId(
                                Uri.parse("content://authority/document/1"));
                    }
                });
    }

    public void testDocumentsGetRootId() {
        Uri uri = DocumentsContract.buildRootUri("authority", "root-1");
        assertEquals("root id", "root-1", DocumentsContract.getRootId(uri));

        Uri withExtra = Uri.parse("content://authority/root/root-1/extra");
        assertEquals("root id with extra segment", "root-1",
                DocumentsContract.getRootId(withExtra));
    }

    public void testDocumentsGetRootIdInvalidThrows() {
        assertThrows("document URI has no root id", IllegalArgumentException.class,
                new Block() {
                    public void run() {
                        DocumentsContract.getRootId(
                                Uri.parse("content://authority/document/1"));
                    }
                });
    }

    public void testDocumentsBuildRootsUri() {
        Uri uri = DocumentsContract.buildRootsUri("authority");

        assertEquals("roots path", "root", uri.getPathSegments().get(0));
        assertEquals("roots segment count", 1, uri.getPathSegments().size());
    }

    public void testDocumentsBuildSearchUri() {
        Uri uri = DocumentsContract.buildSearchDocumentsUri("authority", "root-1",
                "hello world");

        assertEquals("search query", "hello world",
                DocumentsContract.getSearchDocumentsQuery(uri));
    }

    public void testDocumentsManageMode() {
        Uri uri = DocumentsContract.buildDocumentUri("authority", "12");
        assertFalse("manage mode default", DocumentsContract.isManageMode(uri));

        Uri managed = DocumentsContract.setManageMode(uri);
        assertTrue("manage mode set", DocumentsContract.isManageMode(managed));
    }

    public void testDocumentsIsRootUri() {
        assertTrue("root document URI", DocumentsContract.isRootUri(null,
                Uri.parse("content://authority/root/1")));
        assertFalse("roots URI is not root URI", DocumentsContract.isRootUri(null,
                Uri.parse("content://authority/root")));
    }

    public void testDocumentsIsRootsUri() {
        assertTrue("roots URI", DocumentsContract.isRootsUri(null,
                Uri.parse("content://authority/root")));
        assertFalse("root URI is not roots URI", DocumentsContract.isRootsUri(null,
                Uri.parse("content://authority/root/1")));
    }

    public void testDocumentsIsRootUriRejectsNonContent() {
        assertFalse("http scheme rejected", DocumentsContract.isRootUri(null,
                Uri.parse("http://authority/root/1")));
        assertFalse("extra segment rejected", DocumentsContract.isRootUri(null,
                Uri.parse("content://authority/root/1/extra")));
    }

    public void testDocumentsIsRootUriNull() {
        assertFalse("null URI is not root", DocumentsContract.isRootUri(null, null));
        assertFalse("null URI is not roots", DocumentsContract.isRootsUri(null, null));
    }

    public void testDocumentsIsTreeUri() {
        assertTrue("tree URI", DocumentsContract.isTreeUri(
                DocumentsContract.buildTreeDocumentUri("authority", "12")));
        assertFalse("document URI", DocumentsContract.isTreeUri(
                DocumentsContract.buildDocumentUri("authority", "12")));
    }

    public void testDocumentsPathEqualsAndHashCode() {
        DocumentsContract.Path a = new DocumentsContract.Path("root",
                java.util.Arrays.asList("doc1", "doc2"));
        DocumentsContract.Path b = new DocumentsContract.Path("root",
                java.util.Arrays.asList("doc1", "doc2"));
        DocumentsContract.Path c = new DocumentsContract.Path("other",
                java.util.Arrays.asList("doc1", "doc2"));

        assertTrue("equal paths", a.equals(b));
        assertEquals("equal hashes", a.hashCode(), b.hashCode());
        assertFalse("different root id", a.equals(c));
    }

    public void testDocumentsPathParcelRoundTrip() {
        DocumentsContract.Path path = new DocumentsContract.Path("root",
                java.util.Arrays.asList("doc1", "doc2"));
        Parcel parcel = Parcel.obtain();
        try {
            path.writeToParcel(parcel, 0);
            parcel.setDataPosition(0);
            DocumentsContract.Path out = DocumentsContract.Path.CREATOR.createFromParcel(parcel);
            assertEquals("parcel round trip", path, out);
            assertEquals("parcel path size", 2, out.getPath().size());
        } finally {
            parcel.recycle();
        }
    }

    public void testDocumentsPathEmptyThrows() {
        assertThrows("empty path rejected", IllegalArgumentException.class, new Block() {
            public void run() {
                new DocumentsContract.Path("root", new ArrayList<String>());
            }
        });
    }

    public void testDocumentsPathNullThrows() {
        assertThrows("null path rejected", IllegalArgumentException.class, new Block() {
            public void run() {
                new DocumentsContract.Path("root", null);
            }
        });
    }

    public void testDocumentsPathNullRootId() {
        DocumentsContract.Path path = new DocumentsContract.Path(null,
                java.util.Arrays.asList("doc1"));

        assertNull("null root id kept", path.getRootId());
        assertEquals("path value", "doc1", path.getPath().get(0));
    }

    public void testDocumentsPathToString() {
        DocumentsContract.Path path = new DocumentsContract.Path("root",
                java.util.Arrays.asList("doc1"));

        String text = path.toString();
        assertTrue("toString has root id", text.contains("rootId=root"));
        assertTrue("toString has path element", text.contains("doc1"));
    }

    public void testMediaStoreAuthorityUri() {
        assertNotNull("MediaStore.AUTHORITY_URI", MediaStore.AUTHORITY_URI);
        assertEquals("scheme", "content", MediaStore.AUTHORITY_URI.getScheme());
        assertEquals("authority", MediaStore.AUTHORITY,
                MediaStore.AUTHORITY_URI.getAuthority());
    }
}
