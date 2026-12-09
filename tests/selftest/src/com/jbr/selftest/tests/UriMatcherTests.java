package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import android.content.UriMatcher;
import android.net.Uri;

public class UriMatcherTests {

    private static final String AUTHORITY = "com.example";

    public void testNoMatchConstant() {
        assertEquals("NO_MATCH value", -1, UriMatcher.NO_MATCH);
    }

    public void testMatchExact() {
        UriMatcher matcher = new UriMatcher(UriMatcher.NO_MATCH);
        matcher.addURI(AUTHORITY, "people", 1);
        assertEquals("exact match", 1, matcher.match(Uri.parse("content://com.example/people")));
    }

    public void testMatchUnknownReturnsNoMatch() {
        UriMatcher matcher = new UriMatcher(UriMatcher.NO_MATCH);
        matcher.addURI(AUTHORITY, "people", 1);
        assertEquals("unknown path", UriMatcher.NO_MATCH, matcher.match(Uri.parse("content://com.example/other")));
    }

    public void testMatchAuthorityMismatch() {
        UriMatcher matcher = new UriMatcher(UriMatcher.NO_MATCH);
        matcher.addURI(AUTHORITY, "people", 1);
        assertEquals("other authority", UriMatcher.NO_MATCH, matcher.match(Uri.parse("content://other/people")));
    }

    public void testMatchNumericSegment() {
        UriMatcher matcher = new UriMatcher(UriMatcher.NO_MATCH);
        matcher.addURI(AUTHORITY, "people/#", 2);
        assertEquals("numeric segment", 2, matcher.match(Uri.parse("content://com.example/people/42")));
        assertEquals("non numeric segment", UriMatcher.NO_MATCH,
                matcher.match(Uri.parse("content://com.example/people/bob")));
    }

    public void testMatchWildcardSegment() {
        UriMatcher matcher = new UriMatcher(UriMatcher.NO_MATCH);
        matcher.addURI(AUTHORITY, "things/*", 3);
        assertEquals("wildcard numeric", 3, matcher.match(Uri.parse("content://com.example/things/42")));
        assertEquals("wildcard text", 3, matcher.match(Uri.parse("content://com.example/things/bob")));
    }

    public void testExactBeatsWildcard() {
        UriMatcher matcher = new UriMatcher(UriMatcher.NO_MATCH);
        matcher.addURI(AUTHORITY, "things/*", 3);
        matcher.addURI(AUTHORITY, "things/42", 4);
        assertEquals("exact wins", 4, matcher.match(Uri.parse("content://com.example/things/42")));
    }

    public void testLaterAddReplacesCode() {
        UriMatcher matcher = new UriMatcher(UriMatcher.NO_MATCH);
        matcher.addURI(AUTHORITY, "people", 1);
        matcher.addURI(AUTHORITY, "people", 5);
        assertEquals("last code wins", 5, matcher.match(Uri.parse("content://com.example/people")));
    }

    public void testMultiSegmentPath() {
        UriMatcher matcher = new UriMatcher(UriMatcher.NO_MATCH);
        matcher.addURI(AUTHORITY, "a/b/c", 7);
        assertEquals("three segments", 7, matcher.match(Uri.parse("content://com.example/a/b/c")));
    }

    public void testExtraSegmentNoMatch() {
        UriMatcher matcher = new UriMatcher(UriMatcher.NO_MATCH);
        matcher.addURI(AUTHORITY, "people", 1);
        assertEquals("extra segment", UriMatcher.NO_MATCH,
                matcher.match(Uri.parse("content://com.example/people/1")));
    }

    public void testTwoAuthorities() {
        UriMatcher matcher = new UriMatcher(UriMatcher.NO_MATCH);
        matcher.addURI("a.example", "x", 1);
        matcher.addURI("b.example", "x", 2);
        assertEquals("first authority", 1, matcher.match(Uri.parse("content://a.example/x")));
        assertEquals("second authority", 2, matcher.match(Uri.parse("content://b.example/x")));
    }
}
