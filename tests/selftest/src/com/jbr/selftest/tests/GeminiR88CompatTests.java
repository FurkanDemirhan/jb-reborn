package com.jbr.selftest.tests;

import static com.jbr.selftest.JbrCheck.*;

public class GeminiR88CompatTests {

    private static android.content.Context dummyCtx() {
        return new android.content.ContextWrapper(null) {
            @Override public String getPackageName() { return "android"; }
            @Override public android.content.res.Resources getResources() {
                return android.content.res.Resources.getSystem();
            }
            @Override public android.content.pm.ApplicationInfo getApplicationInfo() {
                return new android.content.pm.ApplicationInfo();
            }
            @Override public Object getSystemService(String name) { return null; }
            @Override public android.content.ContentResolver getContentResolver() { return null; }
        };
    }

    public void testPkg01AppNotification() throws Throwable {
        android.app.Notification.Builder b = new android.app.Notification.Builder(dummyCtx());
        b.setContentTitle("T")
                .setContentText("Body")
                .setSubText("Sub")
                .setContentInfo("Info")
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setShowWhen(false)
                .setUsesChronometer(true)
                .setProgress(100, 42, false);
        android.app.Notification.BigTextStyle big = new android.app.Notification.BigTextStyle(b)
                .setBigContentTitle("BigT")
                .setSummaryText("Sum")
                .bigText("LongBody");
        android.app.Notification n = big.build();
        assertNotNull("n.extras", n.extras);
        assertEquals("EXTRA_TITLE", "T", String.valueOf(n.extras.getCharSequence("android.title")));
        assertEquals("EXTRA_TEXT", "Body", String.valueOf(n.extras.getCharSequence("android.text")));
        assertEquals("EXTRA_SUB_TEXT", "Sub", String.valueOf(n.extras.getCharSequence("android.subText")));
        assertEquals("EXTRA_INFO_TEXT", "Info", String.valueOf(n.extras.getCharSequence("android.infoText")));
        assertEquals("EXTRA_SMALL_ICON", (long) android.R.drawable.ic_dialog_info,
                (long) n.extras.getInt("android.icon"));
        assertFalse("EXTRA_SHOW_WHEN", n.extras.getBoolean("android.showWhen", true));
        assertTrue("EXTRA_SHOW_CHRONOMETER", n.extras.getBoolean("android.showChronometer", false));
        assertEquals("EXTRA_PROGRESS", 42L, (long) n.extras.getInt("android.progress"));
        assertEquals("EXTRA_PROGRESS_MAX", 100L, (long) n.extras.getInt("android.progressMax"));
        assertEquals("EXTRA_BIG_TEXT", "LongBody", String.valueOf(n.extras.getCharSequence("android.bigText")));
        assertEquals("EXTRA_TITLE_BIG", "BigT", String.valueOf(n.extras.getCharSequence("android.title.big")));
        assertEquals("EXTRA_SUMMARY_TEXT", "Sum", String.valueOf(n.extras.getCharSequence("android.summaryText")));
        assertTrue("EXTRA_TEMPLATE", String.valueOf(n.extras.getString("android.template")).endsWith("BigTextStyle"));

        android.app.Notification.WearableExtender we = new android.app.Notification.WearableExtender();
        assertSame("WearableExtender.extend", b, we.extend(b));
        android.app.Notification.CarExtender ce = new android.app.Notification.CarExtender();
        assertSame("CarExtender.extend", b, ce.extend(b));

        android.app.Notification.Action act = new android.app.Notification.Action(0, "Go", null);
        android.app.Notification.WearableExtender.class.getMethod("addAction", android.app.Notification.Action.class)
                .invoke(we, act);
        java.util.List<?> acts = (java.util.List<?>) android.app.Notification.WearableExtender.class
                .getMethod("getActions").invoke(we);
        assertEquals("WearableExtender.getActions size", 1L, (long) acts.size());
        assertNotNull("Action.getDataOnlyRemoteInputs",
                android.app.Notification.Action.class.getMethod("getDataOnlyRemoteInputs"));
        assertNotNull("NotificationManager.getActiveNotifications",
                android.app.NotificationManager.class.getMethod("getActiveNotifications"));
    }

    public void testPkg02AppFragment() throws Throwable {
        Class<?> fmImpl = Class.forName("android.app.FragmentManagerImpl");
        assertNotNull("registerFragmentLifecycleCallbacks",
                fmImpl.getDeclaredMethod("registerFragmentLifecycleCallbacks",
                        android.app.FragmentManager.FragmentLifecycleCallbacks.class, boolean.class));
        assertNotNull("unregisterFragmentLifecycleCallbacks",
                fmImpl.getDeclaredMethod("unregisterFragmentLifecycleCallbacks",
                        android.app.FragmentManager.FragmentLifecycleCallbacks.class));
        android.app.Fragment f = new android.app.Fragment() {};
        assertTrue("getAllowEnterTransitionOverlap default",
                ((Boolean) android.app.Fragment.class.getMethod("getAllowEnterTransitionOverlap").invoke(f)).booleanValue());
        assertTrue("getAllowReturnTransitionOverlap default",
                ((Boolean) android.app.Fragment.class.getMethod("getAllowReturnTransitionOverlap").invoke(f)).booleanValue());
        android.app.Fragment.class.getMethod("setAllowEnterTransitionOverlap", boolean.class).invoke(f, false);
        assertFalse("getAllowEnterTransitionOverlap false",
                ((Boolean) android.app.Fragment.class.getMethod("getAllowEnterTransitionOverlap").invoke(f)).booleanValue());
        assertNotNull("Fragment.onInflate(Context,...)",
                android.app.Fragment.class.getMethod("onInflate", android.content.Context.class,
                        android.util.AttributeSet.class, android.os.Bundle.class));
        assertNotNull("FragmentTransaction.runOnCommit",
                android.app.FragmentTransaction.class.getMethod("runOnCommit", Runnable.class));
        assertNotNull("FragmentTransaction.setPrimaryNavigationFragment",
                android.app.FragmentTransaction.class.getMethod("setPrimaryNavigationFragment", android.app.Fragment.class));
    }

    public void testPkg03AppCore() throws Throwable {
        assertNotNull("ActionBarImpl.setHomeAsUpIndicator",
                Class.forName("com.android.internal.app.ActionBarImpl").getMethod("setHomeAsUpIndicator",
                        android.graphics.drawable.Drawable.class));
        assertNotNull("Activity.setShowWhenLocked",
                android.app.Activity.class.getMethod("setShowWhenLocked", boolean.class));
        assertNotNull("DownloadManager.addCompletedDownload 9-arg",
                android.app.DownloadManager.class.getMethod("addCompletedDownload",
                        String.class, String.class, boolean.class, String.class, String.class,
                        long.class, boolean.class, android.net.Uri.class, android.net.Uri.class));
        assertNotNull("Instrumentation.getProcessName",
                android.app.Instrumentation.class.getMethod("getProcessName"));
        assertNotNull("KeyguardManager.createConfirmDeviceCredentialIntent",
                android.app.KeyguardManager.class.getMethod("createConfirmDeviceCredentialIntent",
                        CharSequence.class, CharSequence.class));
        assertEquals("WallpaperManager.FLAG_SYSTEM", 1L,
                (long) android.app.WallpaperManager.class.getField("FLAG_SYSTEM").getInt(null));
        assertEquals("WallpaperManager.FLAG_LOCK", 2L,
                (long) android.app.WallpaperManager.class.getField("FLAG_LOCK").getInt(null));
        assertNotNull("WallpaperInfo.loadContextDescription",
                android.app.WallpaperInfo.class.getMethod("loadContextDescription", android.content.pm.PackageManager.class));
        android.app.ActivityOptions opts = android.app.ActivityOptions.makeBasic();
        android.graphics.Rect r = new android.graphics.Rect(1, 2, 3, 4);
        android.app.ActivityOptions.class.getMethod("setLaunchBounds", android.graphics.Rect.class).invoke(opts, r);
        assertEquals("ActivityOptions.getLaunchBounds", r,
                android.app.ActivityOptions.class.getMethod("getLaunchBounds").invoke(opts));
    }

    public void testPkg04AppBackup() throws Throwable {
        assertNotNull("BackupAgent.onRestore(long)",
                android.app.backup.BackupAgent.class.getMethod("onRestore",
                        android.app.backup.BackupDataInput.class, long.class, android.os.ParcelFileDescriptor.class));
        assertNotNull("BackupDataOutput.getQuota",
                android.app.backup.BackupDataOutput.class.getMethod("getQuota"));
        assertNotNull("FullBackupDataOutput.getQuota",
                android.app.backup.FullBackupDataOutput.class.getMethod("getQuota"));
    }

    public void testPkg05AppJob() throws Throwable {
        Class<?> jiCls = Class.forName("android.app.job.JobInfo");
        assertEquals("JobInfo.getMinPeriodMillis", 900000L,
                ((Long) jiCls.getMethod("getMinPeriodMillis").invoke(null)).longValue());
        assertEquals("JobInfo.getMinFlexMillis", 300000L,
                ((Long) jiCls.getMethod("getMinFlexMillis").invoke(null)).longValue());
        Class<?> jbCls = Class.forName("android.app.job.JobInfo$Builder");
        Object jb = jbCls.getConstructor(int.class, android.content.ComponentName.class)
                .newInstance(7, new android.content.ComponentName("a", "b"));
        android.content.ClipData cd = android.content.ClipData.newPlainText("l", "t");
        jbCls.getMethod("setClipData", android.content.ClipData.class, int.class).invoke(jb, cd, 1);
        Object ji = jbCls.getMethod("build").invoke(jb);
        assertSame("JobInfo.getClipData", cd, jiCls.getMethod("getClipData").invoke(ji));
        assertEquals("JobInfo.getClipGrantFlags", 1L,
                ((Integer) jiCls.getMethod("getClipGrantFlags").invoke(ji)).longValue());
        assertNotNull("JobInfo.getRequiredNetwork", jiCls.getMethod("getRequiredNetwork"));
        Class<?> jpCls = Class.forName("android.app.job.JobParameters");
        assertNotNull("JobParameters.getClipData", jpCls.getMethod("getClipData"));
        assertNotNull("JobParameters.getClipGrantFlags", jpCls.getMethod("getClipGrantFlags"));
    }

    public void testPkg06AppWidget() throws Throwable {
        assertNotNull("AppWidgetHost.startAppWidgetConfigureActivityForResult",
                android.appwidget.AppWidgetHost.class.getMethod("startAppWidgetConfigureActivityForResult",
                        android.app.Activity.class, int.class, int.class, int.class, android.os.Bundle.class));
        assertNotNull("AppWidgetManager.getInstalledProvidersForPackage",
                android.appwidget.AppWidgetManager.class.getMethod("getInstalledProvidersForPackage",
                        String.class, android.os.UserHandle.class));
        assertNotNull("AppWidgetManager.getInstalledProvidersForProfile",
                android.appwidget.AppWidgetManager.class.getMethod("getInstalledProvidersForProfile",
                        android.os.UserHandle.class));
        android.appwidget.AppWidgetProviderInfo info = new android.appwidget.AppWidgetProviderInfo();
        info.label = "  MyWidget  ";
        assertNotNull("AppWidgetProviderInfo.getProfile",
                android.appwidget.AppWidgetProviderInfo.class.getMethod("getProfile").invoke(info));
        assertEquals("AppWidgetProviderInfo.loadLabel", "MyWidget",
                android.appwidget.AppWidgetProviderInfo.class.getMethod("loadLabel",
                        android.content.pm.PackageManager.class).invoke(info, new Object[]{null}));
    }

    public void testPkg07AccessibilityService() throws Throwable {
        assertNotNull("AccessibilityService.findFocus",
                android.accessibilityservice.AccessibilityService.class.getMethod("findFocus", int.class));
        assertNotNull("AccessibilityService.getAccessibilityButtonController",
                android.accessibilityservice.AccessibilityService.class.getMethod("getAccessibilityButtonController"));
        assertNotNull("AccessibilityService.getFingerprintGestureController",
                android.accessibilityservice.AccessibilityService.class.getMethod("getFingerprintGestureController"));
        Class<?> asiCls = android.accessibilityservice.AccessibilityServiceInfo.class;
        assertEquals("CAPABILITY_CAN_RETRIEVE_WINDOW_CONTENT", 1L,
                (long) asiCls.getField("CAPABILITY_CAN_RETRIEVE_WINDOW_CONTENT").getInt(null));
        assertEquals("capabilityToString(1)", "CAPABILITY_CAN_RETRIEVE_WINDOW_CONTENT",
                asiCls.getMethod("capabilityToString", int.class).invoke(null, 1));
        android.accessibilityservice.AccessibilityServiceInfo asi = new android.accessibilityservice.AccessibilityServiceInfo();
        asiCls.getMethod("setInteractiveUiTimeoutMillis", int.class).invoke(asi, 2500);
        assertEquals("getInteractiveUiTimeoutMillis", 2500L,
                ((Integer) asiCls.getMethod("getInteractiveUiTimeoutMillis").invoke(asi)).longValue());
    }

    public void testPkg08Accounts() throws Throwable {
        assertNotNull("AccountManager.removeAccount 4-arg",
                android.accounts.AccountManager.class.getMethod("removeAccount",
                        android.accounts.Account.class, android.app.Activity.class,
                        android.accounts.AccountManagerCallback.class, android.os.Handler.class));
        assertNotNull("AccountManager.getAccountVisibility",
                android.accounts.AccountManager.class.getMethod("getAccountVisibility",
                        android.accounts.Account.class, String.class));
        android.content.Intent i = (android.content.Intent) android.accounts.AccountManager.class
                .getMethod("newChooseAccountIntent", android.accounts.Account.class, java.util.List.class,
                        String[].class, String.class, String.class, String[].class, android.os.Bundle.class)
                .invoke(null, null, null, new String[]{"com.test"}, null, null, null, null);
        assertNotNull("AccountManager.newChooseAccountIntent 7-arg", i);
    }

    public void testPkg09Animation() throws Throwable {
        android.animation.ValueAnimator va = android.animation.ValueAnimator.ofFloat(0f, 1f);
        va.setDuration(1000L);
        final boolean[] events = new boolean[2];
        android.animation.Animator.AnimatorPauseListener pl = new android.animation.Animator.AnimatorPauseListener() {
            @Override public void onAnimationPause(android.animation.Animator a) { events[0] = true; }
            @Override public void onAnimationResume(android.animation.Animator a) { events[1] = true; }
        };
        va.addPauseListener(pl);
        va.pause();
        assertTrue("Animator.isPaused", va.isPaused());
        assertTrue("onAnimationPause fired", events[0]);
        va.resume();
        assertFalse("Animator.isPaused after resume", va.isPaused());
        assertTrue("onAnimationResume fired", events[1]);
        assertEquals("getTotalDuration", 1000L,
                ((Long) android.animation.Animator.class.getMethod("getTotalDuration").invoke(va)).longValue());
        android.animation.ValueAnimator.class.getMethod("setCurrentFraction", float.class).invoke(va, 0.5f);
    }

    public void testPkg10Media() throws Throwable {
        Class<?> ar = Class.forName("android.media.AudioRouting");
        assertTrue("MediaPlayer implements AudioRouting", ar.isAssignableFrom(android.media.MediaPlayer.class));
        assertTrue("MediaRecorder implements AudioRouting", ar.isAssignableFrom(android.media.MediaRecorder.class));
        assertNotNull("MediaPlayer.seekTo(long, int)",
                android.media.MediaPlayer.class.getMethod("seekTo", long.class, int.class));
        assertNotNull("MediaPlayer.setDataSource(AssetFileDescriptor)",
                android.media.MediaPlayer.class.getMethod("setDataSource", android.content.res.AssetFileDescriptor.class));
        assertNotNull("AudioTrack.setVolume",
                android.media.AudioTrack.class.getMethod("setVolume", float.class));
        assertNotNull("AudioTrack.write(float[],...)",
                android.media.AudioTrack.class.getMethod("write", float[].class, int.class, int.class, int.class));
        assertNotNull("AudioTrack.getFormat",
                android.media.AudioTrack.class.getMethod("getFormat"));
        assertNotNull("ImageReader.discardFreeBuffers",
                Class.forName("android.media.ImageReader").getMethod("discardFreeBuffers"));
    }

    public void testPkg11View() throws Throwable {
        assertNotNull("View.getAccessibilityClassName",
                android.view.View.class.getMethod("getAccessibilityClassName"));
        assertNotNull("View.getHasOverlappingRendering",
                android.view.View.class.getMethod("getHasOverlappingRendering"));
        assertNotNull("View.hasExplicitFocusable",
                android.view.View.class.getMethod("hasExplicitFocusable"));
        assertNotNull("View.restoreDefaultFocus",
                android.view.View.class.getMethod("restoreDefaultFocus"));
        assertNotNull("View.startDragAndDrop",
                android.view.View.class.getMethod("startDragAndDrop", android.content.ClipData.class,
                        android.view.View.DragShadowBuilder.class, Object.class, int.class));
        assertNotNull("Window.requireViewById",
                android.view.Window.class.getMethod("requireViewById", int.class));
    }

    public void testPkg12Webkit() throws Throwable {
        assertNotNull("WebViewDatabase.setHttpAuthUsernamePassword",
                android.webkit.WebViewDatabase.class.getMethod("setHttpAuthUsernamePassword",
                        String.class, String.class, String.class, String.class));
        assertNotNull("WebViewDatabase.getHttpAuthUsernamePassword",
                android.webkit.WebViewDatabase.class.getMethod("getHttpAuthUsernamePassword",
                        String.class, String.class));
        assertNotNull("WebView.getWebViewClassLoader",
                android.webkit.WebView.class.getMethod("getWebViewClassLoader").invoke(null));
        assertNotNull("WebView.getWebViewLooper",
                android.webkit.WebView.class.getMethod("getWebViewLooper"));
        final boolean[] called = new boolean[2];
        android.webkit.WebView.class.getMethod("clearClientCertPreferences", Runnable.class)
                .invoke(null, new Runnable() { public void run() { called[0] = true; } });
        assertTrue("clearClientCertPreferences runs callback", called[0]);
        android.webkit.WebView.class.getMethod("startSafeBrowsing", android.content.Context.class,
                android.webkit.ValueCallback.class).invoke(null, dummyCtx(),
                new android.webkit.ValueCallback<Boolean>() {
                    public void onReceiveValue(Boolean v) { called[1] = v != null && v.booleanValue(); }
                });
        assertTrue("startSafeBrowsing invokes callback(TRUE)", called[1]);
    }

    public void testPkg13GraphicsDrawable() throws Throwable {
        android.graphics.drawable.ColorDrawable d0 = new android.graphics.drawable.ColorDrawable(0xFFFF0000);
        android.graphics.drawable.LayerDrawable ld = new android.graphics.drawable.LayerDrawable(
                new android.graphics.drawable.Drawable[]{d0});
        android.graphics.drawable.LayerDrawable.class.getMethod("setLayerInsetLeft", int.class, int.class).invoke(ld, 0, 12);
        android.graphics.drawable.LayerDrawable.class.getMethod("setLayerInsetTop", int.class, int.class).invoke(ld, 0, 14);
        assertEquals("getLayerInsetLeft", 12L,
                ((Integer) android.graphics.drawable.LayerDrawable.class.getMethod("getLayerInsetLeft", int.class)
                        .invoke(ld, 0)).longValue());
        assertEquals("getLayerInsetTop", 14L,
                ((Integer) android.graphics.drawable.LayerDrawable.class.getMethod("getLayerInsetTop", int.class)
                        .invoke(ld, 0)).longValue());
    }

    public void testPkg14Widget() throws Throwable {
        android.widget.BaseAdapter aa = new android.widget.BaseAdapter() {
            @Override public int getCount() { return 0; }
            @Override public Object getItem(int p) { return null; }
            @Override public long getItemId(int p) { return 0; }
            @Override public android.view.View getView(int p, android.view.View c, android.view.ViewGroup g) { return null; }
        };
        CharSequence[] opts = new CharSequence[]{"a", "b"};
        android.widget.BaseAdapter.class.getMethod("setAutofillOptions", CharSequence[].class)
                .invoke(aa, new Object[]{opts});
        CharSequence[] got = (CharSequence[]) android.widget.BaseAdapter.class
                .getMethod("getAutofillOptions").invoke(aa);
        assertEquals("BaseAdapter.getAutofillOptions len", 2L, (long) got.length);
    }

    public void testPkg15Bluetooth() throws Throwable {
        assertEquals("BluetoothDevice.DEVICE_TYPE_CLASSIC", 1L,
                (long) android.bluetooth.BluetoothDevice.class.getField("DEVICE_TYPE_CLASSIC").getInt(null));
        assertNotNull("BluetoothDevice.getType",
                android.bluetooth.BluetoothDevice.class.getMethod("getType"));
    }

    public void testPkg16Os() throws Throwable {
        Class<?> fu = Class.forName("android.os.FileUtils");
        java.io.ByteArrayInputStream in = new java.io.ByteArrayInputStream(new byte[]{1, 2, 3, 4});
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        long n = ((Long) fu.getMethod("copy", java.io.InputStream.class, java.io.OutputStream.class)
                .invoke(null, in, out)).longValue();
        assertEquals("FileUtils.copy len", 4L, n);
        fu.getMethod("closeQuietly", java.lang.AutoCloseable.class).invoke(null, in);
        Class<?> ll = Class.forName("android.os.LocaleList");
        assertFalse("LocaleList.isPseudoLocale(US)",
                ((Boolean) ll.getMethod("isPseudoLocale", java.util.Locale.class)
                        .invoke(null, java.util.Locale.US)).booleanValue());
    }

    public void testPkg17ContentPm() throws Throwable {
        assertNotNull("PackageManager.getLeanbackLaunchIntentForPackage",
                android.content.pm.PackageManager.class.getMethod("getLeanbackLaunchIntentForPackage", String.class));
    }

    public void testPkg18Provider() throws Throwable {
        Class<?> dp = Class.forName("android.provider.DocumentsProvider");
        assertNotNull("DocumentsProvider.getDocumentMetadata",
                dp.getMethod("getDocumentMetadata", String.class));
        assertNotNull("DocumentsProvider.getDocumentStreamTypes",
                dp.getMethod("getDocumentStreamTypes", String.class, String.class));
        assertNotNull("DocumentsProvider.openTypedDocument",
                dp.getMethod("openTypedDocument", String.class, String.class,
                        android.os.Bundle.class, android.os.CancellationSignal.class));
    }

    public void testPkg19RenderScript() throws Throwable {
        android.renderscript.FieldPacker fp = new android.renderscript.FieldPacker(32);
        fp.addI32(123456);
        fp.addF32(3.5f);
        fp.addBoolean(true);
        boolean b = ((Boolean) android.renderscript.FieldPacker.class.getMethod("subBoolean").invoke(fp)).booleanValue();
        float f = ((Float) android.renderscript.FieldPacker.class.getMethod("subF32").invoke(fp)).floatValue();
        int i = ((Integer) android.renderscript.FieldPacker.class.getMethod("subI32").invoke(fp)).intValue();
        assertTrue("FieldPacker.subBoolean", b);
        assertTrue("FieldPacker.subF32", Math.abs(f - 3.5f) < 0.001f);
        assertEquals("FieldPacker.subI32", 123456L, (long) i);
        assertNotNull("Element.F16", android.renderscript.Element.class.getMethod("F16", android.renderscript.RenderScript.class));
        assertNotNull("Sampler.MIRRORED_REPEAT_LINEAR",
                android.renderscript.Sampler.class.getMethod("MIRRORED_REPEAT_LINEAR", android.renderscript.RenderScript.class));
        assertNotNull("RenderScript.sendMessage",
                android.renderscript.RenderScript.class.getMethod("sendMessage", int.class, int[].class));
        assertNotNull("AllocationAdapter.setX",
                android.renderscript.AllocationAdapter.class.getMethod("setX", int.class));
    }

    public void testPkg20Libcore() throws Throwable {
        assertTrue("URLClassLoader implements Closeable",
                java.io.Closeable.class.isAssignableFrom(java.net.URLClassLoader.class));
        assertNotNull("CertPathBuilder.getRevocationChecker",
                java.security.cert.CertPathBuilder.class.getMethod("getRevocationChecker"));
        assertNotNull("PKIXRevocationChecker.getSoftFailExceptions",
                Class.forName("java.security.cert.PKIXRevocationChecker").getMethod("getSoftFailExceptions"));
        assertNotNull("BootstrapMethodError", Class.forName("java.lang.BootstrapMethodError").getConstructor(String.class).newInstance("x"));
        assertNotNull("java.lang.annotation.Native", Class.forName("java.lang.annotation.Native"));
        assertNotNull("java.lang.annotation.Repeatable", Class.forName("java.lang.annotation.Repeatable"));
        Class<?> dlsp = Class.forName("java.security.DomainLoadStoreParameter");
        Object dl = dlsp.getConstructor(java.net.URI.class, java.util.Map.class)
                .newInstance(new java.net.URI("http://example.com"), java.util.Collections.emptyMap());
        assertNotNull("DomainLoadStoreParameter", dl);
        Class<?> p12 = Class.forName("java.security.PKCS12Attribute");
        Object attr = p12.getConstructor(String.class, String.class).newInstance("k", "v");
        assertEquals("PKCS12Attribute.getName", "k", p12.getMethod("getName").invoke(attr));
        assertEquals("PKCS12Attribute.getValue", "v", p12.getMethod("getValue").invoke(attr));
        assertNotNull("PKIXReason.NAME_CHAINING", Class.forName("java.security.cert.PKIXReason").getField("NAME_CHAINING").get(null));
    }

    public void testR88Next01MediaAudio() throws Throwable {
        android.media.AudioRecord.Builder ab = new android.media.AudioRecord.Builder();
        android.media.AudioFormat fmt = new android.media.AudioFormat.Builder()
                .setSampleRate(16000)
                .setChannelMask(android.media.AudioFormat.CHANNEL_IN_MONO)
                .setEncoding(android.media.AudioFormat.ENCODING_PCM_16BIT)
                .build();
        ab.setAudioSource(android.media.MediaRecorder.AudioSource.MIC)
                .setAudioFormat(fmt)
                .setBufferSizeInBytes(2048);
        assertTrue("AudioRecord.getFormat",
                android.media.AudioRecord.class.getMethod("getFormat").getReturnType() == android.media.AudioFormat.class);
        assertTrue("AudioRecord.getBufferSizeInFrames",
                android.media.AudioRecord.class.getMethod("getBufferSizeInFrames").getReturnType() == int.class);
        assertTrue("AudioRecord.read(float[])",
                android.media.AudioRecord.class.getMethod("read", float[].class, int.class, int.class, int.class).getReturnType() == int.class);
        assertTrue("AudioTrack.getBufferSizeInFrames",
                android.media.AudioTrack.class.getMethod("getBufferSizeInFrames").getReturnType() == int.class);
        android.media.AudioManager am = new android.media.AudioManager(dummyCtx());
        int sid1 = ((Integer) android.media.AudioManager.class.getMethod("generateAudioSessionId").invoke(am)).intValue();
        int sid2 = ((Integer) android.media.AudioManager.class.getMethod("generateAudioSessionId").invoke(am)).intValue();
        assertTrue("AudioManager.generateAudioSessionId monotonic", sid1 >= 1000 && sid2 == sid1 + 1);
        assertNotNull("MediaPlayer.setDataSource cookies",
                android.media.MediaPlayer.class.getMethod("setDataSource", android.content.Context.class,
                        android.net.Uri.class, java.util.Map.class, java.util.List.class));
    }

    public void testR88Next02OsUserManager() throws Throwable {
        Class<?> iumCls = Class.forName("android.os.IUserManager");
        android.os.UserManager um = (android.os.UserManager) android.os.UserManager.class
                .getConstructor(android.content.Context.class, iumCls).newInstance(dummyCtx(), null);
        assertTrue("UserManager.isSystemUser",
                ((Boolean) android.os.UserManager.class.getMethod("isSystemUser").invoke(um)).booleanValue());
        android.os.Bundle br = (android.os.Bundle) android.os.UserManager.class.getMethod("getUserRestrictions").invoke(um);
        assertNotNull("UserManager.getUserRestrictions non-null", br);
        android.os.UserManager.class.getMethod("setUserRestriction", String.class, boolean.class).invoke(um, "no_sms", true);
        assertTrue("UserManager.hasUserRestriction",
                ((Boolean) android.os.UserManager.class.getMethod("hasUserRestriction", String.class).invoke(um, "no_sms")).booleanValue());
        assertNotNull("UserManager.getApplicationRestrictions non-null",
                android.os.UserManager.class.getMethod("getApplicationRestrictions", String.class).invoke(um, "com.example"));
        assertTrue("UserManager.getUserProfiles non-empty",
                ((java.util.List<?>) android.os.UserManager.class.getMethod("getUserProfiles").invoke(um)).size() >= 1);
    }

    public void testR88Next03Telephony() throws Throwable {
        assertNotNull("TelephonyManager.getDataNetworkType", android.telephony.TelephonyManager.class.getMethod("getDataNetworkType"));
        assertNotNull("TelephonyManager.getVoiceNetworkType", android.telephony.TelephonyManager.class.getMethod("getVoiceNetworkType"));
        assertNotNull("TelephonyManager.getImei", android.telephony.TelephonyManager.class.getMethod("getImei"));
        assertNotNull("TelephonyManager.getImei(int)", android.telephony.TelephonyManager.class.getMethod("getImei", int.class));
        assertNotNull("TelephonyManager.getDeviceId(int)", android.telephony.TelephonyManager.class.getMethod("getDeviceId", int.class));
        android.telephony.TelephonyManager tm = android.telephony.TelephonyManager.getDefault();
        assertEquals("TelephonyManager.getPhoneCount", 1L,
                ((Integer) android.telephony.TelephonyManager.class.getMethod("getPhoneCount").invoke(tm)).longValue());

        Class<?> siCls = Class.forName("android.telephony.SubscriptionInfo");
        Object si = siCls.getConstructor(int.class, String.class, int.class, CharSequence.class, CharSequence.class,
                int.class, String.class, int.class, android.graphics.Bitmap.class, String.class, String.class, String.class)
                .newInstance(7, "89014", 0, "SimOne", "JBRTel", 0xFF112233, "+1555", 1, null, "310", "260", "us");
        android.os.Parcel p = android.os.Parcel.obtain();
        ((android.os.Parcelable) si).writeToParcel(p, 0);
        p.setDataPosition(0);
        android.os.Parcelable.Creator<?> cr = (android.os.Parcelable.Creator<?>) siCls.getField("CREATOR").get(null);
        Object si2 = cr.createFromParcel(p);
        p.recycle();
        assertEquals("SubscriptionInfo parcel subId", 7L,
                ((Integer) siCls.getMethod("getSubscriptionId").invoke(si2)).longValue());
        assertEquals("SubscriptionInfo parcel iccId", "89014", String.valueOf(siCls.getMethod("getIccId").invoke(si2)));
        assertEquals("SubscriptionInfo getMcc", 310L,
                ((Integer) siCls.getMethod("getMcc").invoke(si2)).longValue());
        assertNotNull("SubscriptionInfo.createIconBitmap",
                siCls.getMethod("createIconBitmap", android.content.Context.class).invoke(si2, dummyCtx()));

        Class<?> smCls = Class.forName("android.telephony.SubscriptionManager");
        assertTrue("SubscriptionManager.isValidSubscriptionId(0)",
                ((Boolean) smCls.getMethod("isValidSubscriptionId", int.class).invoke(null, 0)).booleanValue());
        assertFalse("SubscriptionManager.isValidSubscriptionId(-1)",
                ((Boolean) smCls.getMethod("isValidSubscriptionId", int.class).invoke(null, -1)).booleanValue());
        assertEquals("SmsManager.getSubscriptionId", (long) android.telephony.SubscriptionManager.getDefaultSmsSubscriptionId(),
                ((Integer) Class.forName("android.telephony.SmsManager").getMethod("getSubscriptionId")
                        .invoke(Class.forName("android.telephony.SmsManager").getMethod("getDefault").invoke(null))).longValue());
        assertNotNull("SmsManager.getCarrierConfigValues",
                Class.forName("android.telephony.SmsManager").getMethod("getCarrierConfigValues")
                        .invoke(Class.forName("android.telephony.SmsManager").getMethod("getDefault").invoke(null)));
    }

    public void testR88Next04AccessibilityNodeInfo() throws Throwable {
        Class<?> aaCls = Class.forName("android.view.accessibility.AccessibilityNodeInfo$AccessibilityAction");
        Object clickAct = aaCls.getField("ACTION_CLICK").get(null);
        assertNotNull("AccessibilityAction.ACTION_CLICK", clickAct);
        assertEquals("AccessibilityAction.ACTION_CLICK id",
                (long) android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK,
                ((Integer) aaCls.getMethod("getId").invoke(clickAct)).longValue());
        android.view.accessibility.AccessibilityNodeInfo node = android.view.accessibility.AccessibilityNodeInfo.obtain();
        Object customAct = aaCls.getConstructor(int.class, CharSequence.class).newInstance(999, "Custom");
        android.view.accessibility.AccessibilityNodeInfo.class.getMethod("addAction", aaCls).invoke(node, customAct);
        assertEquals("AccessibilityNodeInfo.getActionList", 1L,
                (long) ((java.util.List<?>) android.view.accessibility.AccessibilityNodeInfo.class
                        .getMethod("getActionList").invoke(node)).size());
        Class<?> ciCls = Class.forName("android.view.accessibility.AccessibilityNodeInfo$CollectionInfo");
        Object ci = ciCls.getMethod("obtain", int.class, int.class, boolean.class, int.class).invoke(null, 4, 2, false, 1);
        android.view.accessibility.AccessibilityNodeInfo.class.getMethod("setCollectionInfo", ciCls).invoke(node, ci);
        assertSame("AccessibilityNodeInfo.CollectionInfo", ci,
                android.view.accessibility.AccessibilityNodeInfo.class.getMethod("getCollectionInfo").invoke(node));
        Class<?> riCls = Class.forName("android.view.accessibility.AccessibilityNodeInfo$RangeInfo");
        Object ri = riCls.getMethod("obtain", int.class, float.class, float.class, float.class).invoke(null, 0, 0f, 100f, 50f);
        android.view.accessibility.AccessibilityNodeInfo.class.getMethod("setRangeInfo", riCls).invoke(node, ri);
        assertTrue("AccessibilityNodeInfo.RangeInfo",
                ((Float) riCls.getMethod("getCurrent").invoke(
                        android.view.accessibility.AccessibilityNodeInfo.class.getMethod("getRangeInfo").invoke(node))).floatValue() == 50f);
        android.view.accessibility.AccessibilityNodeInfo.class.getMethod("setError", CharSequence.class).invoke(node, "bad");
        assertEquals("AccessibilityNodeInfo.set/getError", "bad",
                String.valueOf(android.view.accessibility.AccessibilityNodeInfo.class.getMethod("getError").invoke(node)));
        node.recycle();
    }

    public void testR88Next05ViewGroupWindow() throws Throwable {
        assertNotNull("View.getAccessibilityTraversalBefore", android.view.View.class.getMethod("getAccessibilityTraversalBefore"));
        assertNotNull("View.setAnimationMatrix", android.view.View.class.getMethod("setAnimationMatrix", android.graphics.Matrix.class));
        assertNotNull("View.setTransitionVisibility", android.view.View.class.getMethod("setTransitionVisibility", int.class));
        assertNotNull("ViewGroup.onNestedScrollAccepted",
                android.view.ViewGroup.class.getMethod("onNestedScrollAccepted", android.view.View.class, android.view.View.class, int.class));
        assertNotNull("ViewGroup.getNestedScrollAxes", android.view.ViewGroup.class.getMethod("getNestedScrollAxes"));
        assertNotNull("Window.setNavigationBarDividerColor", android.view.Window.class.getMethod("setNavigationBarDividerColor", int.class));
        assertNotNull("Window.getAllowEnterTransitionOverlap", android.view.Window.class.getMethod("getAllowEnterTransitionOverlap"));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public void testR88Next06GraphicsPaintColor() throws Throwable {
        android.graphics.Paint p = new android.graphics.Paint();
        Class<?> bmCls = Class.forName("android.graphics.BlendMode");
        Object srcIn = Enum.valueOf((Class) bmCls, "SRC_IN");
        android.graphics.Paint.class.getMethod("setBlendMode", bmCls).invoke(p, srcIn);
        assertSame("Paint.set/getBlendMode", srcIn,
                android.graphics.Paint.class.getMethod("getBlendMode").invoke(p));
        assertNotNull("Paint.setBlendMode wires Xfermode", p.getXfermode());
        assertTrue("Paint.setFontVariationSettings",
                ((Boolean) android.graphics.Paint.class.getMethod("setFontVariationSettings", String.class)
                        .invoke(p, "'wght' 700")).booleanValue());
        assertEquals("Paint.getFontVariationSettings", "'wght' 700",
                String.valueOf(android.graphics.Paint.class.getMethod("getFontVariationSettings").invoke(p)));
        android.graphics.Paint p2 = new android.graphics.Paint(p);
        assertTrue("Paint.equalsForTextMeasurement",
                ((Boolean) android.graphics.Paint.class.getMethod("equalsForTextMeasurement", android.graphics.Paint.class)
                        .invoke(p, p2)).booleanValue());
        p.setColor(0xFF336699);
        assertTrue("Paint.getColorLong",
                ((Long) android.graphics.Paint.class.getMethod("getColorLong").invoke(p)).longValue() != 0L);
        assertNotNull("Color.getModel", android.graphics.Color.class.getMethod("getModel"));

        Class<?> trCls = Class.forName("android.transition.Transition");
        assertNotNull("Transition.setDuration", trCls.getMethod("setDuration", long.class));
        assertNotNull("Transition.getDuration", trCls.getMethod("getDuration"));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public void testR88Next07RenderScript() throws Throwable {
        Class<?> ctCls = Class.forName("android.renderscript.RenderScript$ContextType");
        assertNotNull("RenderScript.ContextType.NORMAL", Enum.valueOf((Class) ctCls, "NORMAL"));
        assertNotNull("Script.LaunchOptions", Class.forName("android.renderscript.Script$LaunchOptions").newInstance());
        assertNotNull("Script.InvokeID", Class.forName("android.renderscript.Script$InvokeID"));
        assertNotNull("ScriptGroup.Builder2", Class.forName("android.renderscript.ScriptGroup$Builder2"));
        assertNotNull("ScriptGroup.Closure", Class.forName("android.renderscript.ScriptGroup$Closure"));
        assertNotNull("ScriptIntrinsic3DLUT", Class.forName("android.renderscript.ScriptIntrinsic3DLUT"));
        assertNotNull("ScriptIntrinsicHistogram", Class.forName("android.renderscript.ScriptIntrinsicHistogram"));
        assertNotNull("ScriptIntrinsicResize", Class.forName("android.renderscript.ScriptIntrinsicResize"));
        Class<?> blas = Class.forName("android.renderscript.ScriptIntrinsicBLAS");
        assertEquals("ScriptIntrinsicBLAS.TRANSPOSE", 112L, (long) blas.getField("TRANSPOSE").getInt(null));
        assertNotNull("Allocation.getByteBuffer", Class.forName("android.renderscript.Allocation").getMethod("getByteBuffer"));
        assertNotNull("Type.Builder.setYuvFormat", Class.forName("android.renderscript.Type$Builder").getMethod("setYuvFormat", int.class));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public void testR88Next08LibcoreNioNet() throws Throwable {
        assertNotNull("StandardProtocolFamily.INET",
                Enum.valueOf((Class) Class.forName("java.net.StandardProtocolFamily"), "INET"));
        Object tcpNoDelay = Class.forName("java.net.StandardSocketOptions").getField("TCP_NODELAY").get(null);
        assertNotNull("StandardSocketOptions.TCP_NODELAY", tcpNoDelay);
        assertNotNull("NetworkChannel", Class.forName("java.nio.channels.NetworkChannel"));
        assertNotNull("MulticastChannel", Class.forName("java.nio.channels.MulticastChannel"));
        assertNotNull("AsynchronousSocketChannel", Class.forName("java.nio.channels.AsynchronousSocketChannel"));
        assertNotNull("AsynchronousServerSocketChannel", Class.forName("java.nio.channels.AsynchronousServerSocketChannel"));
        assertNotNull("AsynchronousFileChannel", Class.forName("java.nio.channels.AsynchronousFileChannel"));
        assertNotNull("CompletionHandler", Class.forName("java.nio.channels.CompletionHandler"));
        assertNotNull("AsynchronousChannelProvider.provider",
                Class.forName("java.nio.channels.spi.AsynchronousChannelProvider").getMethod("provider").invoke(null));
    }

    public void testR88Next09TextViewExtras() throws Throwable {
        assertNotNull("TextView.setTextCursorDrawable(int)",
                android.widget.TextView.class.getMethod("setTextCursorDrawable", int.class));
        assertNotNull("TextView.setTextSelectHandle(int)",
                android.widget.TextView.class.getMethod("setTextSelectHandle", int.class));
        assertNotNull("TextView.setFontVariationSettings",
                android.widget.TextView.class.getMethod("setFontVariationSettings", String.class));
        assertNotNull("TextView.getImeHintLocales",
                android.widget.TextView.class.getMethod("getImeHintLocales"));
        assertNotNull("TextView.getCustomInsertionActionModeCallback",
                android.widget.TextView.class.getMethod("getCustomInsertionActionModeCallback"));
        assertNotNull("TextView.getTextClassifier",
                android.widget.TextView.class.getMethod("getTextClassifier"));
    }

    // --- r89-next probes (10 packages; pkg 06 tested by testR88Next06GraphicsPaintColor) ---

    public void testR89Next01NotificationGetters() throws Throwable {
        android.app.Notification.Builder b = (android.app.Notification.Builder) android.app.Notification.Builder.class
                .getConstructor(android.content.Context.class, String.class)
                .newInstance(dummyCtx(), "ch_main");
        b.setContentTitle("RecT").setContentText("RecBody").setSmallIcon(android.R.drawable.ic_dialog_info);
        android.app.Notification.Builder.class.getMethod("setGroup", String.class).invoke(b, "grp1");
        android.app.Notification.Builder.class.getMethod("setSortKey", String.class).invoke(b, "001");
        android.app.Notification.Builder.class.getMethod("setShortcutId", String.class).invoke(b, "sc1");
        android.app.Notification.Builder.class.getMethod("setTimeoutAfter", long.class).invoke(b, 5000L);
        android.app.Notification.Builder.class.getMethod("setBadgeIconType", int.class).invoke(b, 2);
        android.app.Notification.Builder.class.getMethod("setGroupAlertBehavior", int.class).invoke(b, 1);
        android.app.Notification.Builder.class.getMethod("setSettingsText", CharSequence.class).invoke(b, "SettingsHint");
        android.app.Notification.Builder.class.getMethod("setColor", int.class).invoke(b, 0xFF00AAFF);
        android.app.Notification.Builder.class.getMethod("setVisibility", int.class).invoke(b, 1);
        android.app.Notification.Builder.class.getMethod("setLocalOnly", boolean.class).invoke(b, true);
        android.app.Notification.Builder.class.getMethod("setGroupSummary", boolean.class).invoke(b, true);
        final boolean[] extended = new boolean[1];
        b.extend(new android.app.Notification.Extender() {
            public android.app.Notification.Builder extend(android.app.Notification.Builder builder) {
                extended[0] = true;
                return builder;
            }
        });
        assertTrue("Notification.Builder.extend invoked extender", extended[0]);
        android.app.Notification n = b.build();
        assertEquals("Notification.getChannelId", "ch_main",
                String.valueOf(android.app.Notification.class.getMethod("getChannelId").invoke(n)));
        assertEquals("Notification.getGroup", "grp1",
                String.valueOf(android.app.Notification.class.getMethod("getGroup").invoke(n)));
        assertEquals("Notification.getSortKey", "001",
                String.valueOf(android.app.Notification.class.getMethod("getSortKey").invoke(n)));
        assertEquals("Notification.getShortcutId", "sc1",
                String.valueOf(android.app.Notification.class.getMethod("getShortcutId").invoke(n)));
        assertEquals("Notification.getTimeoutAfter", 5000L,
                ((Long) android.app.Notification.class.getMethod("getTimeoutAfter").invoke(n)).longValue());
        assertEquals("Notification.getBadgeIconType", 2L,
                ((Integer) android.app.Notification.class.getMethod("getBadgeIconType").invoke(n)).longValue());
        assertEquals("Notification.getGroupAlertBehavior", 1L,
                ((Integer) android.app.Notification.class.getMethod("getGroupAlertBehavior").invoke(n)).longValue());
        assertEquals("Notification.getSettingsText", "SettingsHint",
                String.valueOf(android.app.Notification.class.getMethod("getSettingsText").invoke(n)));
        assertNotNull("Notification.getSmallIcon", android.app.Notification.class.getMethod("getSmallIcon").invoke(n));
        android.app.Notification.Builder rec = (android.app.Notification.Builder) android.app.Notification.Builder.class
                .getMethod("recoverBuilder", android.content.Context.class, android.app.Notification.class)
                .invoke(null, dummyCtx(), n);
        assertNotNull("Notification.Builder.recoverBuilder", rec);
        assertEquals("recoverBuilder preserves channelId", "ch_main",
                String.valueOf(android.app.Notification.class.getMethod("getChannelId").invoke(rec.build())));
    }

    public void testR89Next02MediaCodecRouting() throws Throwable {
        assertNotNull("MediaCodec.configure(4-arg descrambler)",
                android.media.MediaCodec.class.getMethod("configure", android.media.MediaFormat.class,
                        android.view.Surface.class, int.class, Class.forName("android.media.MediaDescrambler")));
        assertNotNull("MediaCodec.releaseOutputBuffer(int,long)",
                android.media.MediaCodec.class.getMethod("releaseOutputBuffer", int.class, long.class));
        assertNotNull("MediaCodec.getCanonicalName", android.media.MediaCodec.class.getMethod("getCanonicalName"));

        Class<?> adiCls = Class.forName("android.media.AudioDeviceInfo");
        android.media.MediaPlayer mp = new android.media.MediaPlayer();
        assertTrue("MediaPlayer.setPreferredDevice",
                ((Boolean) android.media.MediaPlayer.class.getMethod("setPreferredDevice", adiCls).invoke(mp, (Object) null)).booleanValue());
        android.media.MediaRecorder mr = new android.media.MediaRecorder();
        assertTrue("MediaRecorder.setPreferredDevice",
                ((Boolean) android.media.MediaRecorder.class.getMethod("setPreferredDevice", adiCls).invoke(mr, (Object) null)).booleanValue());
        assertNotNull("AudioTrack.setPreferredDevice",
                android.media.AudioTrack.class.getMethod("setPreferredDevice", adiCls));
        assertNotNull("AudioRecord.setPreferredDevice",
                android.media.AudioRecord.class.getMethod("setPreferredDevice", adiCls));
    }

    public void testR89Next03ActivityManagerViewTree() throws Throwable {
        assertNotNull("ActivityManager.getAppTaskThumbnailSize",
                android.app.ActivityManager.class.getMethod("getAppTaskThumbnailSize"));
        assertNotNull("ViewTreeObserver.registerFrameCommitCallback",
                android.view.ViewTreeObserver.class.getMethod("registerFrameCommitCallback", Runnable.class));
        assertNotNull("ViewTreeObserver.unregisterFrameCommitCallback",
                android.view.ViewTreeObserver.class.getMethod("unregisterFrameCommitCallback", Runnable.class));
    }

    public void testR89Next04AutomaticZenAndA11yWindow() throws Throwable {
        Class<?> azCls = Class.forName("android.app.AutomaticZenRule");
        android.content.ComponentName owner = new android.content.ComponentName("com.example", "Svc");
        android.net.Uri cid = android.net.Uri.parse("content://zen/rule/1");
        Object az = azCls.getConstructor(String.class, android.content.ComponentName.class,
                android.net.Uri.class, int.class, boolean.class)
                .newInstance("Sleep", owner, cid, 2, true);
        android.os.Parcel p = android.os.Parcel.obtain();
        ((android.os.Parcelable) az).writeToParcel(p, 0);
        p.setDataPosition(0);
        android.os.Parcelable.Creator<?> cr = (android.os.Parcelable.Creator<?>) azCls.getField("CREATOR").get(null);
        Object az2 = cr.createFromParcel(p);
        p.recycle();
        assertEquals("AutomaticZenRule parcel name", "Sleep", String.valueOf(azCls.getMethod("getName").invoke(az2)));
        assertTrue("AutomaticZenRule parcel enabled", ((Boolean) azCls.getMethod("isEnabled").invoke(az2)).booleanValue());
        assertEquals("AutomaticZenRule parcel filter", 2L, ((Integer) azCls.getMethod("getInterruptionFilter").invoke(az2)).longValue());

        Class<?> awCls = Class.forName("android.view.accessibility.AccessibilityWindowInfo");
        assertNotNull("AccessibilityWindowInfo.obtain", awCls.getMethod("obtain").invoke(null));
    }

    public void testR89Next05FragmentTransitions() throws Throwable {
        android.app.Fragment f = new android.app.Fragment();
        assertNotNull("Fragment.setEnterTransition",
                android.app.Fragment.class.getMethod("setEnterTransition", Class.forName("android.transition.Transition")));
        assertNotNull("Fragment.startIntentSenderForResult",
                android.app.Fragment.class.getMethod("startIntentSenderForResult",
                        android.content.IntentSender.class, int.class, android.content.Intent.class,
                        int.class, int.class, int.class, android.os.Bundle.class));
        assertNull("Fragment.getEnterTransition default null",
                android.app.Fragment.class.getMethod("getEnterTransition").invoke(f));
    }

    public void testR89Next07MediaPlaybackSyncParams() throws Throwable {
        Class<?> ppCls = Class.forName("android.media.PlaybackParams");
        Class<?> spCls = Class.forName("android.media.SyncParams");
        android.media.MediaPlayer mp = new android.media.MediaPlayer();
        assertNotNull("MediaPlayer.getPlaybackParams default",
                android.media.MediaPlayer.class.getMethod("getPlaybackParams").invoke(mp));
        Object pp = ppCls.getConstructor().newInstance();
        ppCls.getMethod("setSpeed", float.class).invoke(pp, 1.5f);
        android.media.MediaPlayer.class.getMethod("setPlaybackParams", ppCls).invoke(mp, pp);
        assertSame("MediaPlayer.getPlaybackParams roundtrip", pp,
                android.media.MediaPlayer.class.getMethod("getPlaybackParams").invoke(mp));
        Object sp = spCls.getConstructor().newInstance();
        android.media.MediaPlayer.class.getMethod("setSyncParams", spCls).invoke(mp, sp);
        assertSame("MediaPlayer.getSyncParams roundtrip", sp,
                android.media.MediaPlayer.class.getMethod("getSyncParams").invoke(mp));
        assertNotNull("AudioTrack.getPlaybackParams",
                android.media.AudioTrack.class.getMethod("getPlaybackParams"));
        assertNotNull("AudioTrack.getBufferCapacityInFrames",
                android.media.AudioTrack.class.getMethod("getBufferCapacityInFrames"));
    }

    public void testR89Next08TelephonySubscriptionPlan() throws Throwable {
        Class<?> spCls = Class.forName("android.telephony.SubscriptionPlan");
        Class<?> bCls = Class.forName("android.telephony.SubscriptionPlan$Builder");
        Object b = bCls.getConstructor().newInstance();
        bCls.getMethod("setTitle", CharSequence.class).invoke(b, "Unlimited");
        bCls.getMethod("setSummary", CharSequence.class).invoke(b, "Monthly");
        bCls.getMethod("setDataLimit", long.class, int.class).invoke(b, 1024L * 1024L, 1);
        bCls.getMethod("setDataUsage", long.class, long.class).invoke(b, 512L, 12345L);
        Object plan = bCls.getMethod("build").invoke(b);
        assertNotNull("SubscriptionPlan.Builder.build", plan);
        android.os.Parcel p = android.os.Parcel.obtain();
        ((android.os.Parcelable) plan).writeToParcel(p, 0);
        p.setDataPosition(0);
        android.os.Parcelable.Creator<?> cr = (android.os.Parcelable.Creator<?>) spCls.getField("CREATOR").get(null);
        Object plan2 = cr.createFromParcel(p);
        p.recycle();
        assertEquals("SubscriptionPlan title", "Unlimited", String.valueOf(spCls.getMethod("getTitle").invoke(plan2)));
        assertEquals("SubscriptionPlan summary", "Monthly", String.valueOf(spCls.getMethod("getSummary").invoke(plan2)));
        assertEquals("SubscriptionPlan limit", 1024L * 1024L, ((Long) spCls.getMethod("getDataLimitBytes").invoke(plan2)).longValue());
        assertEquals("SubscriptionPlan usage", 512L, ((Long) spCls.getMethod("getDataUsageBytes").invoke(plan2)).longValue());
    }

    public void testR89Next09WidgetMagnifier() throws Throwable {
        Class<?> mCls = Class.forName("android.widget.Magnifier");
        Class<?> bCls = Class.forName("android.widget.Magnifier$Builder");
        Object b = bCls.getConstructor(android.view.View.class)
                .newInstance(new android.view.View(OverlayTests.ctx()));   // A10 rejects a null view
        bCls.getMethod("setSize", int.class, int.class).invoke(b, 200, 80);
        bCls.getMethod("setInitialZoom", float.class).invoke(b, 2.0f);
        bCls.getMethod("setCornerRadius", float.class).invoke(b, 6.0f);
        Object mag = bCls.getMethod("build").invoke(b);
        assertNotNull("Magnifier.Builder.build", mag);
        assertEquals("Magnifier.getWidth", 200L, ((Integer) mCls.getMethod("getWidth").invoke(mag)).longValue());
        assertEquals("Magnifier.getHeight", 80L, ((Integer) mCls.getMethod("getHeight").invoke(mag)).longValue());
        assertEquals("Magnifier.getSourceWidth", 100L, ((Integer) mCls.getMethod("getSourceWidth").invoke(mag)).longValue());
        mCls.getMethod("show", float.class, float.class).invoke(mag, 50f, 60f);
        android.graphics.Point sp = (android.graphics.Point) mCls.getMethod("getSourcePosition").invoke(mag);
        assertNotNull("Magnifier.getSourcePosition after show", sp);
        assertEquals("Magnifier source x", 50L, (long) sp.x);
        mCls.getMethod("dismiss").invoke(mag);
        assertNull("Magnifier.getPosition after dismiss", mCls.getMethod("getPosition").invoke(mag));
    }

    public void testR89Next10ProviderDocumentsAndTransition() throws Throwable {
        Class<?> tCls = Class.forName("android.transition.Transition");
        assertNotNull("Transition.setMatchOrder", tCls.getMethod("setMatchOrder", int[].class));
        assertNotNull("DocumentsContract.METHOD_CREATE_WEB_LINK_INTENT",
                android.provider.DocumentsContract.class.getField("METHOD_CREATE_WEB_LINK_INTENT").get(null));
        assertNotNull("DocumentsContract.createWebLinkIntent",
                android.provider.DocumentsContract.class.getMethod("createWebLinkIntent",
                        android.content.ContentResolver.class, android.net.Uri.class, android.os.Bundle.class));
        assertNotNull("DocumentsProvider.createWebLinkIntent",
                android.provider.DocumentsProvider.class.getMethod("createWebLinkIntent",
                        String.class, android.os.Bundle.class));
    }

    // --- r90-next probes (10 packages) ---

    public void testR90Next01DisplayModeAndState() throws Throwable {
        Class<?> mCls = Class.forName("android.view.Display$Mode");
        Class<?> hCls = Class.forName("android.view.Display$HdrCapabilities");
        java.lang.reflect.Constructor<?> mc = mCls.getDeclaredConstructor(int.class, int.class, int.class, float.class);
        mc.setAccessible(true);
        Object mode = mc.newInstance(1, 480, 800, 60.0f);
        android.os.Parcel parcel = android.os.Parcel.obtain();
        ((android.os.Parcelable) mode).writeToParcel(parcel, 0);
        parcel.setDataPosition(0);
        Object mode2 = ((android.os.Parcelable.Creator<?>) mCls.getField("CREATOR").get(null)).createFromParcel(parcel);
        parcel.recycle();
        assertEquals("Display.Mode width", 480L, ((Integer) mCls.getMethod("getPhysicalWidth").invoke(mode2)).longValue());
        assertEquals("Display.Mode height", 800L, ((Integer) mCls.getMethod("getPhysicalHeight").invoke(mode2)).longValue());
        assertNotNull("HdrCapabilities.CREATOR", hCls.getField("CREATOR").get(null));
        assertNotNull("Display.getMode", android.view.Display.class.getMethod("getMode"));
        assertNotNull("Display.getSupportedModes", android.view.Display.class.getMethod("getSupportedModes"));
        assertNotNull("Display.getState", android.view.Display.class.getMethod("getState"));
        android.hardware.display.DisplayManagerGlobal dmg = android.hardware.display.DisplayManagerGlobal.getInstance();
        android.view.Display d = dmg != null ? dmg.getRealDisplay(android.view.Display.DEFAULT_DISPLAY) : null;
        if (d != null) {
            assertNotNull("Display.getMode live", android.view.Display.class.getMethod("getMode").invoke(d));
            assertEquals("Display.getState ON", 2L, ((Integer) android.view.Display.class.getMethod("getState").invoke(d)).longValue());
        }
    }

    public void testR90Next02MediaCodecInfoCapabilities() throws Throwable {
        Class<?> ccCls = Class.forName("android.media.MediaCodecInfo$CodecCapabilities");
        Class<?> ppCls = Class.forName("android.media.MediaCodecInfo$VideoCapabilities$PerformancePoint");
        Object caps = ccCls.getMethod("createFromProfileLevel", String.class, int.class, int.class)
                .invoke(null, "video/avc", 1, 1);
        assertNotNull("CodecCapabilities.createFromProfileLevel", caps);
        assertEquals("CodecCapabilities.getMimeType", "video/avc",
                String.valueOf(ccCls.getMethod("getMimeType").invoke(caps)));
        Object hd60 = ppCls.getField("HD_60").get(null);
        Object sd30 = ppCls.getField("SD_30").get(null);
        assertNotNull("PerformancePoint.HD_60", hd60);
        assertTrue("HD_60 covers SD_30", ((Boolean) ppCls.getMethod("covers", ppCls).invoke(hd60, sd30)).booleanValue());
        assertFalse("SD_30 !covers HD_60", ((Boolean) ppCls.getMethod("covers", ppCls).invoke(sd30, hd60)).booleanValue());
    }

    public void testR90Next03AudioTrackMetricsConstants() throws Throwable {
        Class<?> mcCls = Class.forName("android.media.AudioTrack$MetricsConstants");
        assertEquals("MetricsConstants.SAMPLE_RATE", "android.media.audiotrack.sampleRate",
                String.valueOf(mcCls.getField("SAMPLE_RATE").get(null)));
        assertEquals("MetricsConstants.CHANNEL_MASK", "android.media.audiotrack.channelMask",
                String.valueOf(mcCls.getField("CHANNEL_MASK").get(null)));
        assertEquals("MetricsConstants.ENCODING", "android.media.audiotrack.encoding",
                String.valueOf(mcCls.getField("ENCODING").get(null)));
    }

    public void testR90Next04NotificationPolicyAndZenRules() throws Throwable {
        Class<?> pCls = Class.forName("android.app.NotificationManager$Policy");
        Object pol = pCls.getConstructor(int.class, int.class, int.class, int.class).newInstance(11, 1, 2, 12);
        android.os.Parcel parcel = android.os.Parcel.obtain();
        ((android.os.Parcelable) pol).writeToParcel(parcel, 0);
        parcel.setDataPosition(0);
        android.os.Parcelable.Creator<?> cr = (android.os.Parcelable.Creator<?>) pCls.getField("CREATOR").get(null);
        Object pol2 = cr.createFromParcel(parcel);
        parcel.recycle();
        assertEquals("Policy.priorityCategories", 11L, (long) pCls.getField("priorityCategories").getInt(pol2));
        assertEquals("Policy.suppressedVisualEffects", 12L, (long) pCls.getField("suppressedVisualEffects").getInt(pol2));

        java.lang.reflect.Constructor<android.app.NotificationManager> nmCtor =
                android.app.NotificationManager.class.getDeclaredConstructor(android.content.Context.class, android.os.Handler.class);
        nmCtor.setAccessible(true);
        android.app.NotificationManager nm = nmCtor.newInstance(dummyCtx(), null);
        android.app.NotificationManager.class.getMethod("setNotificationPolicy", pCls).invoke(nm, pol2);
        assertSame("NM.getNotificationPolicy roundtrip", pol2,
                android.app.NotificationManager.class.getMethod("getNotificationPolicy").invoke(nm));

        Class<?> azCls = Class.forName("android.app.AutomaticZenRule");
        Object az = azCls.getConstructor(String.class, android.content.ComponentName.class,
                android.net.Uri.class, int.class, boolean.class)
                .newInstance("Bedtime", new android.content.ComponentName("com.example", "Zen"),
                        android.net.Uri.parse("content://zen/bed"), 2, true);
        String id = (String) android.app.NotificationManager.class.getMethod("addAutomaticZenRule", azCls).invoke(nm, az);
        assertNotNull("NM.addAutomaticZenRule", id);
        Object stored = android.app.NotificationManager.class.getMethod("getAutomaticZenRule", String.class).invoke(nm, id);   // a copy: the rule lives in the system (AC214)
        assertTrue("NM.removeAutomaticZenRule",
                ((Boolean) android.app.NotificationManager.class.getMethod("removeAutomaticZenRule", String.class)
                        .invoke(nm, id)).booleanValue());
        assertEquals("NM.getAutomaticZenRule", azCls.getMethod("getName").invoke(az), azCls.getMethod("getName").invoke(stored));   // after the removal, so a failure leaves no rule
    }

    public void testR90Next05NotificationBubblesAndMessaging() throws Throwable {
        Class<?> bmCls = Class.forName("android.app.Notification$BubbleMetadata");
        Class<?> bmbCls = Class.forName("android.app.Notification$BubbleMetadata$Builder");
        Object bmb = bmbCls.getConstructor().newInstance();
        bmbCls.getMethod("setDesiredHeight", int.class).invoke(bmb, 480);
        bmbCls.getMethod("setAutoExpandBubble", boolean.class).invoke(bmb, true);
        Object bm = bmbCls.getMethod("build").invoke(bmb);
        assertNotNull("BubbleMetadata.Builder.build", bm);
        assertEquals("BubbleMetadata.getDesiredHeight", 480L, ((Integer) bmCls.getMethod("getDesiredHeight").invoke(bm)).longValue());
        assertTrue("BubbleMetadata.getAutoExpandBubble", ((Boolean) bmCls.getMethod("getAutoExpandBubble").invoke(bm)).booleanValue());

        Class<?> msCls = Class.forName("android.app.Notification$MessagingStyle");
        Object ms = msCls.getConstructor(CharSequence.class).newInstance("Me");
        msCls.getMethod("setConversationTitle", CharSequence.class).invoke(ms, "Team Chat");
        msCls.getMethod("setGroupConversation", boolean.class).invoke(ms, true);
        msCls.getMethod("addMessage", CharSequence.class, long.class, CharSequence.class)
                .invoke(ms, "Hello!", 1000L, "Alice");
        assertEquals("MessagingStyle.getConversationTitle", "Team Chat",
                String.valueOf(msCls.getMethod("getConversationTitle").invoke(ms)));
        assertTrue("MessagingStyle.isGroupConversation",
                ((Boolean) msCls.getMethod("isGroupConversation").invoke(ms)).booleanValue());
        assertEquals("MessagingStyle.getMessages size", 1L,
                (long) ((java.util.List<?>) msCls.getMethod("getMessages").invoke(ms)).size());
    }

    public void testR90Next06ActivityAndTaskDescription() throws Throwable {
        Class<?> tdCls = Class.forName("android.app.ActivityManager$TaskDescription");
        Object td = tdCls.getConstructor(String.class, int.class, int.class).newInstance("MyTask", 0, 0xFF112233);
        android.os.Parcel parcel = android.os.Parcel.obtain();
        ((android.os.Parcelable) td).writeToParcel(parcel, 0);
        parcel.setDataPosition(0);
        android.os.Parcelable.Creator<?> cr = (android.os.Parcelable.Creator<?>) tdCls.getField("CREATOR").get(null);
        Object td2 = cr.createFromParcel(parcel);
        parcel.recycle();
        assertEquals("TaskDescription.getLabel", "MyTask", String.valueOf(tdCls.getMethod("getLabel").invoke(td2)));
        assertEquals("TaskDescription.getPrimaryColor", (long) 0xFF112233,
                ((Integer) tdCls.getMethod("getPrimaryColor").invoke(td2)).longValue());
        assertNotNull("Activity.setTaskDescription",
                android.app.Activity.class.getMethod("setTaskDescription", tdCls));
        assertNotNull("Activity.setTurnScreenOn",
                android.app.Activity.class.getMethod("setTurnScreenOn", boolean.class));
    }

    public void testR90Next07ContentResolverThumbnails() throws Throwable {
        assertNotNull("ContentResolver.loadThumbnail",
                android.content.ContentResolver.class.getMethod("loadThumbnail",
                        android.net.Uri.class, android.util.Size.class, android.os.CancellationSignal.class));
        assertNotNull("ContentResolver.canonicalize",
                android.content.ContentResolver.class.getMethod("canonicalize", android.net.Uri.class));
        assertNotNull("ContentResolver.refresh",
                android.content.ContentResolver.class.getMethod("refresh",
                        android.net.Uri.class, android.os.Bundle.class, android.os.CancellationSignal.class));
    }

    public void testR90Next08ViewNestedScrollAndMatrix() throws Throwable {
        assertNotNull("View.startNestedScroll", android.view.View.class.getMethod("startNestedScroll", int.class));
        assertNotNull("View.stopNestedScroll", android.view.View.class.getMethod("stopNestedScroll"));
        assertNotNull("View.hasNestedScrollingParent", android.view.View.class.getMethod("hasNestedScrollingParent"));
        assertNotNull("View.dispatchNestedPreScroll", android.view.View.class.getMethod("dispatchNestedPreScroll",
                int.class, int.class, int[].class, int[].class));
        assertNotNull("View.dispatchNestedScroll", android.view.View.class.getMethod("dispatchNestedScroll",
                int.class, int.class, int.class, int.class, int[].class));
        assertNotNull("View.dispatchNestedFling", android.view.View.class.getMethod("dispatchNestedFling",
                float.class, float.class, boolean.class));
        assertNotNull("View.dispatchNestedPreFling", android.view.View.class.getMethod("dispatchNestedPreFling",
                float.class, float.class));
        assertNotNull("View.isPivotSet", android.view.View.class.getMethod("isPivotSet"));
        assertNotNull("View.resetPivot", android.view.View.class.getMethod("resetPivot"));
        assertNotNull("View.transformMatrixToGlobal", android.view.View.class.getMethod("transformMatrixToGlobal",
                android.graphics.Matrix.class));
        assertNotNull("View.transformMatrixToLocal", android.view.View.class.getMethod("transformMatrixToLocal",
                android.graphics.Matrix.class));
        assertNotNull("View.getUniqueDrawingId", android.view.View.class.getMethod("getUniqueDrawingId"));

        android.hardware.display.DisplayManagerGlobal dmg = android.hardware.display.DisplayManagerGlobal.getInstance();
        final android.view.Display disp = dmg != null ? dmg.getRealDisplay(android.view.Display.DEFAULT_DISPLAY) : null;
        if (disp == null) return;
        android.content.Context viewCtx = new android.content.ContextWrapper(dummyCtx()) {
            @Override public Object getSystemService(String name) {
                if (android.content.Context.WINDOW_SERVICE.equals(name)) {
                    return java.lang.reflect.Proxy.newProxyInstance(
                            android.view.WindowManager.class.getClassLoader(),
                            new Class<?>[] { android.view.WindowManager.class },
                            new java.lang.reflect.InvocationHandler() {
                                public Object invoke(Object proxy, java.lang.reflect.Method method, Object[] args) {
                                    if ("getDefaultDisplay".equals(method.getName())) return disp;
                                    return null;
                                }
                            });
                }
                return super.getSystemService(name);
            }
        };
        android.view.View v = new android.view.View(viewCtx);
        android.view.View.class.getMethod("setNestedScrollingEnabled", boolean.class).invoke(v, true);
        assertTrue("View.isNestedScrollingEnabled",
                ((Boolean) android.view.View.class.getMethod("isNestedScrollingEnabled").invoke(v)).booleanValue());
        assertFalse("View.isPivotSet default",
                ((Boolean) android.view.View.class.getMethod("isPivotSet").invoke(v)).booleanValue());
        v.setPivotX(10f);
        assertTrue("View.isPivotSet after setPivotX",
                ((Boolean) android.view.View.class.getMethod("isPivotSet").invoke(v)).booleanValue());
        android.view.View.class.getMethod("resetPivot").invoke(v);
        assertFalse("View.isPivotSet after resetPivot",
                ((Boolean) android.view.View.class.getMethod("isPivotSet").invoke(v)).booleanValue());
        android.graphics.Matrix m = new android.graphics.Matrix();
        android.view.View.class.getMethod("transformMatrixToGlobal", android.graphics.Matrix.class).invoke(v, m);
        android.view.View.class.getMethod("transformMatrixToLocal", android.graphics.Matrix.class).invoke(v, m);
        assertTrue("View.getUniqueDrawingId > 0",
                ((Long) android.view.View.class.getMethod("getUniqueDrawingId").invoke(v)).longValue() != 0L);
    }

    public void testR90Next09GraphicsRenderNode() throws Throwable {
        Class<?> rnCls = Class.forName("android.graphics.RenderNode");
        Object rn = rnCls.getConstructor(String.class).newInstance("Card");
        rnCls.getMethod("setAlpha", float.class).invoke(rn, 0.5f);
        rnCls.getMethod("setElevation", float.class).invoke(rn, 8.0f);
        rnCls.getMethod("setPosition", int.class, int.class, int.class, int.class).invoke(rn, 10, 20, 110, 220);
        assertEquals("RenderNode.getWidth", 100L, ((Integer) rnCls.getMethod("getWidth").invoke(rn)).longValue());
        assertEquals("RenderNode.getHeight", 200L, ((Integer) rnCls.getMethod("getHeight").invoke(rn)).longValue());
        assertTrue("RenderNode.hasShadow", ((Boolean) rnCls.getMethod("hasShadow").invoke(rn)).booleanValue());
        assertTrue("RenderNode.hasIdentityMatrix", ((Boolean) rnCls.getMethod("hasIdentityMatrix").invoke(rn)).booleanValue());
        rnCls.getMethod("setTranslationX", float.class).invoke(rn, 5.0f);
        assertFalse("RenderNode.!hasIdentityMatrix after translate",
                ((Boolean) rnCls.getMethod("hasIdentityMatrix").invoke(rn)).booleanValue());
    }

    public void testR90Next10PackageManagerInstantCookie() throws Throwable {
        Class<?> apmCls = Class.forName("android.app.ApplicationPackageManager");
        java.lang.reflect.Constructor<?> ctor = apmCls.getDeclaredConstructors()[0];
        ctor.setAccessible(true);
        android.content.pm.PackageManager pm = (android.content.pm.PackageManager) ctor.newInstance(new Object[] { null, null });
        assertEquals("PM.getInstantAppCookieMaxBytes", 16384L,
                ((Integer) android.content.pm.PackageManager.class.getMethod("getInstantAppCookieMaxBytes").invoke(pm)).longValue());
        byte[] cookie = new byte[] { 1, 2, 3, 4 };
        android.content.pm.PackageManager.class.getMethod("updateInstantAppCookie", byte[].class).invoke(pm, cookie);
        byte[] got = (byte[]) android.content.pm.PackageManager.class.getMethod("getInstantAppCookie").invoke(pm);
        assertEquals("PM.getInstantAppCookie len", 4L, got != null ? (long) got.length : -1L);
        android.content.pm.PackageManager.class.getMethod("clearInstantAppCookie").invoke(pm);
        byte[] cleared = (byte[]) android.content.pm.PackageManager.class.getMethod("getInstantAppCookie").invoke(pm);
        assertEquals("PM.clearInstantAppCookie len", 0L, cleared != null ? (long) cleared.length : -1L);
    }

}
