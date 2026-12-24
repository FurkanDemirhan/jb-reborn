package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import android.content.ClipData;
import android.content.res.Resources;
import android.os.Parcel;
import android.os.ParcelFileDescriptor;

import java.net.InetSocketAddress;
import java.nio.channels.ServerSocketChannel;

/** Round 12 (r12-5): behaviour that only the device can show. */
public class R12M5Tests {
    public void testReliablePipeKeepsErrorChannelThroughParcel() throws Exception {
        ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createReliablePipe();
        Parcel parcel = Parcel.obtain();
        try {
            pipe[1].writeToParcel(parcel, android.os.Parcelable.PARCELABLE_WRITE_RETURN_VALUE);
            parcel.writeInt(7);
            parcel.setDataPosition(0);
            ParcelFileDescriptor sent = ParcelFileDescriptor.CREATOR.createFromParcel(parcel);
            assertEquals("data after the descriptor", 7L, (long) parcel.readInt());
            assertTrue("channel survives the parcel", sent.canDetectErrors());
            pipe[0].checkError();   // the silent close of the sent end reports nothing
            sent.closeWithError("boom");
            try {
                pipe[0].checkError();
                throw new AssertionError("expected the peer's error");
            } catch (java.io.IOException e) {
                assertEquals("message", "boom", e.getMessage());
            }
        } finally {
            pipe[0].close();
            parcel.recycle();
        }
    }

    public void testResourcesGetFontIsOnResources() throws Exception {
        assertNotNull("Resources.getFont", Resources.class.getMethod("getFont", int.class));
    }

    public void testClipDataAddItemAddsMimeType() {
        ClipData clip = ClipData.newPlainText("l", "a");
        clip.addItem(null, new ClipData.Item(new android.content.Intent("x")));
        assertTrue("intent type", clip.getDescription().hasMimeType("text/vnd.android.intent"));
    }

    public void testServerSocketChannelBinds() throws Exception {
        ServerSocketChannel channel = ServerSocketChannel.open();
        try {
            channel.bind(new InetSocketAddress("127.0.0.1", 0));
            assertTrue("bound", channel.socket().getLocalPort() > 0);
        } finally {
            channel.close();
        }
    }
}
