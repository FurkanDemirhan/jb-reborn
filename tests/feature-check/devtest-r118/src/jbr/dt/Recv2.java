package jbr.dt;
public class Recv2 extends android.app.Activity {
  protected void onCreate(android.os.Bundle b) { super.onCreate(b); int n = getIntent().getIntExtra("n", 0); setTitle("DT document " + n); setTaskDescription(new android.app.ActivityManager.TaskDescription("DT document " + n)); L.i("doc " + n + " task=" + getTaskId()); }
}
