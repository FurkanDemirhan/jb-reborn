package com.jbr.selftest.tests;

import android.view.textclassifier.TextClassification;
import android.view.textclassifier.TextClassificationManager;
import android.view.textclassifier.TextClassifier;
import android.view.textclassifier.TextLinks;
import android.view.textclassifier.TextSelection;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.skip;

/** jbr [AC195]: the rules of the built-in classifier, wrong positives included (no context, so no actions). */
public class TextClassifierRuleTests {
    private static TextClassifier classifier() {
        TextClassifier c = new TextClassificationManager().getTextClassifier();
        if (c == TextClassifier.NO_OP) skip("no built-in classifier");
        return c;
    }

    /** "type:text" of every link, joined with '|'. */
    private static String links(String text) {
        StringBuilder out = new StringBuilder();
        for (TextLinks.TextLink l : classifier().generateLinks(new TextLinks.Request.Builder(text).build()).getLinks()) {
            if (out.length() > 0) out.append('|');
            out.append(l.getEntity(0)).append(':').append(text.substring(l.getStart(), l.getEnd()));
        }
        return out.toString();
    }

    private static void expect(String type, String entity, String text) {
        assertEquals(text, type + ':' + entity, links(text));
    }

    public void testPhoneNumbers() {
        String[] numbers = {"+90 532 123 45 67", "(555) 123-4567", "+1 (555) 123-4567", "0532 123 45 67",
                "555-123-4567", "555.123.4567", "1-800-555-1234", "555-1234", "05321234567"};
        for (String n : numbers) expect(TextClassifier.TYPE_PHONE, n, "Call " + n + " today.");
        expect(TextClassifier.TYPE_PHONE, "+905321234567", "Tel:+905321234567");
    }

    public void testEmailAndUrl() {
        expect(TextClassifier.TYPE_EMAIL, "john.doe+x@example.co.uk", "Write to john.doe+x@example.co.uk.");
        expect(TextClassifier.TYPE_URL, "https://example.com/a?b=1", "See https://example.com/a?b=1.");
        expect(TextClassifier.TYPE_URL, "http://localhost:8080/x", "(http://localhost:8080/x)");
        expect(TextClassifier.TYPE_URL, "www.example.org", "at www.example.org, then");
        expect(TextClassifier.TYPE_URL, "example.com.tr/path", "go to example.com.tr/path");
    }

    public void testWrongPositives() {
        String[] not = {"2024-01-01", "01.02.2024", "on 2024-01-01 10:30", "192.168.100.200", "1234567890",
                "4111 1111 1111 1111", "version 4.2.2.1", "at 12:30:45", "100 000 000", "0.123456789",
                "978-3-16-148410-0", "DE89 3704 0044 0532 0130 00", "open file.txt", "e.g. this.Then", "example.community",
                "0800-2000", "user@host", "order AB123456789", "3.14159265"};
        for (String s : not) assertEquals(s, "", links(s));
    }

    public void testSelectionGrowsToTheEntity() {
        String text = "Call +90 532 123 45 67 today";
        int at = text.indexOf("532");
        TextSelection s = classifier().suggestSelection(text, at, at + 3, null);
        assertEquals("+90 532 123 45 67", text.substring(s.getSelectionStartIndex(), s.getSelectionEndIndex()));
        assertEquals(TextClassifier.TYPE_PHONE, s.getEntity(0));
        s = classifier().suggestSelection(text, 0, 4, null);
        assertEquals(0, s.getSelectionStartIndex());
        assertEquals(4, s.getSelectionEndIndex());
        assertEquals(0, s.getEntityCount());
    }

    public void testOnlyAWholeEntityIsClassified() {
        String text = "mail a@example.com now";
        TextClassification whole = classifier().classifyText(text, 5, 19, null); // with the space after it
        assertEquals(TextClassifier.TYPE_EMAIL, whole.getEntity(0));
        assertEquals(0, classifier().classifyText(text, 5, 9, null).getEntityCount());
        assertEquals(0, classifier().classifyText(text, 0, text.length(), null).getEntityCount());
    }
}
