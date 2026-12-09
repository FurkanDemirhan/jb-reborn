/*
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 */

package android.icu.text;

/** jbr [compat API 24], hand-written: accepted and ignored by the java.text based formatters. */
public enum DisplayContext {
    STANDARD_NAMES, DIALECT_NAMES, CAPITALIZATION_NONE, CAPITALIZATION_FOR_MIDDLE_OF_SENTENCE,
    CAPITALIZATION_FOR_BEGINNING_OF_SENTENCE, CAPITALIZATION_FOR_UI_LIST_OR_MENU, CAPITALIZATION_FOR_STANDALONE,
    LENGTH_FULL, LENGTH_SHORT
}
