import java.io.*;

/** M3 proof: started by init through dalvikvm on the arm64 image, with the boot classes mapped from boot.oat. */
public class Hello {
    public static void main(String[] args) throws Exception {
        System.out.println("M3 HELLO from Java, os.arch=" + System.getProperty("os.arch"));
        BufferedReader r = new BufferedReader(new FileReader("/proc/self/maps"));
        for (String l; (l = r.readLine()) != null; )
            if (l.contains("boot.oat") && l.contains("r-x")) { System.out.println("M3 PASS boot.oat mapped executable: " + l); return; }
        System.out.println("M3 FAIL boot.oat not mapped");
        System.exit(1);
    }
}
