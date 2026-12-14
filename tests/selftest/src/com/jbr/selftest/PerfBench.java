package com.jbr.selftest;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Random;

/** CPU-bound micro workload (object allocation, collections, string building, arithmetic): `app_process /system/bin com.jbr.selftest.PerfBench` prints the time of each part in ms. */
public class PerfBench {
    static long sink;

    static long sortPart() {
        long t = System.nanoTime();
        Random r = new Random(1);
        ArrayList<Integer> l = new ArrayList<Integer>();
        for (int i = 0; i < 120000; i++) l.add(r.nextInt());
        Collections.sort(l);
        sink += l.get(1000);
        return (System.nanoTime() - t) / 1000000;
    }

    static long stringPart() {
        long t = System.nanoTime();
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 60000; i++) { sb.append(i).append(',').append("x"); if (sb.length() > 4000) { sink += sb.toString().hashCode(); sb.setLength(0); } }
        return (System.nanoTime() - t) / 1000000;
    }

    static long mapPart() {
        long t = System.nanoTime();
        HashMap<String, Integer> m = new HashMap<String, Integer>();
        for (int i = 0; i < 80000; i++) { String k = "k" + (i % 5000); Integer v = m.get(k); m.put(k, v == null ? 1 : v + 1); }
        sink += m.size();
        return (System.nanoTime() - t) / 1000000;
    }

    static long mathPart() {
        long t = System.nanoTime();
        double a = 0; for (int i = 1; i < 1500000; i++) { a += Math.sqrt(i) * 1.0001 / (i % 7 + 1); sink += i ^ (i >>> 3); }
        sink += (long) a;
        return (System.nanoTime() - t) / 1000000;
    }

    public static void main(String[] args) {
        long best[] = new long[4];
        java.util.Arrays.fill(best, Long.MAX_VALUE);
        for (int round = 0; round < 3; round++) {
            best[0] = Math.min(best[0], sortPart()); best[1] = Math.min(best[1], stringPart());
            best[2] = Math.min(best[2], mapPart()); best[3] = Math.min(best[3], mathPart());
        }
        System.out.println("PERF sort=" + best[0] + "ms string=" + best[1] + "ms map=" + best[2] + "ms math=" + best[3] + "ms total=" + (best[0] + best[1] + best[2] + best[3]) + "ms (sink " + sink + ")");
    }
}
