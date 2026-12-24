/* jbr [compat API 24], hand-written: over libcore.icu.CollationElementIteratorICU (ICU4C ucol_elements). */
package android.icu.text;

import java.text.CharacterIterator;
import libcore.icu.CollationElementIteratorICU;

public final class CollationElementIterator {
    public static final int NULLORDER = -1, IGNORABLE = 0;
    private final CollationElementIteratorICU mIt;

    CollationElementIterator(CollationElementIteratorICU it) { mIt = it; }

    public int next() { return mIt.next(); }
    public int previous() { return mIt.previous(); }
    public void reset() { mIt.reset(); }
    public int getOffset() { return mIt.getOffset(); }
    public void setOffset(int newOffset) { mIt.setOffset(newOffset); }
    public int getMaxExpansion(int ce) { return mIt.getMaxExpansion(ce); }
    public void setText(String source) { mIt.setText(source); }
    public void setText(UCharacterIterator source) { mIt.setText(source.getText()); }
    public void setText(CharacterIterator source) { mIt.setText(source); }
    public static final int primaryOrder(int ce) { return CollationElementIteratorICU.primaryOrder(ce); }
    public static final int secondaryOrder(int ce) { return CollationElementIteratorICU.secondaryOrder(ce); }
    public static final int tertiaryOrder(int ce) { return CollationElementIteratorICU.tertiaryOrder(ce); }
}
