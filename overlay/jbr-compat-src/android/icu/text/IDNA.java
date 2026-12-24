/*
 * jbr [compat API 24], hand-written: android.icu IDNA over java.net.IDN (IDNA2003 rules, not the
 * UTS #46 tables). the convertTo..., convertIDNTo... and compare methods are not provided: they need UCharacterIterator
 * and StringPrepParseException, which this ROM does not ship.
 */
package android.icu.text;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

public abstract class IDNA {
    public static final int DEFAULT = 0;
    public static final int ALLOW_UNASSIGNED = 1;
    public static final int USE_STD3_RULES = 2;
    public static final int CHECK_BIDI = 4;
    public static final int CHECK_CONTEXTJ = 8;
    public static final int NONTRANSITIONAL_TO_ASCII = 0x10;
    public static final int NONTRANSITIONAL_TO_UNICODE = 0x20;
    public static final int CHECK_CONTEXTO = 0x40;

    IDNA() { }

    public static IDNA getUTS46Instance(int options) { return new Uts46(options); }

    public abstract StringBuilder labelToASCII(CharSequence label, StringBuilder dest, Info info);
    public abstract StringBuilder labelToUnicode(CharSequence label, StringBuilder dest, Info info);
    public abstract StringBuilder nameToASCII(CharSequence name, StringBuilder dest, Info info);
    public abstract StringBuilder nameToUnicode(CharSequence name, StringBuilder dest, Info info);

    public static final class Info {
        private final EnumSet<Error> mErrors = EnumSet.noneOf(Error.class);
        public Info() { }
        public boolean hasErrors() { return !mErrors.isEmpty(); }
        public Set<Error> getErrors() { return Collections.unmodifiableSet(mErrors); }
        // jbr [compat API 24]: set when the input holds a deviation character (UTS #46)
        private boolean mTransitionalDifferent;
        public boolean isTransitionalDifferent() { return mTransitionalDifferent; }
    }

    public static enum Error {
        EMPTY_LABEL, LABEL_TOO_LONG, DOMAIN_NAME_TOO_LONG, LEADING_HYPHEN, TRAILING_HYPHEN, HYPHEN_3_4,
        LEADING_COMBINING_MARK, DISALLOWED, PUNYCODE, LABEL_HAS_DOT, INVALID_ACE_LABEL, BIDI, CONTEXTJ,
        CONTEXTO_PUNCTUATION, CONTEXTO_DIGITS
    }

    /** Delegates to java.net.IDN; a conversion java.net.IDN rejects is reported as DISALLOWED. */
    private static final class Uts46 extends IDNA {
        private final int mFlags;

        Uts46(int options) { mFlags = options & (ALLOW_UNASSIGNED | USE_STD3_RULES); }

        private StringBuilder convert(CharSequence in, StringBuilder dest, Info info, boolean toAscii) {
            for (int i = 0; info != null && i < in.length(); i++) {
                char c = in.charAt(i);
                if (c == 0xdf || c == 0x3c2 || c == 0x200c || c == 0x200d) info.mTransitionalDifferent = true;
            }
            try {
                String s = in.toString();
                dest.append(toAscii ? java.net.IDN.toASCII(s, mFlags) : java.net.IDN.toUnicode(s, mFlags));
            } catch (IllegalArgumentException e) {
                if (info != null) info.mErrors.add(Error.DISALLOWED);
                dest.append(in);
            }
            return dest;
        }

        public StringBuilder labelToASCII(CharSequence label, StringBuilder dest, Info info) { return convert(label, dest, info, true); }
        public StringBuilder labelToUnicode(CharSequence label, StringBuilder dest, Info info) { return convert(label, dest, info, false); }
        public StringBuilder nameToASCII(CharSequence name, StringBuilder dest, Info info) { return convert(name, dest, info, true); }
        public StringBuilder nameToUnicode(CharSequence name, StringBuilder dest, Info info) { return convert(name, dest, info, false); }
    }
}
