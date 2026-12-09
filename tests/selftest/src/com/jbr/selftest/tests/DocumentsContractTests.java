package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

import android.net.Uri;
import android.os.Parcel;
import android.provider.DocumentsContract;
import android.provider.MediaStore;

import java.util.ArrayList;
import java.util.Arrays;

public class DocumentsContractTests {

    private static final String AUTHORITY = "com.example.documents";

    public void testBuildDocumentUri() {
        assertEquals("document uri", Uri.parse("content://com.example.documents/document/123"),
                DocumentsContract.buildDocumentUri(AUTHORITY, "123"));
    }

    public void testBuildDocumentUriAuthority() {
        Uri uri = DocumentsContract.buildDocumentUri(AUTHORITY, "123");
        assertEquals("scheme", "content", uri.getScheme());
        assertEquals("authority", AUTHORITY, uri.getAuthority());
    }

    public void testGetDocumentId() {
        assertEquals("document id", "123",
                DocumentsContract.getDocumentId(DocumentsContract.buildDocumentUri(AUTHORITY, "123")));
    }

    public void testGetDocumentIdFromChildUri() {
        assertEquals("document id from child uri", "123",
                DocumentsContract.getDocumentId(Uri.parse("content://com.example.documents/document/123/children")));
    }

    public void testBuildTreeDocumentUri() {
        assertEquals("tree uri", Uri.parse("content://com.example.documents/tree/12"),
                DocumentsContract.buildTreeDocumentUri(AUTHORITY, "12"));
    }

    public void testGetTreeDocumentId() {
        assertEquals("tree document id", "12",
                DocumentsContract.getTreeDocumentId(DocumentsContract.buildTreeDocumentUri(AUTHORITY, "12")));
    }

    public void testGetTreeDocumentIdFromTreeDocumentUri() {
        assertEquals("tree id from nested uri", "12",
                DocumentsContract.getTreeDocumentId(Uri.parse("content://com.example.documents/tree/12/document/24")));
    }

    public void testGetDocumentIdFromTreeDocumentUri() {
        assertEquals("document id from tree uri", "24",
                DocumentsContract.getDocumentId(Uri.parse("content://com.example.documents/tree/12/document/24")));
    }

    public void testGetDocumentIdInvalidThrows() {
        assertThrows("getDocumentId rejects root uri", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                DocumentsContract.getDocumentId(Uri.parse("content://com.example.documents/root/1"));
            }
        });
    }

    public void testGetTreeDocumentIdInvalidThrows() {
        assertThrows("getTreeDocumentId rejects document uri", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                DocumentsContract.getTreeDocumentId(Uri.parse("content://com.example.documents/document/1"));
            }
        });
    }

    public void testIsTreeUri() {
        assertTrue("tree uri", DocumentsContract.isTreeUri(Uri.parse("content://com.example.documents/tree/12")));
        assertTrue("nested tree uri",
                DocumentsContract.isTreeUri(Uri.parse("content://com.example.documents/tree/12/document/24")));
    }

    public void testIsTreeUriFalse() {
        assertFalse("document uri is not tree",
                DocumentsContract.isTreeUri(Uri.parse("content://com.example.documents/document/1")));
    }

    public void testIsTreeUriSingleSegment() {
        assertFalse("single tree segment is not tree uri",
                DocumentsContract.isTreeUri(Uri.parse("content://com.example.documents/tree")));
    }

    public void testBuildRootsUri() {
        assertEquals("roots uri", Uri.parse("content://com.example.documents/root"),
                DocumentsContract.buildRootsUri(AUTHORITY));
    }

    public void testBuildRootUriAndGetRootId() {
        Uri uri = DocumentsContract.buildRootUri(AUTHORITY, "root1");
        assertEquals("root uri", Uri.parse("content://com.example.documents/root/root1"), uri);
        assertEquals("root id", "root1", DocumentsContract.getRootId(uri));
    }

    public void testGetRootIdFromRecentUri() {
        Uri uri = DocumentsContract.buildRecentDocumentsUri(AUTHORITY, "root1");
        assertEquals("root id from recent", "root1", DocumentsContract.getRootId(uri));
    }

    public void testGetRootIdInvalidThrows() {
        assertThrows("getRootId rejects document uri", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                DocumentsContract.getRootId(Uri.parse("content://com.example.documents/document/1"));
            }
        });
    }

    public void testBuildSearchDocumentsUri() {
        Uri uri = DocumentsContract.buildSearchDocumentsUri(AUTHORITY, "root1", "pony express");
        assertEquals("search authority", AUTHORITY, uri.getAuthority());
        assertEquals("search query round trip", "pony express",
                DocumentsContract.getSearchDocumentsQuery(uri));
    }

    public void testGetSearchDocumentsQueryMissing() {
        assertNull("missing search query",
                DocumentsContract.getSearchDocumentsQuery(Uri.parse("content://com.example.documents/root/1/search")));
    }

    public void testBuildChildDocumentsUri() {
        assertEquals("children uri", Uri.parse("content://com.example.documents/document/123/children"),
                DocumentsContract.buildChildDocumentsUri(AUTHORITY, "123"));
    }

    public void testPathConstructor() {
        DocumentsContract.Path path = new DocumentsContract.Path("root1", Arrays.asList("a", "b"));
        assertEquals("root id", "root1", path.getRootId());
        assertEquals("path elements", Arrays.asList("a", "b"), path.getPath());
    }

    public void testPathEmptyThrows() {
        assertThrows("Path rejects empty path", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                new DocumentsContract.Path("root1", new ArrayList<String>());
            }
        });
    }

    public void testPathNullRootId() {
        DocumentsContract.Path path = new DocumentsContract.Path(null, Arrays.asList("a"));
        assertNull("null root id", path.getRootId());
    }

    public void testPathEquals() {
        DocumentsContract.Path a = new DocumentsContract.Path("root1", Arrays.asList("a", "b"));
        DocumentsContract.Path b = new DocumentsContract.Path("root1", Arrays.asList("a", "b"));
        assertEquals("equal paths", a, b);
    }

    public void testPathNotEquals() {
        DocumentsContract.Path a = new DocumentsContract.Path("root1", Arrays.asList("a"));
        DocumentsContract.Path b = new DocumentsContract.Path("root2", Arrays.asList("a"));
        assertFalse("different root ids", a.equals(b));
    }

    public void testPathHashCode() {
        DocumentsContract.Path a = new DocumentsContract.Path("root1", Arrays.asList("a"));
        DocumentsContract.Path b = new DocumentsContract.Path("root1", Arrays.asList("a"));
        assertEquals("path hash code", a.hashCode(), b.hashCode());
    }

    public void testPathDescribeContents() {
        assertEquals("describe contents", 0,
                new DocumentsContract.Path("root1", Arrays.asList("a")).describeContents());
    }

    public void testPathParcelRoundTrip() {
        DocumentsContract.Path path = new DocumentsContract.Path("root1", Arrays.asList("a", "b"));
        Parcel parcel = Parcel.obtain();
        try {
            path.writeToParcel(parcel, 0);
            parcel.setDataPosition(0);
            DocumentsContract.Path copy = DocumentsContract.Path.CREATOR.createFromParcel(parcel);
            assertEquals("root id survives", "root1", copy.getRootId());
            assertEquals("path survives", path.getPath(), copy.getPath());
            assertEquals("equals after parcel", path, copy);
        } finally {
            parcel.recycle();
        }
    }

    public void testPathParcelRoundTripNullRootId() {
        DocumentsContract.Path path = new DocumentsContract.Path(null, Arrays.asList("a"));
        Parcel parcel = Parcel.obtain();
        try {
            path.writeToParcel(parcel, 0);
            parcel.setDataPosition(0);
            DocumentsContract.Path copy = DocumentsContract.Path.CREATOR.createFromParcel(parcel);
            assertNull("null root id survives", copy.getRootId());
            assertEquals("equals after parcel", path, copy);
        } finally {
            parcel.recycle();
        }
    }

    // isRootUri/isRootsUri take a Context, but the implementation does not use it,
    // so a null Context is passed here.
    public void testIsRootsUri() {
        assertTrue("roots uri", DocumentsContract.isRootsUri(null, Uri.parse("content://com.example.documents/root")));
        assertFalse("root uri is not roots",
                DocumentsContract.isRootsUri(null, Uri.parse("content://com.example.documents/root/1")));
    }

    public void testIsRootUri() {
        assertTrue("root uri", DocumentsContract.isRootUri(null, Uri.parse("content://com.example.documents/root/1")));
        assertFalse("roots uri is not root",
                DocumentsContract.isRootUri(null, Uri.parse("content://com.example.documents/root")));
    }

    public void testIsRootUriWrongPath() {
        assertFalse("document uri is not root",
                DocumentsContract.isRootUri(null, Uri.parse("content://com.example.documents/document/1")));
    }

    public void testMediaStoreAuthorityUri() {
        Uri uri = MediaStore.AUTHORITY_URI;
        assertNotNull("MediaStore.AUTHORITY_URI", uri);
        assertEquals("scheme", "content", uri.getScheme());
        assertEquals("authority", MediaStore.AUTHORITY, uri.getAuthority());
        assertEquals("value", Uri.parse("content://media"), uri);
    }
}
