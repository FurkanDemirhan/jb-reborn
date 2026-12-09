package com.jbr.selftest.tests;

import android.os.Binder;
import android.os.Parcel;
import android.os.Process;
import android.os.UserHandle;

import static com.jbr.selftest.JbrCheck.*;

/**
 * Tests for android.os.UserHandle's public surface: the Parcelable contract,
 * equality, hashing and the uid/user-id helpers.
 */
public class OsParcelUserHandleTests {

    private static UserHandle handle(int id) {
        return new UserHandle(id);
    }

    private static UserHandle roundTrip(UserHandle h) {
        Parcel p = Parcel.obtain();
        try {
            UserHandle.writeToParcel(h, p);
            p.setDataPosition(0);
            return UserHandle.readFromParcel(p);
        } finally {
            p.recycle();
        }
    }

    // ---------------------------------------------------------------- Parcel

    public void testRoundTripZero() {
        UserHandle out = roundTrip(handle(0));
        assertNotNull("round trip 0 is not null", out);
        assertEquals("round trip 0 id", 0, out.getIdentifier());
    }

    public void testRoundTripPerUserRange() {
        UserHandle out = roundTrip(handle(UserHandle.PER_USER_RANGE));
        assertEquals("round trip PER_USER_RANGE id",
                UserHandle.PER_USER_RANGE, out.getIdentifier());
    }

    public void testRoundTripTen() {
        UserHandle out = roundTrip(handle(10));
        assertEquals("round trip 10 id", 10, out.getIdentifier());
        assertTrue("round trip 10 equals", handle(10).equals(out));
    }

    public void testRoundTripAll() {
        UserHandle out = roundTrip(UserHandle.ALL);
        assertEquals("round trip ALL id", -1, out.getIdentifier());
        assertTrue("round trip ALL equals", UserHandle.ALL.equals(out));
    }

    public void testRoundTripCurrent() {
        UserHandle out = roundTrip(UserHandle.CURRENT);
        assertEquals("round trip CURRENT id", -2, out.getIdentifier());
    }

    public void testRoundTripCurrentOrSelf() {
        UserHandle out = roundTrip(UserHandle.CURRENT_OR_SELF);
        assertEquals("round trip CURRENT_OR_SELF id", -3, out.getIdentifier());
    }

    public void testRoundTripOwner() {
        UserHandle out = roundTrip(UserHandle.OWNER);
        assertEquals("round trip OWNER id", 0, out.getIdentifier());
        assertTrue("round trip OWNER equals", UserHandle.OWNER.equals(out));
    }

    public void testRoundTripMaxInt() {
        UserHandle out = roundTrip(handle(Integer.MAX_VALUE));
        assertEquals("round trip MAX_VALUE id", Integer.MAX_VALUE, out.getIdentifier());
    }

    public void testRoundTripMinInt() {
        UserHandle out = roundTrip(handle(Integer.MIN_VALUE));
        assertEquals("round trip MIN_VALUE id", Integer.MIN_VALUE, out.getIdentifier());
    }

    public void testRoundTripNegative() {
        UserHandle out = roundTrip(handle(-42));
        assertEquals("round trip -42 id", -42, out.getIdentifier());
    }

    public void testRoundTripNull() {
        assertNull("writeToParcel(null) reads back null", roundTrip(null));
    }

    public void testRoundTripUserNull() {
        assertNull("USER_NULL handle reads back null",
                roundTrip(handle(UserHandle.USER_NULL)));
    }

    public void testRoundTripMinus9999() {
        UserHandle out = roundTrip(handle(UserHandle.USER_NULL + 1));
        assertNotNull("USER_NULL + 1 is not null", out);
        assertEquals("USER_NULL + 1 id", UserHandle.USER_NULL + 1, out.getIdentifier());
    }

    public void testWriteSequenceOfHandles() {
        Parcel p = Parcel.obtain();
        try {
            UserHandle.writeToParcel(handle(1), p);
            UserHandle.writeToParcel(handle(2), p);
            UserHandle.writeToParcel(null, p);
            p.setDataPosition(0);
            assertEquals("first handle", 1, UserHandle.readFromParcel(p).getIdentifier());
            assertEquals("second handle", 2, UserHandle.readFromParcel(p).getIdentifier());
            assertNull("third handle is null", UserHandle.readFromParcel(p));
        } finally {
            p.recycle();
        }
    }

    public void testInstanceWriteToParcelWritesOneInt() {
        Parcel p = Parcel.obtain();
        try {
            handle(42).writeToParcel(p, 0);
            assertEquals("one int written", 4, p.dataSize());
            p.setDataPosition(0);
            assertEquals("parcel ctor reads id", 42, new UserHandle(p).getIdentifier());
        } finally {
            p.recycle();
        }
    }

    public void testParcelConstructorReadsHandle() {
        Parcel p = Parcel.obtain();
        try {
            p.writeInt(-7);
            p.setDataPosition(0);
            assertEquals("parcel ctor reads -7", -7, new UserHandle(p).getIdentifier());
        } finally {
            p.recycle();
        }
    }

    public void testCreatorCreateFromParcel() {
        Parcel p = Parcel.obtain();
        try {
            UserHandle.writeToParcel(handle(5), p);
            p.setDataPosition(0);
            UserHandle out = UserHandle.CREATOR.createFromParcel(p);
            assertEquals("creator reads 5", 5, out.getIdentifier());
        } finally {
            p.recycle();
        }
    }

    public void testCreatorCreateFromParcelNegative() {
        Parcel p = Parcel.obtain();
        try {
            p.writeInt(-100);
            p.setDataPosition(0);
            assertEquals("creator reads -100", -100,
                    UserHandle.CREATOR.createFromParcel(p).getIdentifier());
        } finally {
            p.recycle();
        }
    }

    public void testCreatorNewArrayZero() {
        UserHandle[] array = UserHandle.CREATOR.newArray(0);
        assertNotNull("newArray(0) is not null", array);
        assertEquals("newArray(0) length", 0, array.length);
    }

    public void testCreatorNewArrayLength() {
        UserHandle[] array = UserHandle.CREATOR.newArray(3);
        assertEquals("newArray(3) length", 3, array.length);
    }

    public void testCreatorNewArrayElementsNull() {
        UserHandle[] array = UserHandle.CREATOR.newArray(2);
        assertNull("newArray element 0 is null", array[0]);
        assertNull("newArray element 1 is null", array[1]);
    }

    public void testDescribeContentsZero() {
        assertEquals("describeContents is 0", 0, handle(3).describeContents());
    }

    public void testWriteParcelableReadParcelable() {
        Parcel p = Parcel.obtain();
        try {
            p.writeParcelable(handle(9), 0);
            p.setDataPosition(0);
            UserHandle out = p.readParcelable(UserHandle.class.getClassLoader());
            assertNotNull("readParcelable is not null", out);
            assertEquals("readParcelable id", 9, out.getIdentifier());
        } finally {
            p.recycle();
        }
    }

    public void testWriteParcelableNull() {
        Parcel p = Parcel.obtain();
        try {
            p.writeParcelable(null, 0);
            p.setDataPosition(0);
            assertNull("readParcelable null", p.readParcelable(UserHandle.class.getClassLoader()));
        } finally {
            p.recycle();
        }
    }

    public void testWriteValueReadValue() {
        Parcel p = Parcel.obtain();
        try {
            p.writeValue(handle(11));
            p.setDataPosition(0);
            Object value = p.readValue(null);
            assertTrue("readValue is a UserHandle", value instanceof UserHandle);
            assertEquals("readValue id", 11, ((UserHandle) value).getIdentifier());
        } finally {
            p.recycle();
        }
    }

    public void testWriteValueNull() {
        Parcel p = Parcel.obtain();
        try {
            p.writeValue(null);
            p.setDataPosition(0);
            assertNull("readValue null", p.readValue(null));
        } finally {
            p.recycle();
        }
    }

    public void testMarshallUnmarshall() {
        Parcel p = Parcel.obtain();
        Parcel q = Parcel.obtain();
        try {
            UserHandle.writeToParcel(handle(77), p);
            byte[] bytes = p.marshall();
            q.unmarshall(bytes, 0, bytes.length);
            q.setDataPosition(0);
            assertEquals("marshalled handle", 77,
                    UserHandle.readFromParcel(q).getIdentifier());
        } finally {
            p.recycle();
            q.recycle();
        }
    }

    public void testParcelRoundTripEqualsOriginal() {
        UserHandle original = handle(1234);
        assertTrue("parcel round trip equals", original.equals(roundTrip(original)));
    }

    public void testParcelRoundTripHashCode() {
        UserHandle original = handle(-55);
        assertEquals("parcel round trip hashCode",
                original.hashCode(), roundTrip(original).hashCode());
    }

    // ------------------------------------------------- equality / hashing

    public void testEqualsSameId() {
        assertTrue("same id equals", handle(7).equals(handle(7)));
    }

    public void testEqualsDifferentId() {
        assertFalse("different id not equals", handle(7).equals(handle(8)));
    }

    public void testEqualsNull() {
        assertFalse("equals(null) is false", handle(0).equals(null));
    }

    public void testEqualsOtherType() {
        assertFalse("equals(Integer) is false", handle(0).equals(Integer.valueOf(0)));
    }

    public void testEqualsString() {
        assertFalse("equals(String) is false", handle(0).equals("0"));
    }

    public void testEqualsSelf() {
        UserHandle h = handle(31);
        assertTrue("equals(self)", h.equals(h));
    }

    public void testEqualsSymmetry() {
        UserHandle a = handle(4);
        UserHandle b = handle(4);
        assertEquals("equals is symmetric", a.equals(b), b.equals(a));
    }

    public void testEqualsConstants() {
        assertTrue("ALL equals -1", UserHandle.ALL.equals(handle(-1)));
        assertTrue("CURRENT equals -2", UserHandle.CURRENT.equals(handle(-2)));
        assertTrue("CURRENT_OR_SELF equals -3",
                UserHandle.CURRENT_OR_SELF.equals(handle(-3)));
        assertTrue("OWNER equals 0", UserHandle.OWNER.equals(handle(0)));
    }

    public void testHashCodeIsIdentifier() {
        assertEquals("hashCode is identifier", 17, handle(17).hashCode());
    }

    public void testHashCodeEqualForEqualHandles() {
        assertEquals("equal handles share hashCode",
                handle(9).hashCode(), handle(9).hashCode());
    }

    public void testHashCodeNegative() {
        assertEquals("negative hashCode", -1, handle(-1).hashCode());
    }

    // ------------------------------------------------------------- toString

    public void testToStringZero() {
        assertEquals("toString 0", "UserHandle{0}", handle(0).toString());
    }

    public void testToStringNegative() {
        assertEquals("toString -1", "UserHandle{-1}", handle(-1).toString());
    }

    public void testToStringContainsIdentifier() {
        String text = handle(100000).toString();
        assertTrue("toString contains identifier", text.contains("100000"));
    }

    // --------------------------------------------------------- getIdentifier

    public void testGetIdentifierZero() {
        assertEquals("identifier 0", 0, handle(0).getIdentifier());
    }

    public void testGetIdentifierNegative() {
        assertEquals("identifier -10000", UserHandle.USER_NULL,
                handle(UserHandle.USER_NULL).getIdentifier());
    }

    public void testGetIdentifierMax() {
        assertEquals("identifier MAX_VALUE", Integer.MAX_VALUE,
                handle(Integer.MAX_VALUE).getIdentifier());
    }

    // ------------------------------------------------------- static helpers

    public void testGetUserIdZero() {
        assertEquals("getUserId(0)", 0, UserHandle.getUserId(0));
    }

    public void testGetUserIdPerUserRange() {
        assertEquals("getUserId(PER_USER_RANGE)", 1,
                UserHandle.getUserId(UserHandle.PER_USER_RANGE));
        assertEquals("getUserId(PER_USER_RANGE - 1)", 0,
                UserHandle.getUserId(UserHandle.PER_USER_RANGE - 1));
    }

    public void testGetUserIdWithinUserTruncates() {
        assertEquals("getUserId(2 * PER_USER_RANGE - 1)", 1,
                UserHandle.getUserId(2 * UserHandle.PER_USER_RANGE - 1));
        assertEquals("getUserId(2 * PER_USER_RANGE)", 2,
                UserHandle.getUserId(2 * UserHandle.PER_USER_RANGE));
    }

    public void testGetUidOwnerUser() {
        assertEquals("getUid(0, 1000)", 1000, UserHandle.getUid(0, 1000));
    }

    public void testGetUidSecondUser() {
        assertEquals("getUid(1, 1000)", 101000, UserHandle.getUid(1, 1000));
    }

    public void testGetUidStripsAppIdOverRange() {
        assertEquals("getUid strips appId user part", 202000,
                UserHandle.getUid(2, UserHandle.PER_USER_RANGE + 2000));
    }

    public void testGetUidRoundTrip() {
        int uid = UserHandle.getUid(3, 1234);
        assertEquals("getUserId(getUid(3, 1234))", 3, UserHandle.getUserId(uid));
        assertEquals("getAppId(getUid(3, 1234))", 1234, UserHandle.getAppId(uid));
    }

    public void testGetAppIdStripsUser() {
        assertEquals("getAppId(101000)", 1000, UserHandle.getAppId(101000));
        assertEquals("getAppId(201000)", 1000, UserHandle.getAppId(201000));
    }

    public void testGetAppIdOwner() {
        assertEquals("getAppId(1000)", 1000, UserHandle.getAppId(1000));
        assertEquals("getAppId(0)", 0, UserHandle.getAppId(0));
    }

    public void testGetAppIdIdempotent() {
        int appId = UserHandle.getAppId(701234);
        assertEquals("getAppId is idempotent", appId, UserHandle.getAppId(appId));
    }

    public void testIsSameUserIgnoresAppId() {
        assertTrue("1000 and 2000 are one user",
                UserHandle.isSameUser(1000, 2000));
    }

    public void testIsSameUserDifferentUser() {
        assertFalse("1000 and 101000 are different users",
                UserHandle.isSameUser(1000, 101000));
    }

    public void testIsSameUserSecondUser() {
        assertTrue("101000 and 102000 are one user",
                UserHandle.isSameUser(101000, 102000));
    }

    public void testIsSameAppAcrossUsers() {
        assertTrue("101000 and 201000 are one app",
                UserHandle.isSameApp(101000, 201000));
    }

    public void testIsSameAppDifferentApps() {
        assertFalse("1000 and 1001 are different apps",
                UserHandle.isSameApp(1000, 1001));
    }

    public void testIsSameAppSameUserDifferentApp() {
        assertFalse("1000 and 2000 are different apps",
                UserHandle.isSameApp(1000, 2000));
    }

    public void testIsAppFirstApplicationUid() {
        assertTrue("first application uid is an app",
                UserHandle.isApp(Process.FIRST_APPLICATION_UID));
    }

    public void testIsAppLastApplicationUid() {
        assertTrue("last application uid is an app",
                UserHandle.isApp(Process.LAST_APPLICATION_UID));
    }

    public void testIsAppBelowRange() {
        assertFalse("uid below app range is not an app",
                UserHandle.isApp(Process.FIRST_APPLICATION_UID - 1));
    }

    public void testIsAppAboveRange() {
        assertFalse("uid above app range is not an app",
                UserHandle.isApp(Process.LAST_APPLICATION_UID + 1));
    }

    public void testIsAppZero() {
        assertFalse("uid 0 is not an app", UserHandle.isApp(0));
    }

    public void testIsAppNegative() {
        assertFalse("negative uid is not an app", UserHandle.isApp(-1000));
    }

    public void testIsIsolatedFirst() {
        assertTrue("first isolated uid is isolated",
                UserHandle.isIsolated(Process.FIRST_ISOLATED_UID));
    }

    public void testIsIsolatedLast() {
        assertTrue("last isolated uid is isolated",
                UserHandle.isIsolated(Process.LAST_ISOLATED_UID));
    }

    public void testIsIsolatedWithUserOffset() {
        assertTrue("isolated uid in another user is isolated",
                UserHandle.isIsolated(Process.FIRST_ISOLATED_UID
                        + UserHandle.PER_USER_RANGE));
    }

    public void testIsIsolatedNormalApp() {
        assertFalse("application uid is not isolated",
                UserHandle.isIsolated(Process.FIRST_APPLICATION_UID));
    }

    public void testIsIsolatedZero() {
        assertFalse("uid 0 is not isolated", UserHandle.isIsolated(0));
    }

    public void testIsIsolatedNegative() {
        assertFalse("negative uid is not isolated", UserHandle.isIsolated(-1));
    }

    public void testGetSharedAppGidAppUid() {
        assertEquals("shared gid of first app uid",
                Process.FIRST_SHARED_APPLICATION_GID,
                UserHandle.getSharedAppGid(Process.FIRST_APPLICATION_UID));
    }

    public void testGetSharedAppGidSecondUser() {
        assertEquals("shared gid ignores user id",
                Process.FIRST_SHARED_APPLICATION_GID,
                UserHandle.getSharedAppGid(Process.FIRST_APPLICATION_UID
                        + UserHandle.PER_USER_RANGE));
    }

    public void testGetSharedAppGidIncrements() {
        assertEquals("shared gid increments with app id",
                Process.FIRST_SHARED_APPLICATION_GID + 1,
                UserHandle.getSharedAppGid(Process.FIRST_APPLICATION_UID + 1));
    }

    public void testMyUserIdMatchesProcessUid() {
        assertEquals("myUserId uses process uid",
                UserHandle.getUserId(Process.myUid()), UserHandle.myUserId());
    }

    public void testCallingUserIdMatchesBinderUid() {
        assertEquals("calling user id uses binder uid",
                UserHandle.getUserId(Binder.getCallingUid()),
                UserHandle.getCallingUserId());
    }

    public void testGetUserHandleForUidOwner() {
        assertEquals("uid 0 is user 0", 0,
                UserHandle.getUserHandleForUid(0).getIdentifier());
    }

    public void testGetUserHandleForUidSecondUser() {
        assertEquals("uid 101234 is user 1", 1,
                UserHandle.getUserHandleForUid(101234).getIdentifier());
    }

    public void testGetUserHandleForUidProcessUid() {
        assertEquals("process uid maps to myUserId",
                UserHandle.myUserId(),
                UserHandle.getUserHandleForUid(Process.myUid()).getIdentifier());
    }
}
