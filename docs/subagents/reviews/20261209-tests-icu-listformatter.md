# block-writer — ok

IcuListFormatterTests: ~50 methods for ListFormatter covering en/en-GB/en-AU/en-IE, de, fr, es, it, ru, tr, pl, sv, nl exact output, structural checks for ja/zh/ar/he/xx, ULocale and default instances, Collection overload and getPatternForNumItems.

### questions
- The implementation falls back to ', ' for languages it does not know (ja, zh, ar, he...). ICU 59 uses '、' for ja and '،'/' و' for ar; I only asserted ordering for those locales because the exact separators were not verified. Should the rom-agent confirm the exact ICU 59 strings and turn them into exact tests?
- getPatternForNumItems always returns '{0}' in the supplied file; the test for count 2 expects at least '{1}' and will fail until the pattern is real.
