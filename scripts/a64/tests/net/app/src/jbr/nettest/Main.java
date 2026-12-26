package jbr.nettest;

import android.app.Activity;
import android.net.LocalServerSocket;
import android.os.Bundle;
import android.util.Log;
import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.net.DatagramSocket;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.net.Socket;

/** jbr D-042: the Java side of the permission, and the native test started from here (the restriction must survive exec). */
public class Main extends Activity {
    private interface Op { void run() throws Exception; }

    private void attempt(String name, Op op) {
        try {
            op.run();
            Log.i("NETTEST", getPackageName() + " " + name + " OK");
        } catch (Throwable t) {
            Log.i("NETTEST", getPackageName() + " " + name + " " + t);
        }
    }

    @Override
    public void onCreate(Bundle b) {
        super.onCreate(b);
        new Thread() {   // a thread made after the fork: the restriction is inherited
            @Override
            public void run() {
                attempt("java-tcp", new Op() { public void run() throws Exception { new Socket("127.0.0.1", 5555).close(); } });
                attempt("java-udp", new Op() { public void run() throws Exception { new DatagramSocket().close(); } });
                attempt("java-listen", new Op() { public void run() throws Exception { new ServerSocket(0).close(); } });
                attempt("java-interfaces", new Op() { public void run() throws Exception { NetworkInterface.getNetworkInterfaces().hasMoreElements(); } });
                attempt("java-unix", new Op() { public void run() throws Exception { new LocalServerSocket("jbr.nettest." + android.os.Process.myPid()).close(); } });
                for (final String p : new String[] { "/system/bin/net_test", "/system/bin/net_test32", "/data/local/tmp/net_test", "/data/local/tmp/net_test32" }) {
                    if (!new File(p).exists()) continue;
                    attempt("exec " + p, new Op() {
                        public void run() throws Exception {
                            Process c = Runtime.getRuntime().exec(p);
                            BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream()));
                            for (String l; (l = r.readLine()) != null;) Log.i("NETTEST", getPackageName() + " " + l);
                            c.waitFor();
                        }
                    });
                }
                Log.i("NETTEST", getPackageName() + " finished");
            }
        }.start();
    }
}
