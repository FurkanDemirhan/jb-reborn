/* jbr [compat API 24], hand-written: ICU script codes; script detection is java.lang.Character.UnicodeScript (ICU4C). */
package android.icu.lang;

public final class UScript {
    public static final int INVALID_CODE = -1;
    public static final int COMMON = 0;
    public static final int INHERITED = 1;
    public static final int ARABIC = 2;
    public static final int ARMENIAN = 3;
    public static final int BENGALI = 4;
    public static final int BOPOMOFO = 5;
    public static final int CHEROKEE = 6;
    public static final int COPTIC = 7;
    public static final int CYRILLIC = 8;
    public static final int DESERET = 9;
    public static final int DEVANAGARI = 10;
    public static final int ETHIOPIC = 11;
    public static final int GEORGIAN = 12;
    public static final int GOTHIC = 13;
    public static final int GREEK = 14;
    public static final int GUJARATI = 15;
    public static final int GURMUKHI = 16;
    public static final int HAN = 17;
    public static final int HANGUL = 18;
    public static final int HEBREW = 19;
    public static final int HIRAGANA = 20;
    public static final int KANNADA = 21;
    public static final int KATAKANA = 22;
    public static final int KHMER = 23;
    public static final int LAO = 24;
    public static final int LATIN = 25;
    public static final int MALAYALAM = 26;
    public static final int MONGOLIAN = 27;
    public static final int MYANMAR = 28;
    public static final int OGHAM = 29;
    public static final int OLD_ITALIC = 30;
    public static final int ORIYA = 31;
    public static final int RUNIC = 32;
    public static final int SINHALA = 33;
    public static final int SYRIAC = 34;
    public static final int TAMIL = 35;
    public static final int TELUGU = 36;
    public static final int THAANA = 37;
    public static final int THAI = 38;
    public static final int TIBETAN = 39;
    public static final int CANADIAN_ABORIGINAL = 40;
    public static final int YI = 41;
    public static final int TAGALOG = 42;
    public static final int HANUNOO = 43;
    public static final int BUHID = 44;
    public static final int TAGBANWA = 45;
    public static final int BRAILLE = 46;
    public static final int CYPRIOT = 47;
    public static final int LIMBU = 48;
    public static final int LINEAR_B = 49;
    public static final int OSMANYA = 50;
    public static final int SHAVIAN = 51;
    public static final int TAI_LE = 52;
    public static final int UGARITIC = 53;
    public static final int KATAKANA_OR_HIRAGANA = 54;
    public static final int BUGINESE = 55;
    public static final int GLAGOLITIC = 56;
    public static final int KHAROSHTHI = 57;
    public static final int SYLOTI_NAGRI = 58;
    public static final int NEW_TAI_LUE = 59;
    public static final int TIFINAGH = 60;
    public static final int OLD_PERSIAN = 61;
    public static final int BALINESE = 62;
    public static final int BATAK = 63;
    public static final int BLISSYMBOLS = 64;
    public static final int BRAHMI = 65;
    public static final int CHAM = 66;
    public static final int CIRTH = 67;
    public static final int OLD_CHURCH_SLAVONIC_CYRILLIC = 68;
    public static final int DEMOTIC_EGYPTIAN = 69;
    public static final int HIERATIC_EGYPTIAN = 70;
    public static final int EGYPTIAN_HIEROGLYPHS = 71;
    public static final int KHUTSURI = 72;
    public static final int SIMPLIFIED_HAN = 73;
    public static final int TRADITIONAL_HAN = 74;
    public static final int PAHAWH_HMONG = 75;
    public static final int OLD_HUNGARIAN = 76;
    public static final int HARAPPAN_INDUS = 77;
    public static final int JAVANESE = 78;
    public static final int KAYAH_LI = 79;
    public static final int LATIN_FRAKTUR = 80;
    public static final int LATIN_GAELIC = 81;
    public static final int LEPCHA = 82;
    public static final int LINEAR_A = 83;
    public static final int MANDAIC = 84;
    public static final int MAYAN_HIEROGLYPHS = 85;
    public static final int MEROITIC_HIEROGLYPHS = 86;
    public static final int NKO = 87;
    public static final int ORKHON = 88;
    public static final int OLD_PERMIC = 89;
    public static final int PHAGS_PA = 90;
    public static final int PHOENICIAN = 91;
    public static final int MIAO = 92;
    public static final int RONGORONGO = 93;
    public static final int SARATI = 94;
    public static final int ESTRANGELO_SYRIAC = 95;
    public static final int WESTERN_SYRIAC = 96;
    public static final int EASTERN_SYRIAC = 97;
    public static final int TENGWAR = 98;
    public static final int VAI = 99;
    public static final int VISIBLE_SPEECH = 100;
    public static final int CUNEIFORM = 101;
    public static final int UNWRITTEN_LANGUAGES = 102;
    public static final int UNKNOWN = 103;
    public static final int CARIAN = 104;
    public static final int JAPANESE = 105;
    public static final int LANNA = 106;
    public static final int LYCIAN = 107;
    public static final int LYDIAN = 108;
    public static final int OL_CHIKI = 109;
    public static final int REJANG = 110;
    public static final int SAURASHTRA = 111;
    public static final int SIGN_WRITING = 112;
    public static final int SUNDANESE = 113;
    public static final int MOON = 114;
    public static final int MEITEI_MAYEK = 115;
    public static final int IMPERIAL_ARAMAIC = 116;
    public static final int AVESTAN = 117;
    public static final int CHAKMA = 118;
    public static final int KOREAN = 119;
    public static final int KAITHI = 120;
    public static final int MANICHAEAN = 121;
    public static final int INSCRIPTIONAL_PAHLAVI = 122;
    public static final int PSALTER_PAHLAVI = 123;
    public static final int BOOK_PAHLAVI = 124;
    public static final int INSCRIPTIONAL_PARTHIAN = 125;
    public static final int SAMARITAN = 126;
    public static final int TAI_VIET = 127;
    public static final int MATHEMATICAL_NOTATION = 128;
    public static final int SYMBOLS = 129;
    public static final int BAMUM = 130;
    public static final int LISU = 131;
    public static final int NAKHI_GEBA = 132;
    public static final int OLD_SOUTH_ARABIAN = 133;
    public static final int BASSA_VAH = 134;
    public static final int DUPLOYAN = 135;
    public static final int ELBASAN = 136;
    public static final int GRANTHA = 137;
    public static final int KPELLE = 138;
    public static final int LOMA = 139;
    public static final int MENDE = 140;
    public static final int MEROITIC_CURSIVE = 141;
    public static final int OLD_NORTH_ARABIAN = 142;
    public static final int NABATAEAN = 143;
    public static final int PALMYRENE = 144;
    public static final int KHUDAWADI = 145;
    public static final int WARANG_CITI = 146;
    public static final int AFAKA = 147;
    public static final int JURCHEN = 148;
    public static final int MRO = 149;
    public static final int NUSHU = 150;
    public static final int SHARADA = 151;
    public static final int SORA_SOMPENG = 152;
    public static final int TAKRI = 153;
    public static final int TANGUT = 154;
    public static final int WOLEAI = 155;
    public static final int ANATOLIAN_HIEROGLYPHS = 156;
    public static final int KHOJKI = 157;
    public static final int TIRHUTA = 158;
    public static final int CAUCASIAN_ALBANIAN = 159;
    public static final int MAHAJANI = 160;
    public static final int AHOM = 161;
    public static final int HATRAN = 162;
    public static final int MODI = 163;
    public static final int MULTANI = 164;
    public static final int PAU_CIN_HAU = 165;
    public static final int SIDDHAM = 166;
    public static final int ADLAM = 167;
    public static final int BHAIKSUKI = 168;
    public static final int MARCHEN = 169;
    public static final int NEWA = 170;
    public static final int OSAGE = 171;
    public static final int HAN_WITH_BOPOMOFO = 172;
    public static final int JAMO = 173;
    public static final int SYMBOLS_EMOJI = 174;
    public static final int MASARAM_GONDI = 175;
    public static final int SOYOMBO = 176;
    public static final int ZANABAZAR_SQUARE = 177;
    public static final int DOGRA = 178;
    public static final int GUNJALA_GONDI = 179;
    public static final int MAKASAR = 180;
    public static final int MEDEFAIDRIN = 181;
    public static final int HANIFI_ROHINGYA = 182;
    public static final int SOGDIAN = 183;
    public static final int OLD_SOGDIAN = 184;
    public static final int CODE_LIMIT = 185;

    private UScript() { }

    public static int getScript(int codepoint) {
        String name = Character.UnicodeScript.of(codepoint).name();
        // the three names java.lang spells differently
        if (name.equals("TAI_THAM")) return LANNA;
        if (name.equals("MEETEI_MAYEK")) return MEITEI_MAYEK;
        if (name.equals("OLD_TURKIC")) return ORKHON;
        int code = code(name);
        return code == INVALID_CODE ? UNKNOWN : code;
    }

    private static int code(String name) {
        try {
            return UScript.class.getField(name).getInt(null);
        } catch (ReflectiveOperationException e) {
            return INVALID_CODE;
        }
    }

    /** Long name such as "Latin" or "Old_Persian". */
    public static String getName(int scriptCode) {
        if (scriptCode < 0 || scriptCode >= CODE_LIMIT) throw new IllegalArgumentException(Integer.toString(scriptCode));
        for (java.lang.reflect.Field f : UScript.class.getFields()) {
            try {
                if (f.getInt(null) != scriptCode || f.getName().equals("CODE_LIMIT")) continue;
            } catch (IllegalAccessException e) {
                throw new AssertionError(e);
            }
            StringBuilder sb = new StringBuilder(f.getName().toLowerCase(java.util.Locale.ROOT));
            for (int i = 0; i < sb.length(); i++) {
                if (i == 0 || sb.charAt(i - 1) == '_') sb.setCharAt(i, Character.toUpperCase(sb.charAt(i)));
            }
            return sb.toString();
        }
        return "";
    }

    /** Matches long names; ISO 15924 abbreviations need ICU4J's alias table. */
    public static int getCodeFromName(String name) {
        String n = name.toUpperCase(java.util.Locale.ROOT).replace(' ', '_').replace('-', '_');
        return n.equals("CODE_LIMIT") || n.equals("INVALID_CODE") ? INVALID_CODE : code(n);
    }

    public static boolean isRightToLeft(int script) { return (props(script) & 1 << 24) != 0; }

    // ---- jbr [compat API 29]: script metadata, the table Android 10 compiles in ----
    public enum ScriptUsage { NOT_ENCODED, UNKNOWN, EXCLUDED, LIMITED_USE, ASPIRATIONAL, RECOMMENDED }

    // bits 20..0 sample code point, 23..21 usage, then RTL, line breaks between letters, cased
    private static final int[] SCRIPT_PROPS = {
        0xa00040, 0xa00308, 0x1a00628, 0x4a00531, 0xa00995, 0x2a03105, 0x46013c4, 0x44003e2, 0x4a0042f, 0x4410414,
        0xa00905, 0xa012a0, 0xa010d3, 0x410330, 0x4a003a9, 0xa00a95, 0xa00a15, 0x2a05b57, 0xa0ac00, 0x1a005d0,
        0x2a0304b, 0xa00c95, 0x2a030ab, 0x2a01780, 0x2a00ea5, 0x4a0004c, 0xa00d15, 0x401826, 0x2a01000, 0x40168f,
        0x410300, 0xa00b15, 0x4016a0, 0xa00d85, 0x1600710, 0xa00b95, 0xa00c15, 0x1a0078c, 0x2a00e17, 0xa00f40,
        0x6014c0, 0x260a288, 0x401703, 0x401723, 0x401743, 0x401763, 0x20280e, 0x1410800, 0x601900, 0x410000,
        0x410480, 0x410450, 0x2601950, 0x410380, 0x0, 0x401a00, 0x4402c00, 0x1410a00, 0x60a800, 0x2601980,
        0x602d30, 0x4103a0, 0x601b05, 0x601bc0, 0x0, 0x411005, 0x60aa00, 0x0, 0x0, 0x0,
        0x0, 0x413153, 0x0, 0x2a05b57, 0x2a05b57, 0x416b1c, 0x5410ca1, 0x0, 0x60a984, 0x60a90a,
        0x0, 0x0, 0x601c00, 0x410647, 0x1600840, 0x0, 0x1410980, 0x16007ca, 0x1410c00, 0x41036b,
        0x40a840, 0x1410900, 0x616f00, 0x0, 0x0, 0x0, 0x0, 0x0, 0x0, 0x60a549,
        0x0, 0x412000, 0x0, 0x20fdd0, 0x4102a0, 0x2a0304b, 0x2601a20, 0x410280, 0x1410920, 0x601c5a,
        0x40a930, 0x60a882, 0x41d850, 0x601b83, 0x0, 0x60abc0, 0x1410840, 0x1410b00, 0x611103, 0xa0ac00,
        0x411083, 0x1410ad8, 0x1410b60, 0x1410b8f, 0x0, 0x1410b40, 0x1400800, 0x260aa80, 0x0, 0x0,
        0x60a6a0, 0x60a4d0, 0x0, 0x1410a60, 0x416ae6, 0x41bc20, 0x410500, 0x411315, 0x0, 0x0,
        0x141e802, 0x14109a0, 0x1410a95, 0x1410896, 0x1410873, 0x4112be, 0x44118b4, 0x0, 0x0, 0x416a4f,
        0x241b1c4, 0x411183, 0x4110d0, 0x411680, 0x2418229, 0x0, 0x414400, 0x411208, 0x411484, 0x410537,
        0x411152, 0x2411717, 0x14108f4, 0x41160e, 0x41128f, 0x411ac0, 0x41158e, 0x561e909, 0x411c0e, 0x411c72,
        0x611412, 0x46104b5, 0x2a05b57, 0xa01112, 0x0, 0x411d10, 0x411a5c, 0x411a0b, 0x41180b, 0x611d71,
        0x411ee5, 0x4416e40, 0x1610d12, 0x1410f42, 0x1410f19,
    };
    private static int props(int script) { return script >= 0 && script < SCRIPT_PROPS.length ? SCRIPT_PROPS[script] : 0; }

    public static final String getSampleString(int script) {
        int c = props(script) & 0x1fffff;
        return c == 0 ? "" : new String(Character.toChars(c));
    }
    public static final ScriptUsage getUsage(int script) { return ScriptUsage.values()[(props(script) >> 21) & 7]; }
    public static final boolean breaksBetweenLetters(int script) { return (props(script) & 1 << 25) != 0; }
    public static final boolean isCased(int script) { return (props(script) & 1 << 26) != 0; }

    // ---- answered by the device ICU4C ----
    /** Script codes for a script name, an ISO 15924 code or a locale; null if unknown. */
    public static int[] getCode(String nameOrAbbrOrLocale) { return android.icu.impl.IcuNative.scriptCodes(nameOrAbbrOrLocale); }
    public static int[] getCode(java.util.Locale locale) { return getCode(locale.toString()); }
    public static int[] getCode(android.icu.util.ULocale locale) { return getCode(locale.toString()); }
    public static String getShortName(int scriptCode) {
        String name = android.icu.impl.IcuNative.scriptShortName(scriptCode);
        if (name == null || scriptCode < 0) throw new IllegalArgumentException(Integer.toString(scriptCode));
        return name;
    }
    public static boolean hasScript(int c, int sc) { return android.icu.impl.IcuNative.hasScript(c, sc); }
    /** Returns the script, or minus the number of scripts when the character has several. */
    public static int getScriptExtensions(int c, java.util.BitSet set) {
        set.clear();
        int[] codes = android.icu.impl.IcuNative.scriptExtensions(c);
        for (int code : codes) set.set(code);
        return codes.length == 1 ? codes[0] : -codes.length;
    }

    // jbr [compat API 21-29]: constants, Android 10 values
    public static final int MANDAEAN = MANDAIC;
    public static final int MEROITIC = MEROITIC_HIEROGLYPHS;
    public static final int PHONETIC_POLLARD = MIAO;
    public static final int SINDHI = KHUDAWADI;
    public static final int UCAS = CANADIAN_ABORIGINAL;
}
