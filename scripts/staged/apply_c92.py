#!/usr/bin/env python3
"""C92: Storage Access Framework, framework half 1 (API 19-21 surface; docs/09 #9, docs/04 AC8). Headless, needs C93 (grants) + C94 (apps) to be useful.
frameworks/base core:
- Intent: ACTION_OPEN_DOCUMENT / CREATE_DOCUMENT / OPEN_DOCUMENT_TREE, EXTRA_ALLOW_MULTIPLE, EXTRA_MIME_TYPES, FLAG_GRANT_PERSISTABLE/PREFIX_URI_PERMISSION (all @hide:
  no public-API/doc change, apps compiled against a real SDK see them at runtime).
- AndroidManifest: signature permission MANAGE_DOCUMENTS.
- DocumentsContract + DocumentsProvider: the real Android 5.1 classes (replace the 4.2.2 compat stubs), classes marked @hide.
- ContentResolver.EXTRA_SIZE, ContentProviderClient.releaseQuietly()/setDetectNotResponding(), ContentProvider.enforce{Read,Write}PermissionInner(),
  AsyncTaskLoader(Context, Executor), AssetFileDescriptor (Closeable + extras Bundle, parcel carries the Bundle), FileUtils.contains/deleteContents/buildValid{Fat,Ext}Filename.
Cost: ~2300 lines of framework Java, no RAM unless a provider is used. Apply when no build runs; commit on jbr-dev in frameworks/base."""
import os, re, shutil
R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
SRC = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))   # repo root that holds ref/ (may differ from JBR_ROOT in dry runs)
FB = R + "/aosp-4.2.2/frameworks/base/"
J = FB + "core/java/android/"
REF = SRC + "/ref/android-5.1/frameworks/base/core/java/android/"

def patch(path, pairs, marker):
    s = open(path).read()
    if marker in s:
        print("already:", os.path.basename(path)); return
    for old, new in pairs:
        assert s.count(old) == 1, (os.path.basename(path), old[:70], s.count(old))
        s = s.replace(old, new)
    open(path, "w").write(s)
    print("patched:", os.path.basename(path))

patch(J + "content/Intent.java", [
    ("""    public static final String ACTION_GET_CONTENT = "android.intent.action.GET_CONTENT";
""",
     """    public static final String ACTION_GET_CONTENT = "android.intent.action.GET_CONTENT";

    /** jbr [C92] Storage Access Framework (API 19). @hide */
    public static final String ACTION_OPEN_DOCUMENT = "android.intent.action.OPEN_DOCUMENT";
    /** jbr [C92] (API 19). @hide */
    public static final String ACTION_CREATE_DOCUMENT = "android.intent.action.CREATE_DOCUMENT";
    /** jbr [C92] (API 21). @hide */
    public static final String ACTION_OPEN_DOCUMENT_TREE = "android.intent.action.OPEN_DOCUMENT_TREE";
    /** jbr [C92] (API 18). @hide */
    public static final String EXTRA_ALLOW_MULTIPLE = "android.intent.extra.ALLOW_MULTIPLE";
    /** jbr [C92] (API 19). @hide */
    public static final String EXTRA_MIME_TYPES = "android.intent.extra.MIME_TYPES";
    /** jbr [C92] (API 19). @hide */
    public static final int FLAG_GRANT_PERSISTABLE_URI_PERMISSION = 0x00000040;
    /** jbr [C92] (API 21). @hide */
    public static final int FLAG_GRANT_PREFIX_URI_PERMISSION = 0x00000080;
""")], "jbr [C92]")

patch(FB + "core/res/AndroidManifest.xml", [
    ("""    <permission android:name="android.permission.MANAGE_ACCOUNTS"
""",
     """    <!-- jbr [C92]: Storage Access Framework providers/UI -->
    <permission android:name="android.permission.MANAGE_DOCUMENTS"
        android:protectionLevel="signature" />

    <permission android:name="android.permission.MANAGE_ACCOUNTS"
""")], "MANAGE_DOCUMENTS")

patch(J + "content/ContentResolver.java", [
    ("""    public static final String SCHEME_CONTENT = "content";
""",
     """    public static final String SCHEME_CONTENT = "content";

    /** jbr [C92]: size hint passed to openTypedAssetFile for thumbnails (API 19). @hide */
    public static final String EXTRA_SIZE = "android.content.extra.SIZE";
""")], "jbr [C92]")

patch(J + "content/ContentProviderClient.java", [
    ("""    public boolean release() {
        synchronized (this) {""",
     """    /** jbr [C92]: release the client, ignoring errors (API 24 hidden helper). @hide */
    public static void releaseQuietly(ContentProviderClient client) {
        if (client != null) {
            try {
                client.release();
            } catch (Exception ignored) {
            }
        }
    }

    /** jbr [C92]: provider-ANR watchdog is not implemented in 4.2.2; accepted and ignored. @hide */
    public void setDetectNotResponding(long timeoutMillis) { }

    public boolean release() {
        synchronized (this) {""")], "jbr [C92]")

patch(J + "content/ContentProvider.java", [
    ("""    private Transport mTransport = new Transport();
""",
     """    private Transport mTransport = new Transport();

    /** jbr [C92]: API 19-21 hook used by DocumentsProvider; same checks the Transport does for every call. @hide */
    protected int enforceReadPermissionInner(Uri uri, IBinder callerToken) throws SecurityException {
        mTransport.enforceReadPermission(uri);
        return 0;
    }

    /** jbr [C92]. @hide */
    protected int enforceWritePermissionInner(Uri uri, IBinder callerToken) throws SecurityException {
        mTransport.enforceWritePermission(uri);
        return 0;
    }
""")], "jbr [C92]")
# IBinder import for the two hooks
s = open(J + "content/ContentProvider.java").read()
if "import android.os.IBinder;" not in s:
    assert s.count("import android.os.ICancellationSignal;") == 1
    s = s.replace("import android.os.ICancellationSignal;", "import android.os.IBinder;\nimport android.os.ICancellationSignal;")
    open(J + "content/ContentProvider.java", "w").write(s)
    print("patched: ContentProvider.java imports")

patch(J + "content/res/AssetFileDescriptor.java", [
    ("import java.io.FileDescriptor;\n", "import android.os.Bundle;\n\nimport java.io.Closeable;\nimport java.io.FileDescriptor;\n"),
    ("public class AssetFileDescriptor implements Parcelable {", "public class AssetFileDescriptor implements Parcelable, Closeable {   // jbr [C92]: Closeable + extras (API 19)"),
    ("""    private final long mLength;
    """, """    private final long mLength;
    private final Bundle mExtras;   // jbr [C92]
    """),
    ("""    public AssetFileDescriptor(ParcelFileDescriptor fd, long startOffset,
            long length) {
        if (fd == null) {""", """    public AssetFileDescriptor(ParcelFileDescriptor fd, long startOffset,
            long length) {
        this(fd, startOffset, length, null);
    }

    /** jbr [C92]: API 19. @hide */
    public AssetFileDescriptor(ParcelFileDescriptor fd, long startOffset, long length, Bundle extras) {
        if (fd == null) {"""),
    ("""        mFd = fd;
        mStartOffset = startOffset;
        mLength = length;
    }""", """        mFd = fd;
        mStartOffset = startOffset;
        mLength = length;
        mExtras = extras;
    }"""),
    ("""        out.writeLong(mLength);
    }""", """        out.writeLong(mLength);
        if (mExtras != null) {   // jbr [C92]
            out.writeInt(1);
            out.writeBundle(mExtras);
        } else {
            out.writeInt(0);
        }
    }"""),
    ("""        mLength = src.readLong();
    }""", """        mLength = src.readLong();
        mExtras = src.readInt() != 0 ? src.readBundle() : null;   // jbr [C92]
    }"""),
    ("""    public android.os.Bundle getExtras() { return null; }""", """    public android.os.Bundle getExtras() { return mExtras; }   // jbr [C92]"""),
], "jbr [C92]")

patch(J + "content/AsyncTaskLoader.java", [
    ("""    public AsyncTaskLoader(Context context) {
        super(context);""",
     """    private java.util.concurrent.Executor mJbrExecutor = AsyncTask.THREAD_POOL_EXECUTOR;   // jbr [C92]

    /** jbr [C92]: API 19 hidden ctor used by DocumentsUI (per-provider executors). @hide */
    public AsyncTaskLoader(Context context, java.util.concurrent.Executor executor) {
        super(context);
        mJbrExecutor = executor;
    }

    public AsyncTaskLoader(Context context) {
        super(context);"""),
    ("""            mTask.executeOnExecutor(AsyncTask.THREAD_POOL_EXECUTOR, (Void[]) null);""",
     """            mTask.executeOnExecutor(mJbrExecutor, (Void[]) null);"""),
], "jbr [C92]")

# FileUtils helpers from 5.1
fu = open(REF + "os/FileUtils.java").read()
def grab(name_start, end_marker):
    i = fu.index(name_start); j = fu.index(end_marker, i)
    return fu[i:j]
block = (fu[fu.index("    /**\n     * Test if a file lives under the given directory"):fu.index("    public static String rewriteAfterRename(File beforeDir, File afterDir, String path)")])
patch(J + "os/FileUtils.java", [
    ("""public class FileUtils {
""", """public class FileUtils {
    // jbr [C92]: from Android 5.1 (used by ExternalStorageProvider / DocumentsProvider)
""" + block + "\n")], "jbr [C92]")
for f in ("FileUtils.java",):
    s = open(J + "os/" + f).read()
    for imp in ("android.text.TextUtils", "android.util.Log"):
        if "import " + imp + ";" not in s:
            s = s.replace("import java.io.File;", "import " + imp + ";\nimport java.io.File;", 1)
    if "String TAG" not in s:
        s = s.replace("public class FileUtils {\n", 'public class FileUtils {\n    private static final String TAG = "FileUtils";\n', 1)
    open(J + "os/" + f, "w").write(s)

# real DocumentsContract / DocumentsProvider (5.1), hidden
for f in ("DocumentsContract.java", "DocumentsProvider.java"):
    s = open(REF + "provider/" + f).read()
    cls = "public final class DocumentsContract" if "Contract" in f else "public abstract class DocumentsProvider"
    k = s.index(cls); e = s.rindex("*/", 0, k)
    s = s[:e] + "\n * jbr [C92]: Android 5.1 source, hidden (no public API/doc change).\n * @hide\n " + s[e:]
    open(J + "provider/" + f, "w").write(s)
print("copied DocumentsContract.java + DocumentsProvider.java (5.1, @hide)")
