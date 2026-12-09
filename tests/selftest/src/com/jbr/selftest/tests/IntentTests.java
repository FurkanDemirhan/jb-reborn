package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import android.content.ComponentName;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.os.Parcelable;

import java.io.Serializable;
import java.util.ArrayList;

public class IntentTests {

    private static final Uri HTTP_URI = Uri.parse("http://example.com/path?q=1");

    public void testNewIntentDefaults() {
        Intent intent = new Intent();
        assertNull("action of new Intent", intent.getAction());
        assertNull("data of new Intent", intent.getData());
        assertNull("type of new Intent", intent.getType());
        assertNull("component of new Intent", intent.getComponent());
        assertNull("package of new Intent", intent.getPackage());
        assertNull("categories of new Intent", intent.getCategories());
        assertNull("extras of new Intent", intent.getExtras());
        assertEquals("flags of new Intent", 0, intent.getFlags());
    }

    public void testNewIntentDataStringNull() {
        assertNull("dataString without data", new Intent().getDataString());
    }

    public void testActionConstructor() {
        Intent intent = new Intent(Intent.ACTION_VIEW);
        assertEquals("action", Intent.ACTION_VIEW, intent.getAction());
        assertNull("data of action Intent", intent.getData());
    }

    public void testActionDataConstructor() {
        Intent intent = new Intent(Intent.ACTION_VIEW, HTTP_URI);
        assertEquals("action", Intent.ACTION_VIEW, intent.getAction());
        assertEquals("data", HTTP_URI, intent.getData());
        assertNull("type with data only", intent.getType());
    }

    public void testCopyConstructorKeepsFilterFields() {
        Intent original = new Intent(Intent.ACTION_VIEW, HTTP_URI);
        original.addCategory("com.example.CAT");
        original.setComponent(new ComponentName("com.example", "com.example.Main"));
        Intent copy = new Intent(original);
        assertTrue("copy filterEquals original", copy.filterEquals(original));
        assertEquals("copy action", Intent.ACTION_VIEW, copy.getAction());
        assertEquals("copy data", HTTP_URI, copy.getData());
        assertEquals("copy component", original.getComponent(), copy.getComponent());
        assertTrue("copy category", copy.hasCategory("com.example.CAT"));
    }

    public void testSetDataClearsType() {
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setType("text/plain");
        intent.setData(Uri.parse("content://example/doc/1"));
        assertNull("type cleared by setData", intent.getType());
        assertEquals("data after setData", Uri.parse("content://example/doc/1"), intent.getData());
    }

    public void testSetTypeClearsData() {
        Intent intent = new Intent(Intent.ACTION_VIEW, HTTP_URI);
        intent.setType("text/html");
        assertNull("data cleared by setType", intent.getData());
        assertEquals("type after setType", "text/html", intent.getType());
    }

    public void testSetDataAndTypeKeepsBoth() {
        Intent intent = new Intent();
        Uri uri = Uri.parse("content://example/doc/2");
        intent.setDataAndType(uri, "image/png");
        assertEquals("data kept", uri, intent.getData());
        assertEquals("type kept", "image/png", intent.getType());
    }

    public void testGetScheme() {
        assertEquals("scheme from data", "http", new Intent(Intent.ACTION_VIEW, HTTP_URI).getScheme());
        assertNull("scheme without data", new Intent().getScheme());
    }

    public void testGetDataString() {
        assertEquals("dataString", HTTP_URI.toString(), new Intent(Intent.ACTION_VIEW, HTTP_URI).getDataString());
    }

    public void testAddCategory() {
        Intent intent = new Intent();
        intent.addCategory(Intent.CATEGORY_LAUNCHER);
        assertTrue("has launcher category", intent.hasCategory(Intent.CATEGORY_LAUNCHER));
        assertFalse("has other category", intent.hasCategory(Intent.CATEGORY_BROWSABLE));
        assertEquals("category count", 1, intent.getCategories().size());
    }

    public void testAddCategoryTwiceKeepsOne() {
        Intent intent = new Intent();
        intent.addCategory("com.example.CAT");
        intent.addCategory("com.example.CAT");
        assertEquals("duplicate category count", 1, intent.getCategories().size());
    }

    public void testRemoveCategory() {
        Intent intent = new Intent();
        intent.addCategory("cat.a");
        intent.addCategory("cat.b");
        intent.removeCategory("cat.a");
        assertFalse("removed category gone", intent.hasCategory("cat.a"));
        assertTrue("other category kept", intent.hasCategory("cat.b"));
    }

    public void testGetCategoriesNullWhenEmpty() {
        assertNull("categories without addCategory", new Intent().getCategories());
    }

    public void testSetComponent() {
        Intent intent = new Intent();
        ComponentName name = new ComponentName("com.example", "com.example.Main");
        intent.setComponent(name);
        assertEquals("component", name, intent.getComponent());
    }

    public void testSetPackage() {
        Intent intent = new Intent();
        intent.setPackage("com.example.pkg");
        assertEquals("package", "com.example.pkg", intent.getPackage());
    }

    public void testAddFlags() {
        Intent intent = new Intent();
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
        assertEquals("combined flags", Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP,
                intent.getFlags());
    }

    public void testSetFlagsReplaces() {
        Intent intent = new Intent();
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        intent.setFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        assertEquals("setFlags replaces", Intent.FLAG_GRANT_READ_URI_PERMISSION, intent.getFlags());
    }

    public void testFlagConstantsDistinct() {
        assertTrue("NEW_TASK differs from CLEAR_TOP",
                Intent.FLAG_ACTIVITY_NEW_TASK != Intent.FLAG_ACTIVITY_CLEAR_TOP);
    }

    public void testPutGetStringExtra() {
        Intent intent = new Intent();
        intent.putExtra("key", "value");
        assertEquals("string extra", "value", intent.getStringExtra("key"));
        assertTrue("has string extra", intent.hasExtra("key"));
    }

    public void testGetStringExtraMissing() {
        assertNull("missing string extra", new Intent().getStringExtra("missing"));
    }

    public void testPutGetIntExtra() {
        Intent intent = new Intent();
        intent.putExtra("n", 7);
        assertEquals("int extra", 7, intent.getIntExtra("n", 0));
        assertEquals("int extra default", 42, intent.getIntExtra("missing", 42));
    }

    public void testPutGetLongExtra() {
        Intent intent = new Intent();
        intent.putExtra("l", 1234567890123L);
        assertEquals("long extra", 1234567890123L, intent.getLongExtra("l", 0L));
        assertEquals("long extra default", 9L, intent.getLongExtra("missing", 9L));
    }

    public void testPutGetBooleanExtra() {
        Intent intent = new Intent();
        intent.putExtra("b", true);
        assertTrue("boolean extra", intent.getBooleanExtra("b", false));
        assertTrue("boolean extra default", intent.getBooleanExtra("missing", true));
    }

    public void testPutGetFloatExtra() {
        Intent intent = new Intent();
        intent.putExtra("f", 1.5f);
        assertEquals("float extra", 1.5f, intent.getFloatExtra("f", 0f), 0.0001f);
        assertEquals("float extra default", 2.5f, intent.getFloatExtra("missing", 2.5f), 0.0001f);
    }

    public void testPutGetDoubleExtra() {
        Intent intent = new Intent();
        intent.putExtra("d", 2.25d);
        assertEquals("double extra", 2.25d, intent.getDoubleExtra("d", 0d), 0.0001d);
        assertEquals("double extra default", 3.5d, intent.getDoubleExtra("missing", 3.5d), 0.0001d);
    }

    public void testPutGetShortExtra() {
        Intent intent = new Intent();
        intent.putExtra("s", (short) 3);
        assertEquals("short extra", (short) 3, intent.getShortExtra("s", (short) 0));
        assertEquals("short extra default", (short) 5, intent.getShortExtra("missing", (short) 5));
    }

    public void testPutGetByteExtra() {
        Intent intent = new Intent();
        intent.putExtra("y", (byte) 4);
        assertEquals("byte extra", (byte) 4, intent.getByteExtra("y", (byte) 0));
        assertEquals("byte extra default", (byte) 6, intent.getByteExtra("missing", (byte) 6));
    }

    public void testPutGetCharExtra() {
        Intent intent = new Intent();
        intent.putExtra("c", 'x');
        assertEquals("char extra", 'x', intent.getCharExtra("c", 'y'));
        assertEquals("char extra default", 'd', intent.getCharExtra("missing", 'd'));
    }

    public void testPutGetCharSequenceExtra() {
        Intent intent = new Intent();
        CharSequence value = "hello";
        intent.putExtra("cs", value);
        assertEquals("charsequence extra", "hello", intent.getCharSequenceExtra("cs"));
    }

    public void testPutGetParcelableExtra() {
        Intent intent = new Intent();
        Uri uri = Uri.parse("content://example/item/1");
        intent.putExtra("uri", uri);
        Parcelable out = intent.getParcelableExtra("uri");
        assertEquals("parcelable extra", uri, out);
    }

    public void testPutGetBundleExtra() {
        Intent intent = new Intent();
        Bundle bundle = new Bundle();
        bundle.putString("inner", "value");
        intent.putExtra("bundle", bundle);
        Bundle out = intent.getBundleExtra("bundle");
        assertNotNull("bundle extra", out);
        assertEquals("bundle content", "value", out.getString("inner"));
    }

    public void testPutGetSerializableExtra() {
        Intent intent = new Intent();
        intent.putExtra("ser", (Serializable) "text");
        Serializable out = intent.getSerializableExtra("ser");
        assertEquals("serializable extra", "text", out);
    }

    public void testPutGetStringArrayExtra() {
        Intent intent = new Intent();
        intent.putExtra("arr", new String[] { "a", "b" });
        String[] out = intent.getStringArrayExtra("arr");
        assertNotNull("string array", out);
        assertEquals("string array length", 2, out.length);
        assertEquals("string array first", "a", out[0]);
    }

    public void testPutGetIntArrayExtra() {
        Intent intent = new Intent();
        intent.putExtra("ia", new int[] { 1, 2 });
        int[] out = intent.getIntArrayExtra("ia");
        assertNotNull("int array", out);
        assertEquals("int array length", 2, out.length);
        assertEquals("int array first", 1, out[0]);
    }

    public void testPutGetStringArrayListExtra() {
        Intent intent = new Intent();
        ArrayList<String> list = new ArrayList<String>();
        list.add("one");
        list.add("two");
        intent.putStringArrayListExtra("sl", list);
        ArrayList<String> out = intent.getStringArrayListExtra("sl");
        assertEquals("string list", list, out);
    }

    public void testPutGetIntegerArrayListExtra() {
        Intent intent = new Intent();
        ArrayList<Integer> list = new ArrayList<Integer>();
        list.add(Integer.valueOf(1));
        intent.putIntegerArrayListExtra("il", list);
        ArrayList<Integer> out = intent.getIntegerArrayListExtra("il");
        assertEquals("integer list", list, out);
    }

    public void testPutGetCharSequenceArrayListExtra() {
        Intent intent = new Intent();
        ArrayList<CharSequence> list = new ArrayList<CharSequence>();
        list.add("one");
        intent.putCharSequenceArrayListExtra("cl", list);
        ArrayList<CharSequence> out = intent.getCharSequenceArrayListExtra("cl");
        assertEquals("charsequence list", list, out);
    }

    public void testPutGetParcelableArrayListExtra() {
        Intent intent = new Intent();
        ArrayList<Uri> list = new ArrayList<Uri>();
        list.add(Uri.parse("content://a/1"));
        intent.putParcelableArrayListExtra("pl", list);
        Object raw = intent.getParcelableArrayListExtra("pl");
        assertTrue("parcelable list type", raw instanceof ArrayList);
        ArrayList<?> out = (ArrayList<?>) raw;
        assertEquals("parcelable list size", 1, out.size());
        assertEquals("parcelable list item", list.get(0), out.get(0));
    }

    public void testHasExtraFalse() {
        assertFalse("has extra without extras", new Intent().hasExtra("anything"));
    }

    public void testRemoveExtra() {
        Intent intent = new Intent();
        intent.putExtra("k", "v");
        intent.removeExtra("k");
        assertFalse("extra removed", intent.hasExtra("k"));
        assertNull("extra value removed", intent.getStringExtra("k"));
    }

    public void testPutExtraNullValue() {
        Intent intent = new Intent();
        intent.putExtra("k", (String) null);
        assertTrue("null extra key present", intent.hasExtra("k"));
        assertNull("null extra value", intent.getStringExtra("k"));
    }

    public void testReplaceExtrasBundle() {
        Intent intent = new Intent();
        intent.putExtra("old", "1");
        Bundle bundle = new Bundle();
        bundle.putString("new", "2");
        intent.replaceExtras(bundle);
        assertFalse("old extra gone", intent.hasExtra("old"));
        assertEquals("new extra", "2", intent.getStringExtra("new"));
    }

    public void testReplaceExtrasIntent() {
        Intent intent = new Intent();
        intent.putExtra("old", "1");
        Intent other = new Intent();
        other.putExtra("new", "2");
        intent.replaceExtras(other);
        assertFalse("old extra gone", intent.hasExtra("old"));
        assertEquals("new extra", "2", intent.getStringExtra("new"));
    }

    public void testPutExtrasBundleMerges() {
        Intent intent = new Intent();
        intent.putExtra("a", "1");
        Bundle bundle = new Bundle();
        bundle.putString("b", "2");
        intent.putExtras(bundle);
        assertEquals("existing extra kept", "1", intent.getStringExtra("a"));
        assertEquals("bundle extra added", "2", intent.getStringExtra("b"));
    }

    public void testPutExtrasIntentMerges() {
        Intent intent = new Intent();
        intent.putExtra("a", "1");
        Intent other = new Intent();
        other.putExtra("b", "2");
        intent.putExtras(other);
        assertEquals("existing extra kept", "1", intent.getStringExtra("a"));
        assertEquals("other extra added", "2", intent.getStringExtra("b"));
    }

    public void testGetExtrasContainsValues() {
        Intent intent = new Intent();
        intent.putExtra("s", "x");
        intent.putExtra("i", 3);
        Bundle extras = intent.getExtras();
        assertNotNull("extras bundle", extras);
        assertEquals("extras string", "x", extras.getString("s"));
        assertEquals("extras int", 3, extras.getInt("i"));
    }

    public void testFilterEqualsSameFields() {
        Intent a = new Intent(Intent.ACTION_VIEW, HTTP_URI);
        Intent b = new Intent(Intent.ACTION_VIEW, HTTP_URI);
        assertTrue("same filter fields", a.filterEquals(b));
    }

    public void testFilterEqualsIgnoresExtrasAndFlags() {
        Intent a = new Intent(Intent.ACTION_VIEW, HTTP_URI);
        Intent b = new Intent(Intent.ACTION_VIEW, HTTP_URI);
        a.putExtra("x", 1);
        b.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        assertTrue("extras and flags ignored", a.filterEquals(b));
    }

    public void testFilterEqualsDifferentAction() {
        Intent a = new Intent(Intent.ACTION_VIEW, HTTP_URI);
        Intent b = new Intent(Intent.ACTION_SEND, HTTP_URI);
        assertFalse("different action", a.filterEquals(b));
    }

    public void testFilterEqualsDifferentData() {
        Intent a = new Intent(Intent.ACTION_VIEW, Uri.parse("http://a.example/"));
        Intent b = new Intent(Intent.ACTION_VIEW, Uri.parse("http://b.example/"));
        assertFalse("different data", a.filterEquals(b));
    }

    public void testFilterEqualsDifferentType() {
        Intent a = new Intent();
        a.setType("text/plain");
        Intent b = new Intent();
        b.setType("text/html");
        assertFalse("different type", a.filterEquals(b));
    }

    public void testFilterEqualsDifferentComponent() {
        Intent a = new Intent();
        a.setComponent(new ComponentName("p", "p.A"));
        Intent b = new Intent();
        b.setComponent(new ComponentName("p", "p.B"));
        assertFalse("different component", a.filterEquals(b));
    }

    public void testFilterEqualsDifferentPackage() {
        Intent a = new Intent();
        a.setPackage("com.a");
        Intent b = new Intent();
        b.setPackage("com.b");
        assertFalse("different package", a.filterEquals(b));
    }

    public void testFilterEqualsDifferentCategories() {
        Intent a = new Intent();
        a.addCategory("cat.a");
        Intent b = new Intent();
        b.addCategory("cat.b");
        assertFalse("different categories", a.filterEquals(b));
    }

    public void testFilterEqualsCategoryOrderIgnored() {
        Intent a = new Intent();
        a.addCategory("cat.x");
        a.addCategory("cat.y");
        Intent b = new Intent();
        b.addCategory("cat.y");
        b.addCategory("cat.x");
        assertTrue("category order ignored", a.filterEquals(b));
    }

    public void testFilterEqualsNull() {
        assertFalse("filterEquals null", new Intent().filterEquals(null));
    }

    public void testFilterHashCode() {
        Intent a = new Intent(Intent.ACTION_VIEW, HTTP_URI);
        Intent b = new Intent(Intent.ACTION_VIEW, HTTP_URI);
        assertEquals("filter hash code", a.filterHashCode(), b.filterHashCode());
    }

    public void testCloneKeepsFilterFields() {
        Intent intent = new Intent(Intent.ACTION_VIEW, HTTP_URI);
        intent.addCategory("cat");
        intent.setComponent(new ComponentName("p", "p.C"));
        Intent copy = (Intent) intent.clone();
        assertFalse("clone is a new object", copy == intent);
        assertTrue("clone filterEquals", copy.filterEquals(intent));
        assertEquals("clone component", intent.getComponent(), copy.getComponent());
        assertEquals("clone category count", 1, copy.getCategories().size());
    }

    public void testToUriStartsWithIntentScheme() {
        Intent intent = new Intent(Intent.ACTION_VIEW, HTTP_URI);
        String encoded = intent.toUri(Intent.URI_INTENT_SCHEME);
        assertNotNull("toUri result", encoded);
        assertTrue("intent scheme prefix", encoded.startsWith("intent:"));
    }

    public void testToUriRoundTripActionAndData() throws Exception {
        Intent intent = new Intent(Intent.ACTION_VIEW, HTTP_URI);
        String encoded = intent.toUri(Intent.URI_INTENT_SCHEME);
        Intent parsed = Intent.parseUri(encoded, Intent.URI_INTENT_SCHEME);
        assertTrue("round trip filterEquals", parsed.filterEquals(intent));
        assertEquals("round trip data", HTTP_URI, parsed.getData());
    }

    public void testToUriRoundTripType() throws Exception {
        Intent intent = new Intent();
        intent.setType("text/plain");
        String encoded = intent.toUri(Intent.URI_INTENT_SCHEME);
        Intent parsed = Intent.parseUri(encoded, Intent.URI_INTENT_SCHEME);
        assertEquals("round trip type", "text/plain", parsed.getType());
        // Android defaults a missing action to ACTION_VIEW when parsing an intent: URI
        assertEquals("round trip action default", Intent.ACTION_VIEW, parsed.getAction());
    }

    public void testToUriRoundTripComponent() throws Exception {
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setComponent(new ComponentName("com.example", "com.example.Main"));
        String encoded = intent.toUri(Intent.URI_INTENT_SCHEME);
        Intent parsed = Intent.parseUri(encoded, Intent.URI_INTENT_SCHEME);
        assertEquals("round trip component", intent.getComponent(), parsed.getComponent());
    }

    public void testToUriRoundTripPackage() throws Exception {
        Intent intent = new Intent(Intent.ACTION_VIEW);
        intent.setPackage("com.example.pkg");
        String encoded = intent.toUri(Intent.URI_INTENT_SCHEME);
        Intent parsed = Intent.parseUri(encoded, Intent.URI_INTENT_SCHEME);
        assertEquals("round trip package", "com.example.pkg", parsed.getPackage());
    }

    public void testToUriRoundTripCategory() throws Exception {
        Intent intent = new Intent();
        intent.addCategory("com.example.CAT");
        String encoded = intent.toUri(Intent.URI_INTENT_SCHEME);
        Intent parsed = Intent.parseUri(encoded, Intent.URI_INTENT_SCHEME);
        assertTrue("round trip category", parsed.hasCategory("com.example.CAT"));
    }

    public void testParseUriPlainData() throws Exception {
        Intent parsed = Intent.parseUri("http://example.com/a", 0);
        assertEquals("parsed data", Uri.parse("http://example.com/a"), parsed.getData());
    }

    public void testParseUriIntentSchemeAction() throws Exception {
        Intent parsed = Intent.parseUri("intent:#Intent;action=android.intent.action.VIEW;end",
                Intent.URI_INTENT_SCHEME);
        assertEquals("parsed action", Intent.ACTION_VIEW, parsed.getAction());
        assertNull("parsed data", parsed.getData());
    }

    public void testParseUriIntentSchemeData() throws Exception {
        Intent parsed = Intent.parseUri("intent:http://example.com/x#Intent;end", Intent.URI_INTENT_SCHEME);
        assertEquals("parsed data", Uri.parse("http://example.com/x"), parsed.getData());
    }

    public void testToStringContainsAction() {
        Intent intent = new Intent("com.example.ACTION");
        assertTrue("toString contains action", intent.toString().contains("com.example.ACTION"));
    }
}
