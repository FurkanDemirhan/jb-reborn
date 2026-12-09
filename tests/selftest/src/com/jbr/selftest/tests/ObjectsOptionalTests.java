package com.jbr.selftest.tests;

import java.util.Arrays;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;

import static com.jbr.selftest.JbrCheck.*;

/**
 * Self tests for java.util.Objects and java.util.Optional basics.
 */
public class ObjectsOptionalTests {

    public void testObjectsEqualsBothNull() {
        assertTrue("null equals null", Objects.equals(null, null));
    }

    public void testObjectsEqualsSameValue() {
        assertTrue("equal strings", Objects.equals("a", "a"));
    }

    public void testObjectsEqualsNullFirst() {
        assertFalse("null vs a", Objects.equals(null, "a"));
    }

    public void testObjectsEqualsNullSecond() {
        assertFalse("a vs null", Objects.equals("a", null));
    }

    public void testObjectsHashCodeNull() {
        assertEquals("null hashCode is 0", 0, Objects.hashCode(null));
    }

    public void testObjectsHashCodeValue() {
        assertEquals("value hashCode", "a".hashCode(), Objects.hashCode("a"));
    }

    public void testObjectsToStringNull() {
        assertEquals("null becomes \"null\"", "null", Objects.toString(null));
    }

    public void testObjectsToStringNullDefault() {
        assertEquals("null uses the default", "x", Objects.toString(null, "x"));
    }

    public void testObjectsToStringValue() {
        assertEquals("value wins over the default", "a", Objects.toString("a", "x"));
    }

    public void testObjectsHashMatchesArraysHashCode() {
        assertEquals("hash matches Arrays.hashCode", Arrays.hashCode(new Object[] { "a", "b" }),
                Objects.hash("a", "b"));
    }

    public void testObjectsRequireNonNullReturns() {
        assertEquals("returns the value", "a", Objects.requireNonNull("a"));
    }

    public void testObjectsRequireNonNullThrows() {
        assertThrows("null rejected", NullPointerException.class,
                new Block() { public void run() { Objects.requireNonNull(null); } });
    }

    public void testObjectsRequireNonNullWithMessageThrows() {
        assertThrows("null rejected with message", NullPointerException.class,
                new Block() { public void run() { Objects.requireNonNull(null, "must not be null"); } });
    }

    public void testOptionalOfGet() {
        assertEquals("value", "a", Optional.of("a").get());
    }

    public void testOptionalOfNullThrows() {
        assertThrows("of(null) rejected", NullPointerException.class,
                new Block() { public void run() { Optional.of(null); } });
    }

    public void testOptionalEmptyNotPresent() {
        assertFalse("empty has no value", Optional.empty().isPresent());
    }

    public void testOptionalOfNullableNull() {
        assertFalse("ofNullable(null) is empty", Optional.ofNullable(null).isPresent());
    }

    public void testOptionalOfNullableValue() {
        assertTrue("ofNullable(a) is present", Optional.ofNullable("a").isPresent());
    }

    public void testOptionalOrElse() {
        assertEquals("orElse on empty", "x", Optional.empty().orElse("x"));
    }

    public void testOptionalOrElsePresent() {
        assertEquals("orElse on present", "a", Optional.of("a").orElse("x"));
    }

    public void testOptionalOrElseGet() {
        assertEquals("orElseGet on present", "a", Optional.of("a").orElseGet(() -> "x"));
    }

    public void testOptionalMap() {
        assertEquals("mapped", "a!", Optional.of("a").map(s -> s + "!").get());
    }

    public void testOptionalMapToNullBecomesEmpty() {
        assertFalse("map to null is empty", Optional.of("a").map(s -> (String) null).isPresent());
    }

    public void testOptionalFlatMap() {
        assertEquals("flatMap value", "a!", Optional.of("a").flatMap(s -> Optional.of(s + "!")).get());
    }

    public void testOptionalFilterRejects() {
        assertFalse("filtered out", Optional.of("a").filter(s -> s.isEmpty()).isPresent());
    }

    public void testOptionalFilterKeeps() {
        assertTrue("kept", Optional.of("a").filter(s -> s.length() == 1).isPresent());
    }

    public void testOptionalEquals() {
        assertEquals("equal optionals", Optional.of("a"), Optional.of("a"));
        assertEquals("empty optionals equal", Optional.empty(), Optional.ofNullable(null));
    }

    public void testOptionalHashCode() {
        assertEquals("hash of the value", "a".hashCode(), Optional.of("a").hashCode());
        assertEquals("hash of empty", 0, Optional.empty().hashCode());
    }

    public void testOptionalToString() {
        assertEquals("present toString", "Optional[a]", Optional.of("a").toString());
        assertEquals("empty toString", "Optional.empty", Optional.empty().toString());
    }

    public void testOptionalIfPresent() {
        final StringBuilder sb = new StringBuilder();
        Optional.of("a").ifPresent(s -> sb.append(s));
        assertEquals("consumer called", "a", sb.toString());
    }

    public void testOptionalIfPresentNotCalledForEmpty() {
        final StringBuilder sb = new StringBuilder();
        Optional.<String>empty().ifPresent(s -> sb.append(s));
        assertEquals("consumer not called", "", sb.toString());
    }

    public void testOptionalGetOnEmptyThrows() {
        assertThrows("get on empty", NoSuchElementException.class,
                new Block() { public void run() { Optional.empty().get(); } });
    }
}
