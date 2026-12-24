package jbr.dt;
import android.service.notification.*;
public class Listener extends NotificationListenerService implements android.media.RemoteController.OnClientUpdateListener {
  public void onClientChange(boolean c) { L.i("rc clientChange clearing=" + c); }
  public void onClientPlaybackStateUpdate(int s) { L.i("rc state=" + s); }
  public void onClientPlaybackStateUpdate(int s, long t, long p, float sp) { L.i("rc state=" + s + " pos=" + p); }
  public void onClientTransportControlUpdate(int f) {}
  public void onClientMetadataUpdate(android.media.RemoteController.MetadataEditor e) { L.i("rc title=" + e.getString(7, null)); }
  static Listener me;
  public void onListenerConnected() { me = this; L.i("listener connected active=" + getActiveNotifications().length); }
  public void onNotificationPosted(StatusBarNotification s) { if (s.getPackageName().equals("jbr.dt")) L.i("listener posted id=" + s.getId() + " title=" + s.getNotification().extras.getCharSequence("android.title") + " actions=" + (s.getNotification().actions == null ? 0 : s.getNotification().actions.length)); }
  public void onNotificationRemoved(StatusBarNotification s) { if (s.getPackageName().equals("jbr.dt")) L.i("listener removed id=" + s.getId()); }
}
