package jbr.ctxdiff;

import android.content.Context;

final class Cx {
    /** a fresh process would read the file; here a byte copy under another name forces the XML parser */
    static String copyRead(Context c, String name) {
        try {
            java.io.File d = new java.io.File(c.getDataDir(), "shared_prefs");
            java.nio.file.Files.copy(new java.io.File(d, name + ".xml").toPath(), new java.io.File(d, name + "2.xml").toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            return c.getSharedPreferences(name + "2", 0).getString("k", null).replace("\n", "\\n").replace("\t", "\\t");
        } catch (Exception e) { return "!" + e.getClass().getSimpleName(); }
    }
}
