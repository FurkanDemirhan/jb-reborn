package jbr.dt;
import android.accessibilityservice.*;
import android.graphics.Path;
import android.os.Bundle;
import android.view.*;
import android.view.accessibility.*;
public class A11y extends AccessibilityService {
  static A11y me; static boolean eat;
  protected void onServiceConnected() { me = this; AccessibilityServiceInfo si = getServiceInfo(); si.flags |= 0x70; setServiceInfo(si); L.i("a11y connected caps=" + si.getCapabilities()); }
  public void onAccessibilityEvent(AccessibilityEvent e) {
    if ("jbr.dt".contentEquals(e.getPackageName() == null ? "" : e.getPackageName()) && (e.getEventType() == AccessibilityEvent.TYPE_ANNOUNCEMENT || e.getEventType() == AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED || e.getEventType() == AccessibilityEvent.TYPE_VIEW_TEXT_CHANGED))
      L.i("a11y event " + AccessibilityEvent.eventTypeToString(e.getEventType()) + " text=" + e.getText());
  }
  public void onInterrupt() {}
  protected boolean onKeyEvent(KeyEvent e) { L.i("a11y key " + e.getKeyCode() + " action=" + e.getAction() + " eat=" + eat); return eat; }
}
