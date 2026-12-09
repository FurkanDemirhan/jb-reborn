# block-writer — ok

IcuPluralRulesTests covering constants, PluralType, factories, select for en/fr/pt/hi/ru/uk/pl/cs/sk/ar/he/es/it/ca/ro/lt/lv/sl/ga and no-plural languages, ordinals, the fraction-digit overload, getKeywords and getUniqueKeywordValue.

### questions
- Should getUniqueKeywordValue be expected to return 1.0 for English 'one' (ICU computes it from the rule range)?
