package com.jbr.fm;

import java.util.Arrays;

/** Host check: javac -d /tmp/t src/com/jbr/fm/Radio.java tests/RadioTest.java && java -cp /tmp/t com.jbr.fm.RadioTest */
public class RadioTest {
    static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }

    public static void main(String[] args) {
        int[] eu = Radio.BANDS[0];
        check(Radio.next(108000, 1, eu) == 87500);
        check(Radio.next(87500, -1, eu) == 108000);
        check(Radio.next(87900, 1, Radio.BANDS[1]) == 88100);

        int[] f = { 1, 2, 3, 4, 5, 6, 7 };
        int[] s = { 9, 5, 0, 7, 7, 0, 8 };
        check(Arrays.equals(Radio.pick(f, s, 6, 6), new int[] { 1, 4, 7 }));
        check(Arrays.equals(Radio.pick(f, s, 6, 2), new int[] { 1, 7 }));
        check(Radio.pick(f, s, 10, 6).length == 0);

        final int[] band = { 0, 9, 1 };
        final int[] air = { 3, 3, 0, 0, 0, 7, 9, 8, 0, 6 };
        Radio.Meter meter = new Radio.Meter() {
            public int signal(int khz) {
                return air[khz];
            }
        };
        check(Radio.seek(0, 1, band, 5, meter) == 6);    // climbs to the peak
        check(Radio.seek(6, 1, band, 5, meter) == 9);    // does not stop on 7, the edge of 6
        check(Radio.seek(6, -1, band, 5, meter) == 9);   // down, wrapping
        check(Radio.seek(2, 1, band, 10, meter) == 2);   // nothing strong enough

        Radio.Rds r = new Radio.Rds();
        String name = "TEST FM ";
        for (int part = 0; part < 4; part++) {
            check(r.name().length() == 0);
            r.add(0x1234, part, 0, name.charAt(part * 2) << 8 | name.charAt(part * 2 + 1));
        }
        check(r.name().equals("TEST FM"));
        r.add(0x1234, 0x2000, 'H' << 8 | 'e', 'l' << 8 | 'l');
        r.add(0x1234, 0x2001, 'o' << 8 | '\r', 'x' << 8 | 'x');
        check(r.text().equals("Hello"));
        r.add(0x1234, 0x2010, 'N' << 8 | 'e', 'w' << 8 | ' ');    // flag flipped
        check(r.text().equals("New"));
        r.add(0x9999, 0x2000, 'A' << 8 | 'B', 0);    // other station
        check(r.name().length() == 0 && r.text().equals("AB"));
        System.out.println("OK");
    }
}
