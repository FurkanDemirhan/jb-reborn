package com.jbr.selftest.tests;

import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.pdf.PdfDocument;
import android.graphics.pdf.PdfRenderer;
import android.os.ParcelFileDescriptor;
import android.util.Base64;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;

import static com.jbr.selftest.JbrCheck.*;

/** jbr [AC183] android.graphics.pdf.PdfRenderer (pdfium) against Android 10's behaviour. */
public class PdfRendererTests {

    private static final int DISPLAY = PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY;

    /** AES encrypted one page document, user password "u" (made with qpdf). */
    private static final String ENCRYPTED =
            "JVBERi0xLjcKJb/3ov4KMSAwIG9iago8PCAvUGFnZXMgMiAwIFIgL1R5cGUgL0NhdGFsb2cgPj4KZW5kb2JqCjIgMCBvYmoKPDwg" +
            "L0NvdW50IDEgL0tpZHMgWyAzIDAgUiBdIC9UeXBlIC9QYWdlcyA+PgplbmRvYmoKMyAwIG9iago8PCAvTWVkaWFCb3ggWyAwIDAg" +
            "MTAwIDEwMCBdIC9QYXJlbnQgMiAwIFIgL1R5cGUgL1BhZ2UgPj4KZW5kb2JqCjQgMCBvYmoKPDwgL0NGIDw8IC9TdGRDRiA8PCAv" +
            "QXV0aEV2ZW50IC9Eb2NPcGVuIC9DRk0gL0FFU1YyIC9MZW5ndGggMTYgPj4gPj4gL0ZpbHRlciAvU3RhbmRhcmQgL0xlbmd0aCAx" +
            "MjggL08gPDJhMmYwYTE5OTAxOTJjNjAxMTQ3MzBiZGNkMzlmMzc4MjhhNTNjODlhMzQwZGQ0NzNjODUyOTlkYzUyNThlMWM+IC9Q" +
            "IC00IC9SIDQgL1N0bUYgL1N0ZENGIC9TdHJGIC9TdGRDRiAvVSA8YjYwNTcwZmIxODhmYjliODBkMjM5YTBkNzg3ZTM2NDUwMTIy" +
            "NDU2YTkxYmFlNTEzNDI3M2E2ZGIxMzRjODdjND4gL1YgNCA+PgplbmRvYmoKeHJlZgowIDUKMDAwMDAwMDAwMCA2NTUzNSBmIAow" +
            "MDAwMDAwMDE1IDAwMDAwIG4gCjAwMDAwMDAwNjQgMDAwMDAgbiAKMDAwMDAwMDEyMyAwMDAwMCBuIAowMDAwMDAwMTk2IDAwMDAw" +
            "IG4gCnRyYWlsZXIgPDwgL1Jvb3QgMSAwIFIgL0lEIFs8YmFhMmNlNjQ2ZmM2YWI3NzJhOTdhNThkY2I5MDg5YmM+PGJhYTJjZTY0" +
            "NmZjNmFiNzcyYTk3YTU4ZGNiOTA4OWJjPl0gL0VuY3J5cHQgNCAwIFIgPj4Kc3RhcnR4cmVmCjQ5NQolJUVPRgo=";

    private static File file(byte[] data) throws IOException {
        File f = File.createTempFile("jbr_pdf", ".pdf");
        f.deleteOnExit();
        FileOutputStream out = new FileOutputStream(f);
        out.write(data);
        out.close();
        return f;
    }

    private static ParcelFileDescriptor open(File f) throws IOException {
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    /** One 200x100 point page with a red square at the left. No xref table: pdfium rebuilds it. */
    private static File redSquare() throws IOException {
        String content = "1 0 0 rg 0 0 100 100 re f";
        return file(("%PDF-1.7\n1 0 obj<</Type/Catalog/Pages 2 0 R>>endobj\n"
                + "2 0 obj<</Type/Pages/Kids[3 0 R]/Count 1>>endobj\n"
                + "3 0 obj<</Type/Page/Parent 2 0 R/MediaBox[0 0 200 100]/Contents 4 0 R>>endobj\n"
                + "4 0 obj<</Length " + content.length() + ">>stream\n" + content + "\nendstream endobj\n"
                + "trailer<</Root 1 0 R>>\n%%EOF\n").getBytes("US-ASCII"));
    }

    private static Bitmap white(int w, int h) {
        Bitmap b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
        b.eraseColor(Color.WHITE);
        return b;
    }

    public void testPageSizeInPoints() throws Exception {
        PdfRenderer r = new PdfRenderer(open(redSquare()));
        assertEquals("page count", 1, r.getPageCount());
        assertTrue("shouldScaleForPrinting defaults to true", r.shouldScaleForPrinting());
        PdfRenderer.Page p = r.openPage(0);
        assertEquals("index", 0, p.getIndex());
        assertEquals("width", 200, p.getWidth());
        assertEquals("height", 100, p.getHeight());
        p.close();
        r.close();
    }

    public void testRenderStretchedToBitmap() throws Exception {
        PdfRenderer r = new PdfRenderer(open(redSquare()));
        PdfRenderer.Page p = r.openPage(0);
        Bitmap b = white(400, 200);
        p.render(b, null, null, DISPLAY);
        assertEquals("red half", Color.RED, b.getPixel(100, 100));
        assertEquals("empty half keeps the app's pixels", Color.WHITE, b.getPixel(300, 100));
        p.close();
        r.close();
    }

    public void testRenderClipAndMatrix() throws Exception {
        PdfRenderer r = new PdfRenderer(open(redSquare()));
        PdfRenderer.Page p = r.openPage(0);
        Bitmap b = white(200, 100);
        p.render(b, new Rect(0, 0, 50, 100), null, DISPLAY);
        // the page is stretched into the clip: the square covers its left half
        assertEquals("inside clip", Color.RED, b.getPixel(10, 50));
        assertEquals("outside clip", Color.WHITE, b.getPixel(60, 50));
        b.eraseColor(Color.WHITE);
        // identity matrix: the square is 100 pixels wide, the clip cuts it at 50
        p.render(b, new Rect(0, 0, 50, 100), new Matrix(), DISPLAY);
        assertEquals("matrix, inside clip", Color.RED, b.getPixel(25, 50));
        assertEquals("matrix, cut by the clip", Color.WHITE, b.getPixel(75, 50));
        Matrix m = new Matrix();
        m.postTranslate(100, 0);
        b.eraseColor(Color.WHITE);
        p.render(b, null, m, PdfRenderer.Page.RENDER_MODE_FOR_PRINT);
        assertEquals("moved square", Color.RED, b.getPixel(150, 50));
        assertEquals("left of it", Color.WHITE, b.getPixel(50, 50));
        p.close();
        r.close();
    }

    public void testPdfDocumentRoundTrip() throws Exception {
        PdfDocument doc = new PdfDocument();
        PdfDocument.Page page = doc.startPage(new PdfDocument.PageInfo.Builder(100, 100, 1).create());
        Canvas c = page.getCanvas();
        Paint paint = new Paint();
        paint.setColor(Color.BLUE);
        c.drawRect(0, 0, 50, 100, paint);
        doc.finishPage(page);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        doc.writeTo(out);
        doc.close();

        PdfRenderer r = new PdfRenderer(open(file(out.toByteArray())));
        PdfRenderer.Page p = r.openPage(0);
        Bitmap b = white(100, 100);
        p.render(b, null, null, DISPLAY);
        int blue = b.getPixel(25, 50);
        assertTrue("blue half survives JPEG", Color.blue(blue) > 230 && Color.red(blue) < 30);
        p.close();
        r.close();
    }

    public void testRendererStateRules() throws Exception {
        final ParcelFileDescriptor fd = open(redSquare());
        final PdfRenderer r = new PdfRenderer(fd);
        assertThrows("bad index", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable { r.openPage(1); }
        });
        final PdfRenderer.Page p = r.openPage(0);
        assertThrows("second page", IllegalStateException.class, new Block() {
            public void run() throws Throwable { r.openPage(0); }
        });
        assertThrows("close with open page", IllegalStateException.class, new Block() {
            public void run() throws Throwable { r.close(); }
        });
        p.close();
        assertThrows("page closed twice", IllegalStateException.class, new Block() {
            public void run() throws Throwable { p.close(); }
        });
        assertThrows("render closed page", NullPointerException.class, new Block() {
            public void run() throws Throwable { p.render(white(10, 10), null, null, DISPLAY); }
        });
        r.close();
        assertThrows("renderer closed", IllegalStateException.class, new Block() {
            public void run() throws Throwable { r.getPageCount(); }
        });
        assertThrows("the renderer owns and closes the descriptor", IllegalStateException.class, new Block() {
            public void run() throws Throwable { fd.getFd(); }
        });
    }

    public void testRenderArguments() throws Exception {
        PdfRenderer r = new PdfRenderer(open(redSquare()));
        final PdfRenderer.Page p = r.openPage(0);
        assertThrows("RGB_565", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                p.render(Bitmap.createBitmap(10, 10, Bitmap.Config.RGB_565), null, null, DISPLAY);
            }
        });
        assertThrows("clip outside", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable { p.render(white(10, 10), new Rect(0, 0, 11, 10), null, DISPLAY); }
        });
        assertThrows("render mode", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable { p.render(white(10, 10), null, null, 3); }
        });
        assertThrows("perspective", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable {
                Matrix m = new Matrix();
                m.setValues(new float[] {1, 0, 0, 0, 1, 0, 0.01f, 0, 1});
                p.render(white(10, 10), null, m, DISPLAY);
            }
        });
        p.close();
        r.close();
    }

    public void testConstructorErrors() throws Exception {
        assertThrows("null", NullPointerException.class, new Block() {
            public void run() throws Throwable { new PdfRenderer(null); }
        });
        assertThrows("corrupt file", IOException.class, new Block() {
            public void run() throws Throwable { new PdfRenderer(open(file("not a pdf".getBytes("US-ASCII")))); }
        });
        assertThrows("password", SecurityException.class, new Block() {
            public void run() throws Throwable {
                new PdfRenderer(open(file(Base64.decode(ENCRYPTED, Base64.DEFAULT))));
            }
        });
        final ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createPipe();
        assertThrows("not seekable", IllegalArgumentException.class, new Block() {
            public void run() throws Throwable { new PdfRenderer(pipe[0]); }
        });
        pipe[0].close();
        pipe[1].close();
    }
}
