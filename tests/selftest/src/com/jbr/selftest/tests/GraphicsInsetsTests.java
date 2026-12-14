package com.jbr.selftest.tests;

import android.graphics.Insets;
import android.graphics.Rect;
import android.os.Parcel;

import static com.jbr.selftest.JbrCheck.assertEquals;
import static com.jbr.selftest.JbrCheck.assertNotNull;
import static com.jbr.selftest.JbrCheck.assertNull;
import static com.jbr.selftest.JbrCheck.assertSame;
import static com.jbr.selftest.JbrCheck.assertTrue;
import static com.jbr.selftest.JbrCheck.assertFalse;

/**
 * Tests for the public API of android.graphics.Insets against the documented
 * Android 10 behaviour: factory methods, component-wise math, equality,
 * hashing, toString and Parcelable round-trips.
 */
public class GraphicsInsetsTests {

    // ------------------------------------------------------------------
    // NONE and of(int, int, int, int)
    // ------------------------------------------------------------------

    public void testNoneFieldsAreZero() {
        assertEquals("NONE.left", 0L, (long) Insets.NONE.left);
        assertEquals("NONE.top", 0L, (long) Insets.NONE.top);
        assertEquals("NONE.right", 0L, (long) Insets.NONE.right);
        assertEquals("NONE.bottom", 0L, (long) Insets.NONE.bottom);
    }

    public void testOfAllZeroReturnsNoneInstance() {
        assertSame("of(0,0,0,0) must be NONE", Insets.NONE, Insets.of(0, 0, 0, 0));
    }

    public void testOfSingleNonZeroIsNotNone() {
        assertFalse("of(0,0,0,1) != NONE", Insets.of(0, 0, 0, 1).equals(Insets.NONE));
        assertFalse("of(1,0,0,0) != NONE", Insets.of(1, 0, 0, 0).equals(Insets.NONE));
    }

    public void testOfPreservesFields() {
        Insets i = Insets.of(1, 2, 3, 4);
        assertEquals("left", 1L, (long) i.left);
        assertEquals("top", 2L, (long) i.top);
        assertEquals("right", 3L, (long) i.right);
        assertEquals("bottom", 4L, (long) i.bottom);
    }

    public void testOfNegativeValues() {
        Insets i = Insets.of(-1, -2, -3, -4);
        assertEquals("left", -1L, (long) i.left);
        assertEquals("top", -2L, (long) i.top);
        assertEquals("right", -3L, (long) i.right);
        assertEquals("bottom", -4L, (long) i.bottom);
    }

    public void testOfEqualValuesAreEqual() {
        assertEquals("same values equal", Insets.of(5, 6, 7, 8), Insets.of(5, 6, 7, 8));
    }

    public void testOfDoesNotAliasNone() {
        Insets i = Insets.of(0, 0, 0, 5);
        assertFalse("mixed zeros not NONE", i == Insets.NONE);
    }

    // ------------------------------------------------------------------
    // of(Rect)
    // ------------------------------------------------------------------

    public void testOfRectNullReturnsNone() {
        assertSame("of(null) must be NONE", Insets.NONE, Insets.of((Rect) null));
    }

    public void testOfRectCopiesFields() {
        Rect r = new Rect(10, 20, 30, 40);
        Insets i = Insets.of(r);
        assertEquals("left", 10L, (long) i.left);
        assertEquals("top", 20L, (long) i.top);
        assertEquals("right", 30L, (long) i.right);
        assertEquals("bottom", 40L, (long) i.bottom);
    }

    public void testOfEmptyRectReturnsNone() {
        assertSame("of(empty rect) must be NONE", Insets.NONE, Insets.of(new Rect()));
    }

    public void testOfRectIsSnapshot() {
        Rect r = new Rect(1, 2, 3, 4);
        Insets i = Insets.of(r);
        r.set(9, 9, 9, 9);
        assertEquals("left unchanged", 1L, (long) i.left);
        assertEquals("bottom unchanged", 4L, (long) i.bottom);
    }

    // ------------------------------------------------------------------
    // add
    // ------------------------------------------------------------------

    public void testAddComponents() {
        Insets s = Insets.add(Insets.of(1, 2, 3, 4), Insets.of(10, 20, 30, 40));
        assertEquals("left", 11L, (long) s.left);
        assertEquals("top", 22L, (long) s.top);
        assertEquals("right", 33L, (long) s.right);
        assertEquals("bottom", 44L, (long) s.bottom);
    }

    public void testAddWithNoneIsIdentity() {
        Insets a = Insets.of(1, 2, 3, 4);
        assertEquals("a + NONE", a, Insets.add(a, Insets.NONE));
        assertEquals("NONE + a", a, Insets.add(Insets.NONE, a));
    }

    public void testAddIsCommutative() {
        Insets a = Insets.of(1, 2, 3, 4);
        Insets b = Insets.of(5, 6, 7, 8);
        assertEquals("a+b == b+a", Insets.add(a, b), Insets.add(b, a));
    }

    public void testAddIsAssociative() {
        Insets a = Insets.of(1, 2, 3, 4);
        Insets b = Insets.of(5, 6, 7, 8);
        Insets c = Insets.of(9, 10, 11, 12);
        assertEquals("(a+b)+c == a+(b+c)", Insets.add(Insets.add(a, b), c), Insets.add(a, Insets.add(b, c)));
    }

    public void testAddNegativeCancels() {
        Insets a = Insets.of(5, 6, 7, 8);
        Insets b = Insets.of(-5, -6, -7, -8);
        assertSame("a + (-a) is NONE", Insets.NONE, Insets.add(a, b));
    }

    public void testAddZeroInsets() {
        Insets a = Insets.of(3, 4, 5, 6);
        assertEquals("a + 0", a, Insets.add(a, Insets.of(0, 0, 0, 0)));
    }

    // ------------------------------------------------------------------
    // subtract
    // ------------------------------------------------------------------

    public void testSubtractComponents() {
        Insets s = Insets.subtract(Insets.of(10, 20, 30, 40), Insets.of(1, 2, 3, 4));
        assertEquals("left", 9L, (long) s.left);
        assertEquals("top", 18L, (long) s.top);
        assertEquals("right", 27L, (long) s.right);
        assertEquals("bottom", 36L, (long) s.bottom);
    }

    public void testSubtractWithNoneIsIdentity() {
        Insets a = Insets.of(1, 2, 3, 4);
        assertEquals("a - NONE", a, Insets.subtract(a, Insets.NONE));
    }

    public void testSubtractSelfIsNone() {
        Insets a = Insets.of(7, 8, 9, 10);
        assertSame("a - a is NONE", Insets.NONE, Insets.subtract(a, a));
    }

    public void testSubtractThenAddRoundTrips() {
        Insets a = Insets.of(10, 20, 30, 40);
        Insets b = Insets.of(1, 2, 3, 4);
        assertEquals("(a-b)+b == a", a, Insets.add(Insets.subtract(a, b), b));
    }

    public void testSubtractProducesNegative() {
        Insets s = Insets.subtract(Insets.of(1, 1, 1, 1), Insets.of(2, 2, 2, 2));
        assertEquals("left", -1L, (long) s.left);
        assertEquals("bottom", -1L, (long) s.bottom);
    }

    // ------------------------------------------------------------------
    // max
    // ------------------------------------------------------------------

    public void testMaxComponents() {
        Insets m = Insets.max(Insets.of(1, 9, 3, 7), Insets.of(5, 2, 8, 4));
        assertEquals("left", 5L, (long) m.left);
        assertEquals("top", 9L, (long) m.top);
        assertEquals("right", 8L, (long) m.right);
        assertEquals("bottom", 7L, (long) m.bottom);
    }

    public void testMaxWithNoneReturnsOther() {
        Insets a = Insets.of(1, 2, 3, 4);
        assertEquals("max(a, NONE)", a, Insets.max(a, Insets.NONE));
        assertEquals("max(NONE, a)", a, Insets.max(Insets.NONE, a));
    }

    public void testMaxIsCommutative() {
        Insets a = Insets.of(1, 9, 3, 7);
        Insets b = Insets.of(5, 2, 8, 4);
        assertEquals("max(a,b) == max(b,a)", Insets.max(a, b), Insets.max(b, a));
    }

    public void testMaxIsIdempotent() {
        Insets a = Insets.of(1, 9, 3, 7);
        assertEquals("max(a,a) == a", a, Insets.max(a, a));
    }

    public void testMaxWithNegatives() {
        Insets m = Insets.max(Insets.of(-5, -1, -3, -9), Insets.of(-2, -7, -4, -8));
        assertEquals("left", -2L, (long) m.left);
        assertEquals("top", -1L, (long) m.top);
        assertEquals("right", -3L, (long) m.right);
        assertEquals("bottom", -8L, (long) m.bottom);
    }

    // ------------------------------------------------------------------
    // min
    // ------------------------------------------------------------------

    public void testMinComponents() {
        Insets m = Insets.min(Insets.of(1, 9, 3, 7), Insets.of(5, 2, 8, 4));
        assertEquals("left", 1L, (long) m.left);
        assertEquals("top", 2L, (long) m.top);
        assertEquals("right", 3L, (long) m.right);
        assertEquals("bottom", 4L, (long) m.bottom);
    }

    public void testMinWithNoneReturnsOther() {
        Insets a = Insets.of(1, 2, 3, 4);
        assertEquals("min(a, NONE)", Insets.NONE, Insets.min(a, Insets.NONE));
        assertEquals("min(NONE, a)", Insets.NONE, Insets.min(Insets.NONE, a));
    }

    public void testMinIsCommutative() {
        Insets a = Insets.of(1, 9, 3, 7);
        Insets b = Insets.of(5, 2, 8, 4);
        assertEquals("min(a,b) == min(b,a)", Insets.min(a, b), Insets.min(b, a));
    }

    public void testMinIsIdempotent() {
        Insets a = Insets.of(1, 9, 3, 7);
        assertEquals("min(a,a) == a", a, Insets.min(a, a));
    }

    public void testMinWithNegatives() {
        Insets m = Insets.min(Insets.of(-5, -1, -3, -9), Insets.of(-2, -7, -4, -8));
        assertEquals("left", -5L, (long) m.left);
        assertEquals("top", -7L, (long) m.top);
        assertEquals("right", -4L, (long) m.right);
        assertEquals("bottom", -9L, (long) m.bottom);
    }

    public void testMaxAndMinBoundEachOther() {
        Insets a = Insets.of(1, 9, 3, 7);
        Insets b = Insets.of(5, 2, 8, 4);
        Insets hi = Insets.max(a, b);
        Insets lo = Insets.min(a, b);
        assertEquals("max >= min on left", true, hi.left >= lo.left);
        assertEquals("max >= min on top", true, hi.top >= lo.top);
        assertEquals("max >= min on right", true, hi.right >= lo.right);
        assertEquals("max >= min on bottom", true, hi.bottom >= lo.bottom);
    }

    // ------------------------------------------------------------------
    // equals
    // ------------------------------------------------------------------

    public void testEqualsSameInstance() {
        Insets a = Insets.of(1, 2, 3, 4);
        assertTrue("a.equals(a)", a.equals(a));
    }

    public void testEqualsEqualValues() {
        assertTrue("equal values", Insets.of(1, 2, 3, 4).equals(Insets.of(1, 2, 3, 4)));
    }

    public void testEqualsNullIsFalse() {
        assertFalse("equals(null)", Insets.of(1, 2, 3, 4).equals(null));
    }

    public void testEqualsOtherTypeIsFalse() {
        assertFalse("equals(String)", Insets.of(1, 2, 3, 4).equals("1,2,3,4"));
    }

    public void testEqualsLeftDiffers() {
        assertFalse("left differs", Insets.of(1, 2, 3, 4).equals(Insets.of(9, 2, 3, 4)));
    }

    public void testEqualsTopDiffers() {
        assertFalse("top differs", Insets.of(1, 2, 3, 4).equals(Insets.of(1, 9, 3, 4)));
    }

    public void testEqualsRightDiffers() {
        assertFalse("right differs", Insets.of(1, 2, 3, 4).equals(Insets.of(1, 2, 9, 4)));
    }

    public void testEqualsBottomDiffers() {
        assertFalse("bottom differs", Insets.of(1, 2, 3, 4).equals(Insets.of(1, 2, 3, 9)));
    }

    public void testEqualsIsSymmetric() {
        Insets a = Insets.of(1, 2, 3, 4);
        Insets b = Insets.of(1, 2, 3, 4);
        assertTrue("a.equals(b)", a.equals(b));
        assertTrue("b.equals(a)", b.equals(a));
    }

    public void testNoneEqualsOfZeros() {
        assertTrue("NONE equals of(0,0,0,0)", Insets.NONE.equals(Insets.of(0, 0, 0, 0)));
    }

    // ------------------------------------------------------------------
    // hashCode
    // ------------------------------------------------------------------

    public void testHashCodeEqualObjects() {
        assertEquals("hash of equal objects", Insets.of(1, 2, 3, 4).hashCode(), Insets.of(1, 2, 3, 4).hashCode());
    }

    public void testHashCodeNoneConsistent() {
        assertEquals("hash NONE == of(0,0,0,0)", Insets.NONE.hashCode(), Insets.of(0, 0, 0, 0).hashCode());
    }

    public void testHashCodeStable() {
        Insets a = Insets.of(5, 6, 7, 8);
        assertEquals("hash stable", a.hashCode(), a.hashCode());
    }

    public void testHashCodeDiffersForDifferentValues() {
        // Not a contract, but a strong sanity check for a value class.
        assertFalse("hash of (1,2,3,4) != (4,3,2,1)",
                Insets.of(1, 2, 3, 4).hashCode() == Insets.of(4, 3, 2, 1).hashCode());
    }

    // ------------------------------------------------------------------
    // toString
    // ------------------------------------------------------------------

    public void testToStringContainsAllFields() {
        String s = Insets.of(1, 2, 3, 4).toString();
        assertTrue("contains left=1: " + s, s.contains("left=1"));
        assertTrue("contains top=2: " + s, s.contains("top=2"));
        assertTrue("contains right=3: " + s, s.contains("right=3"));
        assertTrue("contains bottom=4: " + s, s.contains("bottom=4"));
    }

    public void testToStringShape() {
        String s = Insets.of(1, 2, 3, 4).toString();
        assertTrue("starts with Insets{: " + s, s.startsWith("Insets{"));
        assertTrue("ends with }: " + s, s.endsWith("}"));
    }

    public void testToStringNone() {
        String s = Insets.NONE.toString();
        assertTrue("NONE contains left=0: " + s, s.contains("left=0"));
        assertTrue("NONE contains bottom=0: " + s, s.contains("bottom=0"));
    }

    public void testToStringNegative() {
        String s = Insets.of(-1, -2, -3, -4).toString();
        assertTrue("contains left=-1: " + s, s.contains("left=-1"));
        assertTrue("contains bottom=-4: " + s, s.contains("bottom=-4"));
    }

    // ------------------------------------------------------------------
    // Parcelable
    // ------------------------------------------------------------------

    public void testDescribeContentsIsZero() {
        assertEquals("describeContents", 0L, (long) Insets.of(1, 2, 3, 4).describeContents());
    }

    public void testParcelRoundTrip() {
        Insets in = Insets.of(1, 2, 3, 4);
        Parcel p = Parcel.obtain();
        try {
            in.writeToParcel(p, 0);
            p.setDataPosition(0);
            Insets out = Insets.CREATOR.createFromParcel(p);
            assertEquals("round-trip", in, out);
        } finally {
            p.recycle();
        }
    }

    public void testParcelRoundTripNone() {
        Parcel p = Parcel.obtain();
        try {
            Insets.NONE.writeToParcel(p, 0);
            p.setDataPosition(0);
            Insets out = Insets.CREATOR.createFromParcel(p);
            assertEquals("NONE round-trip", Insets.NONE, out);
        } finally {
            p.recycle();
        }
    }

    public void testParcelRoundTripNegative() {
        Insets in = Insets.of(-1, -2, -3, -4);
        Parcel p = Parcel.obtain();
        try {
            in.writeToParcel(p, 0);
            p.setDataPosition(0);
            Insets out = Insets.CREATOR.createFromParcel(p);
            assertEquals("negative round-trip", in, out);
        } finally {
            p.recycle();
        }
    }

    public void testParcelRoundTripTwiceInSameParcel() {
        Insets a = Insets.of(1, 2, 3, 4);
        Insets b = Insets.of(5, 6, 7, 8);
        Parcel p = Parcel.obtain();
        try {
            a.writeToParcel(p, 0);
            b.writeToParcel(p, 0);
            p.setDataPosition(0);
            assertEquals("first from parcel", a, Insets.CREATOR.createFromParcel(p));
            assertEquals("second from parcel", b, Insets.CREATOR.createFromParcel(p));
        } finally {
            p.recycle();
        }
    }

    public void testCreatorNewArray() {
        Insets[] arr = Insets.CREATOR.newArray(3);
        assertNotNull("array", arr);
        assertEquals("length", 3L, (long) arr.length);
        assertNull("element initially null", arr[0]);
    }

    public void testCreatorNewArrayZero() {
        Insets[] arr = Insets.CREATOR.newArray(0);
        assertNotNull("array", arr);
        assertEquals("length", 0L, (long) arr.length);
    }

    // ------------------------------------------------------------------
    // Immutability / value semantics
    // ------------------------------------------------------------------

    public void testAddDoesNotMutateOperands() {
        Insets a = Insets.of(1, 2, 3, 4);
        Insets b = Insets.of(5, 6, 7, 8);
        Insets.add(a, b);
        assertEquals("a unchanged", Insets.of(1, 2, 3, 4), a);
        assertEquals("b unchanged", Insets.of(5, 6, 7, 8), b);
    }

    public void testMaxDoesNotMutateOperands() {
        Insets a = Insets.of(1, 9, 3, 7);
        Insets b = Insets.of(5, 2, 8, 4);
        Insets.max(a, b);
        assertEquals("a unchanged", Insets.of(1, 9, 3, 7), a);
        assertEquals("b unchanged", Insets.of(5, 2, 8, 4), b);
    }

    public void testUsableAsMapKey() {
        java.util.HashMap<Insets, String> map = new java.util.HashMap<Insets, String>();
        map.put(Insets.of(1, 2, 3, 4), "a");
        assertEquals("lookup by equal key", "a", map.get(Insets.of(1, 2, 3, 4)));
        assertNull("different key", map.get(Insets.of(4, 3, 2, 1)));
    }
}
