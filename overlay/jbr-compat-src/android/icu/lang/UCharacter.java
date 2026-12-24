/*
 * jbr [compat API 24], hand-written: the common android.icu.lang.UCharacter queries over java.lang.Character.
 */
package android.icu.lang;

import android.icu.util.ULocale;
import java.util.Locale;

public final class UCharacter {
    public static final int MIN_VALUE = 0, MAX_VALUE = 0x10ffff, MIN_SUPPLEMENTARY_CODE_POINT = 0x10000, MAX_CODE_POINT = 0x10ffff;
    private UCharacter() { }

    public static final class UnicodeBlock extends Character.Subset {
        private static final UnicodeBlock[] BY_ID = new UnicodeBlock[292];
        public static final int INVALID_CODE_ID = -1;
        public static final int BASIC_LATIN_ID = 1;
        public static final int LATIN_1_SUPPLEMENT_ID = 2;
        public static final int LATIN_EXTENDED_A_ID = 3;
        public static final int LATIN_EXTENDED_B_ID = 4;
        public static final int IPA_EXTENSIONS_ID = 5;
        public static final int SPACING_MODIFIER_LETTERS_ID = 6;
        public static final int COMBINING_DIACRITICAL_MARKS_ID = 7;
        public static final int GREEK_ID = 8;
        public static final int CYRILLIC_ID = 9;
        public static final int ARMENIAN_ID = 10;
        public static final int HEBREW_ID = 11;
        public static final int ARABIC_ID = 12;
        public static final int SYRIAC_ID = 13;
        public static final int THAANA_ID = 14;
        public static final int DEVANAGARI_ID = 15;
        public static final int BENGALI_ID = 16;
        public static final int GURMUKHI_ID = 17;
        public static final int GUJARATI_ID = 18;
        public static final int ORIYA_ID = 19;
        public static final int TAMIL_ID = 20;
        public static final int TELUGU_ID = 21;
        public static final int KANNADA_ID = 22;
        public static final int MALAYALAM_ID = 23;
        public static final int SINHALA_ID = 24;
        public static final int THAI_ID = 25;
        public static final int LAO_ID = 26;
        public static final int TIBETAN_ID = 27;
        public static final int MYANMAR_ID = 28;
        public static final int GEORGIAN_ID = 29;
        public static final int HANGUL_JAMO_ID = 30;
        public static final int ETHIOPIC_ID = 31;
        public static final int CHEROKEE_ID = 32;
        public static final int UNIFIED_CANADIAN_ABORIGINAL_SYLLABICS_ID = 33;
        public static final int OGHAM_ID = 34;
        public static final int RUNIC_ID = 35;
        public static final int KHMER_ID = 36;
        public static final int MONGOLIAN_ID = 37;
        public static final int LATIN_EXTENDED_ADDITIONAL_ID = 38;
        public static final int GREEK_EXTENDED_ID = 39;
        public static final int GENERAL_PUNCTUATION_ID = 40;
        public static final int SUPERSCRIPTS_AND_SUBSCRIPTS_ID = 41;
        public static final int CURRENCY_SYMBOLS_ID = 42;
        public static final int COMBINING_MARKS_FOR_SYMBOLS_ID = 43;
        public static final int LETTERLIKE_SYMBOLS_ID = 44;
        public static final int NUMBER_FORMS_ID = 45;
        public static final int ARROWS_ID = 46;
        public static final int MATHEMATICAL_OPERATORS_ID = 47;
        public static final int MISCELLANEOUS_TECHNICAL_ID = 48;
        public static final int CONTROL_PICTURES_ID = 49;
        public static final int OPTICAL_CHARACTER_RECOGNITION_ID = 50;
        public static final int ENCLOSED_ALPHANUMERICS_ID = 51;
        public static final int BOX_DRAWING_ID = 52;
        public static final int BLOCK_ELEMENTS_ID = 53;
        public static final int GEOMETRIC_SHAPES_ID = 54;
        public static final int MISCELLANEOUS_SYMBOLS_ID = 55;
        public static final int DINGBATS_ID = 56;
        public static final int BRAILLE_PATTERNS_ID = 57;
        public static final int CJK_RADICALS_SUPPLEMENT_ID = 58;
        public static final int KANGXI_RADICALS_ID = 59;
        public static final int IDEOGRAPHIC_DESCRIPTION_CHARACTERS_ID = 60;
        public static final int CJK_SYMBOLS_AND_PUNCTUATION_ID = 61;
        public static final int HIRAGANA_ID = 62;
        public static final int KATAKANA_ID = 63;
        public static final int BOPOMOFO_ID = 64;
        public static final int HANGUL_COMPATIBILITY_JAMO_ID = 65;
        public static final int KANBUN_ID = 66;
        public static final int BOPOMOFO_EXTENDED_ID = 67;
        public static final int ENCLOSED_CJK_LETTERS_AND_MONTHS_ID = 68;
        public static final int CJK_COMPATIBILITY_ID = 69;
        public static final int CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A_ID = 70;
        public static final int CJK_UNIFIED_IDEOGRAPHS_ID = 71;
        public static final int YI_SYLLABLES_ID = 72;
        public static final int YI_RADICALS_ID = 73;
        public static final int HANGUL_SYLLABLES_ID = 74;
        public static final int HIGH_SURROGATES_ID = 75;
        public static final int HIGH_PRIVATE_USE_SURROGATES_ID = 76;
        public static final int LOW_SURROGATES_ID = 77;
        public static final int PRIVATE_USE_AREA_ID = 78;
        public static final int PRIVATE_USE_ID = 78;
        public static final int CJK_COMPATIBILITY_IDEOGRAPHS_ID = 79;
        public static final int ALPHABETIC_PRESENTATION_FORMS_ID = 80;
        public static final int ARABIC_PRESENTATION_FORMS_A_ID = 81;
        public static final int COMBINING_HALF_MARKS_ID = 82;
        public static final int CJK_COMPATIBILITY_FORMS_ID = 83;
        public static final int SMALL_FORM_VARIANTS_ID = 84;
        public static final int ARABIC_PRESENTATION_FORMS_B_ID = 85;
        public static final int SPECIALS_ID = 86;
        public static final int HALFWIDTH_AND_FULLWIDTH_FORMS_ID = 87;
        public static final int OLD_ITALIC_ID = 88;
        public static final int GOTHIC_ID = 89;
        public static final int DESERET_ID = 90;
        public static final int BYZANTINE_MUSICAL_SYMBOLS_ID = 91;
        public static final int MUSICAL_SYMBOLS_ID = 92;
        public static final int MATHEMATICAL_ALPHANUMERIC_SYMBOLS_ID = 93;
        public static final int CJK_UNIFIED_IDEOGRAPHS_EXTENSION_B_ID = 94;
        public static final int TAGS_ID = 96;
        public static final int CYRILLIC_SUPPLEMENTARY_ID = 97;
        public static final int CYRILLIC_SUPPLEMENT_ID = 97;
        public static final int TAGALOG_ID = 98;
        public static final int HANUNOO_ID = 99;
        public static final int BUHID_ID = 100;
        public static final int TAGBANWA_ID = 101;
        public static final int MISCELLANEOUS_MATHEMATICAL_SYMBOLS_A_ID = 102;
        public static final int SUPPLEMENTAL_ARROWS_A_ID = 103;
        public static final int SUPPLEMENTAL_ARROWS_B_ID = 104;
        public static final int MISCELLANEOUS_MATHEMATICAL_SYMBOLS_B_ID = 105;
        public static final int SUPPLEMENTAL_MATHEMATICAL_OPERATORS_ID = 106;
        public static final int KATAKANA_PHONETIC_EXTENSIONS_ID = 107;
        public static final int VARIATION_SELECTORS_ID = 108;
        public static final int SUPPLEMENTARY_PRIVATE_USE_AREA_A_ID = 109;
        public static final int SUPPLEMENTARY_PRIVATE_USE_AREA_B_ID = 110;
        public static final int LIMBU_ID = 111;
        public static final int TAI_LE_ID = 112;
        public static final int KHMER_SYMBOLS_ID = 113;
        public static final int PHONETIC_EXTENSIONS_ID = 114;
        public static final int MISCELLANEOUS_SYMBOLS_AND_ARROWS_ID = 115;
        public static final int YIJING_HEXAGRAM_SYMBOLS_ID = 116;
        public static final int LINEAR_B_SYLLABARY_ID = 117;
        public static final int LINEAR_B_IDEOGRAMS_ID = 118;
        public static final int AEGEAN_NUMBERS_ID = 119;
        public static final int UGARITIC_ID = 120;
        public static final int SHAVIAN_ID = 121;
        public static final int OSMANYA_ID = 122;
        public static final int CYPRIOT_SYLLABARY_ID = 123;
        public static final int TAI_XUAN_JING_SYMBOLS_ID = 124;
        public static final int VARIATION_SELECTORS_SUPPLEMENT_ID = 125;
        public static final int ANCIENT_GREEK_MUSICAL_NOTATION_ID = 126;
        public static final int ANCIENT_GREEK_NUMBERS_ID = 127;
        public static final int ARABIC_SUPPLEMENT_ID = 128;
        public static final int BUGINESE_ID = 129;
        public static final int CJK_STROKES_ID = 130;
        public static final int COMBINING_DIACRITICAL_MARKS_SUPPLEMENT_ID = 131;
        public static final int COPTIC_ID = 132;
        public static final int ETHIOPIC_EXTENDED_ID = 133;
        public static final int ETHIOPIC_SUPPLEMENT_ID = 134;
        public static final int GEORGIAN_SUPPLEMENT_ID = 135;
        public static final int GLAGOLITIC_ID = 136;
        public static final int KHAROSHTHI_ID = 137;
        public static final int MODIFIER_TONE_LETTERS_ID = 138;
        public static final int NEW_TAI_LUE_ID = 139;
        public static final int OLD_PERSIAN_ID = 140;
        public static final int PHONETIC_EXTENSIONS_SUPPLEMENT_ID = 141;
        public static final int SUPPLEMENTAL_PUNCTUATION_ID = 142;
        public static final int SYLOTI_NAGRI_ID = 143;
        public static final int TIFINAGH_ID = 144;
        public static final int VERTICAL_FORMS_ID = 145;
        public static final int NKO_ID = 146;
        public static final int BALINESE_ID = 147;
        public static final int LATIN_EXTENDED_C_ID = 148;
        public static final int LATIN_EXTENDED_D_ID = 149;
        public static final int PHAGS_PA_ID = 150;
        public static final int PHOENICIAN_ID = 151;
        public static final int CUNEIFORM_ID = 152;
        public static final int CUNEIFORM_NUMBERS_AND_PUNCTUATION_ID = 153;
        public static final int COUNTING_ROD_NUMERALS_ID = 154;
        public static final int SUNDANESE_ID = 155;
        public static final int LEPCHA_ID = 156;
        public static final int OL_CHIKI_ID = 157;
        public static final int CYRILLIC_EXTENDED_A_ID = 158;
        public static final int VAI_ID = 159;
        public static final int CYRILLIC_EXTENDED_B_ID = 160;
        public static final int SAURASHTRA_ID = 161;
        public static final int KAYAH_LI_ID = 162;
        public static final int REJANG_ID = 163;
        public static final int CHAM_ID = 164;
        public static final int ANCIENT_SYMBOLS_ID = 165;
        public static final int PHAISTOS_DISC_ID = 166;
        public static final int LYCIAN_ID = 167;
        public static final int CARIAN_ID = 168;
        public static final int LYDIAN_ID = 169;
        public static final int MAHJONG_TILES_ID = 170;
        public static final int DOMINO_TILES_ID = 171;
        public static final int SAMARITAN_ID = 172;
        public static final int UNIFIED_CANADIAN_ABORIGINAL_SYLLABICS_EXTENDED_ID = 173;
        public static final int TAI_THAM_ID = 174;
        public static final int VEDIC_EXTENSIONS_ID = 175;
        public static final int LISU_ID = 176;
        public static final int BAMUM_ID = 177;
        public static final int COMMON_INDIC_NUMBER_FORMS_ID = 178;
        public static final int DEVANAGARI_EXTENDED_ID = 179;
        public static final int HANGUL_JAMO_EXTENDED_A_ID = 180;
        public static final int JAVANESE_ID = 181;
        public static final int MYANMAR_EXTENDED_A_ID = 182;
        public static final int TAI_VIET_ID = 183;
        public static final int MEETEI_MAYEK_ID = 184;
        public static final int HANGUL_JAMO_EXTENDED_B_ID = 185;
        public static final int IMPERIAL_ARAMAIC_ID = 186;
        public static final int OLD_SOUTH_ARABIAN_ID = 187;
        public static final int AVESTAN_ID = 188;
        public static final int INSCRIPTIONAL_PARTHIAN_ID = 189;
        public static final int INSCRIPTIONAL_PAHLAVI_ID = 190;
        public static final int OLD_TURKIC_ID = 191;
        public static final int RUMI_NUMERAL_SYMBOLS_ID = 192;
        public static final int KAITHI_ID = 193;
        public static final int EGYPTIAN_HIEROGLYPHS_ID = 194;
        public static final int ENCLOSED_ALPHANUMERIC_SUPPLEMENT_ID = 195;
        public static final int ENCLOSED_IDEOGRAPHIC_SUPPLEMENT_ID = 196;
        public static final int CJK_UNIFIED_IDEOGRAPHS_EXTENSION_C_ID = 197;
        public static final int MANDAIC_ID = 198;
        public static final int BATAK_ID = 199;
        public static final int ETHIOPIC_EXTENDED_A_ID = 200;
        public static final int BRAHMI_ID = 201;
        public static final int BAMUM_SUPPLEMENT_ID = 202;
        public static final int KANA_SUPPLEMENT_ID = 203;
        public static final int PLAYING_CARDS_ID = 204;
        public static final int MISCELLANEOUS_SYMBOLS_AND_PICTOGRAPHS_ID = 205;
        public static final int EMOTICONS_ID = 206;
        public static final int TRANSPORT_AND_MAP_SYMBOLS_ID = 207;
        public static final int ALCHEMICAL_SYMBOLS_ID = 208;
        public static final int CJK_UNIFIED_IDEOGRAPHS_EXTENSION_D_ID = 209;
        public static final int ARABIC_EXTENDED_A_ID = 210;
        public static final int ARABIC_MATHEMATICAL_ALPHABETIC_SYMBOLS_ID = 211;
        public static final int CHAKMA_ID = 212;
        public static final int MEETEI_MAYEK_EXTENSIONS_ID = 213;
        public static final int MEROITIC_CURSIVE_ID = 214;
        public static final int MEROITIC_HIEROGLYPHS_ID = 215;
        public static final int MIAO_ID = 216;
        public static final int SHARADA_ID = 217;
        public static final int SORA_SOMPENG_ID = 218;
        public static final int SUNDANESE_SUPPLEMENT_ID = 219;
        public static final int TAKRI_ID = 220;
        public static final int BASSA_VAH_ID = 221;
        public static final int CAUCASIAN_ALBANIAN_ID = 222;
        public static final int COPTIC_EPACT_NUMBERS_ID = 223;
        public static final int COMBINING_DIACRITICAL_MARKS_EXTENDED_ID = 224;
        public static final int DUPLOYAN_ID = 225;
        public static final int ELBASAN_ID = 226;
        public static final int GEOMETRIC_SHAPES_EXTENDED_ID = 227;
        public static final int GRANTHA_ID = 228;
        public static final int KHOJKI_ID = 229;
        public static final int KHUDAWADI_ID = 230;
        public static final int LATIN_EXTENDED_E_ID = 231;
        public static final int LINEAR_A_ID = 232;
        public static final int MAHAJANI_ID = 233;
        public static final int MANICHAEAN_ID = 234;
        public static final int MENDE_KIKAKUI_ID = 235;
        public static final int MODI_ID = 236;
        public static final int MRO_ID = 237;
        public static final int MYANMAR_EXTENDED_B_ID = 238;
        public static final int NABATAEAN_ID = 239;
        public static final int OLD_NORTH_ARABIAN_ID = 240;
        public static final int OLD_PERMIC_ID = 241;
        public static final int ORNAMENTAL_DINGBATS_ID = 242;
        public static final int PAHAWH_HMONG_ID = 243;
        public static final int PALMYRENE_ID = 244;
        public static final int PAU_CIN_HAU_ID = 245;
        public static final int PSALTER_PAHLAVI_ID = 246;
        public static final int SHORTHAND_FORMAT_CONTROLS_ID = 247;
        public static final int SIDDHAM_ID = 248;
        public static final int SINHALA_ARCHAIC_NUMBERS_ID = 249;
        public static final int SUPPLEMENTAL_ARROWS_C_ID = 250;
        public static final int TIRHUTA_ID = 251;
        public static final int WARANG_CITI_ID = 252;
        public static final int AHOM_ID = 253;
        public static final int ANATOLIAN_HIEROGLYPHS_ID = 254;
        public static final int CHEROKEE_SUPPLEMENT_ID = 255;
        public static final int CJK_UNIFIED_IDEOGRAPHS_EXTENSION_E_ID = 256;
        public static final int EARLY_DYNASTIC_CUNEIFORM_ID = 257;
        public static final int HATRAN_ID = 258;
        public static final int MULTANI_ID = 259;
        public static final int OLD_HUNGARIAN_ID = 260;
        public static final int SUPPLEMENTAL_SYMBOLS_AND_PICTOGRAPHS_ID = 261;
        public static final int SUTTON_SIGNWRITING_ID = 262;
        public static final int ADLAM_ID = 263;
        public static final int BHAIKSUKI_ID = 264;
        public static final int CYRILLIC_EXTENDED_C_ID = 265;
        public static final int GLAGOLITIC_SUPPLEMENT_ID = 266;
        public static final int IDEOGRAPHIC_SYMBOLS_AND_PUNCTUATION_ID = 267;
        public static final int MARCHEN_ID = 268;
        public static final int MONGOLIAN_SUPPLEMENT_ID = 269;
        public static final int NEWA_ID = 270;
        public static final int OSAGE_ID = 271;
        public static final int TANGUT_ID = 272;
        public static final int TANGUT_COMPONENTS_ID = 273;
        public static final int CJK_UNIFIED_IDEOGRAPHS_EXTENSION_F_ID = 274;
        public static final int KANA_EXTENDED_A_ID = 275;
        public static final int MASARAM_GONDI_ID = 276;
        public static final int NUSHU_ID = 277;
        public static final int SOYOMBO_ID = 278;
        public static final int SYRIAC_SUPPLEMENT_ID = 279;
        public static final int ZANABAZAR_SQUARE_ID = 280;
        public static final int CHESS_SYMBOLS_ID = 281;
        public static final int DOGRA_ID = 282;
        public static final int GEORGIAN_EXTENDED_ID = 283;
        public static final int GUNJALA_GONDI_ID = 284;
        public static final int HANIFI_ROHINGYA_ID = 285;
        public static final int INDIC_SIYAQ_NUMBERS_ID = 286;
        public static final int MAKASAR_ID = 287;
        public static final int MAYAN_NUMERALS_ID = 288;
        public static final int MEDEFAIDRIN_ID = 289;
        public static final int OLD_SOGDIAN_ID = 290;
        public static final int SOGDIAN_ID = 291;
        public static final int CJK_COMPATIBILITY_IDEOGRAPHS_SUPPLEMENT_ID = 95;

        private final int mId;
        private UnicodeBlock(String name, int id) {
            super(name);
            mId = id;
            if (id >= 0 && BY_ID[id] == null) BY_ID[id] = this;
        }

        public static final UnicodeBlock NO_BLOCK = new UnicodeBlock("NO_BLOCK", 0);
        public static final UnicodeBlock BASIC_LATIN = new UnicodeBlock("BASIC_LATIN", 1);
        public static final UnicodeBlock LATIN_1_SUPPLEMENT = new UnicodeBlock("LATIN_1_SUPPLEMENT", 2);
        public static final UnicodeBlock LATIN_EXTENDED_A = new UnicodeBlock("LATIN_EXTENDED_A", 3);
        public static final UnicodeBlock LATIN_EXTENDED_B = new UnicodeBlock("LATIN_EXTENDED_B", 4);
        public static final UnicodeBlock IPA_EXTENSIONS = new UnicodeBlock("IPA_EXTENSIONS", 5);
        public static final UnicodeBlock SPACING_MODIFIER_LETTERS = new UnicodeBlock("SPACING_MODIFIER_LETTERS", 6);
        public static final UnicodeBlock COMBINING_DIACRITICAL_MARKS = new UnicodeBlock("COMBINING_DIACRITICAL_MARKS", 7);
        public static final UnicodeBlock GREEK = new UnicodeBlock("GREEK", 8);
        public static final UnicodeBlock CYRILLIC = new UnicodeBlock("CYRILLIC", 9);
        public static final UnicodeBlock ARMENIAN = new UnicodeBlock("ARMENIAN", 10);
        public static final UnicodeBlock HEBREW = new UnicodeBlock("HEBREW", 11);
        public static final UnicodeBlock ARABIC = new UnicodeBlock("ARABIC", 12);
        public static final UnicodeBlock SYRIAC = new UnicodeBlock("SYRIAC", 13);
        public static final UnicodeBlock THAANA = new UnicodeBlock("THAANA", 14);
        public static final UnicodeBlock DEVANAGARI = new UnicodeBlock("DEVANAGARI", 15);
        public static final UnicodeBlock BENGALI = new UnicodeBlock("BENGALI", 16);
        public static final UnicodeBlock GURMUKHI = new UnicodeBlock("GURMUKHI", 17);
        public static final UnicodeBlock GUJARATI = new UnicodeBlock("GUJARATI", 18);
        public static final UnicodeBlock ORIYA = new UnicodeBlock("ORIYA", 19);
        public static final UnicodeBlock TAMIL = new UnicodeBlock("TAMIL", 20);
        public static final UnicodeBlock TELUGU = new UnicodeBlock("TELUGU", 21);
        public static final UnicodeBlock KANNADA = new UnicodeBlock("KANNADA", 22);
        public static final UnicodeBlock MALAYALAM = new UnicodeBlock("MALAYALAM", 23);
        public static final UnicodeBlock SINHALA = new UnicodeBlock("SINHALA", 24);
        public static final UnicodeBlock THAI = new UnicodeBlock("THAI", 25);
        public static final UnicodeBlock LAO = new UnicodeBlock("LAO", 26);
        public static final UnicodeBlock TIBETAN = new UnicodeBlock("TIBETAN", 27);
        public static final UnicodeBlock MYANMAR = new UnicodeBlock("MYANMAR", 28);
        public static final UnicodeBlock GEORGIAN = new UnicodeBlock("GEORGIAN", 29);
        public static final UnicodeBlock HANGUL_JAMO = new UnicodeBlock("HANGUL_JAMO", 30);
        public static final UnicodeBlock ETHIOPIC = new UnicodeBlock("ETHIOPIC", 31);
        public static final UnicodeBlock CHEROKEE = new UnicodeBlock("CHEROKEE", 32);
        public static final UnicodeBlock UNIFIED_CANADIAN_ABORIGINAL_SYLLABICS = new UnicodeBlock("UNIFIED_CANADIAN_ABORIGINAL_SYLLABICS", 33);
        public static final UnicodeBlock OGHAM = new UnicodeBlock("OGHAM", 34);
        public static final UnicodeBlock RUNIC = new UnicodeBlock("RUNIC", 35);
        public static final UnicodeBlock KHMER = new UnicodeBlock("KHMER", 36);
        public static final UnicodeBlock MONGOLIAN = new UnicodeBlock("MONGOLIAN", 37);
        public static final UnicodeBlock LATIN_EXTENDED_ADDITIONAL = new UnicodeBlock("LATIN_EXTENDED_ADDITIONAL", 38);
        public static final UnicodeBlock GREEK_EXTENDED = new UnicodeBlock("GREEK_EXTENDED", 39);
        public static final UnicodeBlock GENERAL_PUNCTUATION = new UnicodeBlock("GENERAL_PUNCTUATION", 40);
        public static final UnicodeBlock SUPERSCRIPTS_AND_SUBSCRIPTS = new UnicodeBlock("SUPERSCRIPTS_AND_SUBSCRIPTS", 41);
        public static final UnicodeBlock CURRENCY_SYMBOLS = new UnicodeBlock("CURRENCY_SYMBOLS", 42);
        public static final UnicodeBlock COMBINING_MARKS_FOR_SYMBOLS = new UnicodeBlock("COMBINING_MARKS_FOR_SYMBOLS", 43);
        public static final UnicodeBlock LETTERLIKE_SYMBOLS = new UnicodeBlock("LETTERLIKE_SYMBOLS", 44);
        public static final UnicodeBlock NUMBER_FORMS = new UnicodeBlock("NUMBER_FORMS", 45);
        public static final UnicodeBlock ARROWS = new UnicodeBlock("ARROWS", 46);
        public static final UnicodeBlock MATHEMATICAL_OPERATORS = new UnicodeBlock("MATHEMATICAL_OPERATORS", 47);
        public static final UnicodeBlock MISCELLANEOUS_TECHNICAL = new UnicodeBlock("MISCELLANEOUS_TECHNICAL", 48);
        public static final UnicodeBlock CONTROL_PICTURES = new UnicodeBlock("CONTROL_PICTURES", 49);
        public static final UnicodeBlock OPTICAL_CHARACTER_RECOGNITION = new UnicodeBlock("OPTICAL_CHARACTER_RECOGNITION", 50);
        public static final UnicodeBlock ENCLOSED_ALPHANUMERICS = new UnicodeBlock("ENCLOSED_ALPHANUMERICS", 51);
        public static final UnicodeBlock BOX_DRAWING = new UnicodeBlock("BOX_DRAWING", 52);
        public static final UnicodeBlock BLOCK_ELEMENTS = new UnicodeBlock("BLOCK_ELEMENTS", 53);
        public static final UnicodeBlock GEOMETRIC_SHAPES = new UnicodeBlock("GEOMETRIC_SHAPES", 54);
        public static final UnicodeBlock MISCELLANEOUS_SYMBOLS = new UnicodeBlock("MISCELLANEOUS_SYMBOLS", 55);
        public static final UnicodeBlock DINGBATS = new UnicodeBlock("DINGBATS", 56);
        public static final UnicodeBlock BRAILLE_PATTERNS = new UnicodeBlock("BRAILLE_PATTERNS", 57);
        public static final UnicodeBlock CJK_RADICALS_SUPPLEMENT = new UnicodeBlock("CJK_RADICALS_SUPPLEMENT", 58);
        public static final UnicodeBlock KANGXI_RADICALS = new UnicodeBlock("KANGXI_RADICALS", 59);
        public static final UnicodeBlock IDEOGRAPHIC_DESCRIPTION_CHARACTERS = new UnicodeBlock("IDEOGRAPHIC_DESCRIPTION_CHARACTERS", 60);
        public static final UnicodeBlock CJK_SYMBOLS_AND_PUNCTUATION = new UnicodeBlock("CJK_SYMBOLS_AND_PUNCTUATION", 61);
        public static final UnicodeBlock HIRAGANA = new UnicodeBlock("HIRAGANA", 62);
        public static final UnicodeBlock KATAKANA = new UnicodeBlock("KATAKANA", 63);
        public static final UnicodeBlock BOPOMOFO = new UnicodeBlock("BOPOMOFO", 64);
        public static final UnicodeBlock HANGUL_COMPATIBILITY_JAMO = new UnicodeBlock("HANGUL_COMPATIBILITY_JAMO", 65);
        public static final UnicodeBlock KANBUN = new UnicodeBlock("KANBUN", 66);
        public static final UnicodeBlock BOPOMOFO_EXTENDED = new UnicodeBlock("BOPOMOFO_EXTENDED", 67);
        public static final UnicodeBlock ENCLOSED_CJK_LETTERS_AND_MONTHS = new UnicodeBlock("ENCLOSED_CJK_LETTERS_AND_MONTHS", 68);
        public static final UnicodeBlock CJK_COMPATIBILITY = new UnicodeBlock("CJK_COMPATIBILITY", 69);
        public static final UnicodeBlock CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A = new UnicodeBlock("CJK_UNIFIED_IDEOGRAPHS_EXTENSION_A", 70);
        public static final UnicodeBlock CJK_UNIFIED_IDEOGRAPHS = new UnicodeBlock("CJK_UNIFIED_IDEOGRAPHS", 71);
        public static final UnicodeBlock YI_SYLLABLES = new UnicodeBlock("YI_SYLLABLES", 72);
        public static final UnicodeBlock YI_RADICALS = new UnicodeBlock("YI_RADICALS", 73);
        public static final UnicodeBlock HANGUL_SYLLABLES = new UnicodeBlock("HANGUL_SYLLABLES", 74);
        public static final UnicodeBlock HIGH_SURROGATES = new UnicodeBlock("HIGH_SURROGATES", 75);
        public static final UnicodeBlock HIGH_PRIVATE_USE_SURROGATES = new UnicodeBlock("HIGH_PRIVATE_USE_SURROGATES", 76);
        public static final UnicodeBlock LOW_SURROGATES = new UnicodeBlock("LOW_SURROGATES", 77);
        public static final UnicodeBlock PRIVATE_USE_AREA = new UnicodeBlock("PRIVATE_USE_AREA", 78);
        public static final UnicodeBlock PRIVATE_USE = PRIVATE_USE_AREA;
        public static final UnicodeBlock CJK_COMPATIBILITY_IDEOGRAPHS = new UnicodeBlock("CJK_COMPATIBILITY_IDEOGRAPHS", 79);
        public static final UnicodeBlock ALPHABETIC_PRESENTATION_FORMS = new UnicodeBlock("ALPHABETIC_PRESENTATION_FORMS", 80);
        public static final UnicodeBlock ARABIC_PRESENTATION_FORMS_A = new UnicodeBlock("ARABIC_PRESENTATION_FORMS_A", 81);
        public static final UnicodeBlock COMBINING_HALF_MARKS = new UnicodeBlock("COMBINING_HALF_MARKS", 82);
        public static final UnicodeBlock CJK_COMPATIBILITY_FORMS = new UnicodeBlock("CJK_COMPATIBILITY_FORMS", 83);
        public static final UnicodeBlock SMALL_FORM_VARIANTS = new UnicodeBlock("SMALL_FORM_VARIANTS", 84);
        public static final UnicodeBlock ARABIC_PRESENTATION_FORMS_B = new UnicodeBlock("ARABIC_PRESENTATION_FORMS_B", 85);
        public static final UnicodeBlock SPECIALS = new UnicodeBlock("SPECIALS", 86);
        public static final UnicodeBlock HALFWIDTH_AND_FULLWIDTH_FORMS = new UnicodeBlock("HALFWIDTH_AND_FULLWIDTH_FORMS", 87);
        public static final UnicodeBlock OLD_ITALIC = new UnicodeBlock("OLD_ITALIC", 88);
        public static final UnicodeBlock GOTHIC = new UnicodeBlock("GOTHIC", 89);
        public static final UnicodeBlock DESERET = new UnicodeBlock("DESERET", 90);
        public static final UnicodeBlock BYZANTINE_MUSICAL_SYMBOLS = new UnicodeBlock("BYZANTINE_MUSICAL_SYMBOLS", 91);
        public static final UnicodeBlock MUSICAL_SYMBOLS = new UnicodeBlock("MUSICAL_SYMBOLS", 92);
        public static final UnicodeBlock MATHEMATICAL_ALPHANUMERIC_SYMBOLS = new UnicodeBlock("MATHEMATICAL_ALPHANUMERIC_SYMBOLS", 93);
        public static final UnicodeBlock CJK_UNIFIED_IDEOGRAPHS_EXTENSION_B = new UnicodeBlock("CJK_UNIFIED_IDEOGRAPHS_EXTENSION_B", 94);
        public static final UnicodeBlock TAGS = new UnicodeBlock("TAGS", 96);
        public static final UnicodeBlock CYRILLIC_SUPPLEMENTARY = new UnicodeBlock("CYRILLIC_SUPPLEMENTARY", 97);
        public static final UnicodeBlock CYRILLIC_SUPPLEMENT = new UnicodeBlock("CYRILLIC_SUPPLEMENT", 97);
        public static final UnicodeBlock TAGALOG = new UnicodeBlock("TAGALOG", 98);
        public static final UnicodeBlock HANUNOO = new UnicodeBlock("HANUNOO", 99);
        public static final UnicodeBlock BUHID = new UnicodeBlock("BUHID", 100);
        public static final UnicodeBlock TAGBANWA = new UnicodeBlock("TAGBANWA", 101);
        public static final UnicodeBlock MISCELLANEOUS_MATHEMATICAL_SYMBOLS_A = new UnicodeBlock("MISCELLANEOUS_MATHEMATICAL_SYMBOLS_A", 102);
        public static final UnicodeBlock SUPPLEMENTAL_ARROWS_A = new UnicodeBlock("SUPPLEMENTAL_ARROWS_A", 103);
        public static final UnicodeBlock SUPPLEMENTAL_ARROWS_B = new UnicodeBlock("SUPPLEMENTAL_ARROWS_B", 104);
        public static final UnicodeBlock MISCELLANEOUS_MATHEMATICAL_SYMBOLS_B = new UnicodeBlock("MISCELLANEOUS_MATHEMATICAL_SYMBOLS_B", 105);
        public static final UnicodeBlock SUPPLEMENTAL_MATHEMATICAL_OPERATORS = new UnicodeBlock("SUPPLEMENTAL_MATHEMATICAL_OPERATORS", 106);
        public static final UnicodeBlock KATAKANA_PHONETIC_EXTENSIONS = new UnicodeBlock("KATAKANA_PHONETIC_EXTENSIONS", 107);
        public static final UnicodeBlock VARIATION_SELECTORS = new UnicodeBlock("VARIATION_SELECTORS", 108);
        public static final UnicodeBlock SUPPLEMENTARY_PRIVATE_USE_AREA_A = new UnicodeBlock("SUPPLEMENTARY_PRIVATE_USE_AREA_A", 109);
        public static final UnicodeBlock SUPPLEMENTARY_PRIVATE_USE_AREA_B = new UnicodeBlock("SUPPLEMENTARY_PRIVATE_USE_AREA_B", 110);
        public static final UnicodeBlock LIMBU = new UnicodeBlock("LIMBU", 111);
        public static final UnicodeBlock TAI_LE = new UnicodeBlock("TAI_LE", 112);
        public static final UnicodeBlock KHMER_SYMBOLS = new UnicodeBlock("KHMER_SYMBOLS", 113);
        public static final UnicodeBlock PHONETIC_EXTENSIONS = new UnicodeBlock("PHONETIC_EXTENSIONS", 114);
        public static final UnicodeBlock MISCELLANEOUS_SYMBOLS_AND_ARROWS = new UnicodeBlock("MISCELLANEOUS_SYMBOLS_AND_ARROWS", 115);
        public static final UnicodeBlock YIJING_HEXAGRAM_SYMBOLS = new UnicodeBlock("YIJING_HEXAGRAM_SYMBOLS", 116);
        public static final UnicodeBlock LINEAR_B_SYLLABARY = new UnicodeBlock("LINEAR_B_SYLLABARY", 117);
        public static final UnicodeBlock LINEAR_B_IDEOGRAMS = new UnicodeBlock("LINEAR_B_IDEOGRAMS", 118);
        public static final UnicodeBlock AEGEAN_NUMBERS = new UnicodeBlock("AEGEAN_NUMBERS", 119);
        public static final UnicodeBlock UGARITIC = new UnicodeBlock("UGARITIC", 120);
        public static final UnicodeBlock SHAVIAN = new UnicodeBlock("SHAVIAN", 121);
        public static final UnicodeBlock OSMANYA = new UnicodeBlock("OSMANYA", 122);
        public static final UnicodeBlock CYPRIOT_SYLLABARY = new UnicodeBlock("CYPRIOT_SYLLABARY", 123);
        public static final UnicodeBlock TAI_XUAN_JING_SYMBOLS = new UnicodeBlock("TAI_XUAN_JING_SYMBOLS", 124);
        public static final UnicodeBlock VARIATION_SELECTORS_SUPPLEMENT = new UnicodeBlock("VARIATION_SELECTORS_SUPPLEMENT", 125);
        public static final UnicodeBlock ANCIENT_GREEK_MUSICAL_NOTATION = new UnicodeBlock("ANCIENT_GREEK_MUSICAL_NOTATION", 126);
        public static final UnicodeBlock ANCIENT_GREEK_NUMBERS = new UnicodeBlock("ANCIENT_GREEK_NUMBERS", 127);
        public static final UnicodeBlock ARABIC_SUPPLEMENT = new UnicodeBlock("ARABIC_SUPPLEMENT", 128);
        public static final UnicodeBlock BUGINESE = new UnicodeBlock("BUGINESE", 129);
        public static final UnicodeBlock CJK_STROKES = new UnicodeBlock("CJK_STROKES", 130);
        public static final UnicodeBlock COMBINING_DIACRITICAL_MARKS_SUPPLEMENT = new UnicodeBlock("COMBINING_DIACRITICAL_MARKS_SUPPLEMENT", 131);
        public static final UnicodeBlock COPTIC = new UnicodeBlock("COPTIC", 132);
        public static final UnicodeBlock ETHIOPIC_EXTENDED = new UnicodeBlock("ETHIOPIC_EXTENDED", 133);
        public static final UnicodeBlock ETHIOPIC_SUPPLEMENT = new UnicodeBlock("ETHIOPIC_SUPPLEMENT", 134);
        public static final UnicodeBlock GEORGIAN_SUPPLEMENT = new UnicodeBlock("GEORGIAN_SUPPLEMENT", 135);
        public static final UnicodeBlock GLAGOLITIC = new UnicodeBlock("GLAGOLITIC", 136);
        public static final UnicodeBlock KHAROSHTHI = new UnicodeBlock("KHAROSHTHI", 137);
        public static final UnicodeBlock MODIFIER_TONE_LETTERS = new UnicodeBlock("MODIFIER_TONE_LETTERS", 138);
        public static final UnicodeBlock NEW_TAI_LUE = new UnicodeBlock("NEW_TAI_LUE", 139);
        public static final UnicodeBlock OLD_PERSIAN = new UnicodeBlock("OLD_PERSIAN", 140);
        public static final UnicodeBlock PHONETIC_EXTENSIONS_SUPPLEMENT = new UnicodeBlock("PHONETIC_EXTENSIONS_SUPPLEMENT", 141);
        public static final UnicodeBlock SUPPLEMENTAL_PUNCTUATION = new UnicodeBlock("SUPPLEMENTAL_PUNCTUATION", 142);
        public static final UnicodeBlock SYLOTI_NAGRI = new UnicodeBlock("SYLOTI_NAGRI", 143);
        public static final UnicodeBlock TIFINAGH = new UnicodeBlock("TIFINAGH", 144);
        public static final UnicodeBlock VERTICAL_FORMS = new UnicodeBlock("VERTICAL_FORMS", 145);
        public static final UnicodeBlock NKO = new UnicodeBlock("NKO", 146);
        public static final UnicodeBlock BALINESE = new UnicodeBlock("BALINESE", 147);
        public static final UnicodeBlock LATIN_EXTENDED_C = new UnicodeBlock("LATIN_EXTENDED_C", 148);
        public static final UnicodeBlock LATIN_EXTENDED_D = new UnicodeBlock("LATIN_EXTENDED_D", 149);
        public static final UnicodeBlock PHAGS_PA = new UnicodeBlock("PHAGS_PA", 150);
        public static final UnicodeBlock PHOENICIAN = new UnicodeBlock("PHOENICIAN", 151);
        public static final UnicodeBlock CUNEIFORM = new UnicodeBlock("CUNEIFORM", 152);
        public static final UnicodeBlock CUNEIFORM_NUMBERS_AND_PUNCTUATION = new UnicodeBlock("CUNEIFORM_NUMBERS_AND_PUNCTUATION", 153);
        public static final UnicodeBlock COUNTING_ROD_NUMERALS = new UnicodeBlock("COUNTING_ROD_NUMERALS", 154);
        public static final UnicodeBlock SUNDANESE = new UnicodeBlock("SUNDANESE", 155);
        public static final UnicodeBlock LEPCHA = new UnicodeBlock("LEPCHA", 156);
        public static final UnicodeBlock OL_CHIKI = new UnicodeBlock("OL_CHIKI", 157);
        public static final UnicodeBlock CYRILLIC_EXTENDED_A = new UnicodeBlock("CYRILLIC_EXTENDED_A", 158);
        public static final UnicodeBlock VAI = new UnicodeBlock("VAI", 159);
        public static final UnicodeBlock CYRILLIC_EXTENDED_B = new UnicodeBlock("CYRILLIC_EXTENDED_B", 160);
        public static final UnicodeBlock SAURASHTRA = new UnicodeBlock("SAURASHTRA", 161);
        public static final UnicodeBlock KAYAH_LI = new UnicodeBlock("KAYAH_LI", 162);
        public static final UnicodeBlock REJANG = new UnicodeBlock("REJANG", 163);
        public static final UnicodeBlock CHAM = new UnicodeBlock("CHAM", 164);
        public static final UnicodeBlock ANCIENT_SYMBOLS = new UnicodeBlock("ANCIENT_SYMBOLS", 165);
        public static final UnicodeBlock PHAISTOS_DISC = new UnicodeBlock("PHAISTOS_DISC", 166);
        public static final UnicodeBlock LYCIAN = new UnicodeBlock("LYCIAN", 167);
        public static final UnicodeBlock CARIAN = new UnicodeBlock("CARIAN", 168);
        public static final UnicodeBlock LYDIAN = new UnicodeBlock("LYDIAN", 169);
        public static final UnicodeBlock MAHJONG_TILES = new UnicodeBlock("MAHJONG_TILES", 170);
        public static final UnicodeBlock DOMINO_TILES = new UnicodeBlock("DOMINO_TILES", 171);
        public static final UnicodeBlock SAMARITAN = new UnicodeBlock("SAMARITAN", 172);
        public static final UnicodeBlock UNIFIED_CANADIAN_ABORIGINAL_SYLLABICS_EXTENDED = new UnicodeBlock("UNIFIED_CANADIAN_ABORIGINAL_SYLLABICS_EXTENDED", 173);
        public static final UnicodeBlock TAI_THAM = new UnicodeBlock("TAI_THAM", 174);
        public static final UnicodeBlock VEDIC_EXTENSIONS = new UnicodeBlock("VEDIC_EXTENSIONS", 175);
        public static final UnicodeBlock LISU = new UnicodeBlock("LISU", 176);
        public static final UnicodeBlock BAMUM = new UnicodeBlock("BAMUM", 177);
        public static final UnicodeBlock COMMON_INDIC_NUMBER_FORMS = new UnicodeBlock("COMMON_INDIC_NUMBER_FORMS", 178);
        public static final UnicodeBlock DEVANAGARI_EXTENDED = new UnicodeBlock("DEVANAGARI_EXTENDED", 179);
        public static final UnicodeBlock HANGUL_JAMO_EXTENDED_A = new UnicodeBlock("HANGUL_JAMO_EXTENDED_A", 180);
        public static final UnicodeBlock JAVANESE = new UnicodeBlock("JAVANESE", 181);
        public static final UnicodeBlock MYANMAR_EXTENDED_A = new UnicodeBlock("MYANMAR_EXTENDED_A", 182);
        public static final UnicodeBlock TAI_VIET = new UnicodeBlock("TAI_VIET", 183);
        public static final UnicodeBlock MEETEI_MAYEK = new UnicodeBlock("MEETEI_MAYEK", 184);
        public static final UnicodeBlock HANGUL_JAMO_EXTENDED_B = new UnicodeBlock("HANGUL_JAMO_EXTENDED_B", 185);
        public static final UnicodeBlock IMPERIAL_ARAMAIC = new UnicodeBlock("IMPERIAL_ARAMAIC", 186);
        public static final UnicodeBlock OLD_SOUTH_ARABIAN = new UnicodeBlock("OLD_SOUTH_ARABIAN", 187);
        public static final UnicodeBlock AVESTAN = new UnicodeBlock("AVESTAN", 188);
        public static final UnicodeBlock INSCRIPTIONAL_PARTHIAN = new UnicodeBlock("INSCRIPTIONAL_PARTHIAN", 189);
        public static final UnicodeBlock INSCRIPTIONAL_PAHLAVI = new UnicodeBlock("INSCRIPTIONAL_PAHLAVI", 190);
        public static final UnicodeBlock OLD_TURKIC = new UnicodeBlock("OLD_TURKIC", 191);
        public static final UnicodeBlock RUMI_NUMERAL_SYMBOLS = new UnicodeBlock("RUMI_NUMERAL_SYMBOLS", 192);
        public static final UnicodeBlock KAITHI = new UnicodeBlock("KAITHI", 193);
        public static final UnicodeBlock EGYPTIAN_HIEROGLYPHS = new UnicodeBlock("EGYPTIAN_HIEROGLYPHS", 194);
        public static final UnicodeBlock ENCLOSED_ALPHANUMERIC_SUPPLEMENT = new UnicodeBlock("ENCLOSED_ALPHANUMERIC_SUPPLEMENT", 195);
        public static final UnicodeBlock ENCLOSED_IDEOGRAPHIC_SUPPLEMENT = new UnicodeBlock("ENCLOSED_IDEOGRAPHIC_SUPPLEMENT", 196);
        public static final UnicodeBlock CJK_UNIFIED_IDEOGRAPHS_EXTENSION_C = new UnicodeBlock("CJK_UNIFIED_IDEOGRAPHS_EXTENSION_C", 197);
        public static final UnicodeBlock MANDAIC = new UnicodeBlock("MANDAIC", 198);
        public static final UnicodeBlock BATAK = new UnicodeBlock("BATAK", 199);
        public static final UnicodeBlock ETHIOPIC_EXTENDED_A = new UnicodeBlock("ETHIOPIC_EXTENDED_A", 200);
        public static final UnicodeBlock BRAHMI = new UnicodeBlock("BRAHMI", 201);
        public static final UnicodeBlock BAMUM_SUPPLEMENT = new UnicodeBlock("BAMUM_SUPPLEMENT", 202);
        public static final UnicodeBlock KANA_SUPPLEMENT = new UnicodeBlock("KANA_SUPPLEMENT", 203);
        public static final UnicodeBlock PLAYING_CARDS = new UnicodeBlock("PLAYING_CARDS", 204);
        public static final UnicodeBlock MISCELLANEOUS_SYMBOLS_AND_PICTOGRAPHS = new UnicodeBlock("MISCELLANEOUS_SYMBOLS_AND_PICTOGRAPHS", 205);
        public static final UnicodeBlock EMOTICONS = new UnicodeBlock("EMOTICONS", 206);
        public static final UnicodeBlock TRANSPORT_AND_MAP_SYMBOLS = new UnicodeBlock("TRANSPORT_AND_MAP_SYMBOLS", 207);
        public static final UnicodeBlock ALCHEMICAL_SYMBOLS = new UnicodeBlock("ALCHEMICAL_SYMBOLS", 208);
        public static final UnicodeBlock CJK_UNIFIED_IDEOGRAPHS_EXTENSION_D = new UnicodeBlock("CJK_UNIFIED_IDEOGRAPHS_EXTENSION_D", 209);
        public static final UnicodeBlock ARABIC_EXTENDED_A = new UnicodeBlock("ARABIC_EXTENDED_A", 210);
        public static final UnicodeBlock ARABIC_MATHEMATICAL_ALPHABETIC_SYMBOLS = new UnicodeBlock("ARABIC_MATHEMATICAL_ALPHABETIC_SYMBOLS", 211);
        public static final UnicodeBlock CHAKMA = new UnicodeBlock("CHAKMA", 212);
        public static final UnicodeBlock MEETEI_MAYEK_EXTENSIONS = new UnicodeBlock("MEETEI_MAYEK_EXTENSIONS", 213);
        public static final UnicodeBlock MEROITIC_CURSIVE = new UnicodeBlock("MEROITIC_CURSIVE", 214);
        public static final UnicodeBlock MEROITIC_HIEROGLYPHS = new UnicodeBlock("MEROITIC_HIEROGLYPHS", 215);
        public static final UnicodeBlock MIAO = new UnicodeBlock("MIAO", 216);
        public static final UnicodeBlock SHARADA = new UnicodeBlock("SHARADA", 217);
        public static final UnicodeBlock SORA_SOMPENG = new UnicodeBlock("SORA_SOMPENG", 218);
        public static final UnicodeBlock SUNDANESE_SUPPLEMENT = new UnicodeBlock("SUNDANESE_SUPPLEMENT", 219);
        public static final UnicodeBlock TAKRI = new UnicodeBlock("TAKRI", 220);
        public static final UnicodeBlock BASSA_VAH = new UnicodeBlock("BASSA_VAH", 221);
        public static final UnicodeBlock CAUCASIAN_ALBANIAN = new UnicodeBlock("CAUCASIAN_ALBANIAN", 222);
        public static final UnicodeBlock COPTIC_EPACT_NUMBERS = new UnicodeBlock("COPTIC_EPACT_NUMBERS", 223);
        public static final UnicodeBlock COMBINING_DIACRITICAL_MARKS_EXTENDED = new UnicodeBlock("COMBINING_DIACRITICAL_MARKS_EXTENDED", 224);
        public static final UnicodeBlock DUPLOYAN = new UnicodeBlock("DUPLOYAN", 225);
        public static final UnicodeBlock ELBASAN = new UnicodeBlock("ELBASAN", 226);
        public static final UnicodeBlock GEOMETRIC_SHAPES_EXTENDED = new UnicodeBlock("GEOMETRIC_SHAPES_EXTENDED", 227);
        public static final UnicodeBlock GRANTHA = new UnicodeBlock("GRANTHA", 228);
        public static final UnicodeBlock KHOJKI = new UnicodeBlock("KHOJKI", 229);
        public static final UnicodeBlock KHUDAWADI = new UnicodeBlock("KHUDAWADI", 230);
        public static final UnicodeBlock LATIN_EXTENDED_E = new UnicodeBlock("LATIN_EXTENDED_E", 231);
        public static final UnicodeBlock LINEAR_A = new UnicodeBlock("LINEAR_A", 232);
        public static final UnicodeBlock MAHAJANI = new UnicodeBlock("MAHAJANI", 233);
        public static final UnicodeBlock MANICHAEAN = new UnicodeBlock("MANICHAEAN", 234);
        public static final UnicodeBlock MENDE_KIKAKUI = new UnicodeBlock("MENDE_KIKAKUI", 235);
        public static final UnicodeBlock MODI = new UnicodeBlock("MODI", 236);
        public static final UnicodeBlock MRO = new UnicodeBlock("MRO", 237);
        public static final UnicodeBlock MYANMAR_EXTENDED_B = new UnicodeBlock("MYANMAR_EXTENDED_B", 238);
        public static final UnicodeBlock NABATAEAN = new UnicodeBlock("NABATAEAN", 239);
        public static final UnicodeBlock OLD_NORTH_ARABIAN = new UnicodeBlock("OLD_NORTH_ARABIAN", 240);
        public static final UnicodeBlock OLD_PERMIC = new UnicodeBlock("OLD_PERMIC", 241);
        public static final UnicodeBlock ORNAMENTAL_DINGBATS = new UnicodeBlock("ORNAMENTAL_DINGBATS", 242);
        public static final UnicodeBlock PAHAWH_HMONG = new UnicodeBlock("PAHAWH_HMONG", 243);
        public static final UnicodeBlock PALMYRENE = new UnicodeBlock("PALMYRENE", 244);
        public static final UnicodeBlock PAU_CIN_HAU = new UnicodeBlock("PAU_CIN_HAU", 245);
        public static final UnicodeBlock PSALTER_PAHLAVI = new UnicodeBlock("PSALTER_PAHLAVI", 246);
        public static final UnicodeBlock SHORTHAND_FORMAT_CONTROLS = new UnicodeBlock("SHORTHAND_FORMAT_CONTROLS", 247);
        public static final UnicodeBlock SIDDHAM = new UnicodeBlock("SIDDHAM", 248);
        public static final UnicodeBlock SINHALA_ARCHAIC_NUMBERS = new UnicodeBlock("SINHALA_ARCHAIC_NUMBERS", 249);
        public static final UnicodeBlock SUPPLEMENTAL_ARROWS_C = new UnicodeBlock("SUPPLEMENTAL_ARROWS_C", 250);
        public static final UnicodeBlock TIRHUTA = new UnicodeBlock("TIRHUTA", 251);
        public static final UnicodeBlock WARANG_CITI = new UnicodeBlock("WARANG_CITI", 252);
        public static final UnicodeBlock AHOM = new UnicodeBlock("AHOM", 253);
        public static final UnicodeBlock ANATOLIAN_HIEROGLYPHS = new UnicodeBlock("ANATOLIAN_HIEROGLYPHS", 254);
        public static final UnicodeBlock CHEROKEE_SUPPLEMENT = new UnicodeBlock("CHEROKEE_SUPPLEMENT", 255);
        public static final UnicodeBlock CJK_UNIFIED_IDEOGRAPHS_EXTENSION_E = new UnicodeBlock("CJK_UNIFIED_IDEOGRAPHS_EXTENSION_E", 256);
        public static final UnicodeBlock EARLY_DYNASTIC_CUNEIFORM = new UnicodeBlock("EARLY_DYNASTIC_CUNEIFORM", 257);
        public static final UnicodeBlock HATRAN = new UnicodeBlock("HATRAN", 258);
        public static final UnicodeBlock MULTANI = new UnicodeBlock("MULTANI", 259);
        public static final UnicodeBlock OLD_HUNGARIAN = new UnicodeBlock("OLD_HUNGARIAN", 260);
        public static final UnicodeBlock SUPPLEMENTAL_SYMBOLS_AND_PICTOGRAPHS = new UnicodeBlock("SUPPLEMENTAL_SYMBOLS_AND_PICTOGRAPHS", 261);
        public static final UnicodeBlock SUTTON_SIGNWRITING = new UnicodeBlock("SUTTON_SIGNWRITING", 262);
        public static final UnicodeBlock ADLAM = new UnicodeBlock("ADLAM", 263);
        public static final UnicodeBlock BHAIKSUKI = new UnicodeBlock("BHAIKSUKI", 264);
        public static final UnicodeBlock CYRILLIC_EXTENDED_C = new UnicodeBlock("CYRILLIC_EXTENDED_C", 265);
        public static final UnicodeBlock GLAGOLITIC_SUPPLEMENT = new UnicodeBlock("GLAGOLITIC_SUPPLEMENT", 266);
        public static final UnicodeBlock IDEOGRAPHIC_SYMBOLS_AND_PUNCTUATION = new UnicodeBlock("IDEOGRAPHIC_SYMBOLS_AND_PUNCTUATION", 267);
        public static final UnicodeBlock MARCHEN = new UnicodeBlock("MARCHEN", 268);
        public static final UnicodeBlock MONGOLIAN_SUPPLEMENT = new UnicodeBlock("MONGOLIAN_SUPPLEMENT", 269);
        public static final UnicodeBlock NEWA = new UnicodeBlock("NEWA", 270);
        public static final UnicodeBlock OSAGE = new UnicodeBlock("OSAGE", 271);
        public static final UnicodeBlock TANGUT = new UnicodeBlock("TANGUT", 272);
        public static final UnicodeBlock TANGUT_COMPONENTS = new UnicodeBlock("TANGUT_COMPONENTS", 273);
        public static final UnicodeBlock CJK_UNIFIED_IDEOGRAPHS_EXTENSION_F = new UnicodeBlock("CJK_UNIFIED_IDEOGRAPHS_EXTENSION_F", 274);
        public static final UnicodeBlock KANA_EXTENDED_A = new UnicodeBlock("KANA_EXTENDED_A", 275);
        public static final UnicodeBlock MASARAM_GONDI = new UnicodeBlock("MASARAM_GONDI", 276);
        public static final UnicodeBlock NUSHU = new UnicodeBlock("NUSHU", 277);
        public static final UnicodeBlock SOYOMBO = new UnicodeBlock("SOYOMBO", 278);
        public static final UnicodeBlock SYRIAC_SUPPLEMENT = new UnicodeBlock("SYRIAC_SUPPLEMENT", 279);
        public static final UnicodeBlock ZANABAZAR_SQUARE = new UnicodeBlock("ZANABAZAR_SQUARE", 280);
        public static final UnicodeBlock CHESS_SYMBOLS = new UnicodeBlock("CHESS_SYMBOLS", 281);
        public static final UnicodeBlock DOGRA = new UnicodeBlock("DOGRA", 282);
        public static final UnicodeBlock GEORGIAN_EXTENDED = new UnicodeBlock("GEORGIAN_EXTENDED", 283);
        public static final UnicodeBlock GUNJALA_GONDI = new UnicodeBlock("GUNJALA_GONDI", 284);
        public static final UnicodeBlock HANIFI_ROHINGYA = new UnicodeBlock("HANIFI_ROHINGYA", 285);
        public static final UnicodeBlock INDIC_SIYAQ_NUMBERS = new UnicodeBlock("INDIC_SIYAQ_NUMBERS", 286);
        public static final UnicodeBlock MAKASAR = new UnicodeBlock("MAKASAR", 287);
        public static final UnicodeBlock MAYAN_NUMERALS = new UnicodeBlock("MAYAN_NUMERALS", 288);
        public static final UnicodeBlock MEDEFAIDRIN = new UnicodeBlock("MEDEFAIDRIN", 289);
        public static final UnicodeBlock OLD_SOGDIAN = new UnicodeBlock("OLD_SOGDIAN", 290);
        public static final UnicodeBlock SOGDIAN = new UnicodeBlock("SOGDIAN", 291);
        public static final UnicodeBlock INVALID_CODE = new UnicodeBlock("INVALID_CODE", -1);
        public static final UnicodeBlock CJK_COMPATIBILITY_IDEOGRAPHS_SUPPLEMENT = new UnicodeBlock("CJK_COMPATIBILITY_IDEOGRAPHS_SUPPLEMENT", 95);

        public int getID() { return mId; }

        public static UnicodeBlock getInstance(int id) { return id >= 0 && id < BY_ID.length && BY_ID[id] != null ? BY_ID[id] : INVALID_CODE; }

        /** The block java.lang.Character (system ICU4C tables) reports for ch. */
        public static UnicodeBlock of(int ch) {
            if (ch < 0 || ch > MAX_VALUE) return INVALID_CODE;
            Character.UnicodeBlock block = Character.UnicodeBlock.of(ch);
            if (block == null) return NO_BLOCK;
            UnicodeBlock b = named(block.toString());
            return b != null ? b : INVALID_CODE;
        }

        private static UnicodeBlock named(String name) {
            try {
                Object o = UnicodeBlock.class.getField(name).get(null);
                return o instanceof UnicodeBlock ? (UnicodeBlock) o : null;
            } catch (ReflectiveOperationException e) {
                return null;
            }
        }

        /** Matches the constant's name, ignoring case, spaces, hyphens and underscores. */
        public static final UnicodeBlock forName(String blockName) {
            String wanted = squash(blockName);
            for (UnicodeBlock b : BY_ID) if (b != null && squash(b.toString()).equals(wanted)) return b;
            throw new IllegalArgumentException("Not a block name: " + blockName);
        }
        private static String squash(String s) { return s.replace(" ", "").replace("_", "").replace("-", "").toUpperCase(Locale.ROOT); }
    }

    public static boolean isLetter(int cp) { return Character.isLetter(cp); }
    public static boolean isDigit(int cp) { return Character.isDigit(cp); }
    public static boolean isLetterOrDigit(int cp) { return Character.isLetterOrDigit(cp); }
    public static boolean isWhitespace(int cp) { return Character.isWhitespace(cp); }
    public static boolean isSpaceChar(int cp) { return Character.isSpaceChar(cp); }
    public static boolean isUpperCase(int cp) { return Character.isUpperCase(cp); }
    public static boolean isLowerCase(int cp) { return Character.isLowerCase(cp); }
    public static boolean isTitleCase(int cp) { return Character.isTitleCase(cp); }
    public static boolean isISOControl(int cp) { return Character.isISOControl(cp); }
    public static boolean isDefined(int cp) { return Character.isDefined(cp); }
    public static boolean isSupplementaryCodePoint(int cp) { return Character.isSupplementaryCodePoint(cp); }
    public static boolean isValidCodePoint(int cp) { return Character.isValidCodePoint(cp); }
    /** UCharacterCategory numbering: java.lang.Character leaves 17 unused, ICU does not. */
    public static int getType(int cp) { int t = Character.getType(cp); return t > 17 ? t - 1 : t; }
    public static int getNumericValue(int cp) { return Character.getNumericValue(cp); }
    public static int digit(int cp, int radix) { return Character.digit(cp, radix); }
    public static int digit(int cp) { return Character.digit(cp, 10); }
    public static int forDigit(int digit, int radix) { return Character.forDigit(digit, radix); }
    public static int toLowerCase(int cp) { return Character.toLowerCase(cp); }
    public static int toUpperCase(int cp) { return Character.toUpperCase(cp); }
    public static int toTitleCase(int cp) { return Character.toTitleCase(cp); }
    public static String toLowerCase(String s) { return s.toLowerCase(Locale.ROOT); }
    public static String toUpperCase(String s) { return s.toUpperCase(Locale.ROOT); }
    public static String toLowerCase(Locale l, String s) { return s.toLowerCase(l); }
    public static String toUpperCase(Locale l, String s) { return s.toUpperCase(l); }
    public static String toLowerCase(ULocale l, String s) { return s.toLowerCase(l.toLocale()); }
    public static String toUpperCase(ULocale l, String s) { return s.toUpperCase(l.toLocale()); }
    public static String toString(int cp) { return new String(Character.toChars(cp)); }
    public static int charCount(int cp) { return Character.charCount(cp); }
    public static int codePointAt(CharSequence s, int i) { return Character.codePointAt(s, i); }
    public static int codePointAt(char[] a, int i) { return Character.codePointAt(a, i); }
    public static int toCodePoint(char hi, char lo) { return Character.toCodePoint(hi, lo); }
    public static char[] toChars(int cp) { return Character.toChars(cp); }
    public static boolean isHighSurrogate(char c) { return Character.isHighSurrogate(c); }
    public static boolean isLowSurrogate(char c) { return Character.isLowSurrogate(c); }
    public static boolean isMirrored(int cp) { return Character.isMirrored(cp); }
    public static byte getDirectionality(int cp) { return Character.getDirectionality(cp); }
    /** jbr [compat API 24]: simple case folding approximated as lower(upper(c)); defaultMapping/options ignored (no Turkic folding). */
    public static int foldCase(int cp, boolean defaultMapping) { return Character.toLowerCase(Character.toUpperCase(cp)); }
    public static int foldCase(int cp, int options) { return Character.toLowerCase(Character.toUpperCase(cp)); }
    public static String foldCase(String s, boolean defaultMapping) { return s.toUpperCase(Locale.ROOT).toLowerCase(Locale.ROOT); }
    public static String foldCase(String s, int options) { return s.toUpperCase(Locale.ROOT).toLowerCase(Locale.ROOT); }
    /** jbr [compat API 24]: only the ICU properties java.lang.Character can answer (UProperty ids: ALPHABETIC 0, HEX_DIGIT 13, LOWERCASE 22, UPPERCASE 30, WHITE_SPACE 31); others are false. */
    public static boolean hasBinaryProperty(int cp, int property) {
        switch (property) {
            case 0: return Character.isLetter(cp);
            case 13: return Character.digit(cp, 16) >= 0;
            case 22: return Character.isLowerCase(cp);
            case 30: return Character.isUpperCase(cp);
            case 3: return Character.isMirrored(cp);
            case 17: return Character.isIdeographic(cp);
            case 31: return isUWhiteSpace(cp);
            default: return false;
        }
    }

    // Bidi_Mirroring_Glyph pairs (BidiMirroring.txt), both members adjacent
    private static final String MIRRORS =
            "\u0028\u0029\u003C\u003E\u005B\u005D\u007B\u007D\u00AB\u00BB\u0F3A\u0F3B\u0F3C\u0F3D\u169B\u169C\u2039\u203A\u2045\u2046" +
            "\u207D\u207E\u208D\u208E\u2208\u220B\u2209\u220C\u220A\u220D\u2215\u29F5\u223C\u223D\u2243\u22CD\u2252\u2253\u2254\u2255" +
            "\u2264\u2265\u2266\u2267\u2268\u2269\u226A\u226B\u226E\u226F\u2270\u2271\u2272\u2273\u2274\u2275\u2276\u2277\u2278\u2279" +
            "\u227A\u227B\u227C\u227D\u227E\u227F\u2280\u2281\u2282\u2283\u2284\u2285\u2286\u2287\u2288\u2289\u228A\u228B\u228F\u2290" +
            "\u2291\u2292\u2298\u29B8\u22A2\u22A3\u22A6\u2ADE\u22A8\u2AE4\u22A9\u2AE3\u22AB\u2AE5\u22B0\u22B1\u22B2\u22B3\u22B4\u22B5" +
            "\u22B6\u22B7\u22C9\u22CA\u22CB\u22CC\u22D0\u22D1\u22D6\u22D7\u22D8\u22D9\u22DA\u22DB\u22DC\u22DD\u22DE\u22DF\u22E0\u22E1" +
            "\u22E2\u22E3\u22E4\u22E5\u22E6\u22E7\u22E8\u22E9\u22EA\u22EB\u22EC\u22ED\u22F0\u22F1\u22F2\u22FA\u22F3\u22FB\u22F4\u22FC" +
            "\u22F6\u22FD\u22F7\u22FE\u2308\u2309\u230A\u230B\u2329\u232A\u2768\u2769\u276A\u276B\u276C\u276D\u276E\u276F\u2770\u2771" +
            "\u2772\u2773\u2774\u2775\u27C3\u27C4\u27C5\u27C6\u27C8\u27C9\u27D5\u27D6\u27DD\u27DE\u27E2\u27E3\u27E4\u27E5\u27E6\u27E7" +
            "\u27E8\u27E9\u27EA\u27EB\u27EC\u27ED\u27EE\u27EF\u2983\u2984\u2985\u2986\u2987\u2988\u2989\u298A\u298B\u298C\u298D\u2990" +
            "\u298E\u298F\u2991\u2992\u2993\u2994\u2995\u2996\u2997\u2998\u29C0\u29C1\u29C4\u29C5\u29CF\u29D0\u29D1\u29D2\u29D4\u29D5" +
            "\u29D8\u29D9\u29DA\u29DB\u29F8\u29F9\u29FC\u29FD\u2A2B\u2A2C\u2A2D\u2A2E\u2A34\u2A35\u2A3C\u2A3D\u2A64\u2A65\u2A79\u2A7A" +
            "\u2A7D\u2A7E\u2A7F\u2A80\u2A81\u2A82\u2A83\u2A84\u2A8B\u2A8C\u2A91\u2A92\u2A93\u2A94\u2A95\u2A96\u2A97\u2A98\u2A99\u2A9A" +
            "\u2A9B\u2A9C\u2AA1\u2AA2\u2AA6\u2AA7\u2AA8\u2AA9\u2AAA\u2AAB\u2AAC\u2AAD\u2AAF\u2AB0\u2AB3\u2AB4\u2ABB\u2ABC\u2ABD\u2ABE" +
            "\u2ABF\u2AC0\u2AC1\u2AC2\u2AC3\u2AC4\u2AC5\u2AC6\u2ACD\u2ACE\u2ACF\u2AD0\u2AD1\u2AD2\u2AD3\u2AD4\u2AD5\u2AD6\u2AEC\u2AED" +
            "\u2AF7\u2AF8\u2AF9\u2AFA\u2E02\u2E03\u2E04\u2E05\u2E09\u2E0A\u2E0C\u2E0D\u2E1C\u2E1D\u2E20\u2E21\u2E22\u2E23\u2E24\u2E25" +
            "\u2E26\u2E27\u2E28\u2E29\u3008\u3009\u300A\u300B\u300C\u300D\u300E\u300F\u3010\u3011\u3014\u3015\u3016\u3017\u3018\u3019" +
            "\u301A\u301B\uFE59\uFE5A\uFE5B\uFE5C\uFE5D\uFE5E\uFE64\uFE65\uFF08\uFF09\uFF1C\uFF1E\uFF3B\uFF3D\uFF5B\uFF5D\uFF5F\uFF60" +
            "\uFF62\uFF63";

    public static int getMirror(int ch) {
        if (ch > 0xffff) return ch;
        int i = MIRRORS.indexOf(ch);
        return i < 0 ? ch : MIRRORS.charAt(i ^ 1);
    }
    public static int getBidiPairedBracket(int c) {
        int type = Character.getType(c);
        return (type == Character.START_PUNCTUATION || type == Character.END_PUNCTUATION) && Character.isMirrored(c) ? getMirror(c) : c;
    }
    // java.lang.Character.DIRECTIONALITY_* -> UCharacterDirection value
    private static final byte[] ICU_DIRECTION = { 0, 1, 13, 2, 3, 4, 5, 6, 17, 18, 7, 8, 9, 10, 11, 12, 14, 15, 16 };
    public static int getDirection(int ch) {
        int d = Character.getDirectionality(ch);
        return d >= 0 && d < ICU_DIRECTION.length ? ICU_DIRECTION[d] : 0;
    }

    /** shortcut: the selectors java.lang.Character can answer; others give 0 (add a libcore u_getIntPropertyValue native for more). */
    public static int getIntPropertyValue(int ch, int type) {
        if (type >= 0 && type < 0x1000) return hasBinaryProperty(ch, type) ? 1 : 0;
        switch (type) {
            case 0x1000: return getDirection(ch);
            case 0x1001: return UnicodeBlock.of(ch).getID();
            case 0x1005: return getType(ch);
            case 0x100a: return UScript.getScript(ch);
            case 0x2000: return 1 << getType(ch);
            default: return 0;
        }
    }
    public static int getIntPropertyMinValue(int type) { return android.icu.impl.IcuNative.intPropertyMin(type); }
    public static int getIntPropertyMaxValue(int which) {
        if (which >= 0 && which < 0x1000) return 1;
        switch (which) {
            case 0x1000: return 22;
            case 0x1001: return UnicodeBlock.SOGDIAN_ID;
            case 0x1005: return 29;
            case 0x100a: return UScript.CODE_LIMIT - 1;
            default: return -1;
        }
    }

    private static boolean isUnnamed(int ch) {
        int t = Character.getType(ch);
        return t == Character.CONTROL || t == Character.PRIVATE_USE || t == Character.SURROGATE || t == Character.UNASSIGNED;
    }
    public static String getName(int ch) { return isUnnamed(ch) ? null : Character.getName(ch); }
    public static String getName(String s, String separator) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); ) {
            int c = s.codePointAt(i);
            if (i > 0) sb.append(separator);
            sb.append(getName(c));
            i += Character.charCount(c);
        }
        return sb.toString();
    }
    public static String getExtendedName(int ch) {
        if (!isUnnamed(ch)) return Character.getName(ch);
        int t = Character.getType(ch);
        String kind = (ch & 0xfffe) == 0xfffe || ch >= 0xfdd0 && ch <= 0xfdef ? "noncharacter"
                : t == Character.CONTROL ? "control" : t == Character.PRIVATE_USE ? "private use area"
                : t == Character.SURROGATE ? (ch < 0xdc00 ? "lead surrogate" : "trail surrogate") : "unassigned";
        String hex = Integer.toHexString(ch).toUpperCase(Locale.ROOT);
        while (hex.length() < 4) hex = "0" + hex;
        return "<" + kind + "-" + hex + ">";
    }

    public static android.icu.util.VersionInfo getUnicodeVersion() {
        return android.icu.util.VersionInfo.getInstance(libcore.icu.ICU.getUnicodeVersion());
    }

    /** Numeric value of a Han digit or multiplier, else -1. */
    public static int getHanNumericValue(int ch) {
        switch (ch) {
            case 0x3007: case 0x96f6: return 0;
            case 0x4e00: case 0x58f9: return 1;
            case 0x4e8c: case 0x8cb3: return 2;
            case 0x4e09: case 0x53c3: return 3;
            case 0x56db: case 0x8086: return 4;
            case 0x4e94: case 0x4f0d: return 5;
            case 0x516d: case 0x9678: return 6;
            case 0x4e03: case 0x67d2: return 7;
            case 0x516b: case 0x634c: return 8;
            case 0x4e5d: case 0x7396: return 9;
            case 0x5341: case 0x62fe: return 10;
            case 0x767e: case 0x4f70: return 100;
            case 0x5343: case 0x4edf: return 1000;
            case 0x842c: case 0x4e07: return 10000;
            case 0x5104: case 0x4ebf: return 100000000;
            default: return -1;
        }
    }

    public static boolean isBMP(int ch) { return ch >= 0 && ch <= 0xffff; }
    public static boolean isSupplementary(int ch) { return ch >= MIN_SUPPLEMENTARY_CODE_POINT && ch <= MAX_VALUE; }
    public static boolean isSurrogatePair(char high, char low) { return Character.isSurrogatePair(high, low); }
    public static boolean isLegal(int ch) {
        return ch >= 0 && ch <= MAX_VALUE && !(ch >= 0xd800 && ch <= 0xdfff) && !(ch >= 0xfdd0 && ch <= 0xfdef) && (ch & 0xfffe) != 0xfffe;
    }
    public static boolean isLegal(String str) {
        for (int i = 0; i < str.length(); ) {
            int c = str.codePointAt(i);
            if (!isLegal(c)) return false;
            i += Character.charCount(c);
        }
        return true;
    }
    public static boolean isPrintable(int ch) { return !isUnnamed(ch) && Character.getType(ch) != Character.FORMAT; }
    public static boolean isBaseForm(int ch) {
        int t = Character.getType(ch);
        return t >= Character.UPPERCASE_LETTER && t <= Character.OTHER_NUMBER;   // letters, marks and numbers are contiguous
    }
    public static boolean isIdentifierIgnorable(int ch) { return Character.isIdentifierIgnorable(ch); }
    public static boolean isJavaIdentifierStart(int cp) { return Character.isJavaIdentifierStart(cp); }
    public static boolean isJavaIdentifierPart(int cp) { return Character.isJavaIdentifierPart(cp); }
    public static boolean isUnicodeIdentifierStart(int ch) { return Character.isUnicodeIdentifierStart(ch); }
    public static boolean isUnicodeIdentifierPart(int ch) { return Character.isUnicodeIdentifierPart(ch); }
    public static boolean isUAlphabetic(int ch) { return Character.isAlphabetic(ch); }
    public static boolean isULowercase(int ch) { return Character.isLowerCase(ch); }
    public static boolean isUUppercase(int ch) { return Character.isUpperCase(ch); }
    public static boolean isUWhiteSpace(int ch) {
        return ch >= 9 && ch <= 13 || ch == 0x85 || ch == 0x20 || ch == 0xa0 || ch == 0x1680 || ch >= 0x2000 && ch <= 0x200a
                || ch == 0x2028 || ch == 0x2029 || ch == 0x202f || ch == 0x205f || ch == 0x3000;
    }

    public static int getCodePoint(char char16) {
        if (!isLegal(char16)) throw new IllegalArgumentException("Illegal codepoint");
        return char16;
    }
    public static int getCodePoint(char lead, char trail) {
        if (!Character.isSurrogatePair(lead, trail)) throw new IllegalArgumentException("Illegal surrogate characters");
        return Character.toCodePoint(lead, trail);
    }
    public static int codePointBefore(CharSequence seq, int index) { return Character.codePointBefore(seq, index); }
    public static int codePointBefore(char[] text, int index) { return Character.codePointBefore(text, index); }
    public static int codePointBefore(char[] text, int index, int limit) { return Character.codePointBefore(text, index, limit); }
    public static int codePointCount(CharSequence text, int start, int limit) { return Character.codePointCount(text, start, limit); }
    public static int codePointCount(char[] text, int start, int limit) { return Character.codePointCount(text, start, limit - start); }
    public static int offsetByCodePoints(CharSequence text, int index, int codePointOffset) { return Character.offsetByCodePoints(text, index, codePointOffset); }
    public static int offsetByCodePoints(char[] text, int start, int count, int index, int codePointOffset) {
        return Character.offsetByCodePoints(text, start, count, index, codePointOffset);
    }

    // ---- answered by the device ICU4C (android.icu.impl.IcuNative) ----
    // UCharNameChoice
    private static final int NAME = 0, EXTENDED_NAME = 2, ALIAS = 3;

    public static android.icu.util.VersionInfo getAge(int ch) {
        if (ch < MIN_VALUE || ch > MAX_VALUE) throw new IllegalArgumentException("Codepoint out of bounds");
        int v = android.icu.impl.IcuNative.charAge(ch);
        return android.icu.util.VersionInfo.getInstance(v >>> 24, (v >> 16) & 0xff, (v >> 8) & 0xff, v & 0xff);
    }
    public static int getCombiningClass(int ch) {
        if (ch < MIN_VALUE || ch > MAX_VALUE) throw new IllegalArgumentException("Codepoint out of bounds");
        return android.icu.impl.IcuNative.combiningClass(ch);
    }
    public static double getUnicodeNumericValue(int ch) { return android.icu.impl.IcuNative.numericValue(ch); }
    public static int getCharFromName(String name) { return android.icu.impl.IcuNative.charFromName(NAME, name); }
    public static int getCharFromExtendedName(String name) { return android.icu.impl.IcuNative.charFromName(EXTENDED_NAME, name); }
    public static int getCharFromNameAlias(String name) { return android.icu.impl.IcuNative.charFromName(ALIAS, name); }
    public static String getNameAlias(int ch) { return android.icu.impl.IcuNative.charName(ALIAS, ch); }
    public static int getPropertyEnum(CharSequence propertyAlias) {
        int property = android.icu.impl.IcuNative.propertyEnum(propertyAlias.toString());
        if (property < 0) throw new IllegalArgumentException("Invalid name: " + propertyAlias);
        return property;
    }
    public static String getPropertyName(int property, int nameChoice) {
        String name = android.icu.impl.IcuNative.propertyName(property, nameChoice);
        if (name == null && android.icu.impl.IcuNative.propertyName(property, 1) == null) {
            throw new IllegalArgumentException("Invalid property " + property);
        }
        return name;
    }
    public static int getPropertyValueEnum(int property, CharSequence valueAlias) {
        int value = android.icu.impl.IcuNative.propertyValueEnum(property, valueAlias.toString());
        if (value < 0) throw new IllegalArgumentException("Invalid name: " + valueAlias);
        return value;
    }
    public static String getPropertyValueName(int property, int value, int nameChoice) {
        String name = android.icu.impl.IcuNative.propertyValueName(property, value, nameChoice);
        if (name == null && android.icu.impl.IcuNative.propertyValueName(property, value, 1) == null) {
            throw new IllegalArgumentException("Invalid property or value: " + property + ", " + value);
        }
        return name;
    }

    public static android.icu.util.ValueIterator getNameIterator() { return new NameIterator(NAME); }
    public static android.icu.util.ValueIterator getExtendedNameIterator() { return new NameIterator(EXTENDED_NAME); }

    private static final class NameIterator implements android.icu.util.ValueIterator {
        private final int mChoice;
        private int mStart = MIN_VALUE, mLimit = MAX_VALUE + 1, mNext = MIN_VALUE;
        NameIterator(int choice) { mChoice = choice; }
        public boolean next(android.icu.util.ValueIterator.Element element) {
            if (mNext >= mLimit) return false;
            int c = android.icu.impl.IcuNative.nextNamedChar(mChoice, mNext);
            if (c < 0 || c >= mLimit) {
                mNext = mLimit;
                return false;
            }
            mNext = c + 1;
            element.integer = c;
            element.value = android.icu.impl.IcuNative.charName(mChoice, c);
            return true;
        }
        public void reset() { mNext = mStart; }
        public void setRange(int start, int limit) {
            start = Math.max(MIN_VALUE, start);
            limit = Math.min(MAX_VALUE + 1, limit);
            if (start >= limit) throw new IllegalArgumentException("Invalid range");
            mStart = mNext = start;
            mLimit = limit;
        }
    }

    public static android.icu.util.RangeValueIterator getTypeIterator() {
        return new android.icu.util.RangeValueIterator() {
            private final int[] mRanges = android.icu.impl.IcuNative.charTypeRanges();
            private int mPos;
            public boolean next(android.icu.util.RangeValueIterator.Element element) {
                if (mPos >= mRanges.length) return false;
                element.start = mRanges[mPos++];
                element.limit = mRanges[mPos++];
                element.value = mRanges[mPos++];
                return true;
            }
            public void reset() { mPos = 0; }
        };
    }
}
