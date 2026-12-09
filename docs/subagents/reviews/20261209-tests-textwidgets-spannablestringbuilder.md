# block-writer — ok

Behaviour tests for SpannableStringBuilder: construction/slicing with span copy and NoCopySpan skipping, append/insert/delete/clear/replace, span set/get/update/remove, zero-length and PARAGRAPH span rules, getSpans type/boundary/priority filtering, nextSpanTransition, subSequence clipping, getChars across the gap, span adjustment on edits, TextWatcher and SpanWatcher notifications, InputFilter application.

### questions
- Is append(CharSequence, Object, int) (jbr-stubgen block, @hide) reachable from the selftest classpath? The test assumes yes.
