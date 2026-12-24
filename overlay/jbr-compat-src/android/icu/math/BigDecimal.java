/*
 * Copyright (C) 2016 and later: Unicode, Inc. and others. License & terms of use: http://www.unicode.org/copyright.html
 * jbr [compat API 24]: Android 10 file, comments removed
 */
package android.icu.math;

import java.math.BigInteger;

import android.icu.lang.UCharacter;

public class BigDecimal extends java.lang.Number implements java.io.Serializable, java.lang.Comparable<BigDecimal> {
    public static final android.icu.math.BigDecimal ZERO = new android.icu.math.BigDecimal((long) 0);

    public static final android.icu.math.BigDecimal ONE = new android.icu.math.BigDecimal((long) 1);

    public static final android.icu.math.BigDecimal TEN = new android.icu.math.BigDecimal(10);

    public static final int ROUND_CEILING = android.icu.math.MathContext.ROUND_CEILING;

    public static final int ROUND_DOWN = android.icu.math.MathContext.ROUND_DOWN;

    public static final int ROUND_FLOOR = android.icu.math.MathContext.ROUND_FLOOR;

    public static final int ROUND_HALF_DOWN = android.icu.math.MathContext.ROUND_HALF_DOWN;

    public static final int ROUND_HALF_EVEN = android.icu.math.MathContext.ROUND_HALF_EVEN;

    public static final int ROUND_HALF_UP = android.icu.math.MathContext.ROUND_HALF_UP;

    public static final int ROUND_UNNECESSARY = android.icu.math.MathContext.ROUND_UNNECESSARY;

    public static final int ROUND_UP = android.icu.math.MathContext.ROUND_UP;

    private static final byte ispos = 1;
    private static final byte iszero = 0;
    private static final byte isneg = -1;

    private static final int MinExp = -999999999;
    private static final int MaxExp = 999999999;
    private static final int MinArg = -999999999;
    private static final int MaxArg = 999999999;

    private static final android.icu.math.MathContext plainMC = new android.icu.math.MathContext(0,
            android.icu.math.MathContext.PLAIN);

    private static final long serialVersionUID = 8245355804974198832L;

    private static byte bytecar[] = new byte[(90 + 99) + 1];
    private static byte bytedig[] = diginit();

    private byte ind;

    private byte form = (byte) android.icu.math.MathContext.PLAIN;

    private byte mant[];

    private int exp;

    public BigDecimal(java.math.BigDecimal bd) {
        this(bd.toString());
        return;
    }

    public BigDecimal(java.math.BigInteger bi) {
        this(bi.toString(10));
        return;
    }

    public BigDecimal(java.math.BigInteger bi, int scale) {
        this(bi.toString(10));
        if (scale < 0)
            throw new java.lang.NumberFormatException("Negative scale:" + " " + scale);
        exp = -scale;
        return;
    }

    public BigDecimal(char inchars[]) {
        this(inchars, 0, inchars.length);
        return;
    }

    public BigDecimal(char inchars[], int offset, int length) {
        super();
        boolean exotic;
        boolean hadexp;
        int d;
        int dotoff;
        int last;
        int i = 0;
        char si = 0;
        boolean eneg = false;
        int k = 0;
        int elen = 0;
        int j = 0;
        char sj = 0;
        int dvalue = 0;
        int mag = 0;

        if (length <= 0)
            bad(inchars);

        ind = ispos;
        if (inchars[offset] == ('-')) {
            length--;
            if (length == 0)
                bad(inchars);
            ind = isneg;
            offset++;
        } else if (inchars[offset] == ('+')) {
            length--;
            if (length == 0)
                bad(inchars);
            offset++;
        }

        exotic = false;
        hadexp = false;
        d = 0;
        dotoff = -1;
        last = -1;
        {
            int $1 = length;
            i = offset;
            i: for (; $1 > 0; $1--, i++) {
                si = inchars[i];
                if (si >= '0')
                    if (si <= '9') {
                        last = i;
                        d++;
                        continue i;
                    }
                if (si == '.') {
                    if (dotoff >= 0)
                        bad(inchars);
                    dotoff = i - offset;
                    continue i;
                }
                if (si != 'e')
                    if (si != 'E') {
                        if ((!(UCharacter.isDigit(si))))
                            bad(inchars);

                        exotic = true;
                        last = i;
                        d++;
                        continue i;
                    }

                if ((i - offset) > (length - 2))
                    bad(inchars);
                eneg = false;
                if ((inchars[i + 1]) == ('-')) {
                    eneg = true;
                    k = i + 2;
                } else if ((inchars[i + 1]) == ('+'))
                    k = i + 2;
                else
                    k = i + 1;

                elen = length - ((k - offset));
                if ((elen == 0) | (elen > 9))
                    bad(inchars);
                {
                    int $2 = elen;
                    j = k;
                    for (; $2 > 0; $2--, j++) {
                        sj = inchars[j];
                        if (sj < '0')
                            bad(inchars);
                        if (sj > '9') {
                            if ((!(UCharacter.isDigit(sj))))
                                bad(inchars);
                            dvalue = UCharacter.digit(sj, 10);
                            if (dvalue < 0)
                                bad(inchars);
                        } else
                            dvalue = ((sj)) - (('0'));
                        exp = (exp * 10) + dvalue;
                    }
                }
                if (eneg)
                    exp = -exp;
                hadexp = true;
                break i;
            }
        }

        if (d == 0)
            bad(inchars);
        if (dotoff >= 0)
            exp = (exp + dotoff) - d;

        {
            int $3 = last - 1;
            i = offset;
            i: for (; i <= $3; i++) {
                si = inchars[i];
                if (si == '0') {
                    offset++;
                    dotoff--;
                    d--;
                } else if (si == '.') {
                    offset++;
                    dotoff--;
                } else if (si <= '9')
                    break i;
                else {
                    if ((UCharacter.digit(si, 10)) != 0)
                        break i;

                    offset++;
                    dotoff--;
                    d--;
                }
            }
        }

        mant = new byte[d];
        j = offset;
        if (exotic) {
            do {
                {
                    int $4 = d;
                    i = 0;
                    for (; $4 > 0; $4--, i++) {
                        if (i == dotoff)
                            j++;
                        sj = inchars[j];
                        if (sj <= '9')
                            mant[i] = (byte) (((sj)) - (('0')));
                        else {
                            dvalue = UCharacter.digit(sj, 10);
                            if (dvalue < 0)
                                bad(inchars);
                            mant[i] = (byte) dvalue;
                        }
                        j++;
                    }
                }
            } while (false);
        }
        else {
            do {
                {
                    int $5 = d;
                    i = 0;
                    for (; $5 > 0; $5--, i++) {
                        if (i == dotoff)
                            j++;
                        mant[i] = (byte) (((inchars[j])) - (('0')));
                        j++;
                    }
                }
            } while (false);
        }

        if (mant[0] == 0) {
            ind = iszero;

            if (exp > 0)
                exp = 0;
            if (hadexp) {
                mant = ZERO.mant;
                exp = 0;
            }
        } else {
            if (hadexp) {
                form = (byte) android.icu.math.MathContext.SCIENTIFIC;

                mag = (exp + mant.length) - 1;
                if ((mag < MinExp) | (mag > MaxExp))
                    bad(inchars);
            }
        }

        return;
    }

    public BigDecimal(double num) {
        this((new java.math.BigDecimal(num)).toString());
        return;
    }

    public BigDecimal(int num) {
        super();
        int mun;
        int i = 0;

        if (num <= 9)
            if (num >= (-9)) {
                do {
                    {
                        if (num == 0) {
                            mant = ZERO.mant;
                            ind = iszero;
                        } else if (num == 1) {
                            mant = ONE.mant;
                            ind = ispos;
                        } else if (num == (-1)) {
                            mant = ONE.mant;
                            ind = isneg;
                        } else {
                            {
                                mant = new byte[1];
                                if (num > 0) {
                                    mant[0] = (byte) num;
                                    ind = ispos;
                                } else {
                                    mant[0] = (byte) -num;
                                    ind = isneg;
                                }
                            }
                        }
                    }
                    return;
                } while (false);
            }

        if (num > 0) {
            ind = ispos;
            num = -num;
        } else
            ind = isneg;

        mun = num;
        {
            i = 9;
            i: for (;; i--) {
                mun = mun / 10;
                if (mun == 0)
                    break i;
            }
        }

        mant = new byte[10 - i];
        {
            i = (10 - i) - 1;
            i: for (;; i--) {
                mant[i] = (byte) -(((byte) (num % 10)));
                num = num / 10;
                if (num == 0)
                    break i;
            }
        }
        return;
    }

    public BigDecimal(long num) {
        super();
        long mun;
        int i = 0;

        if (num > 0) {
            ind = ispos;
            num = -num;
        } else if (num == 0)
            ind = iszero;
        else
            ind = isneg;
        mun = num;
        {
            i = 18;
            i: for (;; i--) {
                mun = mun / 10;
                if (mun == 0)
                    break i;
            }
        }

        mant = new byte[19 - i];
        {
            i = (19 - i) - 1;
            i: for (;; i--) {
                mant[i] = (byte) -(((byte) (num % 10)));
                num = num / 10;
                if (num == 0)
                    break i;
            }
        }
        return;
    }

    public BigDecimal(java.lang.String string) {
        this(string.toCharArray(), 0, string.length());
        return;
    }

    private BigDecimal() {
        super();
        return;
    }

    public android.icu.math.BigDecimal abs() {
        return this.abs(plainMC);
    }

    public android.icu.math.BigDecimal abs(android.icu.math.MathContext set) {
        if (this.ind == isneg)
            return this.negate(set);
        return this.plus(set);
    }

    public android.icu.math.BigDecimal add(android.icu.math.BigDecimal rhs) {
        return this.add(rhs, plainMC);
    }

    public android.icu.math.BigDecimal add(android.icu.math.BigDecimal rhs, android.icu.math.MathContext set) {
        android.icu.math.BigDecimal lhs;
        int reqdig;
        android.icu.math.BigDecimal res;
        byte usel[];
        int usellen;
        byte user[];
        int userlen;
        int newlen = 0;
        int tlen = 0;
        int mult = 0;
        byte t[] = null;
        int ia = 0;
        int ib = 0;
        int ea = 0;
        int eb = 0;
        byte ca = 0;
        byte cb = 0;

        if (set.lostDigits)
            checkdigits(rhs, set.digits);
        lhs = this;

        if (lhs.ind == 0)
            if (set.form != android.icu.math.MathContext.PLAIN)
                return rhs.plus(set);
        if (rhs.ind == 0)
            if (set.form != android.icu.math.MathContext.PLAIN)
                return lhs.plus(set);

        reqdig = set.digits;
        if (reqdig > 0) {
            if (lhs.mant.length > reqdig)
                lhs = clone(lhs).round(set);
            if (rhs.mant.length > reqdig)
                rhs = clone(rhs).round(set);

        }

        res = new android.icu.math.BigDecimal();

        usel = lhs.mant;
        usellen = lhs.mant.length;
        user = rhs.mant;
        userlen = rhs.mant.length;
        {
            do {
                if (lhs.exp == rhs.exp) {
                    res.exp = lhs.exp;
                } else if (lhs.exp > rhs.exp) {
                    newlen = (usellen + lhs.exp) - rhs.exp;

                    if (newlen >= ((userlen + reqdig) + 1))
                        if (reqdig > 0) {
                            res.mant = usel;
                            res.exp = lhs.exp;
                            res.ind = lhs.ind;
                            if (usellen < reqdig) {
                                res.mant = extend(lhs.mant, reqdig);
                                res.exp = res.exp - ((reqdig - usellen));
                            }
                            return res.finish(set, false);
                        }

                    res.exp = rhs.exp;
                    if (newlen > (reqdig + 1))
                        if (reqdig > 0) {
                            tlen = (newlen - reqdig) - 1;
                            userlen = userlen - tlen;
                            res.exp = res.exp + tlen;
                            newlen = reqdig + 1;
                        }
                    if (newlen > usellen)
                        usellen = newlen;
                } else {
                    newlen = (userlen + rhs.exp) - lhs.exp;
                    if (newlen >= ((usellen + reqdig) + 1))
                        if (reqdig > 0) {
                            res.mant = user;
                            res.exp = rhs.exp;
                            res.ind = rhs.ind;
                            if (userlen < reqdig) {
                                res.mant = extend(rhs.mant, reqdig);
                                res.exp = res.exp - ((reqdig - userlen));
                            }
                            return res.finish(set, false);
                        }

                    res.exp = lhs.exp;
                    if (newlen > (reqdig + 1))
                        if (reqdig > 0) {
                            tlen = (newlen - reqdig) - 1;
                            usellen = usellen - tlen;
                            res.exp = res.exp + tlen;
                            newlen = reqdig + 1;
                        }
                    if (newlen > userlen)
                        userlen = newlen;
                }
            } while (false);
        }

        if (lhs.ind == iszero)
            res.ind = ispos;
        else
            res.ind = lhs.ind;
        if (((lhs.ind == isneg) ? 1 : 0) == ((rhs.ind == isneg) ? 1 : 0))
            mult = 1;
        else {
            do {
                mult = -1;

                {
                    do {
                        if (rhs.ind == iszero) {
                        } else if ((usellen < userlen) | (lhs.ind == iszero)) {
                            t = usel;
                            usel = user;
                            user = t;
                            tlen = usellen;
                            usellen = userlen;
                            userlen = tlen;
                            res.ind = (byte) -res.ind;
                        } else if (usellen > userlen) {
                        } else {
                            {
                                ia = 0;
                                ib = 0;
                                ea = usel.length - 1;
                                eb = user.length - 1;
                                {
                                    compare: for (;;) {
                                        if (ia <= ea)
                                            ca = usel[ia];
                                        else {
                                            if (ib > eb) {
                                                if (set.form != android.icu.math.MathContext.PLAIN)
                                                    return ZERO;

                                                break compare;
                                            }
                                            ca = (byte) 0;
                                        }
                                        if (ib <= eb)
                                            cb = user[ib];
                                        else
                                            cb = (byte) 0;
                                        if (ca != cb) {
                                            if (ca < cb) {
                                                t = usel;
                                                usel = user;
                                                user = t;
                                                tlen = usellen;
                                                usellen = userlen;
                                                userlen = tlen;
                                                res.ind = (byte) -res.ind;
                                            }
                                            break compare;
                                        }

                                        ia++;
                                        ib++;
                                    }
                                }
                            }
                        }
                    } while (false);
                }
            } while (false);
        }

        res.mant = byteaddsub(usel, usellen, user, userlen, mult, false);

        return res.finish(set, false);
    }

    public int compareTo(android.icu.math.BigDecimal rhs) {
        return this.compareTo(rhs, plainMC);
    }

    public int compareTo(android.icu.math.BigDecimal rhs, android.icu.math.MathContext set) {
        int thislength = 0;
        int i = 0;
        android.icu.math.BigDecimal newrhs;

        if (set.lostDigits)
            checkdigits(rhs, set.digits);

        if ((this.ind == rhs.ind) & (this.exp == rhs.exp)) {
            thislength = this.mant.length;
            if (thislength < rhs.mant.length)
                return (byte) -this.ind;
            if (thislength > rhs.mant.length)
                return this.ind;

            if ((thislength <= set.digits) | (set.digits == 0)) {
                {
                    int $6 = thislength;
                    i = 0;
                    for (; $6 > 0; $6--, i++) {
                        if (this.mant[i] < rhs.mant[i])
                            return (byte) -this.ind;
                        if (this.mant[i] > rhs.mant[i])
                            return this.ind;
                    }
                }
                return 0;
            }

        } else {
            if (this.ind < rhs.ind)
                return -1;
            if (this.ind > rhs.ind)
                return 1;
        }

        newrhs = clone(rhs);
        newrhs.ind = (byte) -newrhs.ind;
        return this.add(newrhs, set).ind;
    }

    public android.icu.math.BigDecimal divide(android.icu.math.BigDecimal rhs) {
        return this.dodivide('D', rhs, plainMC, -1);
    }

    public android.icu.math.BigDecimal divide(android.icu.math.BigDecimal rhs, int round) {
        android.icu.math.MathContext set;
        set = new android.icu.math.MathContext(0, android.icu.math.MathContext.PLAIN, false, round);

        return this.dodivide('D', rhs, set, -1);
    }

    public android.icu.math.BigDecimal divide(android.icu.math.BigDecimal rhs, int scale, int round) {
        android.icu.math.MathContext set;
        if (scale < 0)
            throw new java.lang.ArithmeticException("Negative scale:" + " " + scale);
        set = new android.icu.math.MathContext(0, android.icu.math.MathContext.PLAIN, false, round);
        return this.dodivide('D', rhs, set, scale);
    }

    public android.icu.math.BigDecimal divide(android.icu.math.BigDecimal rhs, android.icu.math.MathContext set) {
        return this.dodivide('D', rhs, set, -1);
    }

    public android.icu.math.BigDecimal divideInteger(android.icu.math.BigDecimal rhs) {
        return this.dodivide('I', rhs, plainMC, 0);
    }

    public android.icu.math.BigDecimal divideInteger(android.icu.math.BigDecimal rhs, android.icu.math.MathContext set) {
        return this.dodivide('I', rhs, set, 0);
    }

    public android.icu.math.BigDecimal max(android.icu.math.BigDecimal rhs) {
        return this.max(rhs, plainMC);
    }

    public android.icu.math.BigDecimal max(android.icu.math.BigDecimal rhs, android.icu.math.MathContext set) {
        if ((this.compareTo(rhs, set)) >= 0)
            return this.plus(set);
        else
            return rhs.plus(set);
    }

    public android.icu.math.BigDecimal min(android.icu.math.BigDecimal rhs) {
        return this.min(rhs, plainMC);
    }

    public android.icu.math.BigDecimal min(android.icu.math.BigDecimal rhs, android.icu.math.MathContext set) {
        if ((this.compareTo(rhs, set)) <= 0)
            return this.plus(set);
        else
            return rhs.plus(set);
    }

    public android.icu.math.BigDecimal multiply(android.icu.math.BigDecimal rhs) {
        return this.multiply(rhs, plainMC);
    }

    public android.icu.math.BigDecimal multiply(android.icu.math.BigDecimal rhs, android.icu.math.MathContext set) {
        android.icu.math.BigDecimal lhs;
        int padding;
        int reqdig;
        byte multer[] = null;
        byte multand[] = null;
        int multandlen;
        int acclen = 0;
        android.icu.math.BigDecimal res;
        byte acc[];
        int n = 0;
        byte mult = 0;
        if (set.lostDigits)
            checkdigits(rhs, set.digits);
        lhs = this;

        padding = 0;
        reqdig = set.digits;
        if (reqdig > 0) {
            if (lhs.mant.length > reqdig)
                lhs = clone(lhs).round(set);
            if (rhs.mant.length > reqdig)
                rhs = clone(rhs).round(set);

        } else {
            if (lhs.exp > 0)
                padding = padding + lhs.exp;
            if (rhs.exp > 0)
                padding = padding + rhs.exp;
        }

        if (lhs.mant.length < rhs.mant.length) {
            multer = lhs.mant;
            multand = rhs.mant;
        } else {
            multer = rhs.mant;
            multand = lhs.mant;
        }

        multandlen = (multer.length + multand.length) - 1;

        if ((multer[0] * multand[0]) > 9)
            acclen = multandlen + 1;
        else
            acclen = multandlen;

        res = new android.icu.math.BigDecimal();
        acc = new byte[acclen];

        {
            int $7 = multer.length;
            n = 0;
            for (; $7 > 0; $7--, n++) {
                mult = multer[n];
                if (mult != 0) {
                    acc = byteaddsub(acc, acc.length, multand, multandlen, mult, true);
                }

                multandlen--;
            }
        }

        res.ind = (byte) (lhs.ind * rhs.ind);
        res.exp = (lhs.exp + rhs.exp) - padding;

        if (padding == 0)
            res.mant = acc;
        else
            res.mant = extend(acc, acc.length + padding);
        return res.finish(set, false);
    }

    public android.icu.math.BigDecimal negate() {
        return this.negate(plainMC);
    }

    public android.icu.math.BigDecimal negate(android.icu.math.MathContext set) {
        android.icu.math.BigDecimal res;

        if (set.lostDigits)
            checkdigits((android.icu.math.BigDecimal) null, set.digits);
        res = clone(this);
        res.ind = (byte) -res.ind;
        return res.finish(set, false);
    }

    public android.icu.math.BigDecimal plus() {
        return this.plus(plainMC);
    }

    public android.icu.math.BigDecimal plus(android.icu.math.MathContext set) {
        if (set.lostDigits)
            checkdigits((android.icu.math.BigDecimal) null, set.digits);

        if (set.form == android.icu.math.MathContext.PLAIN)
            if (this.form == android.icu.math.MathContext.PLAIN) {
                if (this.mant.length <= set.digits)
                    return this;
                if (set.digits == 0)
                    return this;
            }
        return clone(this).finish(set, false);
    }

    public android.icu.math.BigDecimal pow(android.icu.math.BigDecimal rhs) {
        return this.pow(rhs, plainMC);
    }

    public android.icu.math.BigDecimal pow(android.icu.math.BigDecimal rhs, android.icu.math.MathContext set) {
        int n;
        android.icu.math.BigDecimal lhs;
        int reqdig;
        int workdigits = 0;
        int L = 0;
        android.icu.math.MathContext workset;
        android.icu.math.BigDecimal res;
        boolean seenbit;
        int i = 0;
        if (set.lostDigits)
            checkdigits(rhs, set.digits);
        n = rhs.intcheck(MinArg, MaxArg);
        lhs = this;

        reqdig = set.digits;
        if (reqdig == 0) {
            if (rhs.ind == isneg)
                throw new java.lang.ArithmeticException("Negative power:" + " " + rhs.toString());
            workdigits = 0;
        } else {
            if ((rhs.mant.length + rhs.exp) > reqdig)
                throw new java.lang.ArithmeticException("Too many digits:" + " " + rhs.toString());

            if (lhs.mant.length > reqdig)
                lhs = clone(lhs).round(set);

            L = rhs.mant.length + rhs.exp;
            workdigits = (reqdig + L) + 1;
        }

        workset = new android.icu.math.MathContext(workdigits, set.form, false, set.roundingMode);

        res = ONE;
        if (n == 0)
            return res;
        if (n < 0)
            n = -n;
        seenbit = false;
        {
            i = 1;
            i: for (;; i++) {
                n = n + n;
                if (n < 0) {
                    seenbit = true;
                    res = res.multiply(lhs, workset);
                }
                if (i == 31)
                    break i;
                if ((!seenbit))
                    continue i;
                res = res.multiply(res, workset);
            }
        }
        if (rhs.ind < 0)
            res = ONE.divide(res, workset);
        return res.finish(set, true);
    }

    public android.icu.math.BigDecimal remainder(android.icu.math.BigDecimal rhs) {
        return this.dodivide('R', rhs, plainMC, -1);
    }

    public android.icu.math.BigDecimal remainder(android.icu.math.BigDecimal rhs, android.icu.math.MathContext set) {
        return this.dodivide('R', rhs, set, -1);
    }

    public android.icu.math.BigDecimal subtract(android.icu.math.BigDecimal rhs) {
        return this.subtract(rhs, plainMC);
    }

    public android.icu.math.BigDecimal subtract(android.icu.math.BigDecimal rhs, android.icu.math.MathContext set) {
        android.icu.math.BigDecimal newrhs;
        if (set.lostDigits)
            checkdigits(rhs, set.digits);

        newrhs = clone(rhs);
        newrhs.ind = (byte) -newrhs.ind;
        return this.add(newrhs, set);
    }

    public byte byteValueExact() {
        int num;
        num = this.intValueExact();
        if ((num > 127) | (num < (-128)))
            throw new java.lang.ArithmeticException("Conversion overflow:" + " " + this.toString());
        return (byte) num;
    }

    public double doubleValue() {
        return java.lang.Double.valueOf(this.toString()).doubleValue();
    }

    public boolean equals(java.lang.Object obj) {
        android.icu.math.BigDecimal rhs;
        int i = 0;
        char lca[] = null;
        char rca[] = null;

        if (obj == null)
            return false;
        if ((!(((obj instanceof android.icu.math.BigDecimal)))))
            return false;
        rhs = (android.icu.math.BigDecimal) obj;
        if (this.ind != rhs.ind)
            return false;
        if (((this.mant.length == rhs.mant.length) & (this.exp == rhs.exp)) & (this.form == rhs.form))

        {
            {
                int $8 = this.mant.length;
                i = 0;
                for (; $8 > 0; $8--, i++) {
                    if (this.mant[i] != rhs.mant[i])
                        return false;
                }
            }
        } else {
            lca = this.layout();
            rca = rhs.layout();
            if (lca.length != rca.length)
                return false;

            {
                int $9 = lca.length;
                i = 0;
                for (; $9 > 0; $9--, i++) {
                    if (lca[i] != rca[i])
                        return false;
                }
            }
        }
        return true;
    }

    public float floatValue() {
        return java.lang.Float.valueOf(this.toString()).floatValue();
    }

    public java.lang.String format(int before, int after) {
        return format(before, after, -1, -1, android.icu.math.MathContext.SCIENTIFIC, ROUND_HALF_UP);
    }

    public java.lang.String format(int before, int after, int explaces, int exdigits, int exformint, int exround) {
        android.icu.math.BigDecimal num;
        int mag = 0;
        int thisafter = 0;
        int lead = 0;
        byte newmant[] = null;
        int chop = 0;
        int need = 0;
        int oldexp = 0;
        char a[];
        int p = 0;
        char newa[] = null;
        int i = 0;
        int places = 0;

        if ((before < (-1)) | (before == 0))
            badarg("format", 1, java.lang.String.valueOf(before));
        if (after < (-1))
            badarg("format", 2, java.lang.String.valueOf(after));
        if ((explaces < (-1)) | (explaces == 0))
            badarg("format", 3, java.lang.String.valueOf(explaces));
        if (exdigits < (-1))
            badarg("format", 4, java.lang.String.valueOf(explaces));
        {
            if (exformint == android.icu.math.MathContext.SCIENTIFIC) {
            } else if (exformint == android.icu.math.MathContext.ENGINEERING) {
            } else if (exformint == (-1))
                exformint = android.icu.math.MathContext.SCIENTIFIC;

            else {
                badarg("format", 5, java.lang.String.valueOf(exformint));
            }
        }

        if (exround != ROUND_HALF_UP) {
            try {
                if (exround == (-1))
                    exround = ROUND_HALF_UP;
                else
                    new android.icu.math.MathContext(9, android.icu.math.MathContext.SCIENTIFIC, false, exround);
            } catch (java.lang.IllegalArgumentException $10) {
                badarg("format", 6, java.lang.String.valueOf(exround));
            }
        }

        num = clone(this);

        {
            do {
                if (exdigits == (-1))
                    num.form = (byte) android.icu.math.MathContext.PLAIN;
                else if (num.ind == iszero)
                    num.form = (byte) android.icu.math.MathContext.PLAIN;
                else {
                    mag = num.exp + num.mant.length;
                    if (mag > exdigits)
                        num.form = (byte) exformint;
                    else if (mag < (-5))
                        num.form = (byte) exformint;
                    else
                        num.form = (byte) android.icu.math.MathContext.PLAIN;
                }
            } while (false);
        }

        if (after >= 0) {
            setafter: for (;;) {
                {
                    if (num.form == android.icu.math.MathContext.PLAIN)
                        thisafter = -num.exp;
                    else if (num.form == android.icu.math.MathContext.SCIENTIFIC)
                        thisafter = num.mant.length - 1;
                    else {
                        lead = (((num.exp + num.mant.length) - 1)) % 3;
                        if (lead < 0)
                            lead = 3 + lead;
                        lead++;
                        if (lead >= num.mant.length)
                            thisafter = 0;
                        else
                            thisafter = num.mant.length - lead;
                    }
                }
                if (thisafter == after)
                    break setafter;
                if (thisafter < after) {
                    newmant = extend(num.mant, (num.mant.length + after) - thisafter);
                    num.mant = newmant;
                    num.exp = num.exp - ((after - thisafter));
                    if (num.exp < MinExp)
                        throw new java.lang.ArithmeticException("Exponent Overflow:" + " " + num.exp);
                    break setafter;
                }

                chop = thisafter - after;
                if (chop > num.mant.length) {
                    num.mant = ZERO.mant;
                    num.ind = iszero;
                    num.exp = 0;
                    continue setafter;
                }

                need = num.mant.length - chop;
                oldexp = num.exp;
                num.round(need, exround);

                if ((num.exp - oldexp) == chop)
                    break setafter;

            }
        }

        a = num.layout();

        if (before > 0) {
            {
                int $11 = a.length;
                p = 0;
                p: for (; $11 > 0; $11--, p++) {
                    if (a[p] == '.')
                        break p;
                    if (a[p] == 'E')
                        break p;
                }
            }

            if (p > before)
                badarg("format", 1, java.lang.String.valueOf(before));
            if (p < before) {
                newa = new char[(a.length + before) - p];
                {
                    int $12 = before - p;
                    i = 0;
                    for (; $12 > 0; $12--, i++) {
                        newa[i] = ' ';
                    }
                }
                java.lang.System.arraycopy(a, 0, newa, i, a.length);
                a = newa;
            }

        }

        if (explaces > 0) {
            {
                int $13 = a.length - 1;
                p = a.length - 1;
                p: for (; $13 > 0; $13--, p--) {
                    if (a[p] == 'E')
                        break p;
                }
            }

            if (p == 0) {
                newa = new char[(a.length + explaces) + 2];
                java.lang.System.arraycopy(a, 0, newa, 0, a.length);
                {
                    int $14 = explaces + 2;
                    i = a.length;
                    for (; $14 > 0; $14--, i++) {
                        newa[i] = ' ';
                    }
                }
                a = newa;
            } else {
                places = (a.length - p) - 2;
                if (places > explaces)
                    badarg("format", 3, java.lang.String.valueOf(explaces));
                if (places < explaces) {
                    newa = new char[(a.length + explaces) - places];
                    java.lang.System.arraycopy(a, 0, newa, 0, p + 2);

                    {
                        int $15 = explaces - places;
                        i = p + 2;
                        for (; $15 > 0; $15--, i++) {
                            newa[i] = '0';
                        }
                    }
                    java.lang.System.arraycopy(a, p + 2, newa, i, places);

                    a = newa;
                }

            }
        }
        return new java.lang.String(a);
    }

    public int hashCode() {
        return this.toString().hashCode();
    }

    public int intValue() {
        return toBigInteger().intValue();
    }

    public int intValueExact() {
        int lodigit;
        int useexp = 0;
        int result;
        int i = 0;
        int topdig = 0;

        if (ind == iszero)
            return 0;

        lodigit = mant.length - 1;
        if (exp < 0) {
            lodigit = lodigit + exp;

            if ((!(allzero(mant, lodigit + 1))))
                throw new java.lang.ArithmeticException("Decimal part non-zero:" + " " + this.toString());
            if (lodigit < 0)
                return 0;
            useexp = 0;
        } else {
            if ((exp + lodigit) > 9)
                throw new java.lang.ArithmeticException("Conversion overflow:" + " " + this.toString());
            useexp = exp;
        }

        result = 0;
        {
            int $16 = lodigit + useexp;
            i = 0;
            for (; i <= $16; i++) {
                result = result * 10;
                if (i <= lodigit)
                    result = result + mant[i];
            }
        }

        if ((lodigit + useexp) == 9) {
            topdig = result / 1000000000;
            if (topdig != mant[0]) {
                if (result == java.lang.Integer.MIN_VALUE)
                    if (ind == isneg)
                        if (mant[0] == 2)
                            return result;
                throw new java.lang.ArithmeticException("Conversion overflow:" + " " + this.toString());
            }
        }

        if (ind == ispos)
            return result;
        return -result;
    }

    public long longValue() {
        return toBigInteger().longValue();
    }

    public long longValueExact() {
        int lodigit;
        int cstart = 0;
        int useexp = 0;
        long result;
        int i = 0;
        long topdig = 0;

        if (ind == 0)
            return 0;
        lodigit = mant.length - 1;
        if (exp < 0) {
            lodigit = lodigit + exp;

            if (lodigit < 0)
                cstart = 0;
            else
                cstart = lodigit + 1;
            if ((!(allzero(mant, cstart))))
                throw new java.lang.ArithmeticException("Decimal part non-zero:" + " " + this.toString());
            if (lodigit < 0)
                return 0;
            useexp = 0;
        } else {
            if ((exp + mant.length) > 18)
                throw new java.lang.ArithmeticException("Conversion overflow:" + " " + this.toString());
            useexp = exp;
        }

        result = 0;
        {
            int $17 = lodigit + useexp;
            i = 0;
            for (; i <= $17; i++) {
                result = result * 10;
                if (i <= lodigit)
                    result = result + mant[i];
            }
        }

        if ((lodigit + useexp) == 18) {
            topdig = result / 1000000000000000000L;
            if (topdig != mant[0]) {
                if (result == java.lang.Long.MIN_VALUE)
                    if (ind == isneg)
                        if (mant[0] == 9)
                            return result;
                throw new java.lang.ArithmeticException("Conversion overflow:" + " " + this.toString());
            }
        }

        if (ind == ispos)
            return result;
        return -result;
    }

    public android.icu.math.BigDecimal movePointLeft(int n) {
        android.icu.math.BigDecimal res;

        res = clone(this);
        res.exp = res.exp - n;
        return res.finish(plainMC, false);
    }

    public android.icu.math.BigDecimal movePointRight(int n) {
        android.icu.math.BigDecimal res;
        res = clone(this);
        res.exp = res.exp + n;
        return res.finish(plainMC, false);
    }

    public int scale() {
        if (exp >= 0)
            return 0;
        return -exp;
    }

    public android.icu.math.BigDecimal setScale(int scale) {
        return setScale(scale, ROUND_UNNECESSARY);
    }

    public android.icu.math.BigDecimal setScale(int scale, int round) {
        int ourscale;
        android.icu.math.BigDecimal res;
        int padding = 0;
        int newlen = 0;

        ourscale = this.scale();
        if (ourscale == scale)
            if (this.form == android.icu.math.MathContext.PLAIN)
                return this;
        res = clone(this);
        if (ourscale <= scale) {
            if (ourscale == 0)
                padding = res.exp + scale;
            else
                padding = scale - ourscale;
            res.mant = extend(res.mant, res.mant.length + padding);
            res.exp = -scale;
        } else {
            if (scale < 0)
                throw new java.lang.ArithmeticException("Negative scale:" + " " + scale);

            newlen = res.mant.length - ((ourscale - scale));
            res = res.round(newlen, round);

            if (res.exp != -scale) {
                res.mant = extend(res.mant, res.mant.length + 1);
                res.exp = res.exp - 1;
            }
        }
        res.form = (byte) android.icu.math.MathContext.PLAIN;
        return res;
    }

    public short shortValueExact() {
        int num;
        num = this.intValueExact();
        if ((num > 32767) | (num < (-32768)))
            throw new java.lang.ArithmeticException("Conversion overflow:" + " " + this.toString());
        return (short) num;
    }

    public int signum() {
        return this.ind;
    }

    public java.math.BigDecimal toBigDecimal() {
        return new java.math.BigDecimal(this.unscaledValue(), this.scale());
    }

    public java.math.BigInteger toBigInteger() {
        android.icu.math.BigDecimal res = null;
        int newlen = 0;
        byte newmant[] = null;
        {
            if ((exp >= 0) & (form == android.icu.math.MathContext.PLAIN))
                res = this;
            else if (exp >= 0) {
                res = clone(this);
                res.form = (byte) android.icu.math.MathContext.PLAIN;
            } else {
                {
                    if (-this.exp >= this.mant.length)
                        res = ZERO;
                    else {
                        res = clone(this);
                        newlen = res.mant.length + res.exp;
                        newmant = new byte[newlen];
                        java.lang.System.arraycopy(res.mant, 0, newmant, 0,
                                newlen);
                        res.mant = newmant;
                        res.form = (byte) android.icu.math.MathContext.PLAIN;
                        res.exp = 0;
                    }
                }
            }
        }
        return new BigInteger(new java.lang.String(res.layout()));
    }

    public java.math.BigInteger toBigIntegerExact() {
        if (exp < 0) {
            if ((!(allzero(mant, mant.length + exp))))
                throw new java.lang.ArithmeticException("Decimal part non-zero:" + " " + this.toString());
        }
        return toBigInteger();
    }

    public char[] toCharArray() {
        return layout();
    }

    public java.lang.String toString() {
        return new java.lang.String(layout());
    }

    public java.math.BigInteger unscaledValue() {
        android.icu.math.BigDecimal res = null;
        if (exp >= 0)
            res = this;
        else {
            res = clone(this);
            res.exp = 0;
        }
        return res.toBigInteger();
    }

    public static android.icu.math.BigDecimal valueOf(double dub) {
        return new android.icu.math.BigDecimal((new java.lang.Double(dub)).toString());
    }

    public static android.icu.math.BigDecimal valueOf(long lint) {
        return valueOf(lint, 0);
    }

    public static android.icu.math.BigDecimal valueOf(long lint, int scale) {
        android.icu.math.BigDecimal res = null;
        {
            if (lint == 0)
                res = ZERO;
            else if (lint == 1)
                res = ONE;
            else if (lint == 10)
                res = TEN;
            else {
                res = new android.icu.math.BigDecimal(lint);
            }
        }
        if (scale == 0)
            return res;
        if (scale < 0)
            throw new java.lang.NumberFormatException("Negative scale:" + " " + scale);
        res = clone(res);
        res.exp = -scale;
        return res;
    }

    private char[] layout() {
        char cmant[];
        int i = 0;
        StringBuilder sb = null;
        int euse = 0;
        int sig = 0;
        char csign = 0;
        char rec[] = null;
        int needsign;
        int mag;
        int len = 0;
        cmant = new char[mant.length];
        {
            int $18 = mant.length;
            i = 0;
            for (; $18 > 0; $18--, i++) {
                cmant[i] = (char) (mant[i] + (('0')));
            }
        }

        if (form != android.icu.math.MathContext.PLAIN) {
            sb = new StringBuilder(cmant.length + 15);
            if (ind == isneg)
                sb.append('-');
            euse = (exp + cmant.length) - 1;

            if (form == android.icu.math.MathContext.SCIENTIFIC) {
                sb.append(cmant[0]);
                if (cmant.length > 1)
                    sb.append('.').append(cmant, 1, cmant.length - 1);
            } else {
                do {
                    sig = euse % 3;
                    if (sig < 0)
                        sig = 3 + sig;
                    euse = euse - sig;
                    sig++;
                    if (sig >= cmant.length) {
                        sb.append(cmant, 0, cmant.length);
                        {
                            int $19 = sig - cmant.length;
                            for (; $19 > 0; $19--) {
                                sb.append('0');
                            }
                        }
                    } else {
                        sb.append(cmant, 0, sig).append('.').append(cmant, sig, cmant.length - sig);
                    }
                } while (false);
            }
            if (euse != 0) {
                if (euse < 0) {
                    csign = '-';
                    euse = -euse;
                } else
                    csign = '+';
                sb.append('E').append(csign).append(euse);
            }
            rec = new char[sb.length()];
            int srcEnd = sb.length();
            if (0 != srcEnd) {
                sb.getChars(0, srcEnd, rec, 0);
            }
            return rec;
        }

        if (exp == 0) {
            if (ind >= 0)
                return cmant;
            rec = new char[cmant.length + 1];
            rec[0] = '-';
            java.lang.System.arraycopy(cmant, 0, rec, 1, cmant.length);
            return rec;
        }

        needsign = (ind == isneg) ? 1 : 0;

        mag = exp + cmant.length;

        if (mag < 1) {
            len = (needsign + 2) - exp;
            rec = new char[len];
            if (needsign != 0)
                rec[0] = '-';
            rec[needsign] = '0';
            rec[needsign + 1] = '.';
            {
                int $20 = -mag;
                i = needsign + 2;
                for (; $20 > 0; $20--, i++) {
                    rec[i] = '0';
                }
            }
            java.lang.System.arraycopy(cmant, 0, rec, (needsign + 2) - mag,
                    cmant.length);
            return rec;
        }

        if (mag > cmant.length) {
            len = needsign + mag;
            rec = new char[len];
            if (needsign != 0)
                rec[0] = '-';
            java.lang.System.arraycopy(cmant, 0, rec, needsign, cmant.length);
            {
                int $21 = mag - cmant.length;
                i = needsign + cmant.length;
                for (; $21 > 0; $21--, i++) {
                    rec[i] = '0';
                }
            }
            return rec;
        }

        len = (needsign + 1) + cmant.length;
        rec = new char[len];
        if (needsign != 0)
            rec[0] = '-';
        java.lang.System.arraycopy(cmant, 0, rec, needsign, mag);
        rec[needsign + mag] = '.';
        java.lang.System.arraycopy(cmant, mag, rec, (needsign + mag) + 1,
                cmant.length - mag);
        return rec;
    }

    private int intcheck(int min, int max) {
        int i;
        i = this.intValueExact();

        if ((i < min) | (i > max))
            throw new java.lang.ArithmeticException("Conversion overflow:" + " " + i);
        return i;
    }

    private android.icu.math.BigDecimal dodivide(char code, android.icu.math.BigDecimal rhs,
            android.icu.math.MathContext set, int scale) {
        android.icu.math.BigDecimal lhs;
        int reqdig;
        int newexp;
        android.icu.math.BigDecimal res;
        int newlen;
        byte var1[];
        int var1len;
        byte var2[];
        int var2len;
        int b2b;
        int have;
        int thisdigit = 0;
        int i = 0;
        byte v2 = 0;
        int ba = 0;
        int mult = 0;
        int start = 0;
        int padding = 0;
        int d = 0;
        byte newvar1[] = null;
        byte lasthave = 0;
        int actdig = 0;
        byte newmant[] = null;

        if (set.lostDigits)
            checkdigits(rhs, set.digits);
        lhs = this;

        if (rhs.ind == 0)
            throw new java.lang.ArithmeticException("Divide by 0");
        if (lhs.ind == 0) {
            if (set.form != android.icu.math.MathContext.PLAIN)
                return ZERO;
            if (scale == (-1))
                return lhs;
            return lhs.setScale(scale);
        }

        reqdig = set.digits;
        if (reqdig > 0) {
            if (lhs.mant.length > reqdig)
                lhs = clone(lhs).round(set);
            if (rhs.mant.length > reqdig)
                rhs = clone(rhs).round(set);
        } else {
            if (scale == (-1))
                scale = lhs.scale();

            reqdig = lhs.mant.length;

            if (scale != -lhs.exp)
                reqdig = (reqdig + scale) + lhs.exp;
            reqdig = (reqdig - ((rhs.mant.length - 1))) - rhs.exp;
            if (reqdig < lhs.mant.length)
                reqdig = lhs.mant.length;
            if (reqdig < rhs.mant.length)
                reqdig = rhs.mant.length;
        }

        newexp = ((lhs.exp - rhs.exp) + lhs.mant.length) - rhs.mant.length;

        if (newexp < 0)
            if (code != 'D') {
                if (code == 'I')
                    return ZERO;

                return clone(lhs).finish(set, false);
            }

        res = new android.icu.math.BigDecimal();
        res.ind = (byte) (lhs.ind * rhs.ind);
        res.exp = newexp;
        res.mant = new byte[reqdig + 1];

        newlen = (reqdig + reqdig) + 1;
        var1 = extend(lhs.mant, newlen);
        var1len = newlen;

        var2 = rhs.mant;
        var2len = newlen;

        b2b = (var2[0] * 10) + 1;
        if (var2.length > 1)
            b2b = b2b + var2[1];

        have = 0;
        {
            outer: for (;;) {
                thisdigit = 0;

                {
                    inner: for (;;) {
                        if (var1len < var2len)
                            break inner;
                        if (var1len == var2len) {
                            {
                                compare: do {
                                    {
                                        int $22 = var1len;
                                        i = 0;
                                        for (; $22 > 0; $22--, i++) {
                                            if (i < var2.length)
                                                v2 = var2[i];
                                            else
                                                v2 = (byte) 0;
                                            if (var1[i] < v2)
                                                break inner;
                                            if (var1[i] > v2)
                                                break compare;
                                        }
                                    }

                                    thisdigit++;
                                    res.mant[have] = (byte) thisdigit;
                                    have++;
                                    var1[0] = (byte) 0;

                                    break outer;
                                } while (false);
                            }

                            ba = var1[0];
                        }
                        else {
                            ba = var1[0] * 10;
                            if (var1len > 1)
                                ba = ba + var1[1];
                        }

                        mult = (ba * 10) / b2b;
                        if (mult == 0)
                            mult = 1;
                        thisdigit = thisdigit + mult;

                        var1 = byteaddsub(var1, var1len, var2, var2len, -mult, true);
                        if (var1[0] != 0)
                            continue inner;

                        {
                            int $23 = var1len - 2;
                            start = 0;
                            start: for (; start <= $23; start++) {
                                if (var1[start] != 0)
                                    break start;
                                var1len--;
                            }
                        }
                        if (start == 0)
                            continue inner;

                        java.lang.System.arraycopy(var1, start, var1, 0, var1len);
                    }
                }

                if ((have != 0) | (thisdigit != 0)) {
                    res.mant[have] = (byte) thisdigit;
                    have++;
                    if (have == (reqdig + 1))
                        break outer;
                    if (var1[0] == 0)
                        break outer;
                }

                if (scale >= 0)
                    if (-res.exp > scale)
                        break outer;

                if (code != 'D')
                    if (res.exp <= 0)
                        break outer;
                res.exp = res.exp - 1;

                var2len--;
            }
        }

        if (have == 0)
            have = 1;

        if ((code == 'I') | (code == 'R')) {
            if ((have + res.exp) > reqdig)
                throw new java.lang.ArithmeticException("Integer overflow");

            if (code == 'R') {
                do {
                    if (res.mant[0] == 0)
                        return clone(lhs).finish(set, false);
                    if (var1[0] == 0)
                        return ZERO;
                    res.ind = lhs.ind;

                    padding = ((reqdig + reqdig) + 1) - lhs.mant.length;
                    res.exp = (res.exp - padding) + lhs.exp;

                    d = var1len;
                    {
                        i = d - 1;
                        i: for (; i >= 1; i--) {
                            if (!((res.exp < lhs.exp) & (res.exp < rhs.exp)))
                                break;
                            if (var1[i] != 0)
                                break i;
                            d--;
                            res.exp = res.exp + 1;
                        }
                    }
                    if (d < var1.length) {
                        newvar1 = new byte[d];
                        java.lang.System.arraycopy(var1, 0, newvar1, 0, d);
                        var1 = newvar1;
                    }
                    res.mant = var1;
                    return res.finish(set, false);
                } while (false);
            }
        }

        else {
            if (var1[0] != 0) {
                lasthave = res.mant[have - 1];
                if (((lasthave % 5)) == 0)
                    res.mant[have - 1] = (byte) (lasthave + 1);
            }
        }

        if (scale >= 0) {
            do {
                if (have != res.mant.length)

                    res.exp = res.exp - ((res.mant.length - have));

                actdig = res.mant.length - (-res.exp - scale);
                res.round(actdig, set.roundingMode);

                if (res.exp != -scale) {
                    res.mant = extend(res.mant, res.mant.length + 1);
                    res.exp = res.exp - 1;
                }
                return res.finish(set, true);
            } while (false);
        }

        if (have == res.mant.length) {
            res.round(set);
            have = reqdig;
        } else {
            if (res.mant[0] == 0)
                return ZERO;

            newmant = new byte[have];
            java.lang.System.arraycopy(res.mant, 0, newmant, 0, have);
            res.mant = newmant;
        }
        return res.finish(set, true);
    }

    private void bad(char s[]) {
        throw new java.lang.NumberFormatException("Not a number:" + " " + java.lang.String.valueOf(s));
    }

    private void badarg(java.lang.String name, int pos, java.lang.String value) {
        throw new java.lang.IllegalArgumentException("Bad argument" + " " + pos + " " + "to" + " " + name + ":" + " "
                + value);
    }

    private static final byte[] extend(byte inarr[], int newlen) {
        byte newarr[];
        if (inarr.length == newlen)
            return inarr;
        newarr = new byte[newlen];
        java.lang.System.arraycopy(inarr, 0, newarr, 0, inarr.length);

        return newarr;
    }

    private static final byte[] byteaddsub(byte a[], int avlen, byte b[], int bvlen, int m, boolean reuse) {
        int alength;
        int blength;
        int ap;
        int bp;
        int maxarr;
        byte reb[];
        boolean quickm;
        int digit;
        int op = 0;
        int dp90 = 0;
        byte newarr[];
        int i = 0;

        alength = a.length;
        blength = b.length;
        ap = avlen - 1;
        bp = bvlen - 1;
        maxarr = bp;
        if (maxarr < ap)
            maxarr = ap;
        reb = null;
        if (reuse)
            if ((maxarr + 1) == alength)
                reb = a;
        if (reb == null)
            reb = new byte[maxarr + 1];

        quickm = false;
        if (m == 1)
            quickm = true;
        else if (m == (-1))
            quickm = true;

        digit = 0;
        {
            op = maxarr;
            op: for (; op >= 0; op--) {
                if (ap >= 0) {
                    if (ap < alength)
                        digit = digit + a[ap];
                    ap--;
                }
                if (bp >= 0) {
                    if (bp < blength) {
                        if (quickm) {
                            if (m > 0)
                                digit = digit + b[bp];
                            else
                                digit = digit - b[bp];
                        } else
                            digit = digit + (b[bp] * m);
                    }
                    bp--;
                }

                if (digit < 10)
                    if (digit >= 0) {
                        do {
                            reb[op] = (byte) digit;
                            digit = 0;
                            continue op;
                        } while (false);
                    }
                dp90 = digit + 90;
                reb[op] = bytedig[dp90];
                digit = bytecar[dp90];
            }
        }

        if (digit == 0)
            return reb;

        newarr = null;
        if (reuse)
            if ((maxarr + 2) == a.length)
                newarr = a;
        if (newarr == null)
            newarr = new byte[maxarr + 2];
        newarr[0] = (byte) digit;

        if (maxarr < 10) {
            int $24 = maxarr + 1;
            i = 0;
            for (; $24 > 0; $24--, i++) {
                newarr[i + 1] = reb[i];
            }
        }
        else
            java.lang.System.arraycopy(reb, 0, newarr, 1, maxarr + 1);
        return newarr;
    }

    private static final byte[] diginit() {
        byte work[];
        int op = 0;
        int digit = 0;
        work = new byte[(90 + 99) + 1];
        {
            op = 0;
            op: for (; op <= (90 + 99); op++) {
                digit = op - 90;
                if (digit >= 0) {
                    work[op] = (byte) (digit % 10);
                    bytecar[op] = (byte) (digit / 10);
                    continue op;
                }

                digit = digit + 100;
                work[op] = (byte) (digit % 10);
                bytecar[op] = (byte) ((digit / 10) - 10);
            }
        }
        return work;
    }

    private static final android.icu.math.BigDecimal clone(android.icu.math.BigDecimal dec) {
        android.icu.math.BigDecimal copy;
        copy = new android.icu.math.BigDecimal();
        copy.ind = dec.ind;
        copy.exp = dec.exp;
        copy.form = dec.form;
        copy.mant = dec.mant;
        return copy;
    }

    private void checkdigits(android.icu.math.BigDecimal rhs, int dig) {
        if (dig == 0)
            return;

        if (this.mant.length > dig)
            if ((!(allzero(this.mant, dig))))
                throw new java.lang.ArithmeticException("Too many digits:" + " " + this.toString());
        if (rhs == null)
            return;
        if (rhs.mant.length > dig)
            if ((!(allzero(rhs.mant, dig))))
                throw new java.lang.ArithmeticException("Too many digits:" + " " + rhs.toString());
    }

    private android.icu.math.BigDecimal round(android.icu.math.MathContext set) {
        return round(set.digits, set.roundingMode);
    }

    private android.icu.math.BigDecimal round(int len, int mode) {
        int adjust;
        int sign;
        byte oldmant[];
        boolean reuse = false;
        byte first = 0;
        int increment;
        byte newmant[] = null;
        adjust = mant.length - len;
        if (adjust <= 0)
            return this;

        exp = exp + adjust;
        sign = ind;
        oldmant = mant;
        if (len > 0) {
            mant = new byte[len];
            java.lang.System.arraycopy(oldmant, 0, mant, 0, len);
            reuse = true;
            first = oldmant[len];
        } else {
            mant = ZERO.mant;
            ind = iszero;
            reuse = false;
            if (len == 0)
                first = oldmant[0];
            else
                first = (byte) 0;
        }

        increment = 0;
        {
            do {
                if (mode == ROUND_HALF_UP) {
                    if (first >= 5)
                        increment = sign;
                } else if (mode == ROUND_UNNECESSARY) {
                    if ((!(allzero(oldmant, len))))
                        throw new java.lang.ArithmeticException("Rounding necessary");
                } else if (mode == ROUND_HALF_DOWN) {
                    if (first > 5)
                        increment = sign;
                    else if (first == 5)
                        if ((!(allzero(oldmant, len + 1))))
                            increment = sign;
                } else if (mode == ROUND_HALF_EVEN) {
                    if (first > 5)
                        increment = sign;
                    else if (first == 5) {
                        if ((!(allzero(oldmant, len + 1))))
                            increment = sign;
                        else
                        if ((((mant[mant.length - 1]) % 2)) != 0)
                            increment = sign;
                    }
                } else if (mode == ROUND_DOWN) {
                } else if (mode == ROUND_UP) {
                    if ((!(allzero(oldmant, len))))
                        increment = sign;
                } else if (mode == ROUND_CEILING) {
                    if (sign > 0)
                        if ((!(allzero(oldmant, len))))
                            increment = sign;
                } else if (mode == ROUND_FLOOR) {
                    if (sign < 0)
                        if ((!(allzero(oldmant, len))))
                            increment = sign;
                } else {
                    throw new java.lang.IllegalArgumentException("Bad round value:" + " " + mode);
                }
            } while (false);
        }

        if (increment != 0) {
            do {
                if (ind == iszero) {
                    mant = ONE.mant;
                    ind = (byte) increment;
                } else {
                    if (ind == isneg)
                        increment = -increment;
                    newmant = byteaddsub(mant, mant.length, ONE.mant, 1, increment, reuse);
                    if (newmant.length > mant.length) {
                        exp++;

                        java.lang.System.arraycopy(newmant, 0, mant, 0,
                                mant.length);
                    } else
                        mant = newmant;
                }
            } while (false);
        }

        if (exp > MaxExp)
            throw new java.lang.ArithmeticException("Exponent Overflow:" + " " + exp);
        return this;
    }

    private static final boolean allzero(byte array[], int start) {
        int i = 0;
        if (start < 0)
            start = 0;
        {
            int $25 = array.length - 1;
            i = start;
            for (; i <= $25; i++) {
                if (array[i] != 0)
                    return false;
            }
        }
        return true;
    }

    private android.icu.math.BigDecimal finish(android.icu.math.MathContext set, boolean strip) {
        int d = 0;
        int i = 0;
        byte newmant[] = null;
        int mag = 0;
        int sig = 0;

        if (set.digits != 0)
            if (this.mant.length > set.digits)
                this.round(set);

        if (strip)
            if (set.form != android.icu.math.MathContext.PLAIN) {
                d = this.mant.length;

                {
                    i = d - 1;
                    i: for (; i >= 1; i--) {
                        if (this.mant[i] != 0)
                            break i;
                        d--;
                        exp++;
                    }
                }
                if (d < this.mant.length) {
                    newmant = new byte[d];
                    java.lang.System.arraycopy(this.mant, 0, newmant, 0, d);
                    this.mant = newmant;
                }
            }

        form = (byte) android.icu.math.MathContext.PLAIN;

        {
            int $26 = this.mant.length;
            i = 0;
            for (; $26 > 0; $26--, i++) {
                if (this.mant[i] != 0) {
                    if (i > 0) {
                        do {
                            newmant = new byte[this.mant.length - i];
                            java.lang.System.arraycopy(this.mant, i, newmant, 0,
                                    this.mant.length - i);
                            this.mant = newmant;
                        } while (false);
                    }

                    mag = exp + mant.length;
                    if (mag > 0) {
                        if (mag > set.digits)
                            if (set.digits != 0)
                                form = (byte) set.form;
                        if ((mag - 1) <= MaxExp)
                            return this;
                    } else if (mag < (-5))
                        form = (byte) set.form;

                    mag--;
                    if ((mag < MinExp) | (mag > MaxExp)) {
                        overflow: do {
                            if (form == android.icu.math.MathContext.ENGINEERING) {
                                sig = mag % 3;
                                if (sig < 0)
                                    sig = 3 + sig;
                                mag = mag - sig;

                                if (mag >= MinExp)
                                    if (mag <= MaxExp)
                                        break overflow;
                            }
                            throw new java.lang.ArithmeticException("Exponent Overflow:" + " " + mag);
                        } while (false);
                    }
                    return this;
                }
            }
        }

        ind = iszero;
        {
            if (set.form != android.icu.math.MathContext.PLAIN)
                exp = 0;
            else if (exp > 0)
                exp = 0;
            else {
                if (exp < MinExp)
                    throw new java.lang.ArithmeticException("Exponent Overflow:" + " " + exp);
            }
        }
        mant = ZERO.mant;
        return this;
    }
}
