package jbr.dt;
import android.app.*;
import android.app.job.*;
import android.app.usage.*;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.graphics.pdf.PdfDocument;
import android.media.*;
import android.net.*;
import android.net.wifi.*;
import android.os.*;
import android.text.*;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.*;
import android.widget.Button;

public class Ui extends Activity {
  final Handler h = new Handler(); LinearLayout root; static Ui me;
  interface T { void run() throws Throwable; }
  void t(String n, T r) { try { r.run(); } catch (Throwable e) { L.e(n, e); } }
  <S> S svc(String n) { return (S) getSystemService(n); }

  protected void onCreate(Bundle b) {
    super.onCreate(b); me = this;
    root = new LinearLayout(this); root.setOrientation(1); root.setBackgroundColor(0xff202020); setContentView(root);
    handle(getIntent());
  }
  protected void onNewIntent(Intent i) { handle(i); }
  void handle(Intent i) {
    final String d = i.getStringExtra("do"), x = i.getStringExtra("x");
    if (d == null) return;
    L.i("do " + d + " " + x);
    t(d, new T() { public void run() throws Throwable { Ui.class.getDeclaredMethod("do_" + d, String.class).invoke(Ui.this, x); } });
  }
  TextView text(String s, int size) { TextView v = new TextView(this); v.setText(s); v.setTextSize(size); v.setTextColor(Color.WHITE); root.addView(v); return v; }

  void do_api(String x) {
    t("mipmap", () -> { Bitmap bm = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888); BitmapDrawable d = new BitmapDrawable(getResources(), bm);
      boolean a = d.hasMipMap(); d.setMipMap(true); boolean on = d.hasMipMap() && bm.hasMipMap(); d.setMipMap(false); L.i("mipmap default=" + a + " on=" + on + " off=" + d.hasMipMap()); });
    t("reconfigure", () -> { Bitmap bm = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888); int n = bm.getAllocationByteCount();
      bm.reconfigure(50, 40, Bitmap.Config.RGB_565); Canvas c = new Canvas(bm); c.drawColor(Color.RED);
      L.i("reconfigure " + bm.getWidth() + "x" + bm.getHeight() + " " + bm.getConfig() + " bytes=" + bm.getByteCount() + " alloc=" + bm.getAllocationByteCount() + "/" + n + " px=" + Integer.toHexString(bm.getPixel(49, 39)));
      String big = "accepted"; try { bm.reconfigure(500, 500, Bitmap.Config.ARGB_8888); } catch (IllegalArgumentException e) { big = "refused"; } L.i("reconfigure too big " + big);
      Bitmap small = Bitmap.createBitmap(30, 30, Bitmap.Config.ARGB_8888); small.eraseColor(Color.GREEN); ByteArrayOutputStream o = new ByteArrayOutputStream(); small.compress(Bitmap.CompressFormat.PNG, 100, o);
      Bitmap into = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888); BitmapFactory.Options op = new BitmapFactory.Options(); op.inBitmap = into; op.inMutable = true;
      Bitmap got = BitmapFactory.decodeByteArray(o.toByteArray(), 0, o.size(), op); L.i("inBitmap same=" + (got == into) + " " + got.getWidth() + "x" + got.getHeight() + " px=" + Integer.toHexString(got.getPixel(5, 5))); });
    t("pdf", () -> { PdfDocument doc = new PdfDocument(); for (int p = 1; p <= 2; p++) { PdfDocument.Page pg = doc.startPage(new PdfDocument.PageInfo.Builder(300, 400, p).create());
        Paint pt = new Paint(); pt.setTextSize(30); pg.getCanvas().drawText("JBR page " + p, 30, 60, pt); pt.setColor(Color.RED); pg.getCanvas().drawCircle(150, 200, 60, pt); doc.finishPage(pg); }
      FileOutputStream os = new FileOutputStream(new File(getExternalFilesDir(null), "t.pdf")); doc.writeTo(os); os.close(); doc.close(); L.i("pdf len=" + new File(getExternalFilesDir(null), "t.pdf").length()); });
    t("shm", () -> { android.os.SharedMemory m = android.os.SharedMemory.create("x", 4096); ByteBuffer a = m.mapReadWrite(); a.putInt(0, 1234); ByteBuffer r = m.mapReadOnly();
      int v = r.getInt(0); boolean p = m.setProtect(android.system.OsConstants.PROT_READ); String after = "rw-allowed"; try { m.mapReadWrite(); } catch (Exception e) { after = "rw-refused"; } L.i("shm size=" + m.getSize() + " read=" + v + " protect=" + p + " " + after); m.close(); });
    t("autosize", () -> { TextView v = new TextView(this); v.setTextSize(TypedValue.COMPLEX_UNIT_PX, 60); v.setSingleLine(); v.setText("a quite long line of text here");
      int w = View.MeasureSpec.makeMeasureSpec(200, 1 << 30), hh = View.MeasureSpec.makeMeasureSpec(80, 1 << 30);
      v.measure(w, hh); v.layout(0, 0, 200, 80); float a = v.getTextSize(); v.setAutoSizeTextTypeWithDefaults(1); v.measure(w, hh); v.layout(0, 0, 200, 80); L.i("autosize off=" + a + " on=" + v.getTextSize()); });
    t("precomputed", () -> { TextPaint p = new TextPaint(); p.setTextSize(30); PrecomputedText.Params pr = new PrecomputedText.Params.Builder(p).build(); PrecomputedText pt = PrecomputedText.create("hello precomputed", pr);
      L.i("precomputed w=" + Layout.getDesiredWidth(pt, p) + " plain=" + Layout.getDesiredWidth("hello precomputed", p) + " str=" + pt); });
    t("adaptive", () -> { AdaptiveIconDrawable d = new AdaptiveIconDrawable(new ColorDrawable(Color.RED), new ColorDrawable(0)); Bitmap bm = Bitmap.createBitmap(100, 100, Bitmap.Config.ARGB_8888); d.setBounds(0, 0, 100, 100); d.draw(new Canvas(bm));
      L.i("adaptive corner=" + Integer.toHexString(bm.getPixel(1, 1)) + " centre=" + Integer.toHexString(bm.getPixel(50, 50))); });
    t("gif", () -> { final Drawable d = ImageDecoder.decodeDrawable(ImageDecoder.createSource(getAssets(), "a.gif")); L.i("gif class=" + d.getClass().getSimpleName()); ImageView v = new ImageView(this); v.setImageDrawable(d); root.addView(v, 200, 200);
      if (d instanceof Animatable) ((Animatable) d).start();
      final Bitmap a = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888), c = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888);
      h.postDelayed(() -> { d.setBounds(0, 0, 64, 64); d.draw(new Canvas(a)); }, 200); h.postDelayed(() -> { d.draw(new Canvas(c)); L.i("gif frames differ=" + !a.sameAs(c)); root.removeView(v); }, 900); });
    t("ssl", () -> { javax.net.ssl.SSLSocket s = (javax.net.ssl.SSLSocket) javax.net.ssl.SSLSocketFactory.getDefault().createSocket();
      L.i("ssl supported=" + android.net.ssl.SSLSockets.isSupportedSocket(s) + " tickets=" + tk(s)); });
    t("midi", () -> { android.media.midi.MidiManager m = svc("midi"); L.i("midi mgr=" + (m != null) + " devices=" + (m == null ? -1 : m.getDevices().length)); });
    t("tsaudio", () -> { AudioTrack a = new AudioTrack(3, 44100, 4, 2, 8192, 1); L.i("audiotimestamp=" + a.getTimestamp(new AudioTimestamp())); a.release(); });
    t("loudness", () -> { try { new android.media.audiofx.LoudnessEnhancer(0); L.i("loudness constructed"); } catch (RuntimeException e) { L.i("loudness refused " + e.getClass().getSimpleName()); } });
    t("dynamics", () -> { try { new android.media.audiofx.DynamicsProcessing(0); L.i("dynamics constructed"); } catch (RuntimeException e) { L.i("dynamics refused " + e.getClass().getSimpleName()); } });
    t("tvinput", () -> L.i("tv_input service=" + getSystemService("tv_input")));
    t("scoped", () -> { android.os.storage.StorageManager m = svc("storage"); L.i("scopeddir intent=" + m.getPrimaryStorageVolume().createAccessIntent("Pictures")); });
    t("icu", () -> L.i("icu " + android.icu.text.NumberFormat.getCurrencyInstance(Locale.GERMANY).format(1234.5) + " | " + new android.icu.text.SimpleDateFormat("EEEE", Locale.FRANCE).format(new Date(0))));
    t("keyguard", () -> { KeyguardManager k = svc("keyguard"); L.i("confirmcred secure=" + k.isKeyguardSecure() + " intent=" + k.createConfirmDeviceCredentialIntent("a", "b")); });
    t("lowram", () -> { ActivityManager a = svc("activity"); L.i("lowram=" + a.isLowRamDevice() + " memoryClass=" + a.getMemoryClass()); });
    t("standby", () -> { UsageStatsManager u = svc("usagestats"); PowerManager p = svc("power"); L.i("inactive=" + u.isAppInactive("jbr.dt") + " bucket=" + u.getAppStandbyBucket() + " ignoringBatteryOpt=" + p.isIgnoringBatteryOptimizations("jbr.dt")); });
    t("usage", () -> { UsageStatsManager u = svc("usagestats"); long n = System.currentTimeMillis();
      for (int k = 0; k < 4; k++) { List<UsageStats> l = u.queryUsageStats(k, n - 40L * 86400000, n); long tot = 0; for (UsageStats s : l) tot += s.getTotalTimeInForeground(); L.i("usage interval=" + k + " rows=" + l.size() + " totalSec=" + tot / 1000); } });
    t("webview", () -> L.i("webview pkg=" + (android.webkit.WebView.getCurrentWebViewPackage() == null ? null : android.webkit.WebView.getCurrentWebViewPackage().packageName)));
    t("wallcolors", () -> { WallpaperManager w = WallpaperManager.getInstance(this); android.app.WallpaperColors c = w.getWallpaperColors(1); L.i("wallcolors primary=" + (c == null ? null : Integer.toHexString(c.getPrimaryColor().toArgb())) + " lock=" + w.getWallpaperColors(2)); });
    t("dns", () -> android.net.DnsResolver.getInstance().query(null, "example.com", 0, getMainExecutor(), null, new android.net.DnsResolver.Callback<List<java.net.InetAddress>>() {
        public void onAnswer(List<java.net.InetAddress> a, int rc) { L.i("dns answers=" + a.size() + " rcode=" + rc); } public void onError(android.net.DnsResolver.DnsException e) { L.i("dns error " + e); } }));
    t("docs", () -> { Uri u = android.provider.DocumentsContract.buildDocumentUri("jbr.dt.docs", "d1"); android.content.res.AssetFileDescriptor f = getContentResolver().openTypedAssetFileDescriptor(u, "text/plain", null);
      L.i("virtual read=" + new BufferedReader(new InputStreamReader(f.createInputStream())).readLine()); Bundle b = android.provider.DocumentsContract.getDocumentMetadata(getContentResolver(), u); L.i("docmeta=" + (b == null ? null : b.getString("jbr"))); });
    t("fontscontract", () -> { android.provider.FontsContract.requestFonts(this, new android.provider.FontRequest("com.google.android.gms.fonts", "com.google.android.gms", "Lobster", new ArrayList<>()), h, null, new android.provider.FontsContract.FontRequestCallback() {
        public void onTypefaceRetrieved(Typeface t) { L.i("fonts got typeface"); } public void onTypefaceRequestFailed(int r) { L.i("fonts failed reason=" + r); } }); });
    t("cameraids", () -> { android.hardware.camera2.CameraManager c = svc("camera"); L.i("camera2 ids=" + Arrays.toString(c.getCameraIdList())); });
  }
  static String tk(javax.net.ssl.SSLSocket s) { android.net.ssl.SSLSockets.setUseSessionTickets(s, true); return "set"; }

  // ---- audio (stream volume forced to 0 first)
  void do_audio(String x) throws Exception {
    final AudioManager am = svc("audio"); am.setStreamVolume(3, 0, 0);
    am.registerAudioPlaybackCallback(new AudioManager.AudioPlaybackCallback() { public void onPlaybackConfigChanged(List<AudioPlaybackConfiguration> c) { L.i("playbackcb configs=" + c.size()); } }, h);
    AudioTrack at = new AudioTrack(3, 44100, 4, 4, AudioTrack.getMinBufferSize(44100, 4, 4) * 4, AudioTrack.MODE_STREAM);
    L.i("float track state=" + at.getState() + " fmt=" + at.getAudioFormat() + " minbuf=" + AudioTrack.getMinBufferSize(44100, 4, 4));
    AudioTrack bt = new AudioTrack(3, 44100, 4, 2, 16384, AudioTrack.MODE_STREAM);
    new Thread(() -> { byte[] f = new byte[8820]; bt.play(); for (int i = 0; i < 70; i++) bt.write(f, 0, f.length); L.i("byte done head=" + bt.getPlaybackHeadPosition()); bt.release(); }).start();
    h.postDelayed(() -> t("shaper", () -> { VolumeShaper v = bt.createVolumeShaper(new VolumeShaper.Configuration.Builder().setDuration(4000).setCurve(new float[] {0, 1}, new float[] {1, 0}).setInterpolatorType(1).build());
      L.i("shaper vol0=" + v.getVolume()); v.apply(VolumeShaper.Operation.PLAY); h.postDelayed(() -> L.i("shaper mid=" + v.getVolume()), 2000); h.postDelayed(() -> L.i("shaper end=" + v.getVolume()), 4500); }), 1000);
  }

  void do_short(String x) { ((AudioManager) svc("audio")).setStreamVolume(3, 0, 0); AudioTrack at = new AudioTrack(3, 44100, 4, 2, 16384, AudioTrack.MODE_STREAM); at.play(); L.i("short write=" + at.write(new short[2048], 0, 2048)); at.release(); }
  void do_floatbb(String x) { ((AudioManager) svc("audio")).setStreamVolume(3, 0, 0); AudioTrack at = new AudioTrack(3, 44100, 4, 4, 32768, AudioTrack.MODE_STREAM); at.play(); ByteBuffer b = ByteBuffer.allocateDirect(8192).order(java.nio.ByteOrder.nativeOrder()); L.i("floatbb write=" + at.write(b, 8192, 0)); at.release(); }
  void do_alarms(String x) { AlarmManager a = svc("alarm"); long n = System.currentTimeMillis(); for (int k = 0; k < 3; k++) a.set(AlarmManager.RTC, n + 601000 + k * 13000, bc("ALARM" + k)); L.i("alarms set now=" + n); }
  void do_docmeta(String x) throws Exception { Bundle b = android.provider.DocumentsContract.getDocumentMetadata(getContentResolver(), android.provider.DocumentsContract.buildDocumentUri("jbr.dt.docs", "d1")); L.i("docmeta=" + (b == null ? null : b.getString("jbr"))); }
  // x = "x1,y1,x2,y2,ms"; x1=x2,y1=y2 with long ms = long press
  void do_g(String x) { String[] p = x.split(","); Path path = new Path(); path.moveTo(Integer.parseInt(p[0]), Integer.parseInt(p[1])); if (!p[0].equals(p[2]) || !p[1].equals(p[3])) path.lineTo(Integer.parseInt(p[2]), Integer.parseInt(p[3]));
    L.i("gesture " + x + " sent=" + A11y.me.dispatchGesture(new android.accessibilityservice.GestureDescription.Builder().addStroke(new android.accessibilityservice.GestureDescription.StrokeDescription(path, 0, Integer.parseInt(p[4]))).build(), new android.accessibilityservice.AccessibilityService.GestureResultCallback() {
      public void onCompleted(android.accessibilityservice.GestureDescription g) { L.i("gesture completed"); } public void onCancelled(android.accessibilityservice.GestureDescription g) { L.i("gesture cancelled"); } }, h)); }
  void do_global(String x) { L.i("global " + x + " = " + A11y.me.performGlobalAction(Integer.parseInt(x))); }
  void do_eat(String x) { A11y.eat = "1".equals(x); L.i("eat=" + A11y.eat); }
  void do_a11yinfo(String x) { List<android.view.accessibility.AccessibilityWindowInfo> w = A11y.me.getWindows(); L.i("windows=" + w.size() + " types=" + w.stream().map(i -> "" + i.getType()).collect(java.util.stream.Collectors.joining(","))); }
  void do_rr(String x) { A11y.me.performGlobalAction(3); h.postDelayed(() -> L.i("second recents " + A11y.me.performGlobalAction(3)), 120); }
  void do_ringer(String x) { AudioManager a = svc("audio"); if (x != null) a.setRingerMode(Integer.parseInt(x)); L.i("ringer=" + a.getRingerMode() + " ringvol=" + a.getStreamVolume(2) + " music=" + a.getStreamVolume(3)); }
  void do_camopen(String x) { L.i("campermission=" + checkSelfPermission("android.permission.CAMERA")); try { android.hardware.Camera.open(0).release(); L.i("camopen ok"); } catch (Exception e) { L.i("camopen refused " + e.getClass().getSimpleName()); } }
  void do_misc(String x) {
    t("material", () -> { android.content.res.Resources.Theme th = getResources().newTheme(); th.applyStyle(android.R.style.Theme_Material, true); TypedValue v = new TypedValue(); L.i("material windowBackground resolves=" + th.resolveAttribute(android.R.attr.windowBackground, v, true) + " colorPrimaryResolves=" + th.resolveAttribute(android.R.attr.textColorPrimary, v, true)); });
    t("focus", () -> { AudioManager a = svc("audio"); int r = a.requestAudioFocus(new AudioFocusRequest.Builder(1).setAcceptsDelayedFocusGain(true).setOnAudioFocusChangeListener(c -> {}).build()); L.i("audiofocus=" + r); });
    t("slices", () -> L.i("slice service=" + getSystemService("slice")));
    t("insets", () -> { root.setOnApplyWindowInsetsListener((v, in) -> { L.i("insets top=" + in.getSystemWindowInsetTop() + " gesture=" + in.getSystemGestureInsets()); return in; }); root.requestApplyInsets(); });
    t("ripple", () -> { RippleDrawable r = new RippleDrawable(android.content.res.ColorStateList.valueOf(Color.RED), new ColorDrawable(Color.BLACK), null); Button b = new Button(this); b.setBackground(r); b.setText("ripple"); root.addView(b, 300, 120); liveView = b; });
    t("mediasession", () -> { android.media.session.MediaSession m = new android.media.session.MediaSession(this, "s"); m.setCallback(new android.media.session.MediaSession.Callback() { public void onPause() { L.i("session onPause"); } }); m.setActive(true); h.postDelayed(() -> m.getController().getTransportControls().pause(), 500); });
    t("bubble", () -> { chan("a", 3); Notification.BubbleMetadata bm = new Notification.BubbleMetadata.Builder().setIntent(bc("B")).setIcon(android.graphics.drawable.Icon.createWithResource(this, android.R.drawable.star_big_on)).setDesiredHeight(300).build(); nm().notify(50, nb("a", "DT bubble", "shows as normal").setBubbleMetadata(bm).build()); });
  }
  void do_frag(String x) throws Exception { File f = new File(getFilesDir(), "frag.mp4"); InputStream in = getAssets().open("frag.mp4"); FileOutputStream o = new FileOutputStream(f); byte[] b = new byte[4096]; int n; while ((n = in.read(b)) > 0) o.write(b, 0, n); o.close();
    MediaExtractor e = new MediaExtractor(); e.setDataSource(f.getPath()); int tr = e.getTrackCount(), k = 0; if (tr > 0) { e.selectTrack(0); ByteBuffer bb = ByteBuffer.allocate(65536); while (e.readSampleData(bb, 0) >= 0 && k < 500) { k++; if (!e.advance()) break; } } L.i("frag tracks=" + tr + " samples=" + k); }
  void do_remote(String x) { AudioManager a = svc("audio"); android.media.RemoteController rc = new android.media.RemoteController(Listener.me, Listener.me);
    L.i("rc registered=" + a.registerRemoteController(rc)); }
  void do_docs2(String x) { for (int k = 1; k <= 2; k++) { final int q = k; h.postDelayed(() -> startActivity(new Intent(this, Recv2.class).putExtra("n", q).setData(Uri.parse("jbrdt://" + q)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | 0x00080000 | 0x08000000)), k * 1200); } }
  void do_insets(String x) { getWindow().getDecorView().setOnApplyWindowInsetsListener((v, in) -> { L.i("insets top=" + in.getSystemWindowInsetTop() + " gesture=" + in.getSystemGestureInsets()); return v.onApplyWindowInsets(in); }); getWindow().getDecorView().requestApplyInsets(); h.postDelayed(() -> getWindow().addFlags(1024), 800); h.postDelayed(() -> { getWindow().clearFlags(1024); L.i("insets rootwin=" + root.getRootWindowInsets()); }, 1600); }
  void do_psk(String x) { WifiManager w = svc("wifi"); WifiConfiguration c = new WifiConfiguration(); c.SSID = "\"jbrdt-qr\""; c.preSharedKey = "\"testpass123\""; c.allowedKeyManagement.set(WifiConfiguration.KeyMgmt.WPA_PSK); L.i("psk add=" + w.addNetwork(c)); }
  void do_install(String x) { StrictMode.setVmPolicy(new StrictMode.VmPolicy.Builder().build()); L.i("canInstall=" + getPackageManager().canRequestPackageInstalls()); startActivity(new Intent(Intent.ACTION_VIEW).setDataAndType(Uri.fromFile(new File("/sdcard/jbrdt-copy.apk")), "application/vnd.android.package-archive")); }
  void do_print(String x) { android.print.PrintManager pm = svc("print"); L.i("print service=" + (pm != null)); final android.webkit.WebView w = new android.webkit.WebView(this); L.i("webview adapter=" + w.createPrintDocumentAdapter("x")); w.loadData("<h1>JBR print test</h1>", "text/html", "utf-8"); h.postDelayed(() -> t("printjob", () -> L.i("print job=" + (pm.print("jbrdt-print", new Adapter(), null) != null))), 2000); }
  void do_mip(String x) { Bitmap bm = Bitmap.createBitmap(512, 512, Bitmap.Config.ARGB_8888); for (int i = 0; i < 512; i++) for (int j = 0; j < 512; j++) bm.setPixel(i, j, ((i / 3 + j / 3) & 1) == 0 ? Color.BLACK : Color.WHITE);
    LinearLayout row = new LinearLayout(this); root.addView(row); for (int k = 0; k < 2; k++) { BitmapDrawable d = new BitmapDrawable(getResources(), bm.copy(Bitmap.Config.ARGB_8888, true)); d.setMipMap(k == 1); d.setFilterBitmap(true); ImageView v = new ImageView(this); v.setImageDrawable(d); v.setScaleType(ImageView.ScaleType.FIT_XY); LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(100, 100); lp.rightMargin = 40; row.addView(v, lp); } L.i("mip drawn"); }
  static class Adapter extends android.print.PrintDocumentAdapter {
    public void onLayout(android.print.PrintAttributes o, android.print.PrintAttributes n, CancellationSignal c, LayoutResultCallback cb, Bundle b) { L.i("print onLayout"); cb.onLayoutFinished(new android.print.PrintDocumentInfo.Builder("jbrdt-print.pdf").setPageCount(1).build(), true); }
    public void onWrite(android.print.PageRange[] p, ParcelFileDescriptor d, CancellationSignal c, WriteResultCallback cb) { L.i("print onWrite"); PdfDocument doc = new PdfDocument(); PdfDocument.Page pg = doc.startPage(new PdfDocument.PageInfo.Builder(300, 400, 1).create()); Paint pt = new Paint(); pt.setTextSize(30); pg.getCanvas().drawText("JBR print", 30, 60, pt); doc.finishPage(pg);
      try { FileOutputStream o = new FileOutputStream(d.getFileDescriptor()); doc.writeTo(o); o.flush(); cb.onWriteFinished(p); } catch (IOException e) { cb.onWriteFailed(e.toString()); } doc.close(); }
    public void onFinish() { L.i("print onFinish"); }
  }
  // ---- jobs
  void job(int id, T2 f) { JobScheduler s = svc("jobscheduler"); JobInfo.Builder b = new JobInfo.Builder(id, new ComponentName(this, Jobs.class)); f.a(b); L.i("job " + id + " schedule=" + s.schedule(b.build())); }
  interface T2 { void a(JobInfo.Builder b); }
  void do_jobnet(String x) { job(1, b -> b.setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)); job(2, b -> b.setRequiresCharging(true)); job(3, b -> b.addTriggerContentUri(new JobInfo.TriggerContentUri(Uri.parse("content://settings/system/jbr_dt_probe"), 0))); }
  void do_notifychange(String x) { getContentResolver().notifyChange(Uri.parse("content://settings/system/jbr_dt_probe"), null); }
  void do_netcb(String x) { ConnectivityManager c = svc("connectivity"); c.registerNetworkCallback(new NetworkRequest.Builder().addCapability(12).build(), new ConnectivityManager.NetworkCallback() {
      public void onAvailable(Network n) { L.i("netcb available"); } public void onLost(Network n) { L.i("netcb lost"); } }); }

  // ---- wifi
  void do_eap(String x) { WifiManager w = svc("wifi");
    WifiConfiguration c = new WifiConfiguration(); c.SSID = "\"jbrdt-eap\""; c.allowedKeyManagement.set(WifiConfiguration.KeyMgmt.WPA_EAP); c.allowedKeyManagement.set(WifiConfiguration.KeyMgmt.IEEE8021X);
    L.i("eap config nonnull=" + (c.enterpriseConfig != null)); c.enterpriseConfig.setEapMethod(0); c.enterpriseConfig.setPhase2Method(3); c.enterpriseConfig.setIdentity("jbridentity"); c.enterpriseConfig.setPassword("x");
    int id = w.addNetwork(c); L.i("eap add=" + id);
    WifiConfiguration d = new WifiConfiguration(); d.SSID = "\"jbrdt-ca\""; d.allowedKeyManagement.set(WifiConfiguration.KeyMgmt.WPA_EAP); d.enterpriseConfig.setEapMethod(0); d.enterpriseConfig.setDomainSuffixMatch("example.com");
    L.i("eap with server-name add=" + w.addNetwork(d)); }
  void do_eapdel(String x) { WifiManager w = svc("wifi"); L.i("eap removed=" + w.removeNetwork(Integer.parseInt(x))); w.saveConfiguration(); }

  // ---- notifications
  NotificationManager nm() { return svc("notification"); }
  Notification.Builder nb(String ch, String title, String textv) { return new Notification.Builder(this, ch).setSmallIcon(android.R.drawable.stat_notify_chat).setContentTitle(title).setContentText(textv)
      .setContentIntent(PendingIntent.getActivity(this, 0, new Intent(this, Ui.class), 0)); }
  void chan(String id, int imp) { nm().createNotificationChannel(new NotificationChannel(id, id, imp)); }
  PendingIntent bc(String a) { return PendingIntent.getBroadcast(this, a.hashCode(), new Intent(this, Rx.class).setAction(a), 134217728); }
  void do_cancel(String x) { nm().cancelAll(); }
  void do_media(String x) { chan("a", 3); android.media.session.MediaSession s = new android.media.session.MediaSession(this, "dt"); s.setActive(true);
    Notification.Action act = new Notification.Action.Builder(android.R.drawable.ic_media_previous, "prev", bc("PREV")).build();
    nm().notify(10, nb("a", "DT media", "artist").setStyle(new Notification.MediaStyle().setMediaSession(s.getSessionToken()).setShowActionsInCompactView(0, 1, 2)).addAction(act)
      .addAction(android.R.drawable.ic_media_pause, "pause", bc("PAUSE")).addAction(android.R.drawable.ic_media_next, "next", bc("NEXT")).build()); }
  void do_msg(String x) { chan("a", 3); Person p = new Person.Builder().setName("Ada").setIcon(android.graphics.drawable.Icon.createWithResource(this, android.R.drawable.star_big_on)).build();
    Notification.MessagingStyle m = new Notification.MessagingStyle(new Person.Builder().setName("Me").build()); for (int k = 1; k <= 3; k++) m.addMessage("message number " + k, System.currentTimeMillis(), p);
    RemoteInput ri = new RemoteInput.Builder("r").setLabel("Answer").build();
    nm().notify(11, nb("a", "DT chat", "fallback").setStyle(m).addAction(new Notification.Action.Builder(null, "Reply", bc("REPLY")).addRemoteInput(ri).build()).build()); }
  void do_group(String x) { chan("a", 3); for (int k = 1; k <= 3; k++) nm().notify(20 + k, nb("a", "DT group child " + k, "c" + k).setGroup("g").build()); nm().notify(20, nb("a", "DT group summary", "s").setGroup("g").setGroupSummary(true).build()); }
  void do_channels(String x) { chan("none", 0); chan("min", 1); chan("low", 2); chan("high", 4);
    nm().notify(30, nb("none", "DT-none", "must not show").build()); nm().notify(31, nb("min", "DT-min", "min").build()); nm().notify(32, nb("low", "DT-low", "low").build()); }
  void do_one(String x) { chan("a", 3); nm().notify(Integer.parseInt(x), nb("a", "DT one " + x, "body " + x).build()); }
  void do_vis(String x) { chan("a", 3); nm().notify(40, nb("a", "DT public", "visible text").setVisibility(1).build()); nm().notify(41, nb("a", "DT secret", "secret").setVisibility(-1).build()); }

  // ---- activity windows
  void do_orient(String x) { setRequestedOrientation(Integer.parseInt(x)); h.postDelayed(() -> L.i("orient req=" + x + " rotation=" + getWindowManager().getDefaultDisplay().getRotation()), 2500); }
  void do_immersive(String x) { root.setBackgroundColor(Color.BLUE); final View d = getWindow().getDecorView();
    d.setSystemUiVisibility("off".equals(x) ? 0 : 2 | 4 | 4096 | 256 | 512 | 1024);
    root.setOnTouchListener((v, e) -> { if (e.getAction() == 0) L.i("immersive touch y=" + (int) e.getRawY() + " vis=" + d.getSystemUiVisibility() + " size=" + root.getWidth() + "x" + root.getHeight()); return true; });
    h.postDelayed(() -> L.i("immersive vis=" + d.getSystemUiVisibility() + " size=" + root.getWidth() + "x" + root.getHeight()), 1500); }
  void do_translucent(String x) { getWindow().addFlags(0x04000000); root.setBackgroundColor(Color.GREEN); text("translucent status", 20); }
  void do_textui(String x) { EditText e = new EditText(this); e.setText("alpha bravo charlie delta echo"); e.setTextSize(22); root.setPadding(0, 250, 0, 0); root.addView(e); text("grey contrast sample 123", 22).setTextColor(0xff777777);
    final TextView live = text("live 0", 22); live.setAccessibilityLiveRegion(1); live.setId(1234); me.liveView = live; me.edit = e; }
  void do_select(String x) { do_textui(x); ((android.content.ClipboardManager) svc("clipboard")).setText("clip"); final EditText e = edit; e.requestFocus(); h.postDelayed(() -> { e.setSelection(8); L.i("long click=" + e.performLongClick()); }, 5000); }
  void do_webprint(String x) { final android.webkit.WebView w = new android.webkit.WebView(this); root.addView(w, -1, -1); StringBuilder b = new StringBuilder("<h1>JBR web print</h1>"); for (int i = 1; i <= 120; i++) b.append("<p>Line ").append(i).append(" of the test page</p>");
    w.loadData(b.toString(), "text/html", "utf-8"); h.postDelayed(() -> t("webprint", () -> { android.print.PrintManager pm = svc("print"); L.i("web job=" + (pm.print("jbrdt-web", w.createPrintDocumentAdapter("jbrdt-web"), null) != null)); }), 3000); }
  TextView liveView; EditText edit;
  void do_live(String x) { liveView.setText("live changed " + x); }
  void do_a11yacts(String x) { e2(); }
  void e2() { android.view.accessibility.AccessibilityNodeInfo n = edit.createAccessibilityNodeInfo(); L.i("edit actions=" + n.getActions());
    Bundle a = new Bundle(); a.putInt("ACTION_ARGUMENT_SELECTION_START_INT", 0); a.putInt("ACTION_ARGUMENT_SELECTION_END_INT", 5);
    boolean sel = edit.performAccessibilityAction(131072, a); boolean copy = edit.performAccessibilityAction(16384, null); edit.setSelection(edit.length()); boolean paste = edit.performAccessibilityAction(32768, null);
    L.i("a11y sel=" + sel + " copy=" + copy + " paste=" + paste + " text=" + edit.getText()); a = new Bundle(); a.putCharSequence("ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE", "set by a11y"); L.i("a11y settext=" + edit.performAccessibilityAction(2097152, a) + " text=" + edit.getText()); }
  void do_scene(String x) { final TextView v = text("fading", 40); h.postDelayed(() -> { android.transition.TransitionManager.beginDelayedTransition(root, new android.transition.Fade().setDuration(3000)); v.setVisibility(View.INVISIBLE);
      h.postDelayed(() -> L.i("scene mid alpha=" + v.getTransitionAlpha() + " vis=" + v.getVisibility()), 1500); h.postDelayed(() -> L.i("scene end alpha=" + v.getTransitionAlpha()), 3800); }, 500); }
  void do_frames(String x) { final int[] n = {0}; final long[] tot = {0}; getWindow().addOnFrameMetricsAvailableListener((w, m, d) -> { n[0]++; tot[0] = m.getMetric(FrameMetrics.TOTAL_DURATION); }, h);
    final TextView v = text("frames", 20); for (int k = 1; k <= 20; k++) { final int q = k; h.postDelayed(() -> v.setText("f" + q), 50 * k); } h.postDelayed(() -> L.i("framemetrics count=" + n[0] + " lastTotalNs=" + tot[0]), 1800); }
  void do_timeouts(String x) { android.view.accessibility.AccessibilityManager a = svc("accessibility"); L.i("a11y timeout recommended=" + a.getRecommendedTimeoutMillis(1000, 2)); }
  // ---- shortcuts, share
  void do_shortcuts(String x) { ShortcutManager s = svc("shortcut"); ShortcutInfo a = new ShortcutInfo.Builder(this, "s1").setShortLabel("DT shortcut one").setIcon(android.graphics.drawable.Icon.createWithResource(this, android.R.drawable.ic_dialog_email)).setIntent(new Intent(this, Ui.class).setAction("x")).build();
    ShortcutInfo sh = new ShortcutInfo.Builder(this, "share1").setShortLabel("DT share shortcut").setLongLived(true).setCategories(Collections.singleton("cat.dt")).setIntent(new Intent(this, Ui.class).setAction("y")).build();
    L.i("shortcuts set=" + s.setDynamicShortcuts(Arrays.asList(a, sh)) + " n=" + s.getDynamicShortcuts().size()); }
  void do_pin(String x) { ShortcutManager s = svc("shortcut"); ShortcutInfo a = new ShortcutInfo.Builder(this, "p1").setShortLabel("DT pinned").setIntent(new Intent(this, Ui.class).setAction("x")).build(); L.i("pin supported=" + s.isRequestPinShortcutSupported() + " asked=" + s.requestPinShortcut(a, null)); }
  void do_share(String x) { Intent s = new Intent(Intent.ACTION_SEND).setType("text/x-jbrdt").putExtra(Intent.EXTRA_TEXT, "hi"); startActivity(Intent.createChooser(s, "DT chooser")); }
  void do_start(String x) { Intent i = new Intent(x); if (x.startsWith("android.settings.IGNORE") || x.startsWith("android.settings.REQUEST_IGNORE")) i.setData(Uri.parse("package:jbr.dt"));
    ComponentName c = i.resolveActivity(getPackageManager()); L.i("resolve " + x + " -> " + (c == null ? null : c.flattenToShortString())); if (c != null) startActivity(i); }
  void do_clip(String x) { final android.content.ClipboardManager c = svc("clipboard"); c.setPrimaryClip(ClipData.newPlainText("dt", "jbrdt-clip")); L.i("clip foreground read=" + rd(c)); moveTaskToBack(true); h.postDelayed(() -> L.i("clip background read=" + rd(c)), 3000); }
  static String rd(android.content.ClipboardManager c) { ClipData d = c.getPrimaryClip(); return d == null ? null : String.valueOf(d.getItemAt(0).getText()); }
  void do_torch(String x) throws Exception { android.hardware.camera2.CameraManager c = svc("camera"); c.registerTorchCallback(new android.hardware.camera2.CameraManager.TorchCallback() { public void onTorchModeChanged(String id, boolean on) { L.i("torch cb id=" + id + " on=" + on); } }, h);
    c.setTorchMode("0", true); h.postDelayed(() -> t("torchoff", () -> c.setTorchMode("0", false)), 1500); }
  void do_suggest(String x) { WifiManager w = svc("wifi"); List<android.net.wifi.WifiNetworkSuggestion> l = Collections.singletonList(new android.net.wifi.WifiNetworkSuggestion.Builder().setSsid("jbrdt-suggest").setWpa2Passphrase("12345678abc").build());
    L.i("suggest add=" + w.addNetworkSuggestions(l)); }
  void do_unsuggest(String x) { WifiManager w = svc("wifi"); L.i("suggest remove=" + w.removeNetworkSuggestions(new ArrayList<android.net.wifi.WifiNetworkSuggestion>())); }
  void do_role(String x) { android.app.role.RoleManager r = svc("role"); L.i("role available=" + r.isRoleAvailable("android.app.role.CALL_SCREENING")); startActivityForResult(r.createRequestRoleIntent("android.app.role.CALL_SCREENING"), 5); }
}
