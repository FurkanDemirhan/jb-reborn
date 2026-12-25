/* Hello World + CPU loop. The same dex runs on the arm64 VM and on the 32-bit QEMU setup. Each test prints a checksum that must agree. */
public class Bench {
    interface Op { int apply(int x); }
    static final class Mix implements Op { public int apply(int x) { return (x ^ (x >>> 7)) * 0x2545F491 + 1; } }

    static long intLoop(int n) { int x = 1; long s = 0; for (int i = 0; i < n; i++) { x = x * 1103515245 + 12345; s += (x >>> 16) % 1000; } return s; }
    static long arrays(int rounds) {
        boolean[] comp = new boolean[1 << 20]; long s = 0;
        for (int r = 0; r < rounds; r++) {
            java.util.Arrays.fill(comp, false);
            for (int i = 2; i < comp.length; i++) if (!comp[i]) { s += i; for (int j = i * 2; j < comp.length; j += i) comp[j] = true; }
        }
        return s;
    }
    static long calls(int n) { Op op = new Mix(); int x = 7; for (int i = 0; i < n; i++) x = op.apply(x); return x; }
    static long objects(int n) { long s = 0; for (int i = 0; i < n; i++) { StringBuilder b = new StringBuilder(); b.append("k").append(i); s += b.toString().hashCode(); } return s; }

    public static void main(String[] args) {
        System.out.println("Hello World from ART, os.arch=" + System.getProperty("os.arch"));
        String[] names = {"int", "array", "call", "alloc"};
        for (int round = 1; round <= 3; round++) {
            long total = 0;
            for (int t = 0; t < 4; t++) {
                long t0 = System.nanoTime();
                long r = t == 0 ? intLoop(50000000) : t == 1 ? arrays(10) : t == 2 ? calls(50000000) : objects(200000);
                long ms = (System.nanoTime() - t0) / 1000000; total += ms;
                System.out.println("BENCH round " + round + " " + names[t] + " " + ms + " ms sum " + r);
            }
            System.out.println("BENCH round " + round + " total " + total + " ms");
        }
    }
}
