/*
 * jbr [compat API 24], hand-written: android.icu RuleBasedCollator over java.text.RuleBasedCollator.
 * The rule string is passed through unchanged, so only rules java.text accepts work (shortcut).
 */
package android.icu.text;

import java.util.Locale;

public class RuleBasedCollator extends Collator {
    public RuleBasedCollator(String rules) throws Exception {
        super(new java.text.RuleBasedCollator(rules), Locale.ROOT);
    }

    public String getRules() { return ((java.text.RuleBasedCollator) mC).getRules(); }
}
