package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import java.util.Arrays;

public class LangNumbersBooleanTests {

    public void testTrueConstant() {
        assertEquals("Boolean.TRUE.booleanValue()", true, Boolean.TRUE.booleanValue());
    }

    public void testFalseConstant() {
        assertEquals("Boolean.FALSE.booleanValue()", false, Boolean.FALSE.booleanValue());
    }

    public void testTrueAndFalseAreDistinct() {
        assertTrue("Boolean.TRUE and Boolean.FALSE are distinct objects", Boolean.TRUE != Boolean.FALSE);
    }

    public void testTypeIsPrimitiveBooleanClass() {
        assertSame("Boolean.TYPE is boolean.class", boolean.class, Boolean.TYPE);
    }

    public void testValueOfBooleanReturnsCanonicalTrue() {
        assertSame("Boolean.valueOf(true) returns TRUE", Boolean.TRUE, Boolean.valueOf(true));
    }

    public void testValueOfBooleanReturnsCanonicalFalse() {
        assertSame("Boolean.valueOf(false) returns FALSE", Boolean.FALSE, Boolean.valueOf(false));
    }

    public void testBooleanConstructorStoresTrue() {
        assertEquals("new Boolean(true).booleanValue()", true, new Boolean(true).booleanValue());
    }

    public void testBooleanConstructorStoresFalse() {
        assertEquals("new Boolean(false).booleanValue()", false, new Boolean(false).booleanValue());
    }

    public void testStringConstructorParsesTrue() {
        assertEquals("new Boolean(\"true\").booleanValue()", true, new Boolean("true").booleanValue());
    }

    public void testStringConstructorIsCaseInsensitive() {
        assertEquals("new Boolean(\"TrUe\").booleanValue()", true, new Boolean("TrUe").booleanValue());
    }

    public void testStringConstructorNonTrueIsFalse() {
        assertEquals("new Boolean(\"yes\").booleanValue()", false, new Boolean("yes").booleanValue());
    }

    public void testStringConstructorNullIsFalse() {
        assertEquals("new Boolean(null).booleanValue()", false, new Boolean((String) null).booleanValue());
    }

    public void testBooleanValueTrue() {
        assertEquals("new Boolean(true).booleanValue()", true, new Boolean(true).booleanValue());
    }

    public void testBooleanValueFalse() {
        assertEquals("new Boolean(false).booleanValue()", false, new Boolean(false).booleanValue());
    }

    public void testEqualsSameValue() {
        assertTrue("new Boolean(true) equals Boolean.TRUE", new Boolean(true).equals(Boolean.TRUE));
    }

    public void testEqualsDifferentValue() {
        assertFalse("Boolean.TRUE.equals(Boolean.FALSE)", Boolean.TRUE.equals(Boolean.FALSE));
    }

    public void testEqualsNull() {
        assertFalse("Boolean.TRUE.equals(null)", Boolean.TRUE.equals(null));
    }

    public void testEqualsOtherType() {
        assertFalse("Boolean.TRUE.equals(\"true\")", Boolean.TRUE.equals("true"));
    }

    public void testEqualsReflexive() {
        assertTrue("Boolean.TRUE.equals(Boolean.TRUE)", Boolean.TRUE.equals(Boolean.TRUE));
    }

    public void testHashCodeTrue() {
        assertEquals("Boolean.TRUE.hashCode()", 1231, Boolean.TRUE.hashCode());
    }

    public void testHashCodeFalse() {
        assertEquals("Boolean.FALSE.hashCode()", 1237, Boolean.FALSE.hashCode());
    }

    public void testHashCodeConsistentWithEquals() {
        assertEquals("equal Boolean values have equal hash codes",
                Boolean.TRUE.hashCode(), new Boolean(true).hashCode());
    }

    public void testStaticHashCodeTrue() {
        assertEquals("Boolean.hashCode(true)", 1231, Boolean.hashCode(true));
    }

    public void testStaticHashCodeFalse() {
        assertEquals("Boolean.hashCode(false)", 1237, Boolean.hashCode(false));
    }

    public void testStaticHashCodeMatchesInstance() {
        assertEquals("Boolean.hashCode(true) matches TRUE.hashCode()",
                Boolean.TRUE.hashCode(), Boolean.hashCode(true));
        assertEquals("Boolean.hashCode(false) matches FALSE.hashCode()",
                Boolean.FALSE.hashCode(), Boolean.hashCode(false));
    }

    public void testCompareToTrueVsFalse() {
        assertTrue("TRUE.compareTo(FALSE) > 0", Boolean.TRUE.compareTo(Boolean.FALSE) > 0);
    }

    public void testCompareToFalseVsTrue() {
        assertTrue("FALSE.compareTo(TRUE) < 0", Boolean.FALSE.compareTo(Boolean.TRUE) < 0);
    }

    public void testCompareToEqual() {
        assertEquals("TRUE.compareTo(TRUE)", 0, Boolean.TRUE.compareTo(Boolean.TRUE));
    }

    public void testCompareToNullThrows() {
        assertThrows("Boolean.TRUE.compareTo(null) throws NPE",
                NullPointerException.class, new Block() {
                    public void run() throws Throwable {
                        Boolean.TRUE.compareTo(null);
                    }
                });
    }

    public void testCompareTrueFalsePositive() {
        assertTrue("Boolean.compare(true, false) > 0", Boolean.compare(true, false) > 0);
    }

    public void testCompareFalseTrueNegative() {
        assertTrue("Boolean.compare(false, true) < 0", Boolean.compare(false, true) < 0);
    }

    public void testCompareEqualZero() {
        assertEquals("Boolean.compare(true, true)", 0, Boolean.compare(true, true));
        assertEquals("Boolean.compare(false, false)", 0, Boolean.compare(false, false));
    }

    public void testCompareIsAntisymmetric() {
        boolean[] values = { false, true };
        for (boolean a : values) {
            for (boolean b : values) {
                assertEquals("Boolean.compare antisymmetric for " + a + "," + b,
                        -Boolean.compare(a, b), Boolean.compare(b, a));
            }
        }
    }

    public void testToStringInstanceTrue() {
        assertEquals("Boolean.TRUE.toString()", "true", Boolean.TRUE.toString());
    }

    public void testToStringInstanceFalse() {
        assertEquals("Boolean.FALSE.toString()", "false", Boolean.FALSE.toString());
    }

    public void testToStringStaticTrue() {
        assertEquals("Boolean.toString(true)", "true", Boolean.toString(true));
    }

    public void testToStringStaticFalse() {
        assertEquals("Boolean.toString(false)", "false", Boolean.toString(false));
    }

    public void testToStringMatchesStringValueOf() {
        assertEquals("Boolean.toString(true) matches String.valueOf(true)",
                String.valueOf(true), Boolean.toString(true));
        assertEquals("Boolean.toString(false) matches String.valueOf(false)",
                String.valueOf(false), Boolean.toString(false));
    }

    public void testParseBooleanTrue() {
        assertTrue("Boolean.parseBoolean(\"true\")", Boolean.parseBoolean("true"));
    }

    public void testParseBooleanCaseInsensitive() {
        assertTrue("Boolean.parseBoolean(\"TRUE\")", Boolean.parseBoolean("TRUE"));
        assertTrue("Boolean.parseBoolean(\"TrUe\")", Boolean.parseBoolean("TrUe"));
    }

    public void testParseBooleanFalse() {
        assertFalse("Boolean.parseBoolean(\"false\")", Boolean.parseBoolean("false"));
    }

    public void testParseBooleanNull() {
        assertFalse("Boolean.parseBoolean(null)", Boolean.parseBoolean(null));
    }

    public void testParseBooleanEmpty() {
        assertFalse("Boolean.parseBoolean(\"\")", Boolean.parseBoolean(""));
    }

    public void testParseBooleanWhitespaceIsFalse() {
        assertFalse("Boolean.parseBoolean(\" true\")", Boolean.parseBoolean(" true"));
        assertFalse("Boolean.parseBoolean(\"true \")", Boolean.parseBoolean("true "));
    }

    public void testValueOfStringTrue() {
        assertSame("Boolean.valueOf(\"true\") is TRUE", Boolean.TRUE, Boolean.valueOf("true"));
    }

    public void testValueOfStringCaseInsensitive() {
        assertSame("Boolean.valueOf(\"TRUE\") is TRUE", Boolean.TRUE, Boolean.valueOf("TRUE"));
    }

    public void testValueOfStringFalse() {
        assertSame("Boolean.valueOf(\"false\") is FALSE", Boolean.FALSE, Boolean.valueOf("false"));
    }

    public void testValueOfStringNull() {
        assertSame("Boolean.valueOf((String) null) is FALSE", Boolean.FALSE, Boolean.valueOf((String) null));
    }

    public void testValueOfStringReturnsCanonical() {
        assertSame("Boolean.valueOf(\"true\") canonical", Boolean.TRUE, Boolean.valueOf("true"));
        assertSame("Boolean.valueOf(\"false\") canonical", Boolean.FALSE, Boolean.valueOf("false"));
    }

    public void testGetBooleanNull() {
        assertFalse("Boolean.getBoolean(null)", Boolean.getBoolean(null));
    }

    public void testGetBooleanEmpty() {
        assertFalse("Boolean.getBoolean(\"\")", Boolean.getBoolean(""));
    }

    public void testGetBooleanMissingProperty() {
        String key = "jbr.selftest.getBoolean.missing";
        System.clearProperty(key);
        assertFalse("Boolean.getBoolean(missing)", Boolean.getBoolean(key));
    }

    public void testGetBooleanTrueProperty() {
        String key = "jbr.selftest.getBoolean.true";
        System.setProperty(key, "true");
        try {
            assertTrue("Boolean.getBoolean(true property)", Boolean.getBoolean(key));
        } finally {
            System.clearProperty(key);
        }
    }

    public void testGetBooleanCaseInsensitiveProperty() {
        String key = "jbr.selftest.getBoolean.case";
        System.setProperty(key, "TrUe");
        try {
            assertTrue("Boolean.getBoolean(case-insensitive property)", Boolean.getBoolean(key));
        } finally {
            System.clearProperty(key);
        }
    }

    public void testGetBooleanFalseProperty() {
        String key = "jbr.selftest.getBoolean.false";
        System.setProperty(key, "false");
        try {
            assertFalse("Boolean.getBoolean(false property)", Boolean.getBoolean(key));
        } finally {
            System.clearProperty(key);
        }
    }

    public void testLogicalAndTruthTable() {
        assertEquals("logicalAnd(true,true)", true, Boolean.logicalAnd(true, true));
        assertEquals("logicalAnd(true,false)", false, Boolean.logicalAnd(true, false));
        assertEquals("logicalAnd(false,true)", false, Boolean.logicalAnd(false, true));
        assertEquals("logicalAnd(false,false)", false, Boolean.logicalAnd(false, false));
    }

    public void testLogicalOrTruthTable() {
        assertEquals("logicalOr(true,true)", true, Boolean.logicalOr(true, true));
        assertEquals("logicalOr(true,false)", true, Boolean.logicalOr(true, false));
        assertEquals("logicalOr(false,true)", true, Boolean.logicalOr(false, true));
        assertEquals("logicalOr(false,false)", false, Boolean.logicalOr(false, false));
    }

    public void testLogicalXorTruthTable() {
        assertEquals("logicalXor(true,true)", false, Boolean.logicalXor(true, true));
        assertEquals("logicalXor(true,false)", true, Boolean.logicalXor(true, false));
        assertEquals("logicalXor(false,true)", true, Boolean.logicalXor(false, true));
        assertEquals("logicalXor(false,false)", false, Boolean.logicalXor(false, false));
    }

    public void testLogicalAndIdentity() {
        assertEquals("logicalAnd(true,x) is x", true, Boolean.logicalAnd(true, true));
        assertEquals("logicalAnd(false,x) is false", false, Boolean.logicalAnd(false, true));
    }

    public void testLogicalOrIdentity() {
        assertEquals("logicalOr(false,x) is x", true, Boolean.logicalOr(false, true));
        assertEquals("logicalOr(true,x) is true", true, Boolean.logicalOr(true, false));
    }

    public void testLogicalXorComplement() {
        assertEquals("logicalXor(true,x) is !x", false, Boolean.logicalXor(true, true));
        assertEquals("logicalXor(false,x) is x", true, Boolean.logicalXor(false, true));
    }

    public void testCompareToMatchesCompare() {
        Boolean[] values = { Boolean.TRUE, Boolean.FALSE };
        for (Boolean a : values) {
            for (Boolean b : values) {
                assertEquals("compareTo matches compare for " + a + "," + b,
                        Boolean.compare(a.booleanValue(), b.booleanValue()), a.compareTo(b));
            }
        }
    }

    public void testParseBooleanAndValueOfStringAgree() {
        String[] inputs = { null, "", "true", "TRUE", "false", "yes", " true" };
        for (String s : inputs) {
            assertEquals("parseBoolean and valueOf agree for " + s,
                    Boolean.valueOf(Boolean.parseBoolean(s)), Boolean.valueOf(s));
        }
    }

    public void testStringConstructorAndParseBooleanAgree() {
        String[] inputs = { null, "", "true", "TRUE", "false", "yes", " true" };
        for (String s : inputs) {
            assertEquals("constructor and parseBoolean agree for " + s,
                    Boolean.parseBoolean(s), new Boolean(s).booleanValue());
        }
    }

    public void testTrueFalseNotEqual() {
        assertFalse("TRUE.equals(FALSE)", Boolean.TRUE.equals(Boolean.FALSE));
        assertFalse("FALSE.equals(TRUE)", Boolean.FALSE.equals(Boolean.TRUE));
    }

    public void testToStringRoundTrip() {
        assertSame("valueOf(toString(true)) is TRUE",
                Boolean.TRUE, Boolean.valueOf(Boolean.toString(true)));
        assertSame("valueOf(toString(false)) is FALSE",
                Boolean.FALSE, Boolean.valueOf(Boolean.toString(false)));
    }

    public void testSortingUsesCompareTo() {
        Boolean[] values = { Boolean.TRUE, Boolean.FALSE, Boolean.TRUE, Boolean.FALSE };
        Arrays.sort(values);
        assertSame("sorted[0] is FALSE", Boolean.FALSE, values[0]);
        assertSame("sorted[1] is FALSE", Boolean.FALSE, values[1]);
        assertSame("sorted[2] is TRUE", Boolean.TRUE, values[2]);
        assertSame("sorted[3] is TRUE", Boolean.TRUE, values[3]);
    }
}
