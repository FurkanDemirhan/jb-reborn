/*
 * Copyright (C) 2016 and later: Unicode, Inc. and others. License & terms of use: http://www.unicode.org/copyright.html
 * jbr [compat API 24]: Android 10 file, comments removed
 */
package android.icu.text;
import java.text.ParsePosition;

public interface SymbolTable {
    static final char SYMBOL_REF = '$';

    char[] lookup(String s);

    UnicodeMatcher lookupMatcher(int ch);

    String parseReference(String text, ParsePosition pos, int limit);
}
