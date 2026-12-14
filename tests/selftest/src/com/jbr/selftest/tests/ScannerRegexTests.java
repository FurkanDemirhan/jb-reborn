package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import java.util.InputMismatchException;
import java.util.Locale;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.StringTokenizer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

public class ScannerRegexTests {

    public void testScannerTokens() {
        Scanner s = new Scanner("a b c");
        assertTrue("scanner hasNext", s.hasNext());
        assertEquals("scanner next 0", "a", s.next());
        assertEquals("scanner next 1", "b", s.next());
        assertEquals("scanner next 2", "c", s.next());
        assertFalse("scanner exhausted", s.hasNext());
        s.close();
    }

    public void testScannerNextAtEnd() {
        final Scanner s = new Scanner("");
        assertThrows("scanner next at end", NoSuchElementException.class, new Block() {
            public void run() {
                s.next();
            }
        });
        s.close();
    }

    public void testScannerNextInt() {
        Scanner s = new Scanner("1 2 3");
        s.useLocale(Locale.US);
        assertEquals("scanner int 0", 1, s.nextInt());
        assertEquals("scanner int 1", 2, s.nextInt());
        assertEquals("scanner int 2", 3, s.nextInt());
        s.close();
    }

    public void testScannerHasNextInt() {
        Scanner s = new Scanner("1 x");
        s.useLocale(Locale.US);
        assertTrue("scanner hasNextInt true", s.hasNextInt());
        assertEquals("scanner int", 1, s.nextInt());
        assertFalse("scanner hasNextInt false", s.hasNextInt());
        s.close();
    }

    public void testScannerNextIntMismatch() {
        final Scanner s = new Scanner("x");
        s.useLocale(Locale.US);
        assertThrows("scanner mismatch", InputMismatchException.class, new Block() {
            public void run() {
                s.nextInt();
            }
        });
        s.close();
    }

    public void testScannerNextDouble() {
        Scanner s = new Scanner("1.5 2.25");
        s.useLocale(Locale.US);
        assertEquals("scanner double 0", 1.5, s.nextDouble(), 1e-9);
        assertEquals("scanner double 1", 2.25, s.nextDouble(), 1e-9);
        s.close();
    }

    public void testScannerUseDelimiter() {
        Scanner s = new Scanner("a,b,c");
        s.useDelimiter(",");
        assertEquals("scanner delimiter 0", "a", s.next());
        assertEquals("scanner delimiter 1", "b", s.next());
        assertEquals("scanner delimiter 2", "c", s.next());
        s.close();
    }

    public void testScannerNextLine() {
        Scanner s = new Scanner("first line\nsecond line");
        assertEquals("scanner line 0", "first line", s.nextLine());
        assertEquals("scanner line 1", "second line", s.nextLine());
        s.close();
    }

    public void testScannerHasNextLine() {
        Scanner s = new Scanner("x");
        assertTrue("scanner hasNextLine", s.hasNextLine());
        s.nextLine();
        assertFalse("scanner no next line", s.hasNextLine());
        s.close();
    }

    public void testScannerSkip() {
        Scanner s = new Scanner("abc123");
        s.skip("abc");
        assertEquals("scanner skip", 123, s.nextInt());
        s.close();
    }

    public void testScannerFindInLine() {
        Scanner s = new Scanner("abc123def");
        assertEquals("scanner findInLine", "123", s.findInLine("\\d+"));
        s.close();
    }

    public void testScannerRadix() {
        Scanner s = new Scanner("ff");
        s.useRadix(16);
        assertEquals("scanner radix", 255, s.nextInt());
        s.close();
    }

    public void testScannerFromReadable() {
        Scanner s = new Scanner(new java.io.StringReader("abc"));
        assertEquals("scanner readable", "abc", s.next());
        s.close();
    }

    public void testStringTokenizerBasics() {
        StringTokenizer st = new StringTokenizer("a b c");
        assertEquals("tokenizer count", 3, st.countTokens());
        assertTrue("tokenizer hasMore", st.hasMoreTokens());
        assertEquals("tokenizer 0", "a", st.nextToken());
        assertEquals("tokenizer 1", "b", st.nextToken());
        assertEquals("tokenizer 2", "c", st.nextToken());
        assertFalse("tokenizer done", st.hasMoreTokens());
    }

    public void testStringTokenizerConsecutiveDelimiters() {
        StringTokenizer st = new StringTokenizer("a   b");
        assertEquals("tokenizer skip delimiters", 2, st.countTokens());
        assertEquals("tokenizer first", "a", st.nextToken());
        assertEquals("tokenizer second", "b", st.nextToken());
    }

    public void testStringTokenizerCustomDelimiter() {
        StringTokenizer st = new StringTokenizer("a,b;c", ",;");
        assertEquals("tokenizer custom 0", "a", st.nextToken());
        assertEquals("tokenizer custom 1", "b", st.nextToken());
        assertEquals("tokenizer custom 2", "c", st.nextToken());
    }

    public void testStringTokenizerReturnDelims() {
        StringTokenizer st = new StringTokenizer("a,b", ",", true);
        assertEquals("tokenizer delims 0", "a", st.nextToken());
        assertEquals("tokenizer delims 1", ",", st.nextToken());
        assertEquals("tokenizer delims 2", "b", st.nextToken());
    }

    public void testStringTokenizerEmpty() {
        StringTokenizer st = new StringTokenizer("");
        assertEquals("tokenizer empty count", 0, st.countTokens());
        assertFalse("tokenizer empty hasMore", st.hasMoreTokens());
    }

    public void testStringTokenizerNextTokenAtEnd() {
        final StringTokenizer st = new StringTokenizer("a");
        st.nextToken();
        assertThrows("tokenizer at end", NoSuchElementException.class, new Block() {
            public void run() {
                st.nextToken();
            }
        });
    }

    public void testStringTokenizerEnumeration() {
        StringTokenizer st = new StringTokenizer("a b");
        assertTrue("tokenizer hasMoreElements", st.hasMoreElements());
        assertEquals("tokenizer nextElement", "a", st.nextElement());
    }

    public void testStringMatches() {
        assertTrue("string matches", "abc123".matches("[a-z]+\\d+"));
        assertFalse("string not matches", "abc".matches("\\d+"));
    }

    public void testStringSplit() {
        String[] parts = "a,b,c".split(",");
        assertEquals("split length", 3, parts.length);
        assertEquals("split 1", "b", parts[1]);
    }

    public void testStringSplitLimit() {
        String[] parts = "a,b,c".split(",", 2);
        assertEquals("split limit length", 2, parts.length);
        assertEquals("split limit second", "b,c", parts[1]);
    }

    public void testStringSplitTrailingEmpty() {
        String[] parts = "a,b,,".split(",");
        assertEquals("split trailing empty length", 2, parts.length);
    }

    public void testStringReplaceAll() {
        assertEquals("replaceAll", "a-b-c", "a b c".replaceAll(" ", "-"));
    }

    public void testStringReplaceFirst() {
        assertEquals("replaceFirst", "a-b c", "a b c".replaceFirst(" ", "-"));
    }

    public void testPatternMatches() {
        Pattern p = Pattern.compile("a+b");
        assertTrue("pattern matches", p.matcher("aaab").matches());
        assertFalse("pattern not matches", p.matcher("aaac").matches());
    }

    public void testPatternFind() {
        Pattern p = Pattern.compile("\\d+");
        Matcher m = p.matcher("a12b345");
        assertTrue("find first", m.find());
        assertEquals("find group first", "12", m.group());
        assertTrue("find second", m.find());
        assertEquals("find group second", "345", m.group());
        assertFalse("find done", m.find());
    }

    public void testMatcherLookingAt() {
        Matcher m = Pattern.compile("ab").matcher("abc");
        assertTrue("lookingAt", m.lookingAt());
        assertFalse("lookingAt not matches", m.matches());
    }

    public void testMatcherGroupPositions() {
        Matcher m = Pattern.compile("(\\d+)-(\\d+)").matcher("x12-34y");
        assertTrue("group find", m.find());
        assertEquals("group count", 2, m.groupCount());
        assertEquals("group 0", "12-34", m.group(0));
        assertEquals("group 1", "12", m.group(1));
        assertEquals("group 2", "34", m.group(2));
        assertEquals("group start", 1, m.start());
        assertEquals("group end", 6, m.end());
    }

    public void testMatcherReplaceAll() {
        Matcher m = Pattern.compile("a+").matcher("baaacaa");
        assertEquals("matcher replaceAll", "bccc", m.replaceAll("c"));
    }

    public void testMatcherReplaceAllGroups() {
        Matcher m = Pattern.compile("(\\w+)=(\\w+)").matcher("a=1 b=2");
        assertEquals("matcher replace groups", "1:a 2:b", m.replaceAll("$2:$1"));
    }

    public void testMatcherReplaceFirst() {
        Matcher m = Pattern.compile("a").matcher("aaa");
        assertEquals("matcher replaceFirst", "baa", m.replaceFirst("b"));
    }

    public void testMatcherReset() {
        final Matcher m = Pattern.compile("a").matcher("aba");
        assertTrue("reset find first", m.find());
        m.reset();
        assertThrows("start after reset", IllegalStateException.class, new Block() {
            public void run() throws Throwable {
                m.start();
            }
        });
    }

    public void testMatcherAppendReplacement() {
        Matcher m = Pattern.compile("a").matcher("aba");
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            m.appendReplacement(sb, "X");
        }
        m.appendTail(sb);
        assertEquals("appendReplacement", "XbX", sb.toString());
    }

    public void testPatternQuote() {
        String quoted = Pattern.quote("a.b");
        assertTrue("quoted matches literal", Pattern.compile(quoted).matcher("a.b").matches());
        assertFalse("quoted does not match regex", Pattern.compile(quoted).matcher("axb").matches());
    }

    public void testMatcherQuoteReplacement() {
        assertEquals("quoteReplacement", "a\\$b", Matcher.quoteReplacement("a$b"));
    }

    public void testPatternSplit() {
        String[] parts = Pattern.compile("[,;]").split("a,b;c");
        assertEquals("pattern split length", 3, parts.length);
        assertEquals("pattern split 2", "c", parts[2]);
    }

    public void testPatternCaseInsensitive() {
        Pattern p = Pattern.compile("abc", Pattern.CASE_INSENSITIVE);
        assertTrue("case insensitive", p.matcher("ABC").matches());
    }

    public void testPatternSyntaxException() {
        assertThrows("bad pattern", PatternSyntaxException.class, new Block() {
            public void run() {
                Pattern.compile("[");
            }
        });
    }

    public void testMatcherGroupBeforeFindThrows() {
        final Matcher m = Pattern.compile("a").matcher("a");
        assertThrows("group before find", IllegalStateException.class, new Block() {
            public void run() {
                m.group();
            }
        });
    }
}
