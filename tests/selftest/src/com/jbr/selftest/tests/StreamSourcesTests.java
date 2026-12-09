package com.jbr.selftest.tests;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.StringReader;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

import static com.jbr.selftest.JbrCheck.*;

/**
 * Self-tests for Pattern.splitAsStream, BufferedReader.lines and ZipFile.stream.
 */
public class StreamSourcesTests {

    // ---- Pattern.splitAsStream ----

    public void testSplitAsStreamBasic() {
        List<String> parts = Pattern.compile(",").splitAsStream("a,b,c").collect(Collectors.toList());
        assertEquals("Pattern.splitAsStream basic", Arrays.asList("a", "b", "c"), parts);
    }

    public void testSplitAsStreamTrailingEmptyDropped() {
        List<String> parts = Pattern.compile(",").splitAsStream("a,b,,").collect(Collectors.toList());
        assertEquals("Pattern.splitAsStream drops trailing empties", Arrays.asList("a", "b"), parts);
    }

    public void testSplitAsStreamInteriorEmptyKept() {
        List<String> parts = Pattern.compile(",").splitAsStream("a,,b").collect(Collectors.toList());
        assertEquals("Pattern.splitAsStream keeps interior empty", Arrays.asList("a", "", "b"), parts);
    }

    public void testSplitAsStreamLeadingEmptyKept() {
        List<String> parts = Pattern.compile(",").splitAsStream(",a").collect(Collectors.toList());
        assertEquals("Pattern.splitAsStream keeps leading empty", Arrays.asList("", "a"), parts);
    }

    public void testSplitAsStreamNoMatch() {
        List<String> parts = Pattern.compile(",").splitAsStream("abc").collect(Collectors.toList());
        assertEquals("Pattern.splitAsStream no match", Arrays.asList("abc"), parts);
    }

    public void testSplitAsStreamEmptyInput() {
        List<String> parts = Pattern.compile(",").splitAsStream("").collect(Collectors.toList());
        assertEquals("Pattern.splitAsStream empty input count", 1, parts.size());
        assertEquals("Pattern.splitAsStream empty input element", "", parts.get(0));
    }

    public void testSplitAsStreamCount() {
        assertEquals("Pattern.splitAsStream count", 3L, Pattern.compile(",").splitAsStream("a,b,c").count());
    }

    public void testSplitAsStreamWhitespacePattern() {
        List<String> parts = Pattern.compile("\\s+").splitAsStream("a b  c").collect(Collectors.toList());
        assertEquals("Pattern.splitAsStream whitespace", Arrays.asList("a", "b", "c"), parts);
    }

    public void testSplitAsStreamTrailingWhitespace() {
        List<String> parts = Pattern.compile("\\s+").splitAsStream("a b ").collect(Collectors.toList());
        assertEquals("Pattern.splitAsStream trailing whitespace", Arrays.asList("a", "b"), parts);
    }

    public void testSplitAsStreamFilter() {
        assertEquals("Pattern.splitAsStream filter empty", 2L,
                Pattern.compile(",").splitAsStream("a,,b,").filter(s -> !s.isEmpty()).count());
    }

    public void testSplitAsStreamMapToInt() {
        assertEquals("Pattern.splitAsStream mapToInt sum", 6L,
                Pattern.compile(",").splitAsStream("a,bb,ccc").mapToInt(s -> s.length()).sum());
    }

    public void testSplitAsStreamSequential() {
        assertFalse("Pattern.splitAsStream is sequential",
                Pattern.compile(",").splitAsStream("a,b").isParallel());
    }

    public void testSplitAsStreamSingleCharacterPattern() {
        List<String> parts = Pattern.compile(";").splitAsStream("x;y").collect(Collectors.toList());
        assertEquals("Pattern.splitAsStream ';'", Arrays.asList("x", "y"), parts);
    }

    public void testSplitAsStreamMultiCharacterPattern() {
        List<String> parts = Pattern.compile("::").splitAsStream("a::b::c").collect(Collectors.toList());
        assertEquals("Pattern.splitAsStream '::'", Arrays.asList("a", "b", "c"), parts);
    }

    // ---- BufferedReader.lines ----

    public void testLinesBasic() throws IOException {
        List<String> lines = new BufferedReader(new StringReader("a\nb\nc")).lines().collect(Collectors.toList());
        assertEquals("BufferedReader.lines basic", Arrays.asList("a", "b", "c"), lines);
    }

    public void testLinesTrailingNewline() throws IOException {
        assertEquals("BufferedReader.lines trailing newline", 2L,
                new BufferedReader(new StringReader("a\nb\n")).lines().count());
    }

    public void testLinesCrLf() throws IOException {
        List<String> lines = new BufferedReader(new StringReader("a\r\nb\r\n")).lines().collect(Collectors.toList());
        assertEquals("BufferedReader.lines CRLF", Arrays.asList("a", "b"), lines);
    }

    public void testLinesCrOnly() throws IOException {
        List<String> lines = new BufferedReader(new StringReader("a\rb")).lines().collect(Collectors.toList());
        assertEquals("BufferedReader.lines CR only", Arrays.asList("a", "b"), lines);
    }

    public void testLinesMixedEndings() throws IOException {
        List<String> lines = new BufferedReader(new StringReader("a\r\nb\rc\nd")).lines()
                .collect(Collectors.toList());
        assertEquals("BufferedReader.lines mixed endings", Arrays.asList("a", "b", "c", "d"), lines);
    }

    public void testLinesEmptyReader() throws IOException {
        assertEquals("BufferedReader.lines empty reader", 0L,
                new BufferedReader(new StringReader("")).lines().count());
    }

    public void testLinesSingleLineNoNewline() throws IOException {
        List<String> lines = new BufferedReader(new StringReader("abc")).lines().collect(Collectors.toList());
        assertEquals("BufferedReader.lines single line", Arrays.asList("abc"), lines);
    }

    public void testLinesBlankLinesKept() throws IOException {
        List<String> lines = new BufferedReader(new StringReader("a\n\nb\n")).lines()
                .collect(Collectors.toList());
        assertEquals("BufferedReader.lines blank lines", Arrays.asList("a", "", "b"), lines);
    }

    public void testLinesFilter() throws IOException {
        assertEquals("BufferedReader.lines filter", 3L,
                new BufferedReader(new StringReader("a\nbb\n\nccc")).lines()
                        .filter(s -> !s.isEmpty()).count());
    }

    public void testLinesMapLengthsSum() throws IOException {
        assertEquals("BufferedReader.lines length sum", 7L,
                new BufferedReader(new StringReader("a\nbb\ncccc")).lines()
                        .mapToInt(s -> s.length()).sum());
    }

    public void testLinesSequential() throws IOException {
        assertFalse("BufferedReader.lines is sequential",
                new BufferedReader(new StringReader("a")).lines().isParallel());
    }

    public void testLinesSecondStreamExhausted() throws IOException {
        BufferedReader reader = new BufferedReader(new StringReader("a\nb"));
        assertEquals("BufferedReader.lines first count", 2L, reader.lines().count());
        assertEquals("BufferedReader.lines second count", 0L, reader.lines().count());
    }

    public void testLinesLongLineAcrossBuffer() throws IOException {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < 50; i++) {
            text.append('x');
        }
        BufferedReader reader = new BufferedReader(new StringReader(text.toString() + "\ny"), 8);
        List<String> lines = reader.lines().collect(Collectors.toList());
        assertEquals("BufferedReader.lines long line count", 2, lines.size());
        assertEquals("BufferedReader.lines long line length", 50, lines.get(0).length());
        assertEquals("BufferedReader.lines long line content", text.toString(), lines.get(0));
        assertEquals("BufferedReader.lines after long line", "y", lines.get(1));
    }

    public void testLinesManyLines() throws IOException {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < 100; i++) {
            text.append(i).append('\n');
        }
        assertEquals("BufferedReader.lines 100 lines", 100L,
                new BufferedReader(new StringReader(text.toString())).lines().count());
    }

    public void testLinesFindFirst() throws IOException {
        assertEquals("BufferedReader.lines findFirst", "first",
                new BufferedReader(new StringReader("first\nsecond")).lines().findFirst().get());
    }

    // ---- ZipFile.stream ----

    private static File writeZip(String path, String[] names, String[] contents) throws IOException {
        File file = new File(path);
        ZipOutputStream out = new ZipOutputStream(new FileOutputStream(file));
        try {
            for (int i = 0; i < names.length; i++) {
                out.putNextEntry(new ZipEntry(names[i]));
                out.write(contents[i].getBytes("UTF-8"));
                out.closeEntry();
            }
        } finally {
            out.close();
        }
        return file;
    }

    public void testZipFileStreamCount() throws Exception {
        File file = writeZip("/data/local/tmp/jbrtest-zip-stream1.zip",
                new String[] {"a.txt", "b.txt"}, new String[] {"hello", "world"});
        try {
            ZipFile zip = new ZipFile(file);
            try {
                assertEquals("ZipFile.stream count", 2L, zip.stream().count());
            } finally {
                zip.close();
            }
        } finally {
            file.delete();
        }
    }

    public void testZipFileStreamEntryNames() throws Exception {
        File file = writeZip("/data/local/tmp/jbrtest-zip-stream2.zip",
                new String[] {"a.txt", "b.txt"}, new String[] {"hello", "world"});
        try {
            ZipFile zip = new ZipFile(file);
            try {
                List<String> names = zip.stream().map(e -> e.getName()).collect(Collectors.toList());
                assertEquals("ZipFile.stream entry count", 2, names.size());
                assertTrue("ZipFile.stream contains a.txt", names.contains("a.txt"));
                assertTrue("ZipFile.stream contains b.txt", names.contains("b.txt"));
            } finally {
                zip.close();
            }
        } finally {
            file.delete();
        }
    }

    public void testZipFileStreamAnyMatch() throws Exception {
        File file = writeZip("/data/local/tmp/jbrtest-zip-stream3.zip",
                new String[] {"x.txt", "y.txt"}, new String[] {"1", "2"});
        try {
            ZipFile zip = new ZipFile(file);
            try {
                assertTrue("ZipFile.stream anyMatch y.txt",
                        zip.stream().anyMatch(e -> e.getName().equals("y.txt")));
                assertFalse("ZipFile.stream anyMatch z.txt",
                        zip.stream().anyMatch(e -> e.getName().equals("z.txt")));
            } finally {
                zip.close();
            }
        } finally {
            file.delete();
        }
    }

    public void testZipFileStreamReadEntryContent() throws Exception {
        File file = writeZip("/data/local/tmp/jbrtest-zip-stream4.zip",
                new String[] {"a.txt"}, new String[] {"hello"});
        try {
            ZipFile zip = new ZipFile(file);
            try {
                ZipEntry entry = zip.stream().filter(e -> e.getName().equals("a.txt")).findFirst().get();
                InputStream in = zip.getInputStream(entry);
                int count;
                byte[] buffer = new byte[16];
                try {
                    count = in.read(buffer);
                } finally {
                    in.close();
                }
                assertEquals("ZipFile.stream entry length", 5, count);
                assertEquals("ZipFile.stream entry content", "hello", new String(buffer, 0, count, "UTF-8"));
            } finally {
                zip.close();
            }
        } finally {
            file.delete();
        }
    }

    public void testZipFileStreamSingleEntry() throws Exception {
        File file = writeZip("/data/local/tmp/jbrtest-zip-stream5.zip",
                new String[] {"only.txt"}, new String[] {"data"});
        try {
            ZipFile zip = new ZipFile(file);
            try {
                List<String> names = zip.stream().map(e -> e.getName()).collect(Collectors.toList());
                assertEquals("ZipFile.stream single entry", Arrays.asList("only.txt"), names);
            } finally {
                zip.close();
            }
        } finally {
            file.delete();
        }
    }

    public void testZipFileStreamAfterCloseThrows() throws Exception {
        File file = writeZip("/data/local/tmp/jbrtest-zip-stream6.zip",
                new String[] {"a.txt"}, new String[] {"x"});
        try {
            ZipFile zip = new ZipFile(file);
            zip.close();
            try {
                zip.stream();
            } catch (IllegalStateException expected) {
                return;
            }
            fail("ZipFile.stream after close: expected IllegalStateException");
        } finally {
            file.delete();
        }
    }
}
