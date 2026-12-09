package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import android.content.IntentFilter;
import android.net.Uri;
import android.os.Parcel;
import android.os.PatternMatcher;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

public class IntentFilterTests {

    private static final String ACTION = "com.example.ACTION";
    private static final String AUTHORITY = "example.com";

    private static IntentFilter filterWithAction() {
        IntentFilter filter = new IntentFilter();
        filter.addAction(ACTION);
        return filter;
    }


    public void testAddAction() {
        IntentFilter filter = new IntentFilter();
        filter.addAction(ACTION);
        assertEquals("action count", 1, filter.countActions());
        assertEquals("first action", ACTION, filter.getAction(0));
        assertTrue("has action", filter.hasAction(ACTION));
        assertFalse("has other action", filter.hasAction("other"));
    }

    public void testAddActionsKeepOrder() {
        IntentFilter filter = new IntentFilter();
        filter.addAction("a");
        filter.addAction("b");
        assertEquals("action 0", "a", filter.getAction(0));
        assertEquals("action 1", "b", filter.getAction(1));
    }

    public void testAddCategory() {
        IntentFilter filter = new IntentFilter();
        filter.addCategory("com.example.CAT");
        assertTrue("has category", filter.hasCategory("com.example.CAT"));
        assertEquals("category count", 1, filter.countCategories());
        assertEquals("first category", "com.example.CAT", filter.getCategory(0));
    }

    public void testAddDataScheme() {
        IntentFilter filter = new IntentFilter();
        filter.addDataScheme("http");
        assertEquals("scheme count", 1, filter.countDataSchemes());
        assertEquals("first scheme", "http", filter.getDataScheme(0));
    }

    public void testAddDataAuthorityHost() {
        IntentFilter filter = new IntentFilter();
        filter.addDataAuthority(AUTHORITY, null);
        assertEquals("authority count", 1, filter.countDataAuthorities());
        assertEquals("authority host", AUTHORITY, filter.getDataAuthority(0).getHost());
        assertEquals("authority port", -1, filter.getDataAuthority(0).getPort());
    }

    public void testAddDataAuthorityWithPort() {
        IntentFilter filter = new IntentFilter();
        filter.addDataAuthority(AUTHORITY, "8080");
        assertEquals("authority port", 8080, filter.getDataAuthority(0).getPort());
    }

    public void testAddDataPathLiteral() {
        IntentFilter filter = new IntentFilter();
        filter.addDataPath("/foo", PatternMatcher.PATTERN_LITERAL);
        assertEquals("path count", 1, filter.countDataPaths());
        assertEquals("path", "/foo", filter.getDataPath(0).getPath());
        assertEquals("path type", PatternMatcher.PATTERN_LITERAL, filter.getDataPath(0).getType());
    }

    public void testAddDataPathPrefix() {
        IntentFilter filter = new IntentFilter();
        filter.addDataPath("/foo", PatternMatcher.PATTERN_PREFIX);
        assertEquals("path type", PatternMatcher.PATTERN_PREFIX, filter.getDataPath(0).getType());
    }


    public void testMatchAction() {
        IntentFilter filter = filterWithAction();
        assertTrue("match action", filter.matchAction(ACTION));
        assertFalse("match other action", filter.matchAction("other"));
    }


    public void testMatchDataScheme() {
        IntentFilter filter = filterWithAction();
        filter.addDataScheme("http");
        assertTrue("http scheme matches",
                filter.matchData(null, "http", Uri.parse("http://example.com/")) >= 0);
        assertFalse("https scheme does not match",
                filter.matchData(null, "https", Uri.parse("https://example.com/")) >= 0);
    }



    public void testMatchDataAuthority() {
        IntentFilter filter = filterWithAction();
        filter.addDataScheme("http");
        filter.addDataAuthority(AUTHORITY, null);
        assertTrue("authority matches",
                filter.matchData(null, "http", Uri.parse("http://example.com/x")) >= 0);
    }

    public void testMatchDataAuthorityMismatch() {
        IntentFilter filter = filterWithAction();
        filter.addDataScheme("http");
        filter.addDataAuthority(AUTHORITY, null);
        assertFalse("other authority does not match",
                filter.matchData(null, "http", Uri.parse("http://other.example/x")) >= 0);
    }

    public void testMatchDataAuthorityPortMismatch() {
        IntentFilter filter = filterWithAction();
        filter.addDataScheme("http");
        filter.addDataAuthority(AUTHORITY, "8080");
        assertFalse("other port does not match",
                filter.matchData(null, "http", Uri.parse("http://example.com:9090/x")) >= 0);
    }

    public void testMatchDataPathPrefix() {
        IntentFilter filter = filterWithAction();
        filter.addDataScheme("http");
        filter.addDataAuthority(AUTHORITY, null);
        filter.addDataPath("/foo", PatternMatcher.PATTERN_PREFIX);
        assertTrue("path prefix matches",
                filter.matchData(null, "http", Uri.parse("http://example.com/foo/bar")) >= 0);
    }

    public void testMatchDataPathMismatch() {
        IntentFilter filter = filterWithAction();
        filter.addDataScheme("http");
        filter.addDataAuthority(AUTHORITY, null);
        filter.addDataPath("/foo", PatternMatcher.PATTERN_PREFIX);
        assertFalse("other path does not match",
                filter.matchData(null, "http", Uri.parse("http://example.com/bar")) >= 0);
    }

    public void testMatchCategoriesAllMatch() {
        IntentFilter filter = new IntentFilter();
        filter.addCategory("cat");
        Set<String> categories = new HashSet<String>();
        categories.add("cat");
        assertNull("all categories known", filter.matchCategories(categories));
    }

    public void testMatchCategoriesReturnsMissing() {
        IntentFilter filter = new IntentFilter();
        filter.addCategory("cat");
        Set<String> categories = new HashSet<String>(Arrays.asList("cat", "other"));
        assertEquals("missing category returned", "other", filter.matchCategories(categories));
    }

    public void testMatchCategoriesNoFilterCategories() {
        IntentFilter filter = new IntentFilter();
        Set<String> categories = new HashSet<String>();
        categories.add("x");
        assertEquals("first category returned", "x", filter.matchCategories(categories));
    }

    public void testMatchCategoriesNull() {
        IntentFilter filter = new IntentFilter();
        assertNull("null categories", filter.matchCategories(null));
    }

    public void testPriority() {
        IntentFilter filter = new IntentFilter();
        filter.setPriority(10);
        assertEquals("priority", 10, filter.getPriority());
    }

}
