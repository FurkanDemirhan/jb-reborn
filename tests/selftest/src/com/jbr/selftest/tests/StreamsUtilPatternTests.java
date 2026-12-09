package com.jbr.selftest.tests;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;
import java.util.stream.Stream;

import static com.jbr.selftest.JbrCheck.*;

/**
 * Tests for the public API of java.util.regex.Pattern, with the focus on the
 * stream helper Pattern.splitAsStream (StreamsUtil area, made real in A51).
 */
public class StreamsUtilPatternTests {

    private static String[] collect(Stream<String> stream) {
        Object[] objects = stream.toArray();
        String[] result = new String[objects.length];
        for (int i = 0; i < objects.length; i++) {
            result[i] = (String) objects[i];
        }
        return result;
    }

    private static String[] splitStream(String regex, String input) {
        return collect(Pattern.compile(regex).splitAsStream(input));
    }

    private static void assertElements(String msg, String[] expected, String[] actual) {
        assertEquals(msg + " length", (long) expected.length, (long) actual.length);
        for (int i = 0; i < expected.length; i++) {
            assertEquals(msg + " [" + i + "]", expected[i], actual[i]);
        }
    }

    // ---------------------------------------------------------------- splitAsStream

    public void testSplitAsStreamOnComma() {
        assertElements("splitAsStream on comma", new String[] {"a", "b", "c"}, splitStream(",", "a,b,c"));
    }

    public void testSplitAsStreamNoMatchKeepsWholeInput() {
        assertElements("splitAsStream without match", new String[] {"abc"}, splitStream(",", "abc"));
    }

    public void testSplitAsStreamLeadingSeparator() {
        assertElements("splitAsStream leading separator", new String[] {"", "a"}, splitStream(",", ",a"));
    }

    public void testSplitAsStreamConsecutiveSeparators() {
        assertElements("splitAsStream consecutive separators",
                new String[] {"a", "", "b"}, splitStream(",", "a,,b"));
    }

    public void testSplitAsStreamMulticharSeparator() {
        assertElements("splitAsStream on ::", new String[] {"a", "b", "c"}, splitStream("::", "a::b::c"));
    }

    public void testSplitAsStreamRegexSeparator() {
        assertElements("splitAsStream on \\d+", new String[] {"a", "b", "c"}, splitStream("\\d+", "a1b22c"));
    }

    public void testSplitAsStreamCapturingGroupNotIncluded() {
        assertElements("splitAsStream drops captured group", new String[] {"a", "b"}, splitStream("(,)", "a,b"));
    }

    public void testSplitAsStreamAlternation() {
        assertElements("splitAsStream on x|y", new String[] {"a", "b", "c"}, splitStream("x|y", "axbyc"));
    }

    public void testSplitAsStreamWithQuantifier() {
        assertElements("splitAsStream on a+", new String[] {"x", "y"}, splitStream("a+", "xaaay"));
    }

    public void testSplitAsStreamLiteralFlag() {
        String[] parts = collect(Pattern.compile(".", Pattern.LITERAL).splitAsStream("a.b.c"));
        assertElements("splitAsStream LITERAL dot", new String[] {"a", "b", "c"}, parts);
    }

    public void testSplitAsStreamCaseInsensitiveFlag() {
        String[] parts = collect(Pattern.compile("x", Pattern.CASE_INSENSITIVE).splitAsStream("aXbxc"));
        assertElements("splitAsStream CASE_INSENSITIVE", new String[] {"a", "b", "c"}, parts);
    }

    public void testSplitAsStreamWhitespace() {
        assertElements("splitAsStream on \\s+", new String[] {"", "a", "b"}, splitStream("\\s+", " a  b"));
    }

    public void testSplitAsStreamSingleToken() {
        assertElements("splitAsStream single token", new String[] {"token"}, splitStream(";", "token"));
    }

    public void testSplitAsStreamCount() {
        assertEquals("splitAsStream count", 3L, Pattern.compile(",").splitAsStream("a,b,c").count());
    }

    public void testSplitAsStreamLimit() {
        assertElements("splitAsStream limit(2)", new String[] {"a", "b"},
                collect(Pattern.compile(",").splitAsStream("a,b,c").limit(2)));
    }

    public void testSplitAsStreamSkip() {
        assertElements("splitAsStream skip(1)", new String[] {"b", "c"},
                collect(Pattern.compile(",").splitAsStream("a,b,c").skip(1)));
    }

    public void testSplitAsStreamFilter() {
        assertElements("splitAsStream filter length 2", new String[] {"aa", "cc"},
                collect(Pattern.compile(",").splitAsStream("aa,b,cc").filter(s -> s.length() == 2)));
    }

    public void testSplitAsStreamMap() {
        assertElements("splitAsStream map append !", new String[] {"a!", "b!"},
                collect(Pattern.compile(",").splitAsStream("a,b").map(s -> s + "!")));
    }

    public void testSplitAsStreamDistinct() {
        assertElements("splitAsStream distinct", new String[] {"a", "b"},
                collect(Pattern.compile(",").splitAsStream("a,b,a").distinct()));
    }

    public void testSplitAsStreamSorted() {
        assertElements("splitAsStream sorted", new String[] {"a", "b", "c"},
                collect(Pattern.compile(",").splitAsStream("b,a,c").sorted()));
    }

    public void testSplitAsStreamAnyMatch() {
        assertTrue("splitAsStream anyMatch b", Pattern.compile(",").splitAsStream("a,b,c").anyMatch(s -> s.equals("b")));
    }

    public void testSplitAsStreamNoneMatch() {
        assertTrue("splitAsStream noneMatch z", Pattern.compile(",").splitAsStream("a,b,c").noneMatch(s -> s.equals("z")));
    }

    public void testSplitAsStreamAllMatch() {
        assertTrue("splitAsStream allMatch length 1", Pattern.compile(",").splitAsStream("a,b,c").allMatch(s -> s.length() == 1));
    }

    public void testSplitAsStreamFindFirst() {
        assertEquals("splitAsStream findFirst", "a", Pattern.compile(",").splitAsStream("a,b").findFirst().get());
    }

    public void testSplitAsStreamElementsAreStrings() {
        Object[] objects = Pattern.compile(",").splitAsStream("a,b").toArray();
        assertEquals("splitAsStream element count", 2L, (long) objects.length);
        assertTrue("splitAsStream element type", objects[0] instanceof String);
        assertEquals("splitAsStream element value", "a", objects[0]);
    }

    public void testSplitAsStreamAcceptsCharSequence() {
        StringBuilder input = new StringBuilder("a,b");
        assertElements("splitAsStream accepts StringBuilder", new String[] {"a", "b"},
                collect(Pattern.compile(",").splitAsStream(input)));
    }

    public void testSplitAsStreamAgreesWithSplit() {
        Pattern p = Pattern.compile(",");
        assertElements("splitAsStream equals split (a,b,c)", p.split("a,b,c"), collect(p.splitAsStream("a,b,c")));
    }

    public void testSplitAsStreamAgreesWithSplitLeadingEmpty() {
        Pattern p = Pattern.compile(",");
        assertElements("splitAsStream equals split (,a,,b)", p.split(",a,,b"), collect(p.splitAsStream(",a,,b")));
    }

    // ---------------------------------------------------------------- Pattern.split

    public void testSplitDefaultLimitDropsTrailingEmpty() {
        String[] parts = Pattern.compile(",").split("a,b,,");
        assertEquals("split limit 0 length", 2L, (long) parts.length);
        assertEquals("split limit 0 first", "a", parts[0]);
        assertEquals("split limit 0 second", "b", parts[1]);
    }

    public void testSplitZeroLimitDropsTrailingEmpty() {
        String[] parts = Pattern.compile(",").split("a,b,", 0);
        assertEquals("split limit 0 explicit length", 2L, (long) parts.length);
    }

    public void testSplitNegativeLimitKeepsTrailingEmpty() {
        String[] parts = Pattern.compile(",").split("a,b,,", -1);
        assertEquals("split limit -1 length", 4L, (long) parts.length);
        assertEquals("split limit -1 [0]", "a", parts[0]);
        assertEquals("split limit -1 [1]", "b", parts[1]);
        assertEquals("split limit -1 [2]", "", parts[2]);
        assertEquals("split limit -1 [3]", "", parts[3]);
    }

    public void testSplitPositiveLimitOne() {
        String[] parts = Pattern.compile(",").split("a,b,c", 1);
        assertEquals("split limit 1 length", 1L, (long) parts.length);
        assertEquals("split limit 1 keeps input", "a,b,c", parts[0]);
    }

    public void testSplitPositiveLimitTwo() {
        String[] parts = Pattern.compile(",").split("a,b,c", 2);
        assertEquals("split limit 2 length", 2L, (long) parts.length);
        assertEquals("split limit 2 [0]", "a", parts[0]);
        assertEquals("split limit 2 [1] is remainder", "b,c", parts[1]);
    }

    public void testSplitPositiveLimitLargerThanParts() {
        String[] parts = Pattern.compile(",").split("a,b", 5);
        assertEquals("split limit 5 length", 2L, (long) parts.length);
        assertEquals("split limit 5 [0]", "a", parts[0]);
        assertEquals("split limit 5 [1]", "b", parts[1]);
    }

    public void testSplitEmptyInput() {
        String[] parts = Pattern.compile(",").split("");
        assertEquals("split empty input length", 1L, (long) parts.length);
        assertEquals("split empty input element", "", parts[0]);
    }

    public void testSplitLeadingSeparator() {
        String[] parts = Pattern.compile(",").split(",a");
        assertEquals("split leading separator length", 2L, (long) parts.length);
        assertEquals("split leading separator [0]", "", parts[0]);
        assertEquals("split leading separator [1]", "a", parts[1]);
    }

    public void testSplitNoMatch() {
        String[] parts = Pattern.compile(",").split("abc");
        assertEquals("split without match length", 1L, (long) parts.length);
        assertEquals("split without match element", "abc", parts[0]);
    }

    public void testSplitWhitespacePattern() {
        String[] parts = Pattern.compile("\\s+").split(" a  b ");
        assertEquals("split \\s+ length", 3L, (long) parts.length);
        assertEquals("split \\s+ [0]", "", parts[0]);
        assertEquals("split \\s+ [1]", "a", parts[1]);
        assertEquals("split \\s+ [2]", "b", parts[2]);
    }

    // ---------------------------------------------------------------- Pattern core

    public void testPatternAccessor() {
        Pattern p = Pattern.compile("a+b");
        assertEquals("pattern() returns source", "a+b", p.pattern());
    }

    public void testToStringReturnsPattern() {
        Pattern p = Pattern.compile("[0-9]+");
        assertEquals("toString() returns source", "[0-9]+", p.toString());
    }

    public void testFlagsDefaultZero() {
        assertEquals("flags() default", 0L, (long) Pattern.compile("a").flags());
    }

    public void testFlagsRoundTrip() {
        Pattern p = Pattern.compile("a", Pattern.CASE_INSENSITIVE);
        assertEquals("flags() returns supplied", (long) Pattern.CASE_INSENSITIVE, (long) p.flags());
    }

    public void testCompileCanonEqThrows() {
        assertThrows("CANON_EQ is unsupported", UnsupportedOperationException.class,
                new Block() {
                    public void run() throws Throwable {
                        Pattern.compile("a", Pattern.CANON_EQ);
                    }
                });
    }

    public void testCompileUnsupportedFlagThrows() {
        assertThrows("unknown flag bits rejected", IllegalArgumentException.class,
                new Block() {
                    public void run() throws Throwable {
                        Pattern.compile("a", 0x1000);
                    }
                });
    }

    public void testCompileInvalidPatternThrows() {
        assertThrows("invalid pattern rejected", PatternSyntaxException.class,
                new Block() {
                    public void run() throws Throwable {
                        Pattern.compile("[");
                    }
                });
    }

    public void testQuoteEscapesMetacharacters() {
        String quoted = Pattern.quote("a.b");
        assertTrue("quote keeps dot literal (match)", Pattern.compile(quoted).matcher("a.b").matches());
        assertFalse("quote keeps dot literal (no match)", Pattern.compile(quoted).matcher("axb").matches());
    }

    public void testQuoteEmbeddedEscape() {
        String input = "a\\Eb";
        assertTrue("quote handles embedded \\E", Pattern.compile(Pattern.quote(input)).matcher(input).matches());
    }

    public void testQuoteEmptyString() {
        assertTrue("quote of empty string matches empty", Pattern.compile(Pattern.quote("")).matcher("").matches());
    }

    public void testMatchesStaticTrue() {
        assertTrue("Pattern.matches true", Pattern.matches("a+", "aaa"));
    }

    public void testMatchesStaticFalse() {
        assertFalse("Pattern.matches false", Pattern.matches("a+", "aaab"));
    }

    public void testMatcherMatchesAndGroups() {
        Matcher m = Pattern.compile("(\\w+)@(\\w+)").matcher("user@host");
        assertTrue("matcher matches", m.matches());
        assertEquals("matcher group 1", "user", m.group(1));
        assertEquals("matcher group 2", "host", m.group(2));
    }

    public void testMatcherFindLoop() {
        Matcher m = Pattern.compile("\\d+").matcher("ab12cd34");
        assertTrue("find first", m.find());
        assertEquals("first number", "12", m.group());
        assertTrue("find second", m.find());
        assertEquals("second number", "34", m.group());
        assertFalse("no third match", m.find());
    }

    public void testMatcherPatternAccessor() {
        Pattern p = Pattern.compile("x");
        assertSame("matcher.pattern() returns source", p, p.matcher("x").pattern());
    }

    public void testLiteralFlagMakesDotLiteral() {
        Pattern p = Pattern.compile("a.b", Pattern.LITERAL);
        assertTrue("LITERAL dot matches dot", p.matcher("a.b").matches());
        assertFalse("LITERAL dot does not match x", p.matcher("axb").matches());
    }

    public void testDotallFlagMatchesNewline() {
        assertTrue("DOTALL dot matches newline", Pattern.compile("a.b", Pattern.DOTALL).matcher("a\nb").matches());
    }

    public void testDotallFlagOffDoesNotMatchNewline() {
        assertFalse("dot without DOTALL", Pattern.compile("a.b").matcher("a\nb").matches());
    }

    public void testMultilineFlag() {
        Matcher m = Pattern.compile("^\\w+$", Pattern.MULTILINE).matcher("ab\ncd");
        assertTrue("MULTILINE finds first line", m.find());
        assertEquals("MULTILINE first group", "ab", m.group());
        assertTrue("MULTILINE finds second line", m.find());
        assertEquals("MULTILINE second group", "cd", m.group());
    }

    public void testCaseInsensitiveFlag() {
        assertTrue("CASE_INSENSITIVE matches", Pattern.compile("abc", Pattern.CASE_INSENSITIVE).matcher("AbC").matches());
    }

    public void testCommentsFlag() {
        Pattern p = Pattern.compile("a b # trailing comment", Pattern.COMMENTS);
        assertTrue("COMMENTS ignores blanks and comments", p.matcher("ab").matches());
    }

    public void testSerializationRoundTripFields() throws Exception {
        Pattern original = Pattern.compile("a+", Pattern.CASE_INSENSITIVE);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ObjectOutputStream out = new ObjectOutputStream(bytes);
        out.writeObject(original);
        out.close();
        ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()));
        Pattern copy = (Pattern) in.readObject();
        in.close();
        assertEquals("deserialized pattern()", "a+", copy.pattern());
        assertEquals("deserialized flags()", (long) Pattern.CASE_INSENSITIVE, (long) copy.flags());
    }

    public void testSerializationRoundTripBehaviour() throws Exception {
        Pattern original = Pattern.compile("(\\d+)");
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ObjectOutputStream out = new ObjectOutputStream(bytes);
        out.writeObject(original);
        out.close();
        ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()));
        Pattern copy = (Pattern) in.readObject();
        in.close();
        Matcher m = copy.matcher("x42");
        assertTrue("deserialized pattern still finds", m.find());
        assertEquals("deserialized pattern still groups", "42", m.group(1));
    }
}
