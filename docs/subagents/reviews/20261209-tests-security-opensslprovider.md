# block-writer — ok

SecurityOpenSSLProviderTests covers OpenSSLProvider's registered algorithms/aliases for SSLContext, MessageDigest, KeyPairGenerator, KeyFactory, Signature, SecureRandom and Cipher, plus digest vectors and RSA sign/verify and cipher round-trips.

### questions
- Is org.apache.harmony.xnet.provider.jsse.OpenSSLProvider on the compile classpath of tests/selftest in the ART tree (libjbrnet), or does the harness add it explicitly?
