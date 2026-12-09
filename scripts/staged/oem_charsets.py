#!/usr/bin/env python3
"""C26: add DOS/OEM single-byte code pages (tables from CPython codecs) to libcore Charset.forName as a nested class."""
p = "/Volumes/Android-Source/aosp-4.2.2/libcore/luni/src/main/java/java/nio/charset/Charset.java"; s = open(p).read()
if "JbrOemCharset" in s: raise SystemExit("already applied")
pages = [437, 850, 852, 855, 857, 858, 860, 861, 862, 863, 865, 866, 869]
rows = []
for cp in pages:
    t = bytes(range(128, 256)).decode("cp%d" % cp, "replace")   # undefined bytes -> U+FFFD
    assert len(t) == 128
    rows.append('                case %d: return "%s";' % (cp, "".join("\\u%04x" % ord(ch) for ch in t)))
cls = '''
    /**
     * jbr [compat]: DOS/OEM single-byte code pages (Cp437, Cp850 ...) that 4.2's trimmed ICU data does not carry
     * (jcifs-ng in Material Files needs Cp850 as its OEM encoding). Tables generated from CPython's codecs, bytes 0x80-0xFF
     * (artifacts/scratch/c26/oem_charsets.py); undefined bytes decode to U+FFFD.
     */
    private static final class JbrOemCharset extends Charset {
        private final char[] hi;

        private JbrOemCharset(int cp, String table) {
            super("IBM" + cp, new String[] { "Cp" + cp, "ibm-" + cp, String.valueOf(cp), "csIBM" + cp });
            hi = table.toCharArray();
        }

        /** "Cp850" / "IBM850" / "ibm-850" / "850" -> charset, else null */
        static Charset lookup(String name) {
            String n = name.toLowerCase(java.util.Locale.US);
            if (n.startsWith("ibm-")) n = n.substring(4);
            else if (n.startsWith("cp")) n = n.substring(2);
            else if (n.startsWith("ibm")) n = n.substring(3);
            if (n.length() == 0 || n.length() > 4) return null;
            for (int i = 0; i < n.length(); i++) if (!Character.isDigit(n.charAt(i))) return null;
            int cp = Integer.parseInt(n);
            String t = table(cp);
            return t == null ? null : new JbrOemCharset(cp, t);
        }

        @Override public boolean contains(Charset cs) { return cs == this || "US-ASCII".equals(cs.name()); }

        @Override public CharsetDecoder newDecoder() {
            return new CharsetDecoder(this, 1f, 1f) {
                @Override protected CoderResult decodeLoop(ByteBuffer in, CharBuffer out) {
                    while (in.hasRemaining()) {
                        if (!out.hasRemaining()) return CoderResult.OVERFLOW;
                        int b = in.get() & 0xff;
                        out.put(b < 0x80 ? (char) b : hi[b - 0x80]);
                    }
                    return CoderResult.UNDERFLOW;
                }
            };
        }

        @Override public CharsetEncoder newEncoder() {
            return new CharsetEncoder(this, 1f, 1f) {
                @Override protected CoderResult encodeLoop(CharBuffer in, ByteBuffer out) {
                    while (in.hasRemaining()) {
                        char c = in.get(in.position());
                        int b = c < 0x80 ? c : -1;
                        for (int k = 0; b < 0 && k < 128; k++) if (hi[k] == c && c != '\\ufffd') b = 0x80 + k;
                        if (b < 0) return CoderResult.unmappableForLength(1);
                        if (!out.hasRemaining()) return CoderResult.OVERFLOW;
                        out.put((byte) b);
                        in.position(in.position() + 1);
                    }
                    return CoderResult.UNDERFLOW;
                }
            };
        }

        private static String table(int cp) {
            switch (cp) {
%s
                default: return null;
            }
        }
    }
''' % "\n".join(rows)
old = '''        throw new UnsupportedCharsetException(charsetName);
    }

    /** jbr: "Cp850"'''
new = '''        cs = JbrOemCharset.lookup(charsetName);   // jbr: OEM code pages missing from 4.2's ICU data
        if (cs != null) {
            return cacheCharset(charsetName, cs);
        }

        throw new UnsupportedCharsetException(charsetName);
    }
''' + cls + '''
    /** jbr: "Cp850"'''
assert old in s; s = s.replace(old, new, 1); open(p, "w").write(s); print("applied, %d tables" % len(pages))
