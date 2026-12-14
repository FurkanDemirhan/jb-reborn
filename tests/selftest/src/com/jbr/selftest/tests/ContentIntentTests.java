package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import android.content.ComponentName;
import android.content.ContentValues;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.UriMatcher;
import android.net.Uri;
import android.os.Bundle;
import android.os.Parcel;
import android.os.Parcelable;
import android.os.PatternMatcher;
import android.provider.DocumentsContract;
import android.provider.MediaStore;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;

/**
 * Self-tests for android.content value classes that do not need a Context:
 * Intent, IntentFilter, ComponentName, ContentValues, UriMatcher,
 * DocumentsContract and MediaStore.AUTHORITY_URI.
 */
public class ContentIntentTests {

    private static final String ACTION = "com.jbr.selftest.TEST_ACTION";

    private static Parcel writeParcelable(Parcelable value) {
        Parcel parcel = Parcel.obtain();
        value.writeToParcel(parcel, 0);
        parcel.setDataPosition(0);
        return parcel;
    }

    // ------------------------------------------------------------------
    // Intent extras
    // ------------------------------------------------------------------

    public void testIntentGetStringExtra() {
        Intent intent = new Intent();
        intent.putExtra("key", "value");
        assertEquals("getStringExtra returns the stored string", "value",
                intent.getStringExtra("key"));
    }

    public void testIntentGetStringExtraDefault() {
        Intent intent = new Intent();
        assertNull("getStringExtra is null when absent", intent.getStringExtra("key"));
    }

    public void testIntentGetIntExtra() {
        Intent intent = new Intent();
        intent.putExtra("key", 42);
        assertEquals("getIntExtra returns the stored int", 42, intent.getIntExtra("key", -1));
    }

    public void testIntentGetIntExtraDefault() {
        Intent intent = new Intent();
        assertEquals("getIntExtra returns the default when absent", -7,
                intent.getIntExtra("key", -7));
    }

    public void testIntentGetLongExtra() {
        Intent intent = new Intent();
        intent.putExtra("key", 1234567890123L);
        assertEquals("getLongExtra returns the stored long", 1234567890123L,
                intent.getLongExtra("key", 0L));
    }

    public void testIntentGetLongExtraDefault() {
        Intent intent = new Intent();
        assertEquals("getLongExtra returns the default when absent", 9L,
                intent.getLongExtra("key", 9L));
    }

    public void testIntentGetBooleanExtra() {
        Intent intent = new Intent();
        intent.putExtra("key", true);
        assertTrue("getBooleanExtra returns the stored boolean",
                intent.getBooleanExtra("key", false));
    }

    public void testIntentGetBooleanExtraDefault() {
        Intent intent = new Intent();
        assertTrue("getBooleanExtra returns the default when absent",
                intent.getBooleanExtra("key", true));
    }

    public void testIntentGetFloatExtra() {
        Intent intent = new Intent();
        intent.putExtra("key", 1.5f);
        assertEquals("getFloatExtra returns the stored float", 1.5d,
                intent.getFloatExtra("key", 0f), 0.0d);
    }

    public void testIntentGetFloatExtraDefault() {
        Intent intent = new Intent();
        assertEquals("getFloatExtra returns the default when absent", 2.5d,
                intent.getFloatExtra("key", 2.5f), 0.0d);
    }

    public void testIntentGetDoubleExtra() {
        Intent intent = new Intent();
        intent.putExtra("key", 2.5d);
        assertEquals("getDoubleExtra returns the stored double", 2.5d,
                intent.getDoubleExtra("key", 0d), 0.0d);
    }

    public void testIntentGetDoubleExtraDefault() {
        Intent intent = new Intent();
        assertEquals("getDoubleExtra returns the default when absent", 3.5d,
                intent.getDoubleExtra("key", 3.5d), 0.0d);
    }

    public void testIntentGetCharExtra() {
        Intent intent = new Intent();
        intent.putExtra("key", 'x');
        assertEquals("getCharExtra returns the stored char", 'x',
                intent.getCharExtra("key", 'z'));
    }

    public void testIntentGetCharExtraDefault() {
        Intent intent = new Intent();
        assertEquals("getCharExtra returns the default when absent", 'z',
                intent.getCharExtra("key", 'z'));
    }

    public void testIntentGetShortExtra() {
        Intent intent = new Intent();
        intent.putExtra("key", (short) 7);
        assertEquals("getShortExtra returns the stored short", (short) 7,
                intent.getShortExtra("key", (short) 0));
    }

    public void testIntentGetByteExtra() {
        Intent intent = new Intent();
        intent.putExtra("key", (byte) 3);
        assertEquals("getByteExtra returns the stored byte", (byte) 3,
                intent.getByteExtra("key", (byte) 0));
    }

    public void testIntentGetCharSequenceExtra() {
        Intent intent = new Intent();
        intent.putExtra("key", (CharSequence) "chars");
        assertEquals("getCharSequenceExtra returns the stored text", "chars",
                intent.getCharSequenceExtra("key").toString());
    }

    public void testIntentGetCharSequenceExtraDefault() {
        Intent intent = new Intent();
        assertNull("getCharSequenceExtra is null when absent",
                intent.getCharSequenceExtra("key"));
    }

    public void testIntentGetStringArrayExtra() {
        Intent intent = new Intent();
        intent.putExtra("key", new String[] { "a", "b" });
        String[] out = intent.getStringArrayExtra("key");
        assertEquals("string array length", 2, out.length);
        assertEquals("string array first element", "a", out[0]);
        assertEquals("string array second element", "b", out[1]);
    }

    public void testIntentGetIntArrayExtra() {
        Intent intent = new Intent();
        intent.putExtra("key", new int[] { 1, 2, 3 });
        int[] out = intent.getIntArrayExtra("key");
        assertEquals("int array length", 3, out.length);
        assertEquals("int array last element", 3, out[2]);
    }

    public void testIntentGetStringArrayExtraDefault() {
        Intent intent = new Intent();
        assertNull("getStringArrayExtra is null when absent",
                intent.getStringArrayExtra("key"));
    }

    public void testIntentGetIntArrayExtraDefault() {
        Intent intent = new Intent();
        assertNull("getIntArrayExtra is null when absent", intent.getIntArrayExtra("key"));
    }

    public void testIntentGetBundleExtra() {
        Intent intent = new Intent();
        Bundle bundle = new Bundle();
        bundle.putString("inner", "value");
        intent.putExtra("key", bundle);
        assertEquals("getBundleExtra returns the stored bundle", "value",
                intent.getBundleExtra("key").getString("inner"));
    }

    public void testIntentGetBundleExtraDefault() {
        Intent intent = new Intent();
        assertNull("getBundleExtra is null when absent", intent.getBundleExtra("key"));
    }

    public void testIntentGetParcelableExtra() {
        Intent intent = new Intent();
        Uri uri = Uri.parse("content://example/doc/1");
        intent.putExtra("key", uri);
        Parcelable out = intent.getParcelableExtra("key");
        assertEquals("getParcelableExtra returns the stored uri", uri, out);
    }

    public void testIntentGetParcelableExtraDefault() {
        Intent intent = new Intent();
        assertNull("getParcelableExtra is null when absent", intent.getParcelableExtra("key"));
    }

    public void testIntentGetParcelableArrayListExtra() {
        Intent intent = new Intent();
        ArrayList<Parcelable> list = new ArrayList<Parcelable>();
        list.add(Uri.parse("content://example/1"));
        list.add(Uri.parse("content://example/2"));
        intent.putParcelableArrayListExtra("key", list);
        ArrayList<Parcelable> out = intent.getParcelableArrayListExtra("key");
        assertEquals("parcelable list size", 2, out.size());
        assertEquals("parcelable list first", list.get(0), out.get(0));
    }

    public void testIntentGetParcelableArrayListExtraDefault() {
        Intent intent = new Intent();
        assertNull("getParcelableArrayListExtra is null when absent",
                intent.getParcelableArrayListExtra("key"));
    }

    public void testIntentGetStringArrayListExtra() {
        Intent intent = new Intent();
        ArrayList<String> list = new ArrayList<String>();
        list.add("a");
        list.add("b");
        intent.putStringArrayListExtra("key", list);
        ArrayList<String> out = intent.getStringArrayListExtra("key");
        assertEquals("string list size", 2, out.size());
        assertEquals("string list second", "b", out.get(1));
    }

    public void testIntentGetIntegerArrayListExtra() {
        Intent intent = new Intent();
        ArrayList<Integer> list = new ArrayList<Integer>();
        list.add(Integer.valueOf(5));
        list.add(Integer.valueOf(6));
        intent.putIntegerArrayListExtra("key", list);
        ArrayList<Integer> out = intent.getIntegerArrayListExtra("key");
        assertEquals("integer list size", 2, out.size());
        assertEquals("integer list first", Integer.valueOf(5), out.get(0));
    }

    public void testIntentGetStringArrayListExtraDefault() {
        Intent intent = new Intent();
        assertNull("getStringArrayListExtra is null when absent",
                intent.getStringArrayListExtra("key"));
    }

    public void testIntentGetSerializableExtra() {
        Intent intent = new Intent();
        ArrayList<String> list = new ArrayList<String>();
        list.add("one");
        intent.putExtra("key", (Serializable) list);
        Serializable out = intent.getSerializableExtra("key");
        assertTrue("getSerializableExtra returns an ArrayList", out instanceof ArrayList);
        assertEquals("serializable list size", 1, ((ArrayList<?>) out).size());
    }

    public void testIntentGetSerializableExtraDefault() {
        Intent intent = new Intent();
        assertNull("getSerializableExtra is null when absent",
                intent.getSerializableExtra("key"));
    }

    public void testIntentHasExtra() {
        Intent intent = new Intent();
        assertFalse("hasExtra is false before put", intent.hasExtra("key"));
        intent.putExtra("key", "value");
        assertTrue("hasExtra is true after put", intent.hasExtra("key"));
    }

    public void testIntentRemoveExtra() {
        Intent intent = new Intent();
        intent.putExtra("key", "value");
        intent.removeExtra("key");
        assertFalse("removeExtra removes the key", intent.hasExtra("key"));
        assertNull("removeExtra clears the value", intent.getStringExtra("key"));
    }

    public void testIntentGetExtras() {
        Intent intent = new Intent();
        intent.putExtra("key", "value");
        Bundle extras = intent.getExtras();
        assertNotNull("getExtras is not null after put", extras);
        assertEquals("getExtras exposes the value", "value", extras.getString("key"));
    }

    public void testIntentPutExtras() {
        Intent intent = new Intent();
        Bundle bundle = new Bundle();
        bundle.putString("one", "1");
        bundle.putInt("two", 2);
        intent.putExtras(bundle);
        assertEquals("putExtras copies strings", "1", intent.getStringExtra("one"));
        assertEquals("putExtras copies ints", 2, intent.getIntExtra("two", 0));
    }

    public void testIntentReplaceExtras() {
        Intent intent = new Intent();
        intent.putExtra("old", "gone");
        Bundle bundle = new Bundle();
        bundle.putString("new", "kept");
        Intent returned = intent.replaceExtras(bundle);
        assertSame("replaceExtras returns the same intent", intent, returned);
        assertNull("replaceExtras drops old keys", intent.getStringExtra("old"));
        assertEquals("replaceExtras installs new keys", "kept", intent.getStringExtra("new"));
    }


    public void testIntentOverwriteExtra() {
        Intent intent = new Intent();
        intent.putExtra("key", "first");
        intent.putExtra("key", "second");
        assertEquals("putExtra overwrites the same key", "second", intent.getStringExtra("key"));
    }

    public void testIntentPutExtraReturnsSame() {
        Intent intent = new Intent();
        assertSame("putExtra returns this", intent, intent.putExtra("key", "value"));
    }

    public void testIntentExtrasParcelRoundTrip() {
        Intent intent = new Intent(ACTION);
        intent.putExtra("s", "text");
        intent.putExtra("i", 7);
        intent.putExtra("l", 8L);
        intent.putExtra("b", true);
        Parcel parcel = writeParcelable(intent);
        Intent copy = Intent.CREATOR.createFromParcel(parcel);
        parcel.recycle();
        assertEquals("string extra survives parcel", "text", copy.getStringExtra("s"));
        assertEquals("int extra survives parcel", 7, copy.getIntExtra("i", 0));
        assertEquals("long extra survives parcel", 8L, copy.getLongExtra("l", 0L));
        assertTrue("boolean extra survives parcel", copy.getBooleanExtra("b", false));
    }

    // ------------------------------------------------------------------
    // Intent data, type and flags
    // ------------------------------------------------------------------

    public void testIntentSetData() {
        Intent intent = new Intent();
        Uri uri = Uri.parse("content://example/doc/1");
        intent.setData(uri);
        assertEquals("setData stores the uri", uri, intent.getData());
    }

    public void testIntentSetDataClearsType() {
        Intent intent = new Intent();
        intent.setType("text/plain");
        intent.setData(Uri.parse("content://example/doc/1"));
        assertNull("setData clears the type", intent.getType());
    }

    public void testIntentSetTypeClearsData() {
        Intent intent = new Intent();
        intent.setData(Uri.parse("content://example/doc/1"));
        intent.setType("text/plain");
        assertNull("setType clears the data", intent.getData());
    }

    public void testIntentSetDataAndTypeKeepsBoth() {
        Intent intent = new Intent();
        Uri uri = Uri.parse("content://example/doc/1");
        intent.setDataAndType(uri, "text/plain");
        assertEquals("setDataAndType keeps the data", uri, intent.getData());
        assertEquals("setDataAndType keeps the type", "text/plain", intent.getType());
    }

    public void testIntentSetTypeNull() {
        Intent intent = new Intent();
        intent.setType("text/plain");
        intent.setType(null);
        assertNull("setType(null) clears the type", intent.getType());
    }

    public void testIntentSetDataNull() {
        Intent intent = new Intent();
        intent.setData(Uri.parse("content://example/doc/1"));
        intent.setData(null);
        assertNull("setData(null) clears the data", intent.getData());
    }

    public void testIntentGetDataString() {
        Intent intent = new Intent();
        intent.setData(Uri.parse("content://example/doc/1"));
        assertEquals("getDataString returns the data text", "content://example/doc/1",
                intent.getDataString());
    }

    public void testIntentSetDataTwice() {
        Intent intent = new Intent();
        intent.setData(Uri.parse("content://example/1"));
        Uri second = Uri.parse("content://example/2");
        intent.setData(second);
        assertEquals("setData replaces the previous uri", second, intent.getData());
    }

    public void testIntentAddFlagsReturnsSame() {
        Intent intent = new Intent();
        assertSame("addFlags returns this", intent, intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
    }

    public void testIntentAddFlags() {
        Intent intent = new Intent();
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        assertTrue("addFlags sets the flag",
                (intent.getFlags() & Intent.FLAG_ACTIVITY_NEW_TASK) != 0);
    }

    public void testIntentSetFlags() {
        Intent intent = new Intent();
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        assertEquals("setFlags replaces the flags", Intent.FLAG_ACTIVITY_CLEAR_TOP,
                intent.getFlags());
    }

    public void testIntentGetFlagsDefaultZero() {
        Intent intent = new Intent();
        assertEquals("new intent has no flags", 0, intent.getFlags());
    }

    public void testIntentAddFlagsAccumulate() {
        Intent intent = new Intent();
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        assertEquals("addFlags keeps earlier flags",
                Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP,
                intent.getFlags());
    }

    public void testIntentAddCategory() {
        Intent intent = new Intent();
        intent.addCategory("com.example.CAT");
        assertTrue("addCategory adds the category", intent.hasCategory("com.example.CAT"));
    }

    public void testIntentRemoveCategory() {
        Intent intent = new Intent();
        intent.addCategory("com.example.CAT");
        intent.removeCategory("com.example.CAT");
        assertFalse("removeCategory removes the category", intent.hasCategory("com.example.CAT"));
    }

    public void testIntentSetPackage() {
        Intent intent = new Intent();
        intent.setPackage("com.example");
        assertEquals("setPackage stores the package", "com.example", intent.getPackage());
    }

    public void testIntentSetComponent() {
        Intent intent = new Intent();
        ComponentName component = new ComponentName("com.example", "com.example.Main");
        intent.setComponent(component);
        assertEquals("setComponent stores the component", component, intent.getComponent());
    }

    // ------------------------------------------------------------------
    // Intent filterEquals, clone, fillIn
    // ------------------------------------------------------------------

    public void testIntentFilterEqualsSameAction() {
        assertTrue("intents with the same action are filter-equal",
                new Intent("A").filterEquals(new Intent("A")));
    }

    public void testIntentFilterEqualsIgnoresExtras() {
        Intent first = new Intent("A");
        first.putExtra("key", "value");
        Intent second = new Intent("A");
        assertTrue("filterEquals ignores extras", first.filterEquals(second));
    }

    public void testIntentFilterEqualsDifferentAction() {
        assertFalse("different actions are not filter-equal",
                new Intent("A").filterEquals(new Intent("B")));
    }

    public void testIntentFilterEqualsDifferentData() {
        Intent first = new Intent("A", Uri.parse("content://example/1"));
        Intent second = new Intent("A", Uri.parse("content://example/2"));
        assertFalse("different data is not filter-equal", first.filterEquals(second));
    }

    public void testIntentFilterEqualsDifferentType() {
        Intent first = new Intent("A").setType("text/plain");
        Intent second = new Intent("A").setType("image/png");
        assertFalse("different types are not filter-equal", first.filterEquals(second));
    }

    public void testIntentFilterEqualsDifferentCategory() {
        Intent first = new Intent("A").addCategory("com.example.CAT");
        Intent second = new Intent("A");
        assertFalse("different categories are not filter-equal", first.filterEquals(second));
    }

    public void testIntentFilterEqualsDifferentPackage() {
        Intent first = new Intent("A").setPackage("com.example");
        Intent second = new Intent("A").setPackage("com.other");
        assertFalse("different packages are not filter-equal", first.filterEquals(second));
    }

    public void testIntentClone() {
        Intent original = new Intent(ACTION, Uri.parse("content://example/1"));
        Intent copy = (Intent) original.clone();
        assertFalse("clone returns a new object", original == copy);
        assertEquals("clone keeps the action", ACTION, copy.getAction());
        assertEquals("clone keeps the data", original.getData(), copy.getData());
    }

    public void testIntentCloneKeepsExtras() {
        Intent original = new Intent(ACTION);
        original.putExtra("key", "value");
        Intent copy = (Intent) original.clone();
        assertEquals("clone keeps extras", "value", copy.getStringExtra("key"));
    }

    public void testIntentCloneKeepsFlags() {
        Intent original = new Intent(ACTION);
        original.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        Intent copy = (Intent) original.clone();
        assertEquals("clone keeps flags", original.getFlags(), copy.getFlags());
    }

    public void testIntentFillInAction() {
        Intent target = new Intent();
        target.fillIn(new Intent("A"), 0);
        assertEquals("fillIn fills an empty action", "A", target.getAction());
    }

    public void testIntentFillInKeepsExistingAction() {
        Intent target = new Intent("A");
        target.fillIn(new Intent("B"), 0);
        assertEquals("fillIn does not replace an existing action", "A", target.getAction());
    }

    public void testIntentFillInOverwriteActionWithFlag() {
        Intent target = new Intent("A");
        target.fillIn(new Intent("B"), Intent.FILL_IN_ACTION);
        assertEquals("fillIn with FILL_IN_ACTION overwrites", "B", target.getAction());
    }

    // ------------------------------------------------------------------
    // Intent parseUri / toUri
    // ------------------------------------------------------------------

    public void testIntentToUriDataOnly() {
        Intent intent = new Intent(ACTION, Uri.parse("content://example/doc/1"));
        assertEquals("toUri(0) returns the data text",
                "content://example/doc/1#Intent;action=" + ACTION + ";end", intent.toUri(0));
    }






    // ------------------------------------------------------------------
    // Intent parcel
    // ------------------------------------------------------------------

    public void testIntentParcelRoundTrip() {
        Intent intent = new Intent(ACTION, Uri.parse("content://example/doc/1"));
        intent.setType("text/plain");
        intent.putExtra("s", "value");
        intent.putExtra("i", 7);
        Parcel parcel = writeParcelable(intent);
        Intent copy = Intent.CREATOR.createFromParcel(parcel);
        parcel.recycle();
        assertEquals("action survives parcel", ACTION, copy.getAction());
        assertEquals("data survives parcel", intent.getData(), copy.getData());
        assertEquals("type survives parcel", "text/plain", copy.getType());
        assertEquals("string extra survives parcel", "value", copy.getStringExtra("s"));
        assertEquals("int extra survives parcel", 7, copy.getIntExtra("i", 0));
    }

    public void testIntentParcelRoundTripFlagsAndPackage() {
        Intent intent = new Intent(ACTION);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.setPackage("com.example");
        intent.addCategory("com.example.CAT");
        Parcel parcel = writeParcelable(intent);
        Intent copy = Intent.CREATOR.createFromParcel(parcel);
        parcel.recycle();
        assertEquals("flags survive parcel", intent.getFlags(), copy.getFlags());
        assertEquals("package survives parcel", "com.example", copy.getPackage());
        assertTrue("category survives parcel", copy.hasCategory("com.example.CAT"));
    }

    // ------------------------------------------------------------------
    // IntentFilter
    // ------------------------------------------------------------------

    public void testIntentFilterConstructorAction() {
        IntentFilter filter = new IntentFilter(ACTION);
        assertTrue("constructor adds the action", filter.hasAction(ACTION));
    }

    public void testIntentFilterHasAction() {
        IntentFilter filter = new IntentFilter();
        assertFalse("hasAction is false before add", filter.hasAction(ACTION));
        filter.addAction(ACTION);
        assertTrue("hasAction is true after add", filter.hasAction(ACTION));
    }

    public void testIntentFilterActionsIterator() {
        IntentFilter filter = new IntentFilter();
        filter.addAction(ACTION);
        Iterator<String> iterator = filter.actionsIterator();
        assertTrue("actionsIterator has an element", iterator.hasNext());
        assertEquals("actionsIterator returns the action", ACTION, iterator.next());
    }












    // ------------------------------------------------------------------
    // ComponentName
    // ------------------------------------------------------------------

    public void testComponentNameGetPackageName() {
        ComponentName name = new ComponentName("com.example", "com.example.Main");
        assertEquals("getPackageName returns the package", "com.example", name.getPackageName());
    }

    public void testComponentNameGetClassName() {
        ComponentName name = new ComponentName("com.example", "com.example.Main");
        assertEquals("getClassName returns the class", "com.example.Main", name.getClassName());
    }

    public void testComponentNameExpandsLeadingDot() {
        ComponentName name = ComponentName.createRelative("com.example", ".Main");
        assertEquals("leading dot is expanded with the package", "com.example.Main",
                name.getClassName());
    }

    public void testComponentNameFlattenToString() {
        ComponentName name = new ComponentName("com.example", "com.example.Main");
        assertEquals("flattenToString joins package and class", "com.example/com.example.Main",
                name.flattenToString());
    }

    public void testComponentNameFlattenToShortString() {
        ComponentName name = new ComponentName("com.example", "com.example.Main");
        assertEquals("flattenToShortString shortens the class", "com.example/.Main",
                name.flattenToShortString());
    }

    public void testComponentNameUnflattenRoundTrip() {
        ComponentName name = new ComponentName("com.example", "com.example.Main");
        ComponentName parsed = ComponentName.unflattenFromString(name.flattenToString());
        assertEquals("unflattenFromString round trips the package", name.getPackageName(),
                parsed.getPackageName());
        assertEquals("unflattenFromString round trips the class", name.getClassName(),
                parsed.getClassName());
    }

    public void testComponentNameUnflattenNull() {
        assertNull("unflattenFromString is null without a slash",
                ComponentName.unflattenFromString("nonsense"));
    }

    public void testComponentNameUnflattenInvalid() {
        assertNull("unflattenFromString is null for an empty class",
                ComponentName.unflattenFromString("com.example/"));
    }

    public void testComponentNameEqualsAndHashCode() {
        ComponentName first = new ComponentName("com.example", "com.example.Main");
        ComponentName second = new ComponentName("com.example", "com.example.Main");
        assertEquals("equal components are equal", first, second);
        assertEquals("equal components have the same hash", first.hashCode(), second.hashCode());
        assertFalse("different packages are not equal", first.equals(
                new ComponentName("com.other", "com.example.Main")));
    }

    public void testComponentNameClone() {
        ComponentName name = new ComponentName("com.example", "com.example.Main");
        ComponentName copy = (ComponentName) name.clone();
        assertEquals("clone equals the original", name, copy);
        assertFalse("clone returns a new object", name == copy);
    }

    public void testComponentNameParcelRoundTrip() {
        ComponentName name = new ComponentName("com.example", "com.example.Main");
        Parcel parcel = writeParcelable(name);
        ComponentName copy = ComponentName.CREATOR.createFromParcel(parcel);
        parcel.recycle();
        assertEquals("component survives parcel", name, copy);
    }

    // ------------------------------------------------------------------
    // ContentValues
    // ------------------------------------------------------------------

    public void testContentValuesEmpty() {
        ContentValues values = new ContentValues();
        assertEquals("new ContentValues is empty", 0, values.size());
    }

    public void testContentValuesPutString() {
        ContentValues values = new ContentValues();
        values.put("key", "value");
        assertEquals("put/get string", "value", values.get("key"));
    }

    public void testContentValuesPutInteger() {
        ContentValues values = new ContentValues();
        values.put("key", Integer.valueOf(42));
        assertEquals("put/get integer", Integer.valueOf(42), values.get("key"));
    }

    public void testContentValuesPutLong() {
        ContentValues values = new ContentValues();
        values.put("key", Long.valueOf(1234567890123L));
        assertEquals("put/get long", Long.valueOf(1234567890123L), values.get("key"));
    }

    public void testContentValuesPutBoolean() {
        ContentValues values = new ContentValues();
        values.put("key", Boolean.TRUE);
        assertEquals("put/get boolean", Boolean.TRUE, values.get("key"));
    }

    public void testContentValuesPutFloat() {
        ContentValues values = new ContentValues();
        values.put("key", Float.valueOf(1.5f));
        assertEquals("put/get float", Float.valueOf(1.5f), values.get("key"));
    }

    public void testContentValuesPutDouble() {
        ContentValues values = new ContentValues();
        values.put("key", Double.valueOf(2.5d));
        assertEquals("put/get double", Double.valueOf(2.5d), values.get("key"));
    }

    public void testContentValuesPutShort() {
        ContentValues values = new ContentValues();
        values.put("key", Short.valueOf((short) 7));
        assertEquals("put/get short", Short.valueOf((short) 7), values.get("key"));
    }

    public void testContentValuesPutByte() {
        ContentValues values = new ContentValues();
        values.put("key", Byte.valueOf((byte) 3));
        assertEquals("put/get byte", Byte.valueOf((byte) 3), values.get("key"));
    }

    public void testContentValuesPutByteArray() {
        ContentValues values = new ContentValues();
        byte[] bytes = new byte[] { 1, 2, 3 };
        values.put("key", bytes);
        assertTrue("put/get byte array", Arrays.equals(bytes, values.getAsByteArray("key")));
    }

    public void testContentValuesPutNull() {
        ContentValues values = new ContentValues();
        values.putNull("key");
        assertNull("putNull stores null", values.get("key"));
    }

    public void testContentValuesContainsKey() {
        ContentValues values = new ContentValues();
        assertFalse("containsKey is false before put", values.containsKey("key"));
        values.put("key", "value");
        assertTrue("containsKey is true after put", values.containsKey("key"));
    }

    public void testContentValuesSizeAfterOverwrite() {
        ContentValues values = new ContentValues();
        values.put("key", "first");
        values.put("key", "second");
        assertEquals("overwriting a key does not grow the size", 1, values.size());
    }

    public void testContentValuesRemove() {
        ContentValues values = new ContentValues();
        values.put("key", "value");
        values.remove("key");
        assertFalse("remove drops the key", values.containsKey("key"));
        assertEquals("remove shrinks the size", 0, values.size());
    }

    public void testContentValuesClear() {
        ContentValues values = new ContentValues();
        values.put("one", "1");
        values.put("two", "2");
        values.clear();
        assertEquals("clear empties the values", 0, values.size());
    }

    public void testContentValuesPutAll() {
        ContentValues source = new ContentValues();
        source.put("one", "1");
        source.put("two", 2);
        ContentValues target = new ContentValues();
        target.putAll(source);
        assertEquals("putAll copies strings", "1", target.getAsString("one"));
        assertEquals("putAll copies integers", Integer.valueOf(2), target.getAsInteger("two"));
    }

    public void testContentValuesKeySet() {
        ContentValues values = new ContentValues();
        values.put("one", "1");
        values.put("two", "2");
        assertEquals("keySet has one entry per key", 2, values.keySet().size());
        assertTrue("keySet contains a key", values.keySet().contains("one"));
    }

    public void testContentValuesEquals() {
        ContentValues first = new ContentValues();
        first.put("key", "value");
        ContentValues second = new ContentValues();
        second.put("key", "value");
        assertEquals("equal contents are equal", first, second);
        second.put("other", "value");
        assertFalse("different contents are not equal", first.equals(second));
    }

    public void testContentValuesHashCode() {
        ContentValues first = new ContentValues();
        first.put("key", "value");
        ContentValues second = new ContentValues();
        second.put("key", "value");
        assertEquals("equal contents have the same hash", first.hashCode(), second.hashCode());
    }

    public void testContentValuesGetAsString() {
        ContentValues values = new ContentValues();
        values.put("key", "value");
        assertEquals("getAsString returns the string", "value", values.getAsString("key"));
    }

    public void testContentValuesGetAsStringInteger() {
        ContentValues values = new ContentValues();
        values.put("key", Integer.valueOf(42));
        assertEquals("getAsString converts an integer", "42", values.getAsString("key"));
    }

    public void testContentValuesGetAsStringMissing() {
        ContentValues values = new ContentValues();
        assertNull("getAsString is null when absent", values.getAsString("key"));
    }

    public void testContentValuesGetAsLong() {
        ContentValues values = new ContentValues();
        values.put("key", Long.valueOf(99L));
        assertEquals("getAsLong returns the long", Long.valueOf(99L), values.getAsLong("key"));
    }

    public void testContentValuesGetAsInteger() {
        ContentValues values = new ContentValues();
        values.put("key", Integer.valueOf(5));
        assertEquals("getAsInteger returns the integer", Integer.valueOf(5),
                values.getAsInteger("key"));
    }

    public void testContentValuesGetAsBoolean() {
        ContentValues values = new ContentValues();
        values.put("key", Boolean.TRUE);
        assertEquals("getAsBoolean returns the boolean", Boolean.TRUE,
                values.getAsBoolean("key"));
    }

    public void testContentValuesGetAsByteArrayMissing() {
        ContentValues values = new ContentValues();
        assertNull("getAsByteArray is null when absent", values.getAsByteArray("key"));
    }

    public void testContentValuesParcelRoundTrip() {
        ContentValues values = new ContentValues();
        values.put("s", "text");
        values.put("i", Integer.valueOf(42));
        values.put("l", Long.valueOf(42L));
        values.put("b", Boolean.TRUE);
        values.put("f", Float.valueOf(1.5f));
        values.put("d", Double.valueOf(2.5d));
        Parcel parcel = writeParcelable(values);
        ContentValues copy = ContentValues.CREATOR.createFromParcel(parcel);
        parcel.recycle();
        assertEquals("ContentValues survive parcel", values, copy);
    }

    // ------------------------------------------------------------------
    // UriMatcher
    // ------------------------------------------------------------------

    public void testUriMatcherInitialNoMatch() {
        UriMatcher matcher = new UriMatcher(UriMatcher.NO_MATCH);
        assertEquals("empty matcher returns NO_MATCH", UriMatcher.NO_MATCH,
                matcher.match(Uri.parse("content://com.example/doc")));
    }

    public void testUriMatcherExactMatch() {
        UriMatcher matcher = new UriMatcher(UriMatcher.NO_MATCH);
        matcher.addURI("com.example", "doc", 10);
        assertEquals("exact path matches", 10,
                matcher.match(Uri.parse("content://com.example/doc")));
    }

    public void testUriMatcherDifferentPath() {
        UriMatcher matcher = new UriMatcher(UriMatcher.NO_MATCH);
        matcher.addURI("com.example", "doc", 10);
        assertEquals("other path does not match", UriMatcher.NO_MATCH,
                matcher.match(Uri.parse("content://com.example/other")));
    }

    public void testUriMatcherDifferentAuthority() {
        UriMatcher matcher = new UriMatcher(UriMatcher.NO_MATCH);
        matcher.addURI("com.example", "doc", 10);
        assertEquals("other authority does not match", UriMatcher.NO_MATCH,
                matcher.match(Uri.parse("content://com.other/doc")));
    }

    public void testUriMatcherNumberWildcard() {
        UriMatcher matcher = new UriMatcher(UriMatcher.NO_MATCH);
        matcher.addURI("com.example", "item/#", 11);
        assertEquals("number wildcard matches digits", 11,
                matcher.match(Uri.parse("content://com.example/item/12")));
    }

    public void testUriMatcherNumberWildcardRejectsText() {
        UriMatcher matcher = new UriMatcher(UriMatcher.NO_MATCH);
        matcher.addURI("com.example", "item/#", 11);
        assertEquals("number wildcard rejects text", UriMatcher.NO_MATCH,
                matcher.match(Uri.parse("content://com.example/item/abc")));
    }

    public void testUriMatcherTextWildcard() {
        UriMatcher matcher = new UriMatcher(UriMatcher.NO_MATCH);
        matcher.addURI("com.example", "item/*", 12);
        assertEquals("text wildcard matches any segment", 12,
                matcher.match(Uri.parse("content://com.example/item/anything")));
    }

    public void testUriMatcherLeadingSlash() {
        UriMatcher matcher = new UriMatcher(UriMatcher.NO_MATCH);
        matcher.addURI("com.example", "/doc", 13);
        assertEquals("leading slash in addURI is ignored", 13,
                matcher.match(Uri.parse("content://com.example/doc")));
    }

    public void testUriMatcherIgnoresQuery() {
        UriMatcher matcher = new UriMatcher(UriMatcher.NO_MATCH);
        matcher.addURI("com.example", "doc", 14);
        assertEquals("query is not part of the match", 14,
                matcher.match(Uri.parse("content://com.example/doc?x=1")));
    }

    public void testUriMatcherNoAuthority() {
        UriMatcher matcher = new UriMatcher(UriMatcher.NO_MATCH);
        matcher.addURI("com.example", "doc", 15);
        assertEquals("uri without authority does not match", UriMatcher.NO_MATCH,
                matcher.match(Uri.parse("file:///doc")));
    }

    public void testUriMatcherNegativeCodeThrows() {
        UriMatcher matcher = new UriMatcher(UriMatcher.NO_MATCH);
        try {
            matcher.addURI("com.example", "doc", -1);
            fail("addURI should reject a negative code");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    // ------------------------------------------------------------------
    // DocumentsContract
    // ------------------------------------------------------------------

    public void testDocumentsBuildDocumentUri() {
        assertEquals("buildDocumentUri",
                "content://com.example/document/12",
                DocumentsContract.buildDocumentUri("com.example", "12").toString());
    }

    public void testDocumentsBuildDocumentUriId() {
        Uri uri = DocumentsContract.buildDocumentUri("com.example", "12");
        assertEquals("buildDocumentUri authority", "com.example", uri.getAuthority());
    }

    public void testDocumentsGetDocumentId() {
        Uri uri = DocumentsContract.buildDocumentUri("com.example", "12");
        assertEquals("getDocumentId returns the id", "12", DocumentsContract.getDocumentId(uri));
    }

    public void testDocumentsGetDocumentIdInvalidThrows() {
        try {
            DocumentsContract.getDocumentId(Uri.parse("content://com.example/root/12"));
            fail("getDocumentId should reject a root URI");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    public void testDocumentsBuildTreeDocumentUri() {
        assertEquals("buildTreeDocumentUri",
                "content://com.example/tree/12",
                DocumentsContract.buildTreeDocumentUri("com.example", "12").toString());
    }

    public void testDocumentsGetTreeDocumentId() {
        Uri uri = DocumentsContract.buildTreeDocumentUri("com.example", "12");
        assertEquals("getTreeDocumentId returns the id", "12",
                DocumentsContract.getTreeDocumentId(uri));
    }

    public void testDocumentsGetTreeDocumentIdInvalidThrows() {
        try {
            DocumentsContract.getTreeDocumentId(Uri.parse("content://com.example/document/12"));
            fail("getTreeDocumentId should reject a document URI");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    public void testDocumentsIsTreeUriTrue() {
        assertTrue("tree URI is a tree uri",
                DocumentsContract.isTreeUri(Uri.parse("content://com.example/tree/12")));
    }

    public void testDocumentsIsTreeUriFalse() {
        assertFalse("document URI is not a tree uri",
                DocumentsContract.isTreeUri(Uri.parse("content://com.example/document/12")));
    }

    public void testDocumentsIsTreeUriTooShort() {
        assertFalse("tree path alone is not a tree uri",
                DocumentsContract.isTreeUri(Uri.parse("content://com.example/tree")));
    }

    public void testDocumentsBuildDocumentUriUsingTree() {
        Uri tree = DocumentsContract.buildTreeDocumentUri("com.example", "12");
        Uri uri = DocumentsContract.buildDocumentUriUsingTree(tree, "24");
        assertEquals("buildDocumentUriUsingTree",
                "content://com.example/tree/12/document/24", uri.toString());
        assertEquals("document id under tree", "24", DocumentsContract.getDocumentId(uri));
    }

    public void testDocumentsBuildChildDocumentsUri() {
        assertEquals("buildChildDocumentsUri",
                "content://com.example/document/12/children",
                DocumentsContract.buildChildDocumentsUri("com.example", "12").toString());
    }

    public void testDocumentsBuildChildDocumentsUriUsingTree() {
        Uri tree = DocumentsContract.buildTreeDocumentUri("com.example", "12");
        assertEquals("buildChildDocumentsUriUsingTree",
                "content://com.example/tree/12/document/24/children",
                DocumentsContract.buildChildDocumentsUriUsingTree(tree, "24").toString());
    }

    public void testDocumentsBuildRootsUri() {
        assertEquals("buildRootsUri", "content://com.example/root",
                DocumentsContract.buildRootsUri("com.example").toString());
    }

    public void testDocumentsBuildRootUri() {
        assertEquals("buildRootUri", "content://com.example/root/root1",
                DocumentsContract.buildRootUri("com.example", "root1").toString());
    }

    public void testDocumentsGetRootId() {
        Uri uri = DocumentsContract.buildRootUri("com.example", "root1");
        assertEquals("getRootId returns the id", "root1", DocumentsContract.getRootId(uri));
    }

    public void testDocumentsGetRootIdInvalidThrows() {
        try {
            DocumentsContract.getRootId(Uri.parse("content://com.example/document/12"));
            fail("getRootId should reject a document URI");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    public void testDocumentsBuildSearchDocumentsUri() {
        Uri uri = DocumentsContract.buildSearchDocumentsUri("com.example", "root1", "pony");
        assertEquals("search uri path", "content://com.example/root/root1/search?query=pony",
                uri.toString());
    }

    public void testDocumentsGetSearchDocumentsQuery() {
        Uri uri = DocumentsContract.buildSearchDocumentsUri("com.example", "root1", "pony");
        assertEquals("getSearchDocumentsQuery returns the query", "pony",
                DocumentsContract.getSearchDocumentsQuery(uri));
    }

    public void testDocumentsGetSearchDocumentsQueryEncoded() {
        Uri uri = DocumentsContract.buildSearchDocumentsUri("com.example", "root1", "pony express");
        assertEquals("query is decoded", "pony express",
                DocumentsContract.getSearchDocumentsQuery(uri));
    }

    public void testDocumentsGetSearchDocumentsQueryMissing() {
        assertNull("missing query parameter is null",
                DocumentsContract.getSearchDocumentsQuery(Uri.parse("content://com.example/document/12")));
    }

    public void testDocumentsSetManageMode() {
        Uri uri = DocumentsContract.setManageMode(Uri.parse("content://com.example/document/12"));
        assertTrue("setManageMode enables manage mode", DocumentsContract.isManageMode(uri));
    }

    public void testDocumentsIsManageModeFalse() {
        assertFalse("manage mode is off by default",
                DocumentsContract.isManageMode(Uri.parse("content://com.example/document/12")));
    }

    public void testDocumentsIsRootUri() {
        // The Context argument is unused by the implementation.
        Uri uri = DocumentsContract.buildRootUri("com.example", "root1");
        assertTrue("root/uri is a root uri", DocumentsContract.isRootUri(null, uri));
    }

    public void testDocumentsIsRootUriWrongSize() {
        Uri uri = DocumentsContract.buildRootsUri("com.example");
        assertFalse("roots uri is not a root uri", DocumentsContract.isRootUri(null, uri));
    }

    public void testDocumentsIsRootsUri() {
        // The Context argument is unused by the implementation.
        Uri uri = DocumentsContract.buildRootsUri("com.example");
        assertTrue("roots uri is a roots uri", DocumentsContract.isRootsUri(null, uri));
    }

    public void testDocumentsIsRootsUriWrongSize() {
        Uri uri = DocumentsContract.buildRootUri("com.example", "root1");
        assertFalse("root uri is not a roots uri", DocumentsContract.isRootsUri(null, uri));
    }

    public void testDocumentsPathGetters() {
        DocumentsContract.Path path = new DocumentsContract.Path("root1",
                Arrays.asList("12", "24"));
        assertEquals("Path getRootId", "root1", path.getRootId());
        assertEquals("Path getPath", Arrays.asList("12", "24"), path.getPath());
    }

    public void testDocumentsPathEquals() {
        DocumentsContract.Path first = new DocumentsContract.Path("root1",
                Arrays.asList("12", "24"));
        DocumentsContract.Path second = new DocumentsContract.Path("root1",
                new ArrayList<String>(Arrays.asList("12", "24")));
        assertEquals("Paths with the same content are equal", first, second);
        assertEquals("equal Paths have the same hash", first.hashCode(), second.hashCode());
    }

    public void testDocumentsPathEqualsDifferentRoot() {
        DocumentsContract.Path first = new DocumentsContract.Path("root1", Arrays.asList("12"));
        DocumentsContract.Path second = new DocumentsContract.Path("root2", Arrays.asList("12"));
        assertFalse("different root ids are not equal", first.equals(second));
    }

    public void testDocumentsPathHashCode() {
        DocumentsContract.Path first = new DocumentsContract.Path("root1", Arrays.asList("12"));
        DocumentsContract.Path second = new DocumentsContract.Path("root1", Arrays.asList("12"));
        assertEquals("equal Paths have equal hash codes", first.hashCode(), second.hashCode());
    }

    public void testDocumentsPathEmptyThrows() {
        try {
            new DocumentsContract.Path("root1", new ArrayList<String>());
            fail("Path should reject an empty path");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    public void testDocumentsPathParcelRoundTrip() {
        DocumentsContract.Path path = new DocumentsContract.Path("root1",
                Arrays.asList("12", "24"));
        Parcel parcel = writeParcelable(path);
        DocumentsContract.Path copy = DocumentsContract.Path.CREATOR.createFromParcel(parcel);
        parcel.recycle();
        assertEquals("Path survives parcel", path, copy);
        assertEquals("Path root id survives parcel", "root1", copy.getRootId());
    }

    public void testDocumentsPathToString() {
        DocumentsContract.Path path = new DocumentsContract.Path("root1", Arrays.asList("12"));
        assertTrue("Path toString contains the root id", path.toString().contains("root1"));
        assertTrue("Path toString contains a path element", path.toString().contains("12"));
    }

    public void testDocumentsDocumentMimeTypeDir() {
        assertEquals("directory MIME type", "vnd.android.document/directory",
                DocumentsContract.Document.MIME_TYPE_DIR);
    }

    // ------------------------------------------------------------------
    // MediaStore
    // ------------------------------------------------------------------

    public void testMediaStoreAuthorityUriNotNull() {
        assertNotNull("MediaStore.AUTHORITY_URI is not null", MediaStore.AUTHORITY_URI);
    }

    public void testMediaStoreAuthorityUriScheme() {
        assertEquals("MediaStore.AUTHORITY_URI scheme", "content",
                MediaStore.AUTHORITY_URI.getScheme());
        assertEquals("MediaStore.AUTHORITY_URI authority", MediaStore.AUTHORITY,
                MediaStore.AUTHORITY_URI.getAuthority());
    }
}
