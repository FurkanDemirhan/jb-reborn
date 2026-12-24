package jbr.dt;
public class Recv extends android.app.Activity {
  protected void onCreate(android.os.Bundle b) { super.onCreate(b); L.i("share received who=" + getIntent().getStringExtra("who")); finish(); }
}
