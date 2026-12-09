# fix-verifier — ok

Claim (1) is a real deviation: the ROM keeps the pre-KitKat appendWhere-leading-'('/buildQuery-trailing-')' pair while appendWhereStandalone already emits balanced parens (and the delete/update stubs wrap mWhereClause again), so SQL is unbalanced. Claim (2) is false: buildUnionSubQuery in the ROM is byte-for-byte the Android 10 logic and already emits 'NULL AS <col>' and quotes the discriminator.
