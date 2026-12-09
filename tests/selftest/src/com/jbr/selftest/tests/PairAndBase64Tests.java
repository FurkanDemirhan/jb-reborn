package com.jbr.selftest.tests;

import android.util.Base64;
import android.util.Pair;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertFalse;
import static com.jbr.selftest.JbrCheck.assertNotNull;
import static com.jbr.selftest.JbrCheck.assertTrue;
import static com.jbr.selftest.JbrCheck.fail;

public class PairAndBase64Tests {

    // ---------- android.util.Pair ----------

    public void testPairCreate() {
        Pair<String, Integer> p = Pair.create("a", Integer.valueOf(1));
        assertEquals("first", "a", p.first);
        assertEquals("second", Integer.valueOf(1), p.second);
    }

    public void testPairEquals() {
        assertTrue("equal pairs", Pair.create("a", "b").equals(Pair.create("a", "b")));
        assertFalse("different first", Pair.create("a", "b").equals(Pair.create("c", "b")));
        assertFalse("different second", Pair.create("a", "b").equals(Pair.create("a", "c")));
    }

    public void testPairEqualsSelf() {
        Pair<String, String> p = Pair.create("a", "b");
        assertTrue("self equals", p.equals(p));
    }

    public void testPairEqualsNullAndOtherType() {
        assertFalse("not equal null", Pair.create("a", "b").equals(null));
        assertFalse("not equal String", Pair.create("a", "b").equals("a"));
    }

    public void testPairEqualsNullElements() {
        assertTrue("null elements equal", Pair.create(null, null).equals(Pair.create(null, null)));
    }

    public void testPairHashCodeEqualObjects() {
        assertEquals("equal pairs share hashCode",
                Pair.create("a", "b").hashCode(), Pair.create("a", "b").hashCode());
    }

    public void testPairToStringNotNull() {
        assertNotNull("toString", Pair.create("a", "b").toString());
    }

    // ---------- android.util.Base64 ----------

    public void testNoWrapEncode() {
        assertEquals("Hello NO_WRAP", "SGVsbG8=",
                Base64.encodeToString("Hello".getBytes(), Base64.NO_WRAP));
    }

    public void testNoPaddingEncode() {
        assertEquals("Hello NO_WRAP|NO_PADDING", "SGVsbG8",
                Base64.encodeToString("Hello".getBytes(), Base64.NO_WRAP | Base64.NO_PADDING));
    }

    public void testUrlSafeAlphabet() {
        byte[] data = new byte[] { (byte) 0xfb, (byte) 0xff };
        assertEquals("default alphabet", "+/8=",
                Base64.encodeToString(data, Base64.NO_WRAP));
        assertEquals("url safe alphabet", "-_8=",
                Base64.encodeToString(data, Base64.URL_SAFE | Base64.NO_WRAP));
    }

    public void testRoundTripDefault() {
        byte[] data = "The quick brown fox jumps over the lazy dog".getBytes();
        byte[] decoded = Base64.decode(Base64.encodeToString(data, Base64.DEFAULT), Base64.DEFAULT);
        assertEquals("default round trip", new String(data), new String(decoded));
    }

    public void testRoundTripNoWrap() {
        byte[] data = "The quick brown fox".getBytes();
        byte[] decoded = Base64.decode(Base64.encodeToString(data, Base64.NO_WRAP), Base64.NO_WRAP);
        assertEquals("no wrap round trip", new String(data), new String(decoded));
    }

    public void testRoundTripUrlSafe() {
        byte[] data = new byte[] { (byte) 0xfb, (byte) 0xff, 0x01, 0x02 };
        byte[] decoded = Base64.decode(
                Base64.encodeToString(data, Base64.URL_SAFE | Base64.NO_WRAP),
                Base64.URL_SAFE | Base64.NO_WRAP);
        assertEquals("url safe round trip length", data.length, decoded.length);
        for (int i = 0; i < data.length; i++) {
            assertEquals("byte " + i, data[i], decoded[i]);
        }
    }

    public void testDecodeKnown() {
        assertEquals("decode SGVsbG8=", "Hello",
                new String(Base64.decode("SGVsbG8=", Base64.DEFAULT)));
    }

    public void testEncodeByteArray() {
        byte[] out = Base64.encode("Hello".getBytes(), Base64.NO_WRAP);
        assertEquals("encode bytes", "SGVsbG8=", new String(out));
    }

    public void testEncodeRange() {
        byte[] src = "xxHelloyy".getBytes();
        assertEquals("range encode", "SGVsbG8=",
                Base64.encodeToString(src, 2, 5, Base64.NO_WRAP));
    }

    public void testDecodeRange() {
        byte[] src = "xxSGVsbG8=yy".getBytes();
        assertEquals("range decode", "Hello", new String(Base64.decode(src, 2, 8, Base64.DEFAULT)));
    }

    public void testEncodeEmpty() {
        assertEquals("empty encode", "", Base64.encodeToString(new byte[0], Base64.NO_WRAP));
    }

    public void testDecodeEmpty() {
        assertEquals("empty decode length", 0, Base64.decode("", Base64.DEFAULT).length);
    }

    public void testDecodeInvalidCharacterThrows() {
        try {
            Base64.decode("!!!!", Base64.DEFAULT);
            fail("invalid base64 should throw IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    public void testDecodePaddingInMiddleThrows() {
        try {
            Base64.decode("SGV=sbG8=", Base64.DEFAULT);
            fail("padding in the middle should throw IllegalArgumentException");
        } catch (IllegalArgumentException expected) {
            // expected
        }
    }

    public void testDefaultWrapsLongInput() {
        String s = Base64.encodeToString(new byte[100], Base64.DEFAULT);
        assertTrue("default output is wrapped", s.indexOf('\n') >= 0);
    }

    public void testCrlfUsesCrLf() {
        String s = Base64.encodeToString(new byte[100], Base64.CRLF);
        assertTrue("CRLF output contains \\r\\n", s.indexOf("\r\n") >= 0);
    }

    public void testNoWrapLongInputHasNoNewline() {
        String s = Base64.encodeToString(new byte[100], Base64.NO_WRAP);
        assertTrue("NO_WRAP output has no newline", s.indexOf('\n') < 0);
    }
}
