package jbr.dt;
public class Rx extends android.content.BroadcastReceiver {
  public void onReceive(android.content.Context c, android.content.Intent i) {
    if (i.getStringExtra("do") != null) { Ui.me.handle(i); return; }
    if (i.getStringExtra("g") != null) { try { Ui.me.do_g(i.getStringExtra("g")); } catch (Throwable e) { L.e("g", e); } return; }
    android.os.Bundle r = android.app.RemoteInput.getResultsFromIntent(i);
    L.i("broadcast " + i.getAction() + " reply=" + (r == null ? null : r.getCharSequence("r")));
  }
}
