#!/usr/bin/env python3
"""A57 (aosp-art/libcore/luni/src/main/java): stubs found by the stub-auditor subagent (docs/subagents/reviews/20261208-stub-audit-libcore.json, each verified by the rom-agent):
 Collections.synchronizedNavigableMap/Set and unmodifiableNavigableMap/Set returned COPIES (lost the backing collection / mutable), Locale.hasExtensions/stripExtensions,
 Calendar.getAvailableCalendarTypes/getCalendarType, MGF1ParameterSpec.SHA224 == null, Currency.getNumericCode == 0, Logger.logrb no-op,
 java.security.cert.X509Certificate/X509CRL.verify(PublicKey, Provider) silently succeeded (security).  Idempotent.  Never run during a build."""
import os, re
T = os.environ.get("JBR_ART", "/Volumes/Android-Source/aosp-art")
S = T + "/libcore/luni/src/main/java/"
def rw(rel, fn):
    p = S + rel; s = open(p, errors="surrogateescape").read(); n = fn(s)
    if n != s: open(p, "w", errors="surrogateescape").write(n); print("patched", rel)
def line_sub(rel, sig, body, throws=""):
    def f(s):
        i = s.find(sig + " {")
        if i < 0: return s
        j = s.index("\n", i); return s[:i] + sig + throws + " { " + body + " }   // jbr-real" + s[j:]
    rw(rel, f)

# ---- Locale
line_sub("java/util/Locale.java", "public boolean hasExtensions()", "return extensions != null && !extensions.isEmpty();")
line_sub("java/util/Locale.java", "public java.util.Locale stripExtensions()", "if (!hasExtensions()) return this; try { return new Locale.Builder().setLocale(this).clearExtensions().build(); } catch (RuntimeException e) { return new Locale(getLanguage(), getCountry(), getVariant()); }")
# ---- Calendar
line_sub("java/util/Calendar.java", "public static java.util.Set<java.lang.String> getAvailableCalendarTypes()", "return java.util.Collections.unmodifiableSet(new java.util.HashSet<String>(java.util.Arrays.asList(\"gregory\")));")
line_sub("java/util/Calendar.java", "public String getCalendarType()", "return this instanceof GregorianCalendar ? \"gregory\" : getClass().getName();")
# ---- MGF1ParameterSpec
rw("java/security/spec/MGF1ParameterSpec.java", lambda s: s.replace("SHA224 = null;", "SHA224 = new MGF1ParameterSpec(\"SHA-224\");   // jbr-real"))
# ---- Currency (ISO 4217 numeric codes of the currencies that matter; 0 = unknown, as before)
CUR = "AED:784 AFN:971 ALL:8 AMD:51 ARS:32 AUD:36 AZN:944 BAM:977 BDT:50 BGN:975 BHD:48 BRL:986 BYN:933 CAD:124 CHF:756 CLP:152 CNY:156 COP:170 CZK:203 DKK:208 DZD:12 EGP:818 EUR:978 GBP:826 GEL:981 GHS:936 HKD:344 HRK:191 HUF:348 IDR:360 ILS:376 INR:356 IQD:368 IRR:364 ISK:352 JOD:400 JPY:392 KES:404 KRW:410 KWD:414 KZT:398 LBP:422 LKR:144 MAD:504 MXN:484 MYR:458 NGN:566 NOK:578 NZD:554 OMR:512 PEN:604 PHP:608 PKR:586 PLN:985 QAR:634 RON:946 RSD:941 RUB:643 SAR:682 SEK:752 SGD:702 THB:764 TND:788 TRY:949 TWD:901 UAH:980 USD:840 UYU:858 VND:704 ZAR:710"
def cur(s):
    if "jbr-real" in s.split("getNumericCode")[1][:200]: return s
    table = "".join('"%s".equals(c) ? %s : ' % tuple(x.split(":")) for x in CUR.split())
    return s.replace("public int getNumericCode() { return 0; }", "public int getNumericCode() { String c = getCurrencyCode(); return %s0; }   // jbr-real (ISO 4217 table)" % table, 1)
rw("java/util/Currency.java", cur)
# ---- Logger.logrb
line_sub("java/util/logging/Logger.java", "public void logrb(java.util.logging.Level p0, String p1, String p2, java.util.ResourceBundle p3, String p4, Throwable p5)",
         "if (!isLoggable(p0)) return; java.util.logging.LogRecord r = new java.util.logging.LogRecord(p0, p4); r.setLoggerName(getName()); r.setSourceClassName(p1); r.setSourceMethodName(p2); r.setThrown(p5); if (p3 != null) r.setResourceBundle(p3); log(r);")
# ---- X509Certificate / X509CRL verify(PublicKey, Provider): the no-op stubs live in Certificate/X509CRL; real code goes into the abstract X509 classes
CERT = ('''
    // jbr [A57]: the generated no-op accepted ANY signature. Real check with the given provider.
    public void verify(java.security.PublicKey key, java.security.Provider sigProvider) throws CertificateException, java.security.InvalidKeyException,
            java.security.NoSuchAlgorithmException, java.security.SignatureException {
        java.security.Signature sig = java.security.Signature.getInstance(getSigAlgName(), sigProvider);
        sig.initVerify(key);
        sig.update(getTBSCertificate());
        if (!sig.verify(getSignature())) throw new java.security.SignatureException("Signature does not match.");
    }
''')
def certfix(s):
    if "jbr [A57]" in s: return s
    k = s.rindex("}"); return s[:k] + CERT + s[k:]
rw("java/security/cert/X509Certificate.java", certfix)
def crlfix(s):
    if "jbr-real" in s.split("verify(java.security.PublicKey p0, java.security.Provider p1)")[1][:600] if "verify(java.security.PublicKey p0, java.security.Provider p1)" in s else True: return s
    i = s.index("public void verify(java.security.PublicKey p0, java.security.Provider p1)"); j = s.index("\n", i)
    return s[:i] + "public void verify(java.security.PublicKey p0, java.security.Provider p1) throws java.security.cert.CRLException, java.security.InvalidKeyException, java.security.NoSuchAlgorithmException, java.security.SignatureException { java.security.Signature sig = java.security.Signature.getInstance(getSigAlgName(), p1); sig.initVerify(p0); sig.update(getTBSCertList()); if (!sig.verify(getSignature())) throw new java.security.SignatureException(\"Signature does not match.\"); }   // jbr-real" + s[j:]
rw("java/security/cert/X509CRL.java", crlfix)

# ---- Collections: navigable views
NAV = r'''
    // jbr [A57]: navigable views that ARE views (the generated stubs returned copies)
    private static final class JbrUnmodNavMap<K, V> extends UnmodifiableSortedMap<K, V> implements NavigableMap<K, V> {
        private static final long serialVersionUID = 1L;
        private final NavigableMap<K, V> nm;
        @SuppressWarnings("unchecked")
        JbrUnmodNavMap(NavigableMap<K, ? extends V> m) { super((NavigableMap<K, V>) m); nm = (NavigableMap<K, V>) m; }
        private static <K, V> Map.Entry<K, V> ro(Map.Entry<K, V> e) { return e == null ? null : new AbstractMap.SimpleImmutableEntry<K, V>(e); }
        public Map.Entry<K, V> lowerEntry(K k) { return ro(nm.lowerEntry(k)); }
        public K lowerKey(K k) { return nm.lowerKey(k); }
        public Map.Entry<K, V> floorEntry(K k) { return ro(nm.floorEntry(k)); }
        public K floorKey(K k) { return nm.floorKey(k); }
        public Map.Entry<K, V> ceilingEntry(K k) { return ro(nm.ceilingEntry(k)); }
        public K ceilingKey(K k) { return nm.ceilingKey(k); }
        public Map.Entry<K, V> higherEntry(K k) { return ro(nm.higherEntry(k)); }
        public K higherKey(K k) { return nm.higherKey(k); }
        public Map.Entry<K, V> firstEntry() { return ro(nm.firstEntry()); }
        public Map.Entry<K, V> lastEntry() { return ro(nm.lastEntry()); }
        public Map.Entry<K, V> pollFirstEntry() { throw new UnsupportedOperationException(); }
        public Map.Entry<K, V> pollLastEntry() { throw new UnsupportedOperationException(); }
        public NavigableMap<K, V> descendingMap() { return new JbrUnmodNavMap<K, V>(nm.descendingMap()); }
        public NavigableSet<K> navigableKeySet() { return new JbrUnmodNavSet<K>(nm.navigableKeySet()); }
        public NavigableSet<K> descendingKeySet() { return new JbrUnmodNavSet<K>(nm.descendingKeySet()); }
        public NavigableMap<K, V> subMap(K a, boolean ai, K b, boolean bi) { return new JbrUnmodNavMap<K, V>(nm.subMap(a, ai, b, bi)); }
        public NavigableMap<K, V> headMap(K b, boolean bi) { return new JbrUnmodNavMap<K, V>(nm.headMap(b, bi)); }
        public NavigableMap<K, V> tailMap(K a, boolean ai) { return new JbrUnmodNavMap<K, V>(nm.tailMap(a, ai)); }
        @Override public SortedMap<K, V> subMap(K a, K b) { return subMap(a, true, b, false); }
        @Override public SortedMap<K, V> headMap(K b) { return headMap(b, false); }
        @Override public SortedMap<K, V> tailMap(K a) { return tailMap(a, true); }
    }

    private static final class JbrUnmodNavSet<E> extends UnmodifiableSortedSet<E> implements NavigableSet<E> {
        private static final long serialVersionUID = 1L;
        private final NavigableSet<E> ns;
        JbrUnmodNavSet(NavigableSet<E> s) { super(s); ns = s; }
        public E lower(E e) { return ns.lower(e); }
        public E floor(E e) { return ns.floor(e); }
        public E ceiling(E e) { return ns.ceiling(e); }
        public E higher(E e) { return ns.higher(e); }
        public E pollFirst() { throw new UnsupportedOperationException(); }
        public E pollLast() { throw new UnsupportedOperationException(); }
        public NavigableSet<E> descendingSet() { return new JbrUnmodNavSet<E>(ns.descendingSet()); }
        public Iterator<E> descendingIterator() { return descendingSet().iterator(); }
        public NavigableSet<E> subSet(E a, boolean ai, E b, boolean bi) { return new JbrUnmodNavSet<E>(ns.subSet(a, ai, b, bi)); }
        public NavigableSet<E> headSet(E b, boolean bi) { return new JbrUnmodNavSet<E>(ns.headSet(b, bi)); }
        public NavigableSet<E> tailSet(E a, boolean ai) { return new JbrUnmodNavSet<E>(ns.tailSet(a, ai)); }
        @Override public SortedSet<E> subSet(E a, E b) { return subSet(a, true, b, false); }
        @Override public SortedSet<E> headSet(E b) { return headSet(b, false); }
        @Override public SortedSet<E> tailSet(E a) { return tailSet(a, true); }
    }

    private static final class JbrSyncNavMap<K, V> extends SynchronizedSortedMap<K, V> implements NavigableMap<K, V> {
        private static final long serialVersionUID = 1L;
        private final NavigableMap<K, V> nm;
        JbrSyncNavMap(NavigableMap<K, V> m) { super(m); nm = m; }
        JbrSyncNavMap(NavigableMap<K, V> m, Object mutex) { super(m, mutex); nm = m; }
        public Map.Entry<K, V> lowerEntry(K k) { synchronized (mutex) { return nm.lowerEntry(k); } }
        public K lowerKey(K k) { synchronized (mutex) { return nm.lowerKey(k); } }
        public Map.Entry<K, V> floorEntry(K k) { synchronized (mutex) { return nm.floorEntry(k); } }
        public K floorKey(K k) { synchronized (mutex) { return nm.floorKey(k); } }
        public Map.Entry<K, V> ceilingEntry(K k) { synchronized (mutex) { return nm.ceilingEntry(k); } }
        public K ceilingKey(K k) { synchronized (mutex) { return nm.ceilingKey(k); } }
        public Map.Entry<K, V> higherEntry(K k) { synchronized (mutex) { return nm.higherEntry(k); } }
        public K higherKey(K k) { synchronized (mutex) { return nm.higherKey(k); } }
        public Map.Entry<K, V> firstEntry() { synchronized (mutex) { return nm.firstEntry(); } }
        public Map.Entry<K, V> lastEntry() { synchronized (mutex) { return nm.lastEntry(); } }
        public Map.Entry<K, V> pollFirstEntry() { synchronized (mutex) { return nm.pollFirstEntry(); } }
        public Map.Entry<K, V> pollLastEntry() { synchronized (mutex) { return nm.pollLastEntry(); } }
        public NavigableMap<K, V> descendingMap() { synchronized (mutex) { return new JbrSyncNavMap<K, V>(nm.descendingMap(), mutex); } }
        public NavigableSet<K> navigableKeySet() { synchronized (mutex) { return new JbrSyncNavSet<K>(nm.navigableKeySet(), mutex); } }
        public NavigableSet<K> descendingKeySet() { synchronized (mutex) { return new JbrSyncNavSet<K>(nm.descendingKeySet(), mutex); } }
        public NavigableMap<K, V> subMap(K a, boolean ai, K b, boolean bi) { synchronized (mutex) { return new JbrSyncNavMap<K, V>(nm.subMap(a, ai, b, bi), mutex); } }
        public NavigableMap<K, V> headMap(K b, boolean bi) { synchronized (mutex) { return new JbrSyncNavMap<K, V>(nm.headMap(b, bi), mutex); } }
        public NavigableMap<K, V> tailMap(K a, boolean ai) { synchronized (mutex) { return new JbrSyncNavMap<K, V>(nm.tailMap(a, ai), mutex); } }
        @Override public SortedMap<K, V> subMap(K a, K b) { return subMap(a, true, b, false); }
        @Override public SortedMap<K, V> headMap(K b) { return headMap(b, false); }
        @Override public SortedMap<K, V> tailMap(K a) { return tailMap(a, true); }
    }

    private static final class JbrSyncNavSet<E> extends SynchronizedSortedSet<E> implements NavigableSet<E> {
        private static final long serialVersionUID = 1L;
        private final NavigableSet<E> ns;
        JbrSyncNavSet(NavigableSet<E> s) { super(s); ns = s; }
        JbrSyncNavSet(NavigableSet<E> s, Object mutex) { super(s, mutex); ns = s; }
        public E lower(E e) { synchronized (mutex) { return ns.lower(e); } }
        public E floor(E e) { synchronized (mutex) { return ns.floor(e); } }
        public E ceiling(E e) { synchronized (mutex) { return ns.ceiling(e); } }
        public E higher(E e) { synchronized (mutex) { return ns.higher(e); } }
        public E pollFirst() { synchronized (mutex) { return ns.pollFirst(); } }
        public E pollLast() { synchronized (mutex) { return ns.pollLast(); } }
        public NavigableSet<E> descendingSet() { synchronized (mutex) { return new JbrSyncNavSet<E>(ns.descendingSet(), mutex); } }
        public Iterator<E> descendingIterator() { synchronized (mutex) { return ns.descendingIterator(); } }
        public NavigableSet<E> subSet(E a, boolean ai, E b, boolean bi) { synchronized (mutex) { return new JbrSyncNavSet<E>(ns.subSet(a, ai, b, bi), mutex); } }
        public NavigableSet<E> headSet(E b, boolean bi) { synchronized (mutex) { return new JbrSyncNavSet<E>(ns.headSet(b, bi), mutex); } }
        public NavigableSet<E> tailSet(E a, boolean ai) { synchronized (mutex) { return new JbrSyncNavSet<E>(ns.tailSet(a, ai), mutex); } }
        @Override public SortedSet<E> subSet(E a, E b) { return subSet(a, true, b, false); }
        @Override public SortedSet<E> headSet(E b) { return headSet(b, false); }
        @Override public SortedSet<E> tailSet(E a) { return tailSet(a, true); }
    }
'''
def coll(s):
    if "JbrUnmodNavMap" in s: return s
    s = re.sub(r"public static <K, V> java\.util\.NavigableMap<K,V> synchronizedNavigableMap\(java\.util\.NavigableMap<K,V> p0\) \{[^\n]*\}", "public static <K, V> java.util.NavigableMap<K,V> synchronizedNavigableMap(java.util.NavigableMap<K,V> p0) { if (p0 == null) throw new NullPointerException(); return new JbrSyncNavMap<K,V>(p0); }   // jbr-real", s)
    s = re.sub(r"public static <T> java\.util\.NavigableSet<T> synchronizedNavigableSet\(java\.util\.NavigableSet<T> p0\) \{[^\n]*\}", "public static <T> java.util.NavigableSet<T> synchronizedNavigableSet(java.util.NavigableSet<T> p0) { if (p0 == null) throw new NullPointerException(); return new JbrSyncNavSet<T>(p0); }   // jbr-real", s)
    s = re.sub(r"public static <K, V> java\.util\.NavigableMap<K,V> unmodifiableNavigableMap\(java\.util\.NavigableMap<K,\? extends V> p0\) \{[^\n]*\}", "public static <K, V> java.util.NavigableMap<K,V> unmodifiableNavigableMap(java.util.NavigableMap<K,? extends V> p0) { if (p0 == null) throw new NullPointerException(); return new JbrUnmodNavMap<K,V>(p0); }   // jbr-real", s)
    s = re.sub(r"public static <T> java\.util\.NavigableSet<T> unmodifiableNavigableSet\(java\.util\.NavigableSet<T> p0\) \{[^\n]*\}", "public static <T> java.util.NavigableSet<T> unmodifiableNavigableSet(java.util.NavigableSet<T> p0) { if (p0 == null) throw new NullPointerException(); return new JbrUnmodNavSet<T>(p0); }   // jbr-real", s)
    # empty navigable collections must be immutable
    s = s.replace("public static <K, V> java.util.NavigableMap<K,V> emptyNavigableMap() { return new java.util.TreeMap<K,V>(); }", "public static <K, V> java.util.NavigableMap<K,V> emptyNavigableMap() { return new JbrUnmodNavMap<K,V>(new java.util.TreeMap<K,V>()); }   // jbr-real")
    s = s.replace("public static <E> java.util.NavigableSet<E> emptyNavigableSet() { return new java.util.TreeSet<E>(); }", "public static <E> java.util.NavigableSet<E> emptyNavigableSet() { return new JbrUnmodNavSet<E>(new java.util.TreeSet<E>()); }   // jbr-real")
    s = s.replace("public static <K, V> java.util.SortedMap<K,V> emptySortedMap() { return new java.util.TreeMap<K,V>(); }", "public static <K, V> java.util.SortedMap<K,V> emptySortedMap() { return new JbrUnmodNavMap<K,V>(new java.util.TreeMap<K,V>()); }   // jbr-real")
    s = s.replace("public static <E> java.util.SortedSet<E> emptySortedSet() { return new java.util.TreeSet<E>(); }", "public static <E> java.util.SortedSet<E> emptySortedSet() { return new JbrUnmodNavSet<E>(new java.util.TreeSet<E>()); }   // jbr-real")
    k = s.rindex("}"); return s[:k] + NAV + s[k:]
rw("java/util/Collections.java", coll)
