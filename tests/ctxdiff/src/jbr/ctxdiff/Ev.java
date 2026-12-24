package jbr.ctxdiff;

/** lifecycle event trace */
final class Ev {
    private static final StringBuilder b = new StringBuilder();
    static volatile boolean on = true;
    static synchronized void add(String s) { if (on) b.append(b.length() > 0 ? " " : "").append(s); }
    static synchronized String take() { String s = b.toString(); b.setLength(0); return s; }
}
