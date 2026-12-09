# block-writer — ok

37 tests for X509CRL: X.509 type from the constructor, equals/hashCode over the DER encoding (including CRLException paths), the X509Certificate overload of getRevokedCertificate, and the real verify(PublicKey, Provider) with RSA signatures (valid, wrong key, tampered TBS/signature, empty/truncated signature, unknown algorithm, empty provider, non-RSA key, repeatability).

### questions
- Is a small DER CRL fixture available in tests/ that getIssuerX500Principal could be tested against?
