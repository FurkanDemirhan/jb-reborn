/* Smoke test for private ICU 53 ARM build (libicuuc-jbr.so + libicui18n-jbr.so + icudt53l.dat). */
#include <stdio.h>
#include <string.h>
#include "unicode/utypes.h"
#include "unicode/uclean.h"
#include "unicode/uchar.h"
#include "unicode/ucnv.h"
#include "unicode/ucol.h"

int main(int argc, char **argv) {
    const char *datadir = (argc > 1) ? argv[1] : "/data/local/tmp/icu";
    UErrorCode err = U_ZERO_ERROR;
    char name[128] = {0};
    int32_t namelen;
    UConverter *cnv;
    UCollator *col;
    UCollationResult cmp;

    u_setDataDirectory(datadir);
    u_init(&err);
    if (U_FAILURE(err)) {
        fprintf(stderr, "u_init(%s) failed: %s\n", datadir, u_errorName(err));
        return 1;
    }

    err = U_ZERO_ERROR;
    namelen = u_charName('A', U_UNICODE_CHAR_NAME, name, sizeof(name), &err);
    if (U_FAILURE(err) || strcmp(name, "LATIN CAPITAL LETTER A") != 0) {
        fprintf(stderr, "u_charName('A') failed: len=%d name='%s' err=%s\n",
                namelen, name, u_errorName(err));
        return 2;
    }

    err = U_ZERO_ERROR;
    cnv = ucnv_open("UTF-8", &err);
    if (U_FAILURE(err) || !cnv) {
        fprintf(stderr, "ucnv_open(UTF-8) failed: %s\n", u_errorName(err));
        return 3;
    }
    ucnv_close(cnv);

    err = U_ZERO_ERROR;
    col = ucol_open("en_US", &err);
    if (U_FAILURE(err) || !col) {
        fprintf(stderr, "ucol_open(en_US) failed: %s\n", u_errorName(err));
        return 4;
    }
    err = U_ZERO_ERROR;
    cmp = ucol_strcollUTF8(col, "apple", -1, "banana", -1, &err);
    ucol_close(col);
    if (U_FAILURE(err) || cmp != UCOL_LESS) {
        fprintf(stderr, "ucol_strcollUTF8 failed: cmp=%d err=%s\n", (int)cmp, u_errorName(err));
        return 5;
    }

    printf("ICU53_PASS datadir=%s char=%s ucnv=UTF-8 ucol_en_US=%d\n", datadir, name, (int)cmp);
    return 0;
}
