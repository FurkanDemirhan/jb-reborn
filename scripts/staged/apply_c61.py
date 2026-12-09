#!/usr/bin/env python3
"""C61 (device report 2026-12-05 #7). frameworks/base.
1. ResourceTypes.cpp getResource/getBagLocked: the base package (ip 0) of a group had to provide every resource, else the lookup failed
   even when a later package of the group (a split APK, C60) already supplied it -> 2048: Resources$NotFoundException 0x7f07007c (a
   drawable that exists only in config.xxhdpi.apk). Now the base may lack it if another package matched.
2. ApkSignatureSchemeV2Verifier: SIGNATURE_DSA_WITH_SHA256 (0x0301) verified by hand when the provider has no SHA256withDSA
   (4.2 BouncyCastle) -> WhatsApp "No supported signature algorithm" / install error -103.
3. InputConnection interface gets the API 21-25 methods both framework implementations already have (closeConnection, getHandler,
   commitContent, deleteSurroundingTextInCodePoints, requestCursorUpdates) -> F-Droid search NoSuchMethodError closeConnection.
4. ActivityThread.currentProcessName() (hidden, API 18): microG PackageUtils.getProcessName() reflects on it; missing -> its
   SettingsProvider.update threw inside the binder call, 4.2 returned "0 rows" and CleanupService killed com.google.android.gms:persistent
   after every boot ("exposureNotification ... affected 0 rows").
Apply when no build runs; commit on jbr-dev in frameworks/base."""
import os
F = os.environ.get("JBR_ROOT", "/Volumes/Android-Source") + "/aosp-4.2.2/frameworks/base/"
def patch(rel, pairs, tag="jbr [C61]"):
    p = F + rel; s = open(p).read()
    if tag in s: print("already:", rel); return
    for old, new in pairs:
        assert s.count(old) == 1, (rel, old[:60], s.count(old)); s = s.replace(old, new)
    open(p, "w").write(s); print("patched:", rel)
patch("libs/androidfw/ResourceTypes.cpp", [
("""            if (offset < 0 && ip == 0) {
                ALOGW("Failure getting entry for 0x%08x (t=%d e=%d) in package %zd (error %d)\\n",""",
 """            if (offset < 0 && ip == 0 && bestPackage == NULL) {   // jbr [C61]: a split (later package) may supply it
                ALOGW("Failure getting entry for 0x%08x (t=%d e=%d) in package %zd (error %d)\\n","""),
("""            if (offset < 0 && ip == 0) {
                if (set) free(set);
                return offset;
            }""",
 """            if (offset < 0 && ip == 0 && set == NULL) {   // jbr [C61]: keep what split packages supplied
                return offset;
            }""")])
patch("core/java/android/content/pm/ApkSignatureSchemeV2Verifier.java", [
("""        if (rank(algo) < 0) {
            return false;
        }
        try {""",
 """        if (rank(algo) < 0) {
            return false;
        }
        if (algo == 0x0301) return true;   // jbr [C61]: verified by jbrDsaSha256Verify when the provider lacks SHA256withDSA
        try {"""),
("""        Signature s = Signature.getInstance(jcaName(bestAlgo));
        AlgorithmParameterSpec params = params(bestAlgo);
        if (params != null) {
            s.setParameter(params);
        }
        s.initVerify(pk);
        s.update(signedData);
        if (!s.verify(bestSig)) {""",
 """        boolean ok;
        Signature s = null;
        try {
            s = Signature.getInstance(jcaName(bestAlgo));
        } catch (java.security.NoSuchAlgorithmException e) {
            if (bestAlgo != 0x0301) throw e;
        }
        if (s == null) {
            ok = jbrDsaSha256Verify(pk, signedData, bestSig);   // jbr [C61]
        } else {
            AlgorithmParameterSpec params = params(bestAlgo);
            if (params != null) {
                s.setParameter(params);
            }
            s.initVerify(pk);
            s.update(signedData);
            ok = s.verify(bestSig);
        }
        if (!ok) {"""),
("""    private static boolean isSupported(int algo) {""",
 """    /** jbr [C61]: FIPS 186 DSA verification with SHA-256 (4.2's provider has only SHA1withDSA). */
    static boolean jbrDsaSha256Verify(PublicKey pk, byte[] data, byte[] der) throws GeneralSecurityException {
        if (!(pk instanceof java.security.interfaces.DSAPublicKey)) throw new java.security.InvalidKeyException("not a DSA key");
        java.security.interfaces.DSAPublicKey k = (java.security.interfaces.DSAPublicKey) pk;
        java.math.BigInteger p = k.getParams().getP(), q = k.getParams().getQ(), g = k.getParams().getG(), y = k.getY();
        java.math.BigInteger r, sv;
        try {
            ByteBuffer b = ByteBuffer.wrap(der);
            if (b.get() != 0x30) return false;
            derLen(b);
            r = derInt(b);
            sv = derInt(b);
        } catch (RuntimeException e) {
            return false;   // malformed DER
        }
        if (r.signum() <= 0 || sv.signum() <= 0 || r.compareTo(q) >= 0 || sv.compareTo(q) >= 0) return false;
        byte[] h = MessageDigest.getInstance("SHA-256").digest(data);
        java.math.BigInteger z = new java.math.BigInteger(1, h);
        if (h.length * 8 > q.bitLength()) z = z.shiftRight(h.length * 8 - q.bitLength());
        java.math.BigInteger w = sv.modInverse(q);
        java.math.BigInteger u1 = z.multiply(w).mod(q), u2 = r.multiply(w).mod(q);
        return g.modPow(u1, p).multiply(y.modPow(u2, p)).mod(p).mod(q).equals(r);
    }

    private static int derLen(ByteBuffer b) {
        int l = b.get() & 0xff;
        if ((l & 0x80) != 0) {
            int n = l & 0x7f;
            l = 0;
            for (int i = 0; i < n; i++) l = (l << 8) | (b.get() & 0xff);
        }
        return l;
    }

    private static java.math.BigInteger derInt(ByteBuffer b) {
        if (b.get() != 0x02) throw new IllegalArgumentException("INTEGER expected");
        byte[] x = new byte[derLen(b)];
        b.get(x);
        return new java.math.BigInteger(x);
    }

    private static boolean isSupported(int algo) {""")])
patch("core/java/android/view/inputmethod/InputConnection.java", [
("""public interface InputConnection {""",
 """public interface InputConnection {
    // jbr [C61]: API 21-25 members (both framework implementations already have them; apps call them through this interface)
    /** @hide */ public boolean requestCursorUpdates(int cursorUpdateMode);
    /** @hide */ public android.os.Handler getHandler();
    /** @hide */ public void closeConnection();
    /** @hide */ public boolean deleteSurroundingTextInCodePoints(int beforeLength, int afterLength);
    /** @hide */ public boolean commitContent(InputContentInfo inputContentInfo, int flags, android.os.Bundle opts);""")])
patch("core/java/com/android/internal/view/InputConnectionWrapper.java", [(
"""    public boolean reportFullscreenMode(boolean enabled) {""",
"""    // jbr [C61]: API 21-25 InputConnection members (not forwarded to the IME process on this platform)
    public boolean requestCursorUpdates(int cursorUpdateMode) { return false; }
    public android.os.Handler getHandler() { return null; }
    public void closeConnection() { }
    public boolean deleteSurroundingTextInCodePoints(int beforeLength, int afterLength) {
        return deleteSurroundingText(beforeLength, afterLength);
    }
    public boolean commitContent(android.view.inputmethod.InputContentInfo inputContentInfo, int flags, Bundle opts) { return false; }

    public boolean reportFullscreenMode(boolean enabled) {""")])
patch("core/java/android/app/ActivityThread.java", [(
"""    public static String currentPackageName() {""",
"""    /** jbr [C61]: hidden API 18 (microG and others reflect on it). @hide */
    public static String currentProcessName() {
        return currentPackageName();   // 4.2's currentPackageName() already returns the process name
    }

    public static String currentPackageName() {""")])
