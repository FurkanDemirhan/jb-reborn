package jbr.dt;
import android.content.res.AssetFileDescriptor;
import android.database.*;
import android.graphics.Point;
import android.os.*;
import android.provider.DocumentsContract.*;
import android.provider.DocumentsProvider;
import java.io.*;
public class Docs extends DocumentsProvider {
  public boolean onCreate() { return true; }
  public Cursor queryRoots(String[] p) { MatrixCursor c = new MatrixCursor(new String[] {"root_id", "document_id", "title", "flags", "icon"}); return c; }
  public Cursor queryDocument(String id, String[] p) { MatrixCursor c = new MatrixCursor(new String[] {"document_id", "_display_name", "mime_type", "flags"}); c.addRow(new Object[] {id, "v", "application/x-virt", 512}); return c; }
  public Cursor queryChildDocuments(String id, String[] p, String s) { return queryRoots(p); }
  public ParcelFileDescriptor openDocument(String id, String m, CancellationSignal s) throws FileNotFoundException { throw new FileNotFoundException("virtual"); }
  public String[] getDocumentStreamTypes(String id, String f) { return new String[] {"text/plain"}; }
  public AssetFileDescriptor openTypedDocument(String id, String mime, Bundle o, CancellationSignal s) throws FileNotFoundException {
    File f = new File(getContext().getFilesDir(), "virt.txt");
    try (FileOutputStream os = new FileOutputStream(f)) { os.write(("typed " + mime).getBytes()); } catch (IOException e) { throw new FileNotFoundException(); }
    return new AssetFileDescriptor(ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY), 0, AssetFileDescriptor.UNKNOWN_LENGTH);
  }
  public Bundle getDocumentMetadata(String id) { Bundle b = new Bundle(); b.putString("jbr", "meta-" + id); return b; }
}
