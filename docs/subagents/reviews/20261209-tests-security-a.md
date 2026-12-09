# block-writer — ok

SecurityTests covers MessageDigest SHA-1/SHA-2/MD5 vectors and aliases, Signature RSA name aliases and sign/verify, RSA KeyPairGenerator/KeyFactory, AES cipher vectors, HMAC vectors, SecureRandom, KeyStore basics, Provider default methods and services, MGF1ParameterSpec, X509Certificate/X509CRL signature rejection with fake implementations, and SSLContext/SSLParameters/KeyManagerFactory/TrustManagerFactory.

### questions
- Is GCMParameterSpec available in this libcore? If yes the GCM test could use it instead of IvParameterSpec.
- Should the KeyManagerFactory/TrustManagerFactory init tests use a real in-memory KeyStore instead of the default store?
