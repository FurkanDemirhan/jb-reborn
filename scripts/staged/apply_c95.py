#!/usr/bin/env python3
"""C95: ACTION_OPEN_DOCUMENT_TREE (Android 5.0) in the 4.4-based DocumentsUI + isChildDocument in ExternalStorageProvider. Needs C92-C94. docs/04 AC75.
DocumentsUI: new State.ACTION_OPEN_TREE (5): only folders are acceptable, a "Select" action-bar item (shown when a folder is open) returns the tree URI
(DocumentsContract.buildTreeDocumentUri) with READ|WRITE|PERSISTABLE|PREFIX grant flags; "New folder" is available in this mode; manifest filter for
android.intent.action.OPEN_DOCUMENT_TREE. ExternalStorageProvider: isChildDocument() (FileUtils.contains) so documents below a granted tree are reachable.
Strings: English only (shortcut: no translations for the two new strings). Apply when no build runs; commit on jbr-dev in frameworks/base."""
import os
R = os.environ.get("JBR_ROOT", "/Volumes/Android-Source")
P = R + "/aosp-4.2.2/frameworks/base/packages/"
UI = P + "DocumentsUI/"
ACT = UI + "src/com/android/documentsui/DocumentsActivity.java"

def patch(path, pairs, marker):
    s = open(path).read()
    if marker in s:
        print("already:", os.path.basename(path)); return
    for old, new in pairs:
        assert s.count(old) == 1, (os.path.basename(path), old[:70], s.count(old))
        s = s.replace(old, new)
    open(path, "w").write(s)
    print("patched:", os.path.basename(path))

assert os.path.exists(UI + ".jbr-c94"), "apply C94 first"
patch(ACT, [
    ("import static com.android.documentsui.DocumentsActivity.State.ACTION_OPEN;\n",
     "import static com.android.documentsui.DocumentsActivity.State.ACTION_OPEN;\nimport static com.android.documentsui.DocumentsActivity.State.ACTION_OPEN_TREE;   // jbr [C95]\n"),
    ("""        } else if (Intent.ACTION_CREATE_DOCUMENT.equals(action)) {
            mState.action = ACTION_CREATE;""",
     """        } else if (Intent.ACTION_OPEN_DOCUMENT_TREE.equals(action)) {   // jbr [C95]
            mState.action = ACTION_OPEN_TREE;
        } else if (Intent.ACTION_CREATE_DOCUMENT.equals(action)) {
            mState.action = ACTION_CREATE;"""),
    ("""        if (mState.action == ACTION_MANAGE) {
            mState.acceptMimes = new String[] { "*/*" };
            mState.allowMultiple = true;
        } else if""",
     """        if (mState.action == ACTION_OPEN_TREE) {   // jbr [C95]: folders only
            mState.acceptMimes = new String[] { DocumentsContract.Document.MIME_TYPE_DIR };
            mState.allowMultiple = false;
        } else if (mState.action == ACTION_MANAGE) {
            mState.acceptMimes = new String[] { "*/*" };
            mState.allowMultiple = true;
        } else if"""),
    ("""        } else if (mState.action == ACTION_OPEN || mState.action == ACTION_CREATE) {
            RootsFragment.show(getFragmentManager(), null);""",
     """        } else if (mState.action == ACTION_OPEN || mState.action == ACTION_CREATE || mState.action == ACTION_OPEN_TREE) {   // jbr [C95]
            RootsFragment.show(getFragmentManager(), null);"""),
    ("""            if (mState.action == ACTION_OPEN || mState.action == ACTION_GET_CONTENT) {
                actionBar.setTitle(R.string.title_open);""",
     """            if (mState.action == ACTION_OPEN || mState.action == ACTION_GET_CONTENT || mState.action == ACTION_OPEN_TREE) {   // jbr [C95]
                actionBar.setTitle(R.string.title_open);"""),
    ("""        final MenuItem createDir = menu.findItem(R.id.menu_create_dir);
""",
     """        final MenuItem createDir = menu.findItem(R.id.menu_create_dir);
        final MenuItem selectTree = menu.findItem(R.id.menu_select_tree);   // jbr [C95]
"""),
    ("""        if (isRootsDrawerOpen()) {
            createDir.setVisible(false);
            search.setVisible(false);""",
     """        if (isRootsDrawerOpen()) {
            selectTree.setVisible(false);   // jbr [C95]
            createDir.setVisible(false);
            search.setVisible(false);"""),
    ("""        } else {
            createDir.setVisible(false);

            searchVisible = root != null""",
     """        } else {
            // jbr [C95]: tree mode picks the open folder, and may create one first
            selectTree.setVisible(mState.action == ACTION_OPEN_TREE && cwd != null);
            createDir.setVisible(mState.action == ACTION_OPEN_TREE && cwd != null && cwd.isCreateSupported());

            searchVisible = root != null"""),
    ("""        if (mState.action == ACTION_CREATE) {
            createDir.setVisible(cwd != null && cwd.isCreateSupported());""",
     """        if (mState.action == ACTION_CREATE) {
            selectTree.setVisible(false);   // jbr [C95]
            createDir.setVisible(cwd != null && cwd.isCreateSupported());"""),
    ("""        } else if (id == R.id.menu_search) {
            return false;""",
     """        } else if (id == R.id.menu_select_tree) {   // jbr [C95]
            final DocumentInfo cwd = getCurrentDirectory();
            if (cwd == null) return true;
            final Intent result = new Intent();
            result.setData(DocumentsContract.buildTreeDocumentUri(cwd.authority, cwd.documentId));
            result.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                    | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
            setResult(Activity.RESULT_OK, result);
            finish();
            return true;
        } else if (id == R.id.menu_search) {
            return false;"""),
    ("""        public static final int ACTION_MANAGE = 4;
""",
     """        public static final int ACTION_MANAGE = 4;
        public static final int ACTION_OPEN_TREE = 5;   // jbr [C95]
"""),
], "jbr [C95]")

patch(UI + "res/menu/activity.xml", [(
    """<menu xmlns:android="http://schemas.android.com/apk/res/android">
""",
    """<menu xmlns:android="http://schemas.android.com/apk/res/android">
    <item
        android:id="@+id/menu_select_tree"
        android:title="@string/menu_select_tree"
        android:showAsAction="always|withText" />
""")], "menu_select_tree")

patch(UI + "res/values/strings.xml", [(
    """    <string name="title_open">Open from</string>""",
    """    <string name="title_open">Open from</string>
    <!-- jbr [C95]: ACTION_OPEN_DOCUMENT_TREE confirm action -->
    <string name="menu_select_tree">Select</string>""")], "menu_select_tree")

patch(UI + "AndroidManifest.xml", [(
    """            <intent-filter>
                <action android:name="android.provider.action.MANAGE_ROOT" />""",
    """            <intent-filter>   <!-- jbr [C95] -->
                <action android:name="android.intent.action.OPEN_DOCUMENT_TREE" />
                <category android:name="android.intent.category.DEFAULT" />
            </intent-filter>
            <intent-filter>
                <action android:name="android.provider.action.MANAGE_ROOT" />""")], "OPEN_DOCUMENT_TREE")

patch(P + "ExternalStorageProvider/src/com/android/externalstorage/ExternalStorageProvider.java", [(
    """    private File getFileForDocId(String docId) throws FileNotFoundException {""",
    """    @Override   // jbr [C95]: needed for access to documents below a granted tree URI
    public boolean isChildDocument(String parentDocumentId, String documentId) {
        try {
            final File parent = getFileForDocId(parentDocumentId).getCanonicalFile();
            final File doc = getFileForDocId(documentId).getCanonicalFile();
            return android.os.FileUtils.contains(parent, doc);
        } catch (java.io.IOException e) {
            throw new IllegalArgumentException(
                    "Failed to determine if " + documentId + " is child of " + parentDocumentId + ": " + e);
        }
    }

    private File getFileForDocId(String docId) throws FileNotFoundException {""")], "jbr [C95]")
