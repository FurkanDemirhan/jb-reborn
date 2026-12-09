# stub-auditor — ok

Audited 40 libcore files (~32k lines): most jbr-stubgen blocks are already real (A51/A52 work), but 12 class-P/S stubs still answer a constant, led by Locale.hasExtensions/stripExtensions, the Collections navigable wrappers and Calendar.getAvailableCalendarTypes.

## IMPORTANT [F1] aosp-art/libcore/luni/src/main/java/java/util/Locale.java:2283
`public boolean hasExtensions() { return false; }`
- fact: Returns false unconditionally, although this Locale stores its extensions (field extensions; getExtension(char) at line 1543).
- why: class P (pure): the answer is exactly !extensions.isEmpty() and needs no system data. Android 10 returns true when the locale carries any BCP-47 extension.
- impact: Silently drops unicode/private-use extensions for every app that guards on hasExtensions(); the field is populated, so the answer is knowable. (confidence 0.95, trap None)
```
public boolean hasExtensions() { return !extensions.isEmpty(); }
```
- verify: grep -n 'hasExtensions' aosp-art/libcore/luni/src/main/java/java/util/Locale.java

## IMPORTANT [F2] aosp-art/libcore/luni/src/main/java/java/util/Locale.java:2274
`public java.util.Locale stripExtensions() { return this; }`
- fact: Returns this even when extensions is non-empty, so no extension is ever stripped.
- why: class P (pure): a stripped Locale is computable from the fields. Android 10 returns a Locale without extensions (this when there are none).
- impact: Wrong equality/cache keys in Java 8 locale-aware code; silent, no exception. (confidence 0.85, trap None)
```
public Locale stripExtensions() {
    if (extensions.isEmpty()) {
        return this;
    }
    return new Locale(languageCode, countryCode, variantCode, scriptCode,
            Collections.EMPTY_SET, Collections.EMPTY_MAP, Collections.EMPTY_MAP,
            hasValidatedFields);
}
```
- verify: grep -n 'stripExtensions' aosp-art/libcore/luni/src/main/java/java/util/Locale.java

## IMPORTANT [F3] aosp-art/libcore/luni/src/main/java/java/util/Calendar.java:1428
`public static java.util.Set<java.lang.String> getAvailableCalendarTypes() { return java.util.Collections.emptySet(); }`
- fact: Always returns an empty set, although GregorianCalendar is the only Calendar implementation in this tree.
- why: class P (pure): the set is a constant for this platform. Android 10 libcore has GregorianCalendar only, so the answer is the singleton gregory as an unmodifiable set.
- impact: Every caller sees an empty set; calendar-selection UI and locale validation fall back wrongly. (confidence 0.85, trap None)
```
public static java.util.Set<java.lang.String> getAvailableCalendarTypes() {
    java.util.Set<String> types = new java.util.HashSet<String>();
    types.add("gregory");
    return java.util.Collections.unmodifiableSet(types);
}
```
- verify: grep -n 'getAvailableCalendarTypes' aosp-art/libcore/luni/src/main/java/java/util/Calendar.java ref/android-10/libcore/luni/src/main/java/java/util/Calendar.java

## IMPORTANT [F4] aosp-art/libcore/luni/src/main/java/java/util/Collections.java:3502
`public static <K, V> java.util.NavigableMap<K,V> synchronizedNavigableMap(java.util.NavigableMap<K,V> p0) { return new java.util.concurrent.ConcurrentSkipListMap<K,V>(p0); }`
- fact: Returns a new ConcurrentSkipListMap constructed from p0 instead of a synchronized view backed by p0; synchronizedNavigableSet (line 3507) does the same with ConcurrentSkipListSet.
- why: class S (state-holding view): the wrapper must share p0's state, a copy discards it. Android 10 returns Collections.synchronizedNavigableMap(p0), a locking view backed by p0.
- impact: Silent data loss for any app that mutates the returned navigable map/set expecting a synchronized view of its own collection. (confidence 0.9, trap None)
```
// sketch: view, not copy
public static <K,V> NavigableMap<K,V> synchronizedNavigableMap(NavigableMap<K,V> p0) {
    if (p0 == null) throw new NullPointerException("map == null");
    return new SynchronizedNavigableMap<K,V>(p0);
}
static class SynchronizedNavigableMap<K,V> extends SynchronizedSortedMap<K,V>
        implements NavigableMap<K,V> {
    SynchronizedNavigableMap(NavigableMap<K,V> m) { super(m); }
    public Map.Entry<K,V> lowerEntry(K k) { synchronized (mutex) { return backing().lowerEntry(k); } }
    // ... one delegate under mutex for lowerKey, floorEntry, floorKey, ceilingEntry,
    // ceilingKey, higherEntry, higherKey, firstEntry, lastEntry, pollFirstEntry,
    // pollLastEntry, descendingMap, navigableKeySet, descendingKeySet, subMap, headMap, tailMap
}
```
- verify: grep -n 'synchronizedNavigableMap\|synchronizedNavigableSet' aosp-art/libcore/luni/src/main/java/java/util/Collections.java

## IMPORTANT [F5] aosp-art/libcore/luni/src/main/java/java/util/Collections.java:3464
`public static <K, V> java.util.NavigableMap<K,V> unmodifiableNavigableMap(java.util.NavigableMap<K,? extends V> p0) { return new java.util.TreeMap<K,V>(p0); }`
- fact: Returns a mutable TreeMap copy; unmodifiableNavigableSet (line 3468) returns a mutable TreeSet copy.
- why: class S (view state): an unmodifiable view must share p0 and reject writes. Android 10 returns an unmodifiable view backed by the argument.
- impact: Silent data loss and a broken immutability contract for callers that pass the view around expecting a protected window on the original. (confidence 0.9, trap None)
```
// sketch: keep p0 as backing map and reject mutations
public static <K,V> NavigableMap<K,V> unmodifiableNavigableMap(final NavigableMap<K,? extends V> p0) {
    return new UnmodifiableNavigableMap<K,V>(p0);
}
// UnmodifiableNavigableMap: implements NavigableMap<K,V>, wraps p0:
//   - every read method delegates (lowerEntry, floorKey, subMap, headMap, ...)
//   - every mutating method (put, remove, pollFirstEntry, ...) throws UnsupportedOperationException
```
- verify: grep -n 'unmodifiableNavigableMap\|unmodifiableNavigableSet' aosp-art/libcore/luni/src/main/java/java/util/Collections.java

## IMPORTANT [F6] aosp-art/libcore/luni/src/main/java/java/security/spec/MGF1ParameterSpec.java:91
`public static final java.security.spec.MGF1ParameterSpec SHA224 = null;`
- fact: The SHA-224 constant is null, while SHA1/SHA256/SHA384/SHA512 are real instances (lines 34-56).
- why: class P (pure constant): it is just new MGF1ParameterSpec(\"SHA-224\"). Android 10 defines it as a non-null instance.
- impact: RSA-PSS/OAEP users with SHA-224 crash with NPE or lose the digest choice; all other digests are fine, so it fails only in that one configuration. (confidence 0.95, trap None)
```
public static final MGF1ParameterSpec SHA224 = new MGF1ParameterSpec("SHA-224");
```
- verify: grep -n 'SHA224' aosp-art/libcore/luni/src/main/java/java/security/spec/MGF1ParameterSpec.java ref/android-10/libcore/luni/src/main/java/java/security/spec/MGF1ParameterSpec.java

## IMPORTANT [F7] aosp-art/libcore/luni/src/main/java/java/util/Currency.java:201
`public int getNumericCode() { return 0; }`
- fact: Always returns 0; the class stores only currencyCode and never computes the ISO 4217 numeric code.
- why: class P (pure): the numeric code is derived from the currency code via CLDR/ICU data. No pure-Java table exists in the tree, so the fix needs an ICU accessor or a generated table.
- impact: Wrong values (not an exception) for every currency except a hypothetical 0; downstream totals/comparisons are silently wrong. (confidence 0.8, trap None)
```
public int getNumericCode() {
    // needs: libcore.icu.ICU.getCurrencyNumericCode(currencyCode) if this ICU exposes it;
    // otherwise generate a small ISO 4217 code -> numeric table at build time. Never answer 0.
    return libcore.icu.ICU.getCurrencyNumericCode(currencyCode);
}
```
- verify: grep -n 'getCurrencyNumericCode' aosp-art/libcore/luni/src/main/java/libcore/icu/ICU.java

## IMPORTANT [F11] aosp-art/libcore/luni/src/main/java/java/security/cert/Certificate.java:261
`public void verify(java.security.PublicKey p0, java.security.Provider p1) throws java.security.cert.CertificateException, java.security.InvalidKeyException, java.security.NoSuchAlgorithmException, jav`
- fact: Empty body; the abstract verify(PublicKey) (line 139) and verify(PublicKey, String) (line 166) are available for a real implementation.
- why: class P (computable from state): delegate to the provider-name overload, or throw if unsupported. A silent success is a security lie either way.
- impact: Certificate signature checks silently pass when called through this overload; security-relevant. (confidence 0.75, trap None)
```
public void verify(PublicKey p0, Provider p1) throws CertificateException, InvalidKeyException,
        NoSuchAlgorithmException, SignatureException {
    try {
        verify(p0, p1.getName());
    } catch (NoSuchProviderException e) {
        throw new NoSuchAlgorithmException(e.getMessage());
    }
}
```
- verify: grep -n 'verify(.*Provider' aosp-art/libcore/luni/src/main/java/java/security/cert/Certificate.java ref/android-10/libcore/luni/src/main/java/java/security/cert/Certificate.java

## IMPORTANT [F12] aosp-art/libcore/luni/src/main/java/java/security/cert/X509CRL.java:280
`public void verify(java.security.PublicKey p0, java.security.Provider p1) throws java.security.cert.CRLException, java.security.InvalidKeyException, java.security.NoSuchAlgorithmException, java.securi`
- fact: Empty body; getSigAlgName(), getTBSCertList() and getSignature() (lines 256, 242, 249) provide everything needed to verify.
- why: class P (computable from state): Signature.getInstance(getSigAlgName(), provider), initVerify, update(tbs), verify(sig). Android 10 never returns success without checking.
- impact: Security-relevant silent success for CRL validation. (confidence 0.8, trap None)
```
public void verify(PublicKey p0, Provider p1) throws CRLException, InvalidKeyException,
        NoSuchAlgorithmException, SignatureException {
    Signature sig = Signature.getInstance(getSigAlgName(), p1);
    sig.initVerify(p0);
    sig.update(getTBSCertList());
    if (!sig.verify(getSignature())) {
        throw new SignatureException("CRL signature verification failed");
    }
}
```
- verify: grep -n 'verify(.*Provider' aosp-art/libcore/luni/src/main/java/java/security/cert/X509CRL.java

## MINOR [F8] aosp-art/libcore/luni/src/main/java/javax/net/ssl/SSLParameters.java:173
`public String[] getApplicationProtocols() { return new String[0]; }`
- fact: The getter always returns an empty array; the matching setter at line 156 is an empty body, and get/setEndpointIdentificationAlgorithm (lines 148/160) are null/no-op as well.
- why: class S (state-holding): the setter must store and the getter return it (Android 10 returns null when unset, not an empty array). The fields do not exist yet.
- impact: Hostname-verification and ALPN configuration is lost without an error; HTTPS clients that rely on it behave differently from Android 10. (confidence 0.85, trap None)
```
private String[] applicationProtocols;
private String endpointIdentificationAlgorithm;

public void setApplicationProtocols(String[] p) {
    applicationProtocols = (p == null) ? null : p.clone();
}
public String[] getApplicationProtocols() {
    return (applicationProtocols == null) ? null : applicationProtocols.clone();
}
public void setEndpointIdentificationAlgorithm(String p) {
    endpointIdentificationAlgorithm = p;
}
public String getEndpointIdentificationAlgorithm() {
    return endpointIdentificationAlgorithm;
}
```
- verify: grep -n 'ApplicationProtocols\|EndpointIdentification' aosp-art/libcore/luni/src/main/java/javax/net/ssl/SSLParameters.java

## MINOR [F9] aosp-art/libcore/luni/src/main/java/java/util/logging/Logger.java:1389
`public void logrb(java.util.logging.Level p0, String p1, String p2, java.util.ResourceBundle p3, String p4, Throwable p5) {  }`
- fact: Empty body, while the other logrb overloads (lines 1177-1319) build a LogRecord, set source class/method, and call log(record).
- why: class E (event-delivering): Android 10 logs the record, localizing with the bundle. All the pieces (internalIsLoggable, log(LogRecord)) exist in this class.
- impact: Lost diagnostics only; no crash, but a thrown exception logged this way disappears. (confidence 0.85, trap None)
```
public void logrb(Level p0, String p1, String p2, ResourceBundle p3, String p4, Throwable p5) {
    if (!internalIsLoggable(p0)) {
        return;
    }
    LogRecord record = new LogRecord(p0, p4);
    record.setLoggerName(name);
    record.setSourceClassName(p1);
    record.setSourceMethodName(p2);
    if (p3 != null) {
        record.setResourceBundle(p3);
        record.setResourceBundleName(p3.getBaseBundleName());
    }
    record.setThrown(p5);
    log(record);
}
```
- verify: grep -n 'logrb' aosp-art/libcore/luni/src/main/java/java/util/logging/Logger.java

## MINOR [F10] aosp-art/libcore/luni/src/main/java/java/util/ResourceBundle.java:1074
`public String getBaseBundleName() { return null; }`
- fact: Always returns null; getBundle(String bundleName, Locale locale, ClassLoader loader) (line 211) knows the base name but never stores it.
- why: class S (state-holding): the base name is state the class has but does not keep. Android 10 returns it for bundles created by getBundle (null only when unknown).
- impact: Wrong metadata for ResourceBundle consumers; low but silent. (confidence 0.65, trap None)
```
private String baseName;

public String getBaseBundleName() {
    return baseName;
}
// in getBundle(String bundleName, Locale locale, ClassLoader loader), before returning bundle:
if (bundle.baseName == null) {
    bundle.baseName = bundleName;
}
```
- verify: grep -n 'getBaseBundleName' aosp-art/libcore/luni/src/main/java/java/util/ResourceBundle.java

### observations
- Collections.checkedNavigableMap/checkedNavigableSet/checkedQueue (3477/3482/3487) return the raw argument: no type checks; a full checked wrapper is large, low blast radius.
- Collections.emptyNavigableMap()/emptySortedSet() (3492/3497) and the A40b emptyNavigableSet()/emptySortedMap() return mutable TreeMap/TreeSet instead of immutable empties.
- Logger.setResourceBundle(ResourceBundle) (1394) is a no-op, so getResourceBundle() never reflects it (same family as F9).
- PKIXCertPathChecker.check(Certificate) (119) is a no-op; Java 8's default throws UnsupportedOperationException; low blast radius.
- SSLSocket/SSLEngine getApplicationProtocol()/getHandshakeApplicationProtocol() return null: ALPN is not implemented on this platform, so null is honest (class H).
- Math.nextDown(double/float) are unmarked but real and correct; no action.
- Arrays.parallelSort delegates to sort: same semantics, fine.
- Boolean.logicalAnd/Or/Xor, Float.isFinite/sum, Short/Byte.toUnsigned* and Long.parseUnsignedLong are real/correct.
- KeyStore.PasswordProtection getters (1171/1176) return null; consistent with the only constructor present.
- StringIndexOutOfBoundsException.value() (99) returns an empty String[]; no contract found in the supplied material.

### questions
- Calendar.java:1433 getCalendarType() returns null and the week-date stubs (1413 getWeekYear, 1438 getWeeksInWeekYear, 1443 isWeekDateSupported, 1448 setWeekDate) answer 0/false/no-op. GregorianCalendar was not supplied: if it does not override them, they are wrong for Calendar.getInstance() (Android 10 GregorianCalendar supports week dates). Confirm against GregorianCalendar before fixing.
- Modifier.java:313 parameterModifiers() returns 0. Android 10 returns a non-zero mask; I could not verify the exact value from the supplied material (needs ref/android-10 Modifier.java).
- KeyStore.java:1171/1176 PasswordProtection.getProtectionAlgorithm/Parameters return null. If API 29 also has the PasswordProtection(char[], String, AlgorithmParameterSpec) constructor this is a real gap; with only the char[] constructor, null is consistent.
- StringIndexOutOfBoundsException.java:99 value() returns new String[0]; what is the Android 10 contract for this hidden method?
- Character.UnicodeBlock constants at 1530-1580 are null for post-ICU-4.8 blocks; is identity-only support (new UnicodeBlock(name)) preferred, or should they stay null until ICU is updated?

### needs
- aosp-art/libcore/luni/src/main/java/java/util/GregorianCalendar.java (does it override getCalendarType/isWeekDateSupported/getWeeksInWeekYear/setWeekDate/getWeekYear?)
- aosp-art/libcore/luni/src/main/java/libcore/icu/ICU.java (is there a currency numeric-code accessor?)
- ref/android-10/libcore/luni/src/main/java/java/util/Calendar.java and java/lang/reflect/Modifier.java (exact Android 10 constants/masks)
- docs/STUB-AUDIT.md + docs/stub-audit-status.json (already-judged items)
- corpus/stub-usage.md or gap-built.json (call-site counts to rank blast radius)
