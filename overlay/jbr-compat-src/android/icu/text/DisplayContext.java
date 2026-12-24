/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.icu.text;

/** jbr [compat API 24], hand-written: the formatters honour the capitalization contexts (first letter), the rest is carried only. */
public enum DisplayContext {
    STANDARD_NAMES, DIALECT_NAMES, CAPITALIZATION_NONE, CAPITALIZATION_FOR_MIDDLE_OF_SENTENCE,
    CAPITALIZATION_FOR_BEGINNING_OF_SENTENCE, CAPITALIZATION_FOR_UI_LIST_OR_MENU, CAPITALIZATION_FOR_STANDALONE,
    LENGTH_FULL, LENGTH_SHORT, SUBSTITUTE, NO_SUBSTITUTE;

    public enum Type { DIALECT_HANDLING, CAPITALIZATION, DISPLAY_LENGTH, SUBSTITUTE_HANDLING }

    public Type type() {
        return ordinal() < CAPITALIZATION_NONE.ordinal() ? Type.DIALECT_HANDLING
                : ordinal() < LENGTH_FULL.ordinal() ? Type.CAPITALIZATION
                : ordinal() < SUBSTITUTE.ordinal() ? Type.DISPLAY_LENGTH : Type.SUBSTITUTE_HANDLING;
    }

    public int value() {
        return ordinal() - (type() == Type.DIALECT_HANDLING ? 0 : type() == Type.CAPITALIZATION ? CAPITALIZATION_NONE.ordinal()
                : type() == Type.DISPLAY_LENGTH ? LENGTH_FULL.ordinal() : SUBSTITUTE.ordinal());
    }

    /** Upper-cases the first letter of out[start..] when the capitalization context asks for it. */
    static void capitalize(DisplayContext context, StringBuffer out, int start) {
        if ((context == CAPITALIZATION_FOR_BEGINNING_OF_SENTENCE || context == CAPITALIZATION_FOR_UI_LIST_OR_MENU
                || context == CAPITALIZATION_FOR_STANDALONE) && start < out.length()) {
            out.setCharAt(start, Character.toTitleCase(out.charAt(start)));
        }
    }
}
