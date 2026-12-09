# block-writer — ok

InputFilter self-tests: LengthFilter limits, replacements, surrogate-safe truncation and getMax; AllCaps case conversion and span copying; filter application and argument contract through SpannableStringBuilder.

### questions
- Does SpannableStringBuilder in this ROM apply filters in array order (chain test was omitted as not fully verifiable)?
