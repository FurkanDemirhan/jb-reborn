package jbr.ctxdiff;

import android.content.Context;
import android.content.ContextWrapper;
import android.content.pm.PackageManager;
import android.content.res.AssetManager;
import android.content.res.ColorStateList;
import android.content.res.Configuration;
import android.content.res.Resources;
import android.content.res.TypedArray;
import android.content.res.XmlResourceParser;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.LayerDrawable;
import android.util.DisplayMetrics;
import android.util.TypedValue;
import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Locale;

final class Ctx {
    static void context(final Main c) throws Throwable {
        final Context a = c.getApplicationContext();
        L.t("getPackageName", new L.C() { public Object get() { return c.getPackageName(); } });
        L.t("getOpPackageName", new L.C() { public Object get() { return c.getOpPackageName(); } });
        L.t("getPackageCodePath", new L.C() { public Object get() { return c.getPackageCodePath(); } });
        L.t("getPackageResourcePath", new L.C() { public Object get() { return c.getPackageResourcePath(); } });
        L.t("getFilesDir", new L.C() { public Object get() { return c.getFilesDir(); } });
        L.t("getCacheDir", new L.C() { public Object get() { return c.getCacheDir(); } });
        L.t("getCodeCacheDir", new L.C() { public Object get() { return c.getCodeCacheDir().isDirectory() + " " + c.getCodeCacheDir(); } });
        L.t("getNoBackupFilesDir", new L.C() { public Object get() { return c.getNoBackupFilesDir(); } });
        L.t("getDataDir", new L.C() { public Object get() { return c.getDataDir(); } });
        L.t("getExternalFilesDir", new L.C() { public Object get() { return c.getExternalFilesDir(null); } });
        L.t("getExternalFilesDir(Pictures)", new L.C() { public Object get() { return c.getExternalFilesDir("Pictures"); } });
        L.t("getExternalCacheDir", new L.C() { public Object get() { return c.getExternalCacheDir(); } });
        L.t("getExternalFilesDirs.len", new L.C() { public Object get() { return c.getExternalFilesDirs(null).length >= 1; } });
        L.t("getExternalCacheDirs[0]", new L.C() { public Object get() { return c.getExternalCacheDirs()[0]; } });
        L.t("getExternalMediaDirs[0]", new L.C() { public Object get() { return c.getExternalMediaDirs()[0]; } });
        L.t("getObbDir", new L.C() { public Object get() { return c.getObbDir(); } });
        L.t("getDir", new L.C() { public Object get() { return c.getDir("d1", 0); } });
        L.t("getDatabasePath", new L.C() { public Object get() { return c.getDatabasePath("x.db"); } });
        L.t("getFileStreamPath", new L.C() { public Object get() { return c.getFileStreamPath("x"); } });
        L.t("openFileInput(missing)", new L.C() { public Object get() throws Exception { return c.openFileInput("nope"); } });
        L.t("openFileOutput(a/b)", new L.C() { public Object get() throws Exception { return c.openFileOutput("a/b", 0); } });
        L.t("openFileOutput(MODE_WORLD_READABLE)", new L.C() { public Object get() throws Exception { c.openFileOutput("wr", Context.MODE_WORLD_READABLE).close(); return "ok"; } });
        L.t("getSharedPreferences(MODE_WORLD_READABLE)", new L.C() { public Object get() { c.getSharedPreferences("wr", Context.MODE_WORLD_READABLE); return "ok"; } });
        L.t("deProtected", new L.C() { public Object get() { Context d = c.createDeviceProtectedStorageContext(); return d.isDeviceProtectedStorage() + " " + d.getFilesDir() + " " + c.isDeviceProtectedStorage(); } });
        L.t("moveSharedPreferencesFrom", new L.C() { public Object get() { c.getSharedPreferences("mv", 0).edit().putInt("a", 1).commit(); Context d = c.createDeviceProtectedStorageContext(); boolean r = d.moveSharedPreferencesFrom(c, "mv"); return r + " " + d.getSharedPreferences("mv", 0).getInt("a", 0); } });
        L.t("deleteSharedPreferences", new L.C() { public Object get() { c.getSharedPreferences("del", 0).edit().putInt("a", 1).commit(); return c.deleteSharedPreferences("del") + " " + c.getSharedPreferences("del", 0).getInt("a", 0); } });
        L.t("appCtx.class", new L.C() { public Object get() { return L.cls(a) + " same=" + (a == c.getApplication()) + " self=" + (a.getApplicationContext() == a); } });
        L.t("baseContext.class", new L.C() { public Object get() { return L.cls(c.getBaseContext()); } });
        L.t("appCtx.resources!=activity", new L.C() { public Object get() { return a.getResources() != c.getResources(); } });
        L.t("getMainLooper", new L.C() { public Object get() { return c.getMainLooper() == android.os.Looper.getMainLooper(); } });
        L.t("getMainExecutor", new L.C() { public Object get() { return c.getMainExecutor() != null; } });
        L.t("isRestricted", new L.C() { public Object get() { return c.isRestricted(); } });
        L.t("getWallpaperDesiredMinimumWidth>0", new L.C() { public Object get() { return a.getWallpaperDesiredMinimumWidth() > 0; } });

        Class<?>[] services = { android.app.ActivityManager.class, android.app.AlarmManager.class, android.app.NotificationManager.class, android.app.job.JobScheduler.class, android.app.DownloadManager.class,
            android.app.KeyguardManager.class, android.app.SearchManager.class, android.app.UiModeManager.class, android.app.WallpaperManager.class, android.app.usage.UsageStatsManager.class, android.app.usage.StorageStatsManager.class,
            android.app.usage.NetworkStatsManager.class, android.app.admin.DevicePolicyManager.class, android.accounts.AccountManager.class, android.appwidget.AppWidgetManager.class, android.media.AudioManager.class,
            android.media.MediaRouter.class, android.media.projection.MediaProjectionManager.class, android.media.session.MediaSessionManager.class, android.media.midi.MidiManager.class, android.media.tv.TvInputManager.class,
            android.net.ConnectivityManager.class, android.net.wifi.WifiManager.class, android.net.wifi.p2p.WifiP2pManager.class, android.net.wifi.aware.WifiAwareManager.class, android.net.wifi.rtt.WifiRttManager.class, android.net.nsd.NsdManager.class,
            android.net.IpSecManager.class, android.os.BatteryManager.class, android.os.DropBoxManager.class, android.os.PowerManager.class, android.os.Vibrator.class, android.os.UserManager.class, android.os.HardwarePropertiesManager.class,
            android.os.storage.StorageManager.class, android.os.health.SystemHealthManager.class, android.hardware.SensorManager.class, android.hardware.ConsumerIrManager.class, android.hardware.display.DisplayManager.class,
            android.hardware.input.InputManager.class, android.hardware.usb.UsbManager.class, android.hardware.camera2.CameraManager.class, android.hardware.fingerprint.FingerprintManager.class, android.hardware.biometrics.BiometricManager.class,
            android.bluetooth.BluetoothManager.class, android.location.LocationManager.class, android.nfc.NfcManager.class, android.print.PrintManager.class, android.telephony.TelephonyManager.class, android.telephony.SubscriptionManager.class,
            android.telephony.CarrierConfigManager.class, android.telephony.euicc.EuiccManager.class, android.telecom.TelecomManager.class, android.content.ClipboardManager.class, android.content.RestrictionsManager.class,
            android.content.pm.LauncherApps.class, android.content.pm.ShortcutManager.class, android.content.pm.CrossProfileApps.class, android.view.WindowManager.class, android.view.LayoutInflater.class, android.view.accessibility.AccessibilityManager.class,
            android.view.accessibility.CaptioningManager.class, android.view.inputmethod.InputMethodManager.class, android.view.textclassifier.TextClassificationManager.class, android.view.textservice.TextServicesManager.class,
            android.view.autofill.AutofillManager.class, android.app.role.RoleManager.class, android.companion.CompanionDeviceManager.class };
        for (final Class<?> k : services) {
            L.t("getSystemService(" + k.getSimpleName() + ")", new L.C() { public Object get() {
                String n = c.getSystemServiceName(k);
                Object o = c.getSystemService(k);
                return (n == null ? "noName" : n) + " " + (o == null ? "null" : "obj") + " byName=" + (n != null && c.getSystemService(n) != null) + " app=" + (c.getApplicationContext().getSystemService(k) != null);
            } });
        }

        L.t("createPackageContext(android)", new L.C() { public Object get() throws Exception { Context p = c.createPackageContext("android", 0); return p.getPackageName() + " res=" + p.getString(android.R.string.ok).length(); } });
        L.t("createPackageContext(nope)", new L.C() { public Object get() throws Exception { return c.createPackageContext("no.such.pkg", 0); } });
        L.t("createPackageContext(self)", new L.C() { public Object get() throws Exception {
            Context p = c.createPackageContext(c.getPackageName(), 0); return p.getString(R.string.app_name) + " appctx=" + L.cls(p.getApplicationContext()) + " cl=" + (p.getClassLoader() == c.getClassLoader()); } });
        L.t("createPackageContext(self,CODE)", new L.C() { public Object get() throws Exception {
            Context p = c.createPackageContext(c.getPackageName(), Context.CONTEXT_INCLUDE_CODE | Context.CONTEXT_IGNORE_SECURITY); return p.getClassLoader().loadClass("jbr.ctxdiff.P").getSimpleName(); } });
        L.t("createContextForSplit(nope)", new L.C() { public Object get() throws Exception { return c.createContextForSplit("nope"); } });
        L.t("createContextForSplit(ccc_feature)", new L.C() { public Object get() throws Exception { Context p = c.createContextForSplit("ccc_feature"); return p.getClassLoader().loadClass("jbr.ctxsplit.Feature").getSimpleName(); } });
        L.t("createDisplayContext", new L.C() { public Object get() { android.view.Display d = ((android.view.WindowManager) c.getSystemService("window")).getDefaultDisplay(); return c.createDisplayContext(d).getResources().getDisplayMetrics().densityDpi > 0; } });
        L.t("checkSelfPermission(INTERNET)", new L.C() { public Object get() { return c.checkSelfPermission("android.permission.INTERNET"); } });
        L.t("checkSelfPermission(CAMERA)", new L.C() { public Object get() { return c.checkSelfPermission("android.permission.CAMERA"); } });
        L.t("checkSelfPermission(undeclared)", new L.C() { public Object get() { return c.checkSelfPermission("android.permission.READ_CONTACTS"); } });
        L.t("checkSelfPermission(unknown)", new L.C() { public Object get() { return c.checkSelfPermission("x.y.Z"); } });
        L.t("checkSelfPermission(own)", new L.C() { public Object get() { return c.checkSelfPermission("jbr.ctxdiff.PERM"); } });
        L.t("checkSelfPermission(null)", new L.C() { public Object get() { return c.checkSelfPermission(null); } });
        L.t("checkCallingPermission", new L.C() { public Object get() { return c.checkCallingPermission("android.permission.INTERNET"); } });
        L.t("checkCallingOrSelfPermission", new L.C() { public Object get() { return c.checkCallingOrSelfPermission("android.permission.INTERNET"); } });
        L.v("enforceCallingPermission", new L.V() { public void run() { c.enforceCallingPermission("android.permission.INTERNET", "m"); } });
        L.v("enforcePermission(denied)", new L.V() { public void run() { c.enforcePermission("x.y.Z", android.os.Process.myPid(), android.os.Process.myUid(), "m"); } });
        L.t("checkUriPermission(own)", new L.C() { public Object get() { return c.checkUriPermission(android.net.Uri.parse("content://jbr.ctxdiff.p/a"), android.os.Process.myPid(), android.os.Process.myUid(), 1); } });
    }

    private static String drawable(Drawable d) {
        if (d == null) return "null";
        String r = d.getClass().getSimpleName() + " " + d.getIntrinsicWidth() + "x" + d.getIntrinsicHeight() + " stateful=" + d.isStateful();
        if (d instanceof LayerDrawable) r += " layers=" + ((LayerDrawable) d).getNumberOfLayers();
        return r;
    }

    /** a context with a fixed density and locale, so px values and strings are the same on both devices */
    static Context fixed(Context c, String lang) {
        Configuration cf = new Configuration(c.getResources().getConfiguration());
        cf.densityDpi = 160;
        cf.fontScale = 1f;
        cf.uiMode = (cf.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) | Configuration.UI_MODE_NIGHT_NO;
        cf.setLocale(new Locale(lang));
        Context r = c.createConfigurationContext(cf);
        r.setTheme(android.R.style.Theme_Material_Light);
        return r;
    }

    static void resources(final Main c) throws Throwable {
        final Context f = fixed(c, "en");
        final Resources r = f.getResources();
        L.t("fixed.density", new L.C() { public Object get() { DisplayMetrics m = r.getDisplayMetrics(); return m.densityDpi + " " + m.density + " " + m.scaledDensity; } });
        final String[][] ids = { { "app_name", "string", "jbr.ctxdiff" }, { "string/app_name", null, "jbr.ctxdiff" }, { "jbr.ctxdiff:string/app_name", null, null }, { "ok", "string", "android" }, { "android:string/ok", null, null },
            { "nope", "string", "jbr.ctxdiff" }, { "app_name", "nope", "jbr.ctxdiff" }, { "app_name", "string", "nope" }, { "vec", "drawable", "jbr.ctxdiff" }, { "tagid", "id", "jbr.ctxdiff" }, { "adaptive", "drawable", "jbr.ctxdiff" },
            { "fam", "xml", "jbr.ctxdiff" }, { "status_bar_height", "dimen", "android" }, { "navigation_bar_height", "dimen", "android" }, { "config_showNavigationBar", "bool", "android" }, { "colorPrimary", "attr", "android" },
            { "textAppearanceHeadline6", "attr", "android" }, { "T.Child", "style", "jbr.ctxdiff" } };
        for (final String[] i : ids) L.t("getIdentifier(" + i[0] + "," + i[1] + "," + i[2] + ")!=0", new L.C() { public Object get() { return r.getIdentifier(i[0], i[1], i[2]) != 0; } });
        L.t("getIdentifier(null)", new L.C() { public Object get() { return r.getIdentifier(null, null, null); } });
        L.t("getResourceName", new L.C() { public Object get() { return r.getResourceName(R.string.app_name) + " " + r.getResourceEntryName(R.string.app_name) + " " + r.getResourceTypeName(R.string.app_name) + " " + r.getResourcePackageName(R.string.app_name); } });
        L.t("getResourceName(vec)", new L.C() { public Object get() { return r.getResourceName(R.drawable.vec) + " " + r.getResourceName(R.xml.fam) + " " + r.getResourceName(R.style.T_Child); } });
        L.t("getResourceName(0)", new L.C() { public Object get() { return r.getResourceName(0); } });
        L.t("getString(0)", new L.C() { public Object get() { return r.getString(0); } });
        L.t("getString(0x7f7f0000)", new L.C() { public Object get() { return r.getString(0x7f7f0000); } });
        L.t("getDrawable(0)", new L.C() { public Object get() { return f.getDrawable(0); } });
        L.t("getColor(0)", new L.C() { public Object get() { return r.getColor(0, null); } });
        L.t("getLayout(string id)", new L.C() { public Object get() { return r.getLayout(R.string.app_name); } });
        L.t("getDimension(string id)", new L.C() { public Object get() { return r.getDimension(R.string.app_name); } });
        L.t("getColor(string id)", new L.C() { public Object get() { return r.getColor(R.string.app_name, null); } });
        L.t("getString", new L.C() { public Object get() { return r.getString(R.string.app_name) + "|" + r.getString(R.string.ref) + "|" + r.getString(R.string.fmt, 5, "x"); } });
        L.t("getString(esc)", new L.C() { public Object get() { return "[" + r.getString(R.string.esc) + "]"; } });
        L.t("getText(html)", new L.C() { public Object get() { CharSequence s = r.getText(R.string.html); return s + " spans=" + (s instanceof android.text.Spanned ? ((android.text.Spanned) s).getSpans(0, s.length(), Object.class).length : -1); } });
        for (final String lang : new String[] { "en", "fr", "ru", "ar", "ja" }) L.t("plurals(" + lang + ")", new L.C() { public Object get() {
            Resources x = fixed(c, lang).getResources(); StringBuilder b = new StringBuilder(); for (int n : new int[] { 0, 1, 2, 3, 5, 11, 21, 100, 1000000 }) b.append(x.getQuantityString(R.plurals.things, n, n)).append(';'); return b; } });
        L.t("getString(fr ctx)", new L.C() { public Object get() { return fixed(c, "fr").getString(R.string.app_name) + "|" + fixed(c, "de").getString(R.string.app_name); } });
        L.t("getString(night ctx)", new L.C() { public Object get() { Configuration cf = new Configuration(r.getConfiguration()); cf.uiMode = (cf.uiMode & ~Configuration.UI_MODE_NIGHT_MASK) | Configuration.UI_MODE_NIGHT_YES;
            Context n = c.createConfigurationContext(cf); return Integer.toHexString(n.getColor(R.color.c1)) + " " + Integer.toHexString(f.getColor(R.color.c1)); } });
        L.t("getStringArray", new L.C() { public Object get() { return r.getStringArray(R.array.arr); } });
        L.t("getTextArray", new L.C() { public Object get() { return r.getTextArray(R.array.arr); } });
        L.t("getIntArray", new L.C() { public Object get() { return r.getIntArray(R.array.iarr); } });
        L.t("obtainTypedArray(mixed)", new L.C() { public Object get() {
            TypedArray t = r.obtainTypedArray(R.array.mixed); StringBuilder b = new StringBuilder("len=" + t.length());
            for (int i = 0; i < t.length(); i++) { TypedValue v = t.peekValue(i); b.append(" ").append(v == null ? "-" : String.valueOf(v.type)).append(':').append(t.getType(i)); }
            t.recycle(); return b; } });
        L.t("integer/bool", new L.C() { public Object get() { return r.getInteger(R.integer.seven) + " " + r.getBoolean(R.bool.yes); } });
        L.t("dimens", new L.C() { public Object get() { return r.getDimension(R.dimen.d1) + " " + r.getDimension(R.dimen.d2) + " " + r.getDimension(R.dimen.d3) + " " + r.getDimensionPixelSize(R.dimen.d4) + " " + r.getDimensionPixelOffset(R.dimen.d4); } });
        L.t("fraction", new L.C() { public Object get() { return r.getFraction(R.fraction.fr1, 200, 400) + " " + r.getFraction(R.fraction.fr2, 200, 400); } });
        L.t("getFloat", new L.C() { public Object get() { return r.getFloat(R.dimen.fl); } });
        L.t("getValue(color)", new L.C() { public Object get() { TypedValue v = new TypedValue(); r.getValue(R.color.c1, v, true); return v.type + " " + Integer.toHexString(v.data); } });
        L.t("getValue(drawable).string", new L.C() { public Object get() { TypedValue v = new TypedValue(); r.getValue(R.drawable.vec, v, true); return v.string; } });
        L.t("openRawResource", new L.C() { public Object get() throws Exception { return line(r.openRawResource(R.raw.text)); } });
        L.t("openRawResourceFd", new L.C() { public Object get() throws Exception { return r.openRawResourceFd(R.raw.text).getLength(); } });
        L.t("getXml", new L.C() { public Object get() throws Exception { XmlResourceParser p = r.getXml(R.xml.paths); StringBuilder b = new StringBuilder(); int e;
            while ((e = p.next()) != 1) { if (e == 2) { b.append('<').append(p.getName()); for (int i = 0; i < p.getAttributeCount(); i++) b.append(' ').append(p.getAttributeName(i)).append('=').append(p.getAttributeValue(i).startsWith("@") ? "@ref" : p.getAttributeValue(i)); b.append('>'); } else if (e == 4) b.append(p.getText()); }
            return b; } });
        final int[] ds = { R.drawable.vec, R.drawable.adaptive, R.drawable.layers, R.drawable.ripple, R.drawable.shape, R.drawable.inset, R.drawable.states, R.drawable.avd, R.drawable.bmp,
            android.R.drawable.sym_def_app_icon, android.R.drawable.ic_dialog_info };
        for (final int id : ds) L.t("getDrawable(" + r.getResourceEntryName(id) + ")", new L.C() { public Object get() { return drawable(f.getDrawable(id)); } });
        L.t("getDrawableForDensity", new L.C() { public Object get() { return drawable(r.getDrawableForDensity(R.drawable.vec, 320, null)); } });
        L.t("getColorStateList(sel)", new L.C() { public Object get() { ColorStateList s = f.getColorStateList(R.color.sel); return Integer.toHexString(s.getDefaultColor()) + " " + Integer.toHexString(s.getColorForState(new int[] { -android.R.attr.state_enabled }, 0)) + " " + s.isStateful(); } });
        L.t("getFont", new L.C() { public Object get() { android.graphics.Typeface t = r.getFont(R.xml.fam); android.graphics.Paint p = new android.graphics.Paint(); p.setTextSize(100); p.setTypeface(t); return "mono=" + (p.measureText("i") == p.measureText("W")); } });
        L.t("getFont(ttf)", new L.C() { public Object get() { android.graphics.Paint p = new android.graphics.Paint(); p.setTextSize(100); p.setTypeface(r.getFont(R.raw.monof)); return "mono=" + (p.measureText("i") == p.measureText("W")); } });
        L.t("assets.list", new L.C() { public Object get() throws Exception { java.util.List<String> l = java.util.Arrays.asList(r.getAssets().list("")); return "base=" + l.contains("base_asset.txt") + " split=" + l.contains("split_asset.txt") + " dir=" + java.util.Arrays.toString(r.getAssets().list("dir")) + " sub=" + java.util.Arrays.toString(r.getAssets().list("dir/sub")) + " missing=" + r.getAssets().list("nope").length; } });
        L.t("assets.open(base)", new L.C() { public Object get() throws Exception { return line(r.getAssets().open("base_asset.txt")); } });
        L.t("assets.open(missing)", new L.C() { public Object get() throws Exception { return r.getAssets().open("nope"); } });
        L.t("assets.openFd", new L.C() { public Object get() throws Exception { return r.getAssets().openFd("base_asset.txt").getLength(); } });
        L.t("assets.open(dir)", new L.C() { public Object get() throws Exception { return r.getAssets().open("dir"); } });
        L.t("assets.getLocales has fr", new L.C() { public Object get() { return java.util.Arrays.asList(r.getAssets().getLocales()).contains("fr"); } });
        L.t("Resources.getSystem.getString(ok)", new L.C() { public Object get() { return Resources.getSystem().getString(android.R.string.ok).length() > 0; } });
        L.m("inflate(all)", new L.C() { public Object get() {
            View v = LayoutInflater.from(f).inflate(R.layout.all, null); return "children=" + ((ViewGroup) v).getChildCount(); } });
        L.m("inflate(all).values", new L.C() { public Object get() {
            ViewGroup v = (ViewGroup) LayoutInflater.from(f).inflate(R.layout.all, null);
            TextView tv = (TextView) v.findViewById(R.id.tv);
            ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) tv.getLayoutParams();
            return "pad=" + v.getPaddingLeft() + "," + v.getPaddingTop() + " margins=" + lp.getMarginStart() + "," + lp.leftMargin + "," + lp.rightMargin + " spacing=" + tv.getLetterSpacing() + " elev=" + tv.getElevation() + " break=" + tv.getBreakStrategy() + " maxLines=" + tv.getMaxLines()
                + " tooltip=" + tv.getTooltipText() + " tn=" + tv.getTransitionName() + " tint=" + (tv.getBackgroundTintList() != null) + " drawableStart=" + (tv.getCompoundDrawablesRelative()[0] != null) + " mono=" + (tv.getPaint().measureText("i") == tv.getPaint().measureText("W")); } });
        L.m("inflate(all).theme", new L.C() { public Object get() {
            ViewGroup v = (ViewGroup) LayoutInflater.from(f).inflate(R.layout.all, null);
            TextView t = (TextView) v.findViewById(R.id.themed);
            return "color=" + Integer.toHexString(t.getCurrentTextColor()) + " ctx=" + L.cls(t.getContext()).replaceAll(".*\\.", ""); } });
        L.m("inflate(all).parts", new L.C() { public Object get() {
            ViewGroup v = (ViewGroup) LayoutInflater.from(f).inflate(R.layout.all, null);
            View fl = v.findViewById(R.id.fl);
            android.view.ViewStub s = (android.view.ViewStub) v.findViewById(R.id.stub);
            View in = s.inflate();
            return "fg=" + (fl.getForeground() != null) + " clip=" + ((ViewGroup) fl).getClipToPadding() + " tag=" + fl.getTag(R.id.tagid) + " inc=" + (v.findViewById(R.id.inc) != null ? v.findViewById(R.id.inc).getVisibility() : -1) + " stubId=" + (in.getId() == R.id.inflated || v.findViewById(R.id.incText) != null)
                + " my=" + ((MyView) v.findViewById(R.id.my)).seen; } });
        L.m("inflate(attachToRoot=false).params", new L.C() { public Object get() { android.widget.FrameLayout p = new android.widget.FrameLayout(f); View v = LayoutInflater.from(f).inflate(R.layout.inc2, p, false); return L.cls(v.getLayoutParams()) + " parent=" + v.getParent(); } });
        L.m("inflate(bad class)", new L.C() { public Object get() throws Exception { return LayoutInflater.from(f).createView("Nope", "android.widget.", null); } });
        L.m("LayoutInflater.getContext/clone", new L.C() { public Object get() { LayoutInflater i = LayoutInflater.from(f); return (i.getContext() == f) + " " + (i.cloneInContext(c).getContext() == c) + " factory2=" + (c.getLayoutInflater().getFactory2() != null); } });
    }

    static String line(InputStream in) throws Exception {
        try { return new BufferedReader(new InputStreamReader(in)).readLine(); } finally { in.close(); }
    }

    static String color(Context c, int attr) {
        TypedValue v = new TypedValue();
        if (!c.getTheme().resolveAttribute(attr, v, true)) return "unresolved";
        return v.type >= TypedValue.TYPE_FIRST_COLOR_INT && v.type <= TypedValue.TYPE_LAST_COLOR_INT ? Integer.toHexString(v.data) : "type" + v.type;
    }

    static void themes(final Main c) throws Throwable {
        final Context f = fixed(c, "en");
        final int[] themes = { 0, android.R.style.Theme_Material, android.R.style.Theme_Material_Light, android.R.style.Theme_DeviceDefault, android.R.style.Theme_DeviceDefault_Light, android.R.style.Theme_DeviceDefault_DayNight, android.R.style.Theme_Holo, R.style.T, R.style.T_Child };
        final int[] attrs = { android.R.attr.colorPrimary, android.R.attr.colorPrimaryDark, android.R.attr.colorAccent, android.R.attr.colorBackground, android.R.attr.textColorPrimary, android.R.attr.colorControlNormal, android.R.attr.colorControlHighlight,
            android.R.attr.colorError, android.R.attr.isLightTheme, android.R.attr.windowLightStatusBar, android.R.attr.statusBarColor, android.R.attr.navigationBarColor, android.R.attr.selectableItemBackgroundBorderless, android.R.attr.actionBarSize,
            android.R.attr.listPreferredItemHeightSmall, android.R.attr.dialogCornerRadius, android.R.attr.textAppearanceSmall, R.attr.themeColor };
        for (final int th : themes) {
            final String name = th == 0 ? "none" : f.getResources().getResourceEntryName(th);
            L.t("resolve(" + name + ")", new L.C() { public Object get() {
                Context x = new ContextThemeWrapper(f.createConfigurationContext(new Configuration()), 0);
                if (th != 0) x.getTheme().applyStyle(th, true);
                StringBuilder b = new StringBuilder();
                for (int a : attrs) { TypedValue v = new TypedValue(); b.append(x.getResources().getResourceEntryName(a)).append('=').append(!x.getTheme().resolveAttribute(a, v, true) ? "-" : v.type >= 28 && v.type <= 31 ? (th == R.style.T || th == R.style.T_Child ? Integer.toHexString(v.data) : "c") : v.type == 18 ? String.valueOf(v.data != 0) : "t" + v.type).append(' '); }
                return b; } });
        }
        L.t("activity.theme", new L.C() { public Object get() { return color(c, android.R.attr.isLightTheme) + " accent=" + (color(c, android.R.attr.colorAccent).length() > 4); } });
        L.t("app.theme", new L.C() { public Object get() { return color(c.getApplicationContext(), android.R.attr.isLightTheme) + " accent=" + (color(c.getApplicationContext(), android.R.attr.colorAccent).length() > 4); } });
        L.t("ContextThemeWrapper.obtainStyledAttributes", new L.C() { public Object get() {
            ContextThemeWrapper x = new ContextThemeWrapper(f, R.style.T);
            TypedArray t = x.obtainStyledAttributes(new int[] { R.attr.themeColor });
            String r = Integer.toHexString(t.getColor(0, 0)) + " def=" + t.getColor(1 < t.length() ? 1 : 0, 0) + " count=" + t.getIndexCount(); t.recycle(); return r; } });
        L.t("obtainStyledAttributes(style)", new L.C() { public Object get() {
            TypedArray t = f.obtainStyledAttributes(R.style.S, R.styleable.Custom); String r = t.getString(R.styleable.Custom_cText) + " " + t.getInt(R.styleable.Custom_cEnum, 0) + " " + t.getInt(R.styleable.Custom_cFlags, 0) + " " + t.hasValueOrEmpty(R.styleable.Custom_android_text); t.recycle(); return r; } });
        L.t("obtainStyledAttributes(defaults)", new L.C() { public Object get() {
            TypedArray t = f.obtainStyledAttributes(null, R.styleable.Custom, 0, 0); String r = t.getString(R.styleable.Custom_cText) + " " + t.getInt(R.styleable.Custom_cEnum, 9) + " " + t.getColor(R.styleable.Custom_cColor, 8) + " " + t.getDimensionPixelSize(R.styleable.Custom_cText, 7) + " " + t.getResourceId(R.styleable.Custom_cColor, 6) + " len=" + t.length() + " idx=" + t.getIndexCount(); t.recycle(); return r; } });
        L.t("obtainStyledAttributes(defStyleRes)", new L.C() { public Object get() { TypedArray t = f.obtainStyledAttributes(null, R.styleable.Custom, 0, R.style.S); String r = t.getString(R.styleable.Custom_cText); t.recycle(); return r; } });
        L.t("TypedArray.getDimensionPixelSize(missing required)", new L.C() { public Object get() { TypedArray t = f.obtainStyledAttributes(null, R.styleable.Custom); try { return t.getLayoutDimension(R.styleable.Custom_cText, "x"); } finally { t.recycle(); } } });
        L.t("TypedArray.double recycle", new L.C() { public Object get() { TypedArray t = f.obtainStyledAttributes(R.styleable.Custom); t.recycle(); t.recycle(); return "ok"; } });
        L.t("theme.getDrawable(themed shape)", new L.C() { public Object get() {
            ContextThemeWrapper x = new ContextThemeWrapper(f, R.style.T);
            android.graphics.Bitmap bm = android.graphics.Bitmap.createBitmap(10, 10, android.graphics.Bitmap.Config.ARGB_8888);
            Drawable d = x.getDrawable(R.drawable.shape); d.setBounds(0, 0, 10, 10); d.draw(new android.graphics.Canvas(bm)); return Integer.toHexString(bm.getPixel(5, 5)) + " canApply=" + d.canApplyTheme(); } });
        L.t("resources.getDrawable(themed, no theme)", new L.C() { public Object get() { return drawable(f.getResources().getDrawable(R.drawable.shape, null)); } });
        L.t("theme.setTo/rebase", new L.C() { public Object get() { Resources.Theme t = f.getResources().newTheme(); t.setTo(new ContextThemeWrapper(f, R.style.T).getTheme()); TypedValue v = new TypedValue(); t.resolveAttribute(R.attr.themeColor, v, true); t.rebase(); return Integer.toHexString(v.data); } });
        L.t("theme.applyStyle(force=false)", new L.C() { public Object get() { Context x = new ContextThemeWrapper(f, R.style.T); x.getTheme().applyStyle(R.style.Overlay, false); String a = color(x, android.R.attr.colorAccent); x.getTheme().applyStyle(R.style.Overlay, true); return a + " " + color(x, android.R.attr.colorAccent); } });
        L.t("context.setTheme after use", new L.C() { public Object get() { Context x = new ContextThemeWrapper(f, R.style.T); String a = color(x, android.R.attr.colorAccent); x.setTheme(R.style.T_Child); return a + " " + color(x, android.R.attr.colorAccent); } });
        L.t("applyOverrideConfiguration", new L.C() { public Object get() {
            ContextThemeWrapper x = new ContextThemeWrapper(c.getApplicationContext(), R.style.T); Configuration o = new Configuration(); o.fontScale = 2f; o.setLocale(Locale.FRANCE); x.applyOverrideConfiguration(o);
            return x.getResources().getConfiguration().fontScale + " " + x.getString(R.string.app_name); } });
    }

    static void configuration(final Main c) throws Throwable {
        final Configuration cf = c.getResources().getConfiguration();
        L.t("screen dp>0", new L.C() { public Object get() { return (cf.screenWidthDp > 0) + " " + (cf.screenHeightDp > 0) + " " + (cf.smallestScreenWidthDp > 0) + " densityDpi=" + (cf.densityDpi == c.getResources().getDisplayMetrics().densityDpi); } });
        L.t("uiMode/orientation/layoutDir", new L.C() { public Object get() { return "type=" + (cf.uiMode & Configuration.UI_MODE_TYPE_MASK) + " night=" + (cf.uiMode & Configuration.UI_MODE_NIGHT_MASK) + " orient=" + cf.orientation + " ld=" + cf.getLayoutDirection(); } });
        L.t("touch/keyboard", new L.C() { public Object get() { return cf.touchscreen + " " + cf.keyboard + " " + cf.navigation; } });
        L.t("isScreenRound/wideGamut/hdr", new L.C() { public Object get() { return cf.isScreenRound() + " " + cf.isScreenWideColorGamut() + " " + cf.isScreenHdr(); } });
        L.t("getLocales", new L.C() { public Object get() { return cf.getLocales().size() > 0 && cf.getLocales().get(0).equals(cf.locale); } });
        L.t("copy.equals/diff", new L.C() { public Object get() { Configuration x = new Configuration(cf); int d = x.diff(cf); boolean e = x.equals(cf); x.densityDpi++; int d2 = x.diff(cf); x.uiMode ^= 0x30; return d + " " + e + " " + d2 + " " + x.diff(cf) + " " + (x.compareTo(cf) != 0); } });
        L.t("updateFrom(empty)", new L.C() { public Object get() { Configuration x = new Configuration(cf); return x.updateFrom(new Configuration()); } });
        L.t("parcel roundtrip", new L.C() { public Object get() { android.os.Parcel p = android.os.Parcel.obtain(); cf.writeToParcel(p, 0); p.setDataPosition(0); Configuration x = Configuration.CREATOR.createFromParcel(p); p.recycle(); return x.equals(cf) + " " + x.densityDpi + "==" + cf.densityDpi + " locales=" + x.getLocales().size(); } });
        L.t("new Configuration().toString has", new L.C() { public Object get() { Configuration x = new Configuration(); return x.fontScale + " " + x.densityDpi + " " + x.screenWidthDp + " locales=" + x.getLocales().size(); } });
        L.t("createConfigurationContext(densityDpi=320)", new L.C() { public Object get() { Configuration x = new Configuration(); x.densityDpi = 320; Context q = c.createConfigurationContext(x); return q.getResources().getDisplayMetrics().densityDpi + " " + q.getResources().getDimension(R.dimen.d1); } });
        L.t("createConfigurationContext(fontScale)", new L.C() { public Object get() { Configuration x = new Configuration(); x.fontScale = 2f; Context q = c.createConfigurationContext(x); return q.getResources().getDimension(R.dimen.d2) / q.getResources().getDisplayMetrics().density; } });
        L.t("createConfigurationContext.appctx", new L.C() { public Object get() { Context q = c.createConfigurationContext(new Configuration()); return L.cls(q.getApplicationContext()) + " theme=" + color(q, android.R.attr.isLightTheme) + " svc=" + (q.getSystemService("layout_inflater") != null) + " pkg=" + q.getPackageName(); } });
        L.t("Resources.updateConfiguration(copy)", new L.C() { public Object get() { Context q = fixed(c, "en"); Resources x = q.getResources(); Configuration y = new Configuration(x.getConfiguration()); y.setLocale(Locale.FRANCE); x.updateConfiguration(y, x.getDisplayMetrics()); return x.getString(R.string.app_name); } });
        L.t("new Resources(assets)", new L.C() { public Object get() { Resources x = new Resources(c.getAssets(), c.getResources().getDisplayMetrics(), cf); return x.getString(R.string.app_name); } });
    }

    static void splits(final Main c) throws Throwable {
        final PackageManager pm = c.getPackageManager();
        L.t("PackageInfo.splitNames", new L.C() { public Object get() throws Exception { return pm.getPackageInfo(c.getPackageName(), 0).splitNames; } });
        L.t("ApplicationInfo.splitNames", new L.C() { public Object get() throws Exception { return c.getApplicationInfo().splitNames; } });
        L.t("ApplicationInfo.splitSourceDirs.len", new L.C() { public Object get() { String[] s = c.getApplicationInfo().splitSourceDirs; if (s == null) return "null"; int ok = 0; for (String x : s) if (new java.io.File(x).canRead()) ok++; return s.length + " readable=" + ok; } });
        L.t("ApplicationInfo.splitPublicSourceDirs.len", new L.C() { public Object get() { String[] s = c.getApplicationInfo().splitPublicSourceDirs; return s == null ? "null" : "" + s.length; } });
        L.t("pm.getApplicationInfo.splitSourceDirs.len", new L.C() { public Object get() throws Exception { String[] s = pm.getApplicationInfo(c.getPackageName(), 0).splitSourceDirs; return s == null ? "null" : "" + s.length; } });
        L.t("installed.splitSourceDirs.len", new L.C() { public Object get() { for (android.content.pm.ApplicationInfo a : pm.getInstalledApplications(0)) if (a.packageName.equals(c.getPackageName())) return a.splitSourceDirs == null ? "null" : "" + a.splitSourceDirs.length; return "absent"; } });
        L.t("activityInfo.applicationInfo.splitSourceDirs.len", new L.C() { public Object get() throws Exception { String[] s = pm.getActivityInfo(c.getComponentName(), 0).applicationInfo.splitSourceDirs; return s == null ? "null" : "" + s.length; } });
        L.t("assets.open(split_asset)", new L.C() { public Object get() throws Exception { return line(c.getAssets().open("split_asset.txt")); } });
        L.t("string from fr split ctx", new L.C() { public Object get() { return fixed(c, "fr").getString(R.string.app_name); } });
        L.t("Class.forName(feature)", new L.C() { public Object get() throws Exception { return Class.forName("jbr.ctxsplit.Feature").getMethod("name").invoke(null); } });
        L.t("classLoader.loadClass(feature)", new L.C() { public Object get() throws Exception { return c.getClassLoader().loadClass("jbr.ctxsplit.Feature").getSimpleName(); } });
        L.t("getServiceInfo(feature)", new L.C() { public Object get() throws Exception { return pm.getServiceInfo(new android.content.ComponentName(c, "jbr.ctxsplit.FeatureService"), 0).name; } });
        L.t("split manifest meta-data", new L.C() { public Object get() throws Exception { android.os.Bundle b = pm.getApplicationInfo(c.getPackageName(), PackageManager.GET_META_DATA).metaData; return b.get("split.meta"); } });
        L.t("findLibrary(ctx)", new L.C() { public Object get() { String p = ((dalvik.system.BaseDexClassLoader) c.getClassLoader()).findLibrary("ctx"); return p == null ? "null" : new java.io.File(p).getName(); } });
        L.t("nativeLibraryDir has libctx", new L.C() { public Object get() { return new java.io.File(c.getApplicationInfo().nativeLibraryDir, "libctx.so").exists(); } });
        L.t("pm.getResourcesForApplication.split asset", new L.C() { public Object get() throws Exception { return line(pm.getResourcesForApplication(c.getPackageName()).getAssets().open("split_asset.txt")); } });
        L.t("createPackageContext.split asset", new L.C() { public Object get() throws Exception { return line(c.createPackageContext(c.getPackageName(), 0).getAssets().open("split_asset.txt")); } });
    }
}
