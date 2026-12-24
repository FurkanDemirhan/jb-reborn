package jbr.ctxdiff;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.pm.*;
import android.net.Uri;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

final class Pm {
    private static List<String> names(ComponentInfo[] a) {
        if (a == null) return null;
        List<String> l = new ArrayList<String>();
        for (ComponentInfo i : a) l.add(i.name.replace("jbr.ctxdiff", "") + (i.enabled ? "" : "(off)") + (i.exported ? "+x" : ""));
        Collections.sort(l);
        return l;
    }
    private static List<String> resolved(List<ResolveInfo> a) {
        if (a == null) return null;
        List<String> l = new ArrayList<String>();
        for (ResolveInfo r : a) {
            ComponentInfo i = r.activityInfo != null ? r.activityInfo : r.serviceInfo != null ? r.serviceInfo : r.providerInfo;
            l.add(i.name.replace("jbr.ctxdiff", "") + " prio=" + r.priority + " def=" + r.isDefault + " match=" + Integer.toHexString(r.match) + " filter=" + (r.filter != null) + " pkg=" + (r.resolvePackageName != null) + " appinfo=" + (i.applicationInfo != null));
        }
        return l;
    }

    static void all(final Main c) throws Throwable {
        final PackageManager pm = c.getPackageManager();
        final String me = c.getPackageName();
        final int[] flags = { 0, PackageManager.GET_ACTIVITIES, PackageManager.GET_SERVICES, PackageManager.GET_RECEIVERS, PackageManager.GET_PROVIDERS, PackageManager.GET_META_DATA, PackageManager.GET_PERMISSIONS, PackageManager.GET_SIGNATURES,
            0x08000000, PackageManager.GET_CONFIGURATIONS, PackageManager.GET_INSTRUMENTATION, PackageManager.GET_SHARED_LIBRARY_FILES, PackageManager.GET_URI_PERMISSION_PATTERNS, PackageManager.GET_GIDS, PackageManager.GET_INTENT_FILTERS,
            PackageManager.GET_ACTIVITIES | 0x200, PackageManager.GET_ACTIVITIES | PackageManager.GET_META_DATA, PackageManager.GET_PROVIDERS | PackageManager.GET_META_DATA, 0x2000,
            0x20000, 0x100000, -1 };
        for (final int f : flags) L.t("getPackageInfo(" + Integer.toHexString(f) + ")", new L.C() { public Object get() throws Exception {
            PackageInfo p = pm.getPackageInfo(me, f);
            return "v=" + p.versionCode + "/" + p.getLongVersionCode() + "/" + p.versionName + " act=" + L.s(names(p.activities), 0) + " svc=" + L.s(names(p.services), 0) + " rcv=" + L.s(names(p.receivers), 0) + " prv=" + L.s(names(p.providers), 0)
                + " perm=" + (p.requestedPermissions == null ? "-" : p.requestedPermissions.length) + " flags=" + L.s(p.requestedPermissionsFlags, 0) + " own=" + (p.permissions == null ? "-" : p.permissions.length) + " sig=" + (p.signatures == null ? "-" : p.signatures.length)
                + " signing=" + (p.signingInfo != null) + " feat=" + (p.reqFeatures == null ? "-" : p.reqFeatures.length) + " conf=" + (p.configPreferences == null ? "-" : p.configPreferences.length) + " instr=" + (p.instrumentation == null ? "-" : p.instrumentation.length)
                + " gids=" + (p.gids == null ? "-" : "n") + " meta=" + (p.applicationInfo.metaData != null) + " times=" + (p.firstInstallTime > 0 && p.lastUpdateTime >= p.firstInstallTime); } });
        L.t("getPackageInfo(nope)", new L.C() { public Object get() throws Exception { return pm.getPackageInfo("no.such.pkg", 0); } });
        L.t("getPackageInfo(null)", new L.C() { public Object get() throws Exception { return pm.getPackageInfo((String) null, 0); } });
        L.t("getPackageInfo(VersionedPackage)", new L.C() { public Object get() throws Exception { return pm.getPackageInfo(new VersionedPackage(me, 7), 0).versionCode; } });
        L.t("getPackageInfo(android).versionCode", new L.C() { public Object get() throws Exception { return pm.getPackageInfo("android", PackageManager.GET_SIGNATURES).signatures.length; } });
        L.t("getApplicationInfo(nope)", new L.C() { public Object get() throws Exception { return pm.getApplicationInfo("no.such.pkg", 0); } });
        final ApplicationInfo ai = c.getApplicationInfo();
        L.t("ai.sourceDir", new L.C() { public Object get() { return new java.io.File(ai.sourceDir).canRead() + " public=" + ai.sourceDir.equals(ai.publicSourceDir); } });
        L.t("ai.nativeLibraryDir", new L.C() { public Object get() { return ai.nativeLibraryDir != null && new java.io.File(ai.nativeLibraryDir).isAbsolute(); } });
        L.t("ai.dataDir", new L.C() { public Object get() { return ai.dataDir; } });
        L.t("ai.deviceProtectedDataDir", new L.C() { public Object get() { return ai.deviceProtectedDataDir; } });
        L.t("ai.sdk", new L.C() { public Object get() { return ai.targetSdkVersion + " " + ai.minSdkVersion; } });
        L.t("ai.flags", new L.C() { public Object get() {
            int[] f = { ApplicationInfo.FLAG_HAS_CODE, ApplicationInfo.FLAG_ALLOW_BACKUP, ApplicationInfo.FLAG_SUPPORTS_RTL, ApplicationInfo.FLAG_LARGE_HEAP, ApplicationInfo.FLAG_DEBUGGABLE, ApplicationInfo.FLAG_INSTALLED, ApplicationInfo.FLAG_SYSTEM, ApplicationInfo.FLAG_ALLOW_CLEAR_USER_DATA, 1 << 28, 1 << 27 };
            StringBuilder b = new StringBuilder(); for (int x : f) b.append((ai.flags & x) != 0 ? 1 : 0); return b; } });
        L.t("ai.category/uiOptions", new L.C() { public Object get() { return ai.category + " " + ai.uiOptions + " " + ApplicationInfo.getCategoryTitle(c, ai.category); } });
        L.t("ai.names", new L.C() { public Object get() { return ai.className + " proc=" + ai.processName + " task=" + ai.taskAffinity + " factory=" + ai.appComponentFactory + " enabled=" + ai.enabled + " uid=" + (ai.uid == android.os.Process.myUid()) + " theme=" + (ai.theme != 0) + " icon=" + (ai.icon != 0) + " label=" + (ai.labelRes != 0); } });
        L.t("ai.metaData", new L.C() { public Object get() throws Exception { android.os.Bundle b = pm.getApplicationInfo(me, PackageManager.GET_META_DATA).metaData; return "str=" + b.getString("m.string") + " int=" + b.getInt("m.int") + " bool=" + b.getBoolean("m.bool") + " float=" + b.getFloat("m.float") + " color=" + b.getInt("m.color") + " res=" + (b.getInt("m.res") == R.xml.paths) + " strref=" + b.getString("m.strref") + " type=" + L.cls(b.get("m.strref")); } });
        L.t("ai.metaData(without flag)", new L.C() { public Object get() throws Exception { return pm.getApplicationInfo(me, 0).metaData; } });
        L.t("ai.loadLabel", new L.C() { public Object get() { return ai.loadLabel(pm); } });
        L.t("ai.loadIcon", new L.C() { public Object get() { return ai.loadIcon(pm).getClass().getSimpleName(); } });
        L.t("ai.loadXmlMetaData", new L.C() { public Object get() throws Exception { ApplicationInfo a = pm.getApplicationInfo(me, PackageManager.GET_META_DATA); return a.loadXmlMetaData(pm, "m.res") != null; } });
        L.t("ai.parcel roundtrip", new L.C() { public Object get() { android.os.Parcel p = android.os.Parcel.obtain(); ai.writeToParcel(p, 0); p.setDataPosition(0); ApplicationInfo x = ApplicationInfo.CREATOR.createFromParcel(p); p.recycle(); return x.category + " " + x.minSdkVersion + " " + x.targetSdkVersion + " " + x.appComponentFactory + " " + (x.splitSourceDirs == null ? 0 : x.splitSourceDirs.length); } });

        for (final String n : new String[] { "Main", "Child", "Off", "Alias", "Nope" }) L.t("getActivityInfo(" + n + ")", new L.C() { public Object get() throws Exception {
            ActivityInfo a = pm.getActivityInfo(new ComponentName(me, me + "." + n), PackageManager.GET_META_DATA);
            return "exp=" + a.exported + " en=" + a.enabled + "/" + a.isEnabled() + " launch=" + a.launchMode + " cc=" + Integer.toHexString(a.configChanges) + " orient=" + a.screenOrientation + " soft=" + a.softInputMode + " parent=" + a.parentActivityName + " target=" + a.targetActivity
                + " theme=" + (a.theme != 0) + "/" + (a.getThemeResource() != 0) + " task=" + a.taskAffinity + " proc=" + a.processName + " flags=" + Integer.toHexString(a.flags) + " icon=" + (a.getIconResource() != 0) + " label=" + a.loadLabel(pm) + " doc=" + a.documentLaunchMode + " persist=" + a.persistableMode + " color=" + a.colorMode; } });
        L.t("getServiceInfo(Svc)", new L.C() { public Object get() throws Exception { ServiceInfo s = pm.getServiceInfo(new ComponentName(c, Svc.class), 0); return "exp=" + s.exported + " proc=" + s.processName + " flags=" + s.flags + " fg=" + s.getForegroundServiceType() + " perm=" + s.permission; } });
        L.t("getServiceInfo(Isolated)", new L.C() { public Object get() throws Exception { ServiceInfo s = pm.getServiceInfo(new ComponentName(c, Svc.Isolated.class), 0); return (s.flags & ServiceInfo.FLAG_ISOLATED_PROCESS) != 0; } });
        L.t("getReceiverInfo(Rx)", new L.C() { public Object get() throws Exception { return pm.getReceiverInfo(new ComponentName(c, Rx.class), 0).exported; } });
        L.t("getProviderInfo(Prov)", new L.C() { public Object get() throws Exception { ProviderInfo p = pm.getProviderInfo(new ComponentName(c, Prov.class), PackageManager.GET_META_DATA); return p.authority + " grant=" + p.grantUriPermissions + " meta=" + (p.metaData != null) + " init=" + p.initOrder + " multi=" + p.multiprocess; } });
        L.t("getServiceInfo(nope)", new L.C() { public Object get() throws Exception { return pm.getServiceInfo(new ComponentName(me, "x"), 0); } });
        L.t("getInstrumentationInfo(nope)", new L.C() { public Object get() throws Exception { return pm.getInstrumentationInfo(new ComponentName(me, "x"), 0); } });

        final Object[][] intents = {
            { "VIEW", new Intent("jbr.ctxdiff.VIEW").setData(Uri.parse("ctxdiff://h/x")).setPackage(me) }, { "VIEW-nopkg", new Intent("jbr.ctxdiff.VIEW").setData(Uri.parse("ctxdiff://h/x")) },
            { "VIEW-wrong-scheme", new Intent("jbr.ctxdiff.VIEW").setData(Uri.parse("other://h/x")) }, { "ALIAS", new Intent("jbr.ctxdiff.ALIAS") }, { "OFF", new Intent("jbr.ctxdiff.OFF") },
            { "MAIN-LAUNCHER", new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(me) }, { "explicit", new Intent().setClass(c, Child.class) }, { "none", new Intent("jbr.ctxdiff.NONE") }, { "empty", new Intent() } };
        for (final Object[] i : intents) {
            final Intent in = (Intent) i[1];
            for (final int f : new int[] { 0, PackageManager.MATCH_DEFAULT_ONLY, PackageManager.GET_RESOLVED_FILTER | 0x20000, 0x200 })
                L.t("queryIntentActivities(" + i[0] + "," + Integer.toHexString(f) + ")", new L.C() { public Object get() { return resolved(pm.queryIntentActivities(in, f)); } });
            L.t("resolveActivity(" + i[0] + ")", new L.C() { public Object get() { ResolveInfo r = pm.resolveActivity(in, 0); return r == null ? "null" : resolved(Collections.singletonList(r)); } });
            L.t("intent.resolveActivity(" + i[0] + ")", new L.C() { public Object get() { return in.resolveActivity(pm); } });
        }
        L.t("queryIntentServices(SVC)", new L.C() { public Object get() { return resolved(pm.queryIntentServices(new Intent("jbr.ctxdiff.SVC").setPackage(me), 0)); } });
        L.t("resolveService(none)", new L.C() { public Object get() { return pm.resolveService(new Intent("jbr.ctxdiff.NONE"), 0); } });
        L.t("queryBroadcastReceivers(STATIC)", new L.C() { public Object get() { return resolved(pm.queryBroadcastReceivers(new Intent("jbr.ctxdiff.STATIC"), 0)); } });
        L.t("queryBroadcastReceivers(BOOT)!=null", new L.C() { public Object get() { return pm.queryBroadcastReceivers(new Intent(Intent.ACTION_BOOT_COMPLETED), 0) != null; } });
        L.t("resolveContentProvider", new L.C() { public Object get() { ProviderInfo p = pm.resolveContentProvider("jbr.ctxdiff.r2", 0); return p == null ? "null" : p.name + " " + p.processName; } });
        L.t("resolveContentProvider(nope)", new L.C() { public Object get() { return pm.resolveContentProvider("no.such", 0); } });
        L.t("queryContentProviders(own process)", new L.C() { public Object get() { return pm.queryContentProviders(me, android.os.Process.myUid(), 0).size(); } });
        final String[][] views = { { "android.intent.action.VIEW", "https://example.com" }, { "android.intent.action.VIEW", "market://details?id=x" }, { "android.intent.action.VIEW", "geo:0,0" }, { "android.intent.action.DIAL", "tel:1" }, { "android.intent.action.SENDTO", "mailto:a@example.com" },
            { "android.intent.action.SENDTO", "smsto:1" }, { "android.settings.SETTINGS", null }, { "android.settings.APPLICATION_DETAILS_SETTINGS", "package:jbr.ctxdiff" }, { "android.settings.ACCESSIBILITY_SETTINGS", null }, { "android.settings.action.MANAGE_OVERLAY_PERMISSION", null }, { "android.settings.APP_NOTIFICATION_SETTINGS", null },
            { "android.settings.IGNORE_BATTERY_OPTIMIZATION_SETTINGS", null }, { "android.settings.MANAGE_UNKNOWN_APP_SOURCES", null }, { "android.intent.action.OPEN_DOCUMENT", null }, { "android.intent.action.GET_CONTENT", null }, { "android.intent.action.OPEN_DOCUMENT_TREE", null }, { "android.intent.action.CREATE_DOCUMENT", null }, { "android.media.action.IMAGE_CAPTURE", null }, { "android.intent.action.PICK", null }, { "android.speech.action.RECOGNIZE_SPEECH", null } };
        for (final String[] v : views) L.t("canResolve(" + v[0] + (v[1] == null ? "" : " " + v[1]) + ")", new L.C() { public Object get() {
            Intent i = new Intent(v[0]); if (v[1] != null) i.setData(Uri.parse(v[1]));
            if (v[0].endsWith("DOCUMENT") || v[0].endsWith("CONTENT")) { i.setType("*/*"); if (!v[0].endsWith("GET_CONTENT")) i.addCategory(Intent.CATEGORY_OPENABLE); }
            if (v[0].endsWith("PICK")) i.setType("image/*");
            return !pm.queryIntentActivities(i, PackageManager.MATCH_DEFAULT_ONLY).isEmpty(); } });
        L.t("getLaunchIntentForPackage", new L.C() { public Object get() { Intent i = pm.getLaunchIntentForPackage(me); return i.getAction() + " " + L.s(i.getComponent(), 0) + " " + i.getCategories() + " " + Integer.toHexString(i.getFlags()) + " " + i.getPackage(); } });
        L.t("getLaunchIntentForPackage(nope)", new L.C() { public Object get() { return pm.getLaunchIntentForPackage("no.such"); } });
        for (final String f : new String[] { "android.hardware.camera", "android.hardware.camera.front", "android.hardware.camera.any", "android.hardware.touchscreen", "android.hardware.telephony", "android.hardware.wifi", "android.hardware.bluetooth_le", "android.hardware.nfc", "android.hardware.fingerprint",
            "android.hardware.vulkan.level", "android.hardware.ram.low", "android.software.webview", "android.software.leanback", "android.software.picture_in_picture", "android.software.app_widgets", "android.software.autofill", "android.software.managed_users", "android.hardware.type.watch", "android.hardware.type.pc", "android.software.freeform_window_management", "android.hardware.opengles.aep", "android.software.midi", "android.software.live_wallpaper", "android.software.input_methods", "android.hardware.audio.output", "x.y" })
            L.t("hasSystemFeature(" + f + ")", new L.C() { public Object get() { return pm.hasSystemFeature(f) + (f.equals("x.y") ? " " + pm.hasSystemFeature(f, 1) : ""); } });
        L.t("getSystemAvailableFeatures has gl", new L.C() { public Object get() { for (FeatureInfo f : pm.getSystemAvailableFeatures()) if (f.name == null) return f.reqGlEsVersion >= 0x20000; return "none"; } });
        L.t("getSystemSharedLibraryNames", new L.C() { public Object get() { List<String> l = java.util.Arrays.asList(pm.getSystemSharedLibraryNames()); return "apache=" + l.contains("org.apache.http.legacy") + " testrunner=" + l.contains("android.test.runner"); } });
        L.t("getSharedLibraries!=null", new L.C() { public Object get() { return pm.getSharedLibraries(0) != null; } });
        L.t("getNameForUid", new L.C() { public Object get() { return pm.getNameForUid(android.os.Process.myUid()); } });
        L.t("getPackagesForUid", new L.C() { public Object get() { return pm.getPackagesForUid(android.os.Process.myUid()); } });
        L.t("getPackagesForUid(99999999)", new L.C() { public Object get() { return pm.getPackagesForUid(999999); } });
        L.t("getPackageUid", new L.C() { public Object get() throws Exception { return pm.getPackageUid(me, 0) == android.os.Process.myUid(); } });
        L.t("getPackageGids!=null", new L.C() { public Object get() throws Exception { return pm.getPackageGids(me) != null; } });
        L.t("getInstallerPackageName(self)", new L.C() { public Object get() { return pm.getInstallerPackageName(me) == null; } });
        L.t("getInstallerPackageName(nope)", new L.C() { public Object get() { return pm.getInstallerPackageName("no.such"); } });
        L.t("isInstantApp/safeMode/cookie", new L.C() { public Object get() { return pm.isInstantApp() + " " + pm.isSafeMode() + " " + pm.getInstantAppCookie().length + " " + pm.getInstantAppCookieMaxBytes(); } });
        L.t("canRequestPackageInstalls", new L.C() { public Object get() { return pm.canRequestPackageInstalls(); } });
        L.t("getChangedPackages(0)", new L.C() { public Object get() { return pm.getChangedPackages(Integer.MAX_VALUE); } });
        L.t("getPermissionInfo(CAMERA)", new L.C() { public Object get() throws Exception { PermissionInfo p = pm.getPermissionInfo("android.permission.CAMERA", 0); return p.getProtection() + " group=" + p.group; } });
        L.t("getPermissionInfo(INTERNET)", new L.C() { public Object get() throws Exception { PermissionInfo p = pm.getPermissionInfo("android.permission.INTERNET", 0); return p.getProtection() + " group=" + p.group; } });
        L.t("getPermissionInfo(nope)", new L.C() { public Object get() throws Exception { return pm.getPermissionInfo("x.y", 0); } });
        L.t("getPermissionGroupInfo(CAMERA)", new L.C() { public Object get() throws Exception { return pm.getPermissionGroupInfo("android.permission-group.CAMERA", 0).name; } });
        L.t("queryPermissionsByGroup(CAMERA)", new L.C() { public Object get() throws Exception { for (PermissionInfo p : pm.queryPermissionsByGroup("android.permission-group.CAMERA", 0)) if (p.name.equals("android.permission.CAMERA")) return true; return false; } });
        L.t("checkPermission", new L.C() { public Object get() { return pm.checkPermission("android.permission.INTERNET", me) + " " + pm.checkPermission("x.y", me) + " " + pm.checkPermission("android.permission.INTERNET", "no.such"); } });
        L.t("isPermissionRevokedByPolicy", new L.C() { public Object get() { return pm.isPermissionRevokedByPolicy("android.permission.CAMERA", me); } });
        L.t("getApplicationLabel", new L.C() { public Object get() { return pm.getApplicationLabel(ai); } });
        L.t("getApplicationIcon", new L.C() { public Object get() throws Exception { return pm.getApplicationIcon(me).getClass().getSimpleName(); } });
        L.t("getApplicationIcon(nope)", new L.C() { public Object get() throws Exception { return pm.getApplicationIcon("no.such"); } });
        L.t("getActivityIcon", new L.C() { public Object get() throws Exception { return pm.getActivityIcon(new ComponentName(c, Child.class)).getClass().getSimpleName(); } });
        L.t("getDefaultActivityIcon", new L.C() { public Object get() { return pm.getDefaultActivityIcon() != null; } });
        L.t("getDrawable(pkg)", new L.C() { public Object get() { return pm.getDrawable(me, R.drawable.shape, ai).getClass().getSimpleName(); } });
        L.t("getText(pkg)", new L.C() { public Object get() { return pm.getText(me, R.string.app_name, null); } });
        L.t("getXml(pkg)", new L.C() { public Object get() { return pm.getXml(me, R.xml.paths, null) != null; } });
        L.t("getResourcesForApplication(nope)", new L.C() { public Object get() throws Exception { return pm.getResourcesForApplication("no.such"); } });
        L.t("getResourcesForActivity", new L.C() { public Object get() throws Exception { return pm.getResourcesForActivity(c.getComponentName()).getString(R.string.app_name); } });
        L.t("getUserBadgedLabel", new L.C() { public Object get() { return pm.getUserBadgedLabel("a", android.os.Process.myUserHandle()); } });
        L.t("getComponentEnabledSetting", new L.C() { public Object get() { return pm.getComponentEnabledSetting(new ComponentName(c, Child.class)) + " " + pm.getApplicationEnabledSetting(me); } });
        L.t("getComponentEnabledSetting(nope)", new L.C() { public Object get() { return pm.getComponentEnabledSetting(new ComponentName(me, "x")); } });
        L.t("getApplicationEnabledSetting(nope)", new L.C() { public Object get() { return pm.getApplicationEnabledSetting("no.such"); } });
        L.t("setComponentEnabledSetting(Off)", new L.C() { public Object get() throws Exception {
            ComponentName n = new ComponentName(me, me + ".Off");
            pm.setComponentEnabledSetting(n, PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP);
            String r = pm.getComponentEnabledSetting(n) + " q=" + pm.queryIntentActivities(new Intent("jbr.ctxdiff.OFF"), 0).size() + " info=" + pm.getActivityInfo(n, 0).enabled;
            pm.setComponentEnabledSetting(n, PackageManager.COMPONENT_ENABLED_STATE_DEFAULT, PackageManager.DONT_KILL_APP);
            return r; } });
        L.t("checkSignatures", new L.C() { public Object get() { return pm.checkSignatures(me, me) + " " + pm.checkSignatures(me, "android") + " " + pm.checkSignatures(me, "no.such"); } });
        L.t("hasSigningCertificate", new L.C() { public Object get() throws Exception { byte[] s = pm.getPackageInfo(me, PackageManager.GET_SIGNATURES).signatures[0].toByteArray(); return pm.hasSigningCertificate(me, s, 0); } });
        L.t("signingInfo", new L.C() { public Object get() throws Exception { SigningInfo s = pm.getPackageInfo(me, 0x08000000).signingInfo; return s.hasMultipleSigners() + " " + s.hasPastSigningCertificates() + " " + s.getApkContentsSigners().length + " " + s.getSigningCertificateHistory().length; } });
        L.t("getPackageArchiveInfo(self)", new L.C() { public Object get() { PackageInfo p = pm.getPackageArchiveInfo(ai.sourceDir, PackageManager.GET_META_DATA | PackageManager.GET_ACTIVITIES | PackageManager.GET_SIGNATURES); return p.packageName + " " + p.versionCode + " act=" + (p.activities != null ? p.activities.length : -1) + " meta=" + (p.applicationInfo.metaData != null) + " sig=" + (p.signatures != null) + " src=" + p.applicationInfo.sourceDir; } });
        L.t("getPackageArchiveInfo(missing)", new L.C() { public Object get() { return pm.getPackageArchiveInfo("/nonexistent", 0); } });
        L.t("getInstalledPackages has self", new L.C() { public Object get() { for (PackageInfo p : pm.getInstalledPackages(0)) if (p.packageName.equals(me)) return true; return false; } });
        L.t("getInstalledApplications>1", new L.C() { public Object get() { return pm.getInstalledApplications(PackageManager.GET_META_DATA).size() > 1; } });
        L.t("getPackagesHoldingPermissions", new L.C() { public Object get() { return pm.getPackagesHoldingPermissions(new String[] { "jbr.ctxdiff.PERM" }, 0).size(); } });
        L.t("getPreferredActivities", new L.C() { public Object get() { return pm.getPreferredActivities(new ArrayList<android.content.IntentFilter>(), new ArrayList<ComponentName>(), me); } });
        L.t("verifyPendingInstall?getLeanbackLaunchIntent", new L.C() { public Object get() { return pm.getLeanbackLaunchIntentForPackage(me); } });
    }
}
