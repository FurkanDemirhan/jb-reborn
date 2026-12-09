#!/usr/bin/env python3
"""C53: ConnectivityManager.NetworkCallback becomes live (compat API 21/24/26). Before, only one onAvailable() was posted at
registration, and only if a network was already up: apps started before Wi-Fi connected (or after a Wi-Fi drop) never learned
about the network (WorkManager network constraints, OkHttp/Coil "offline" states -- suspected in F-Droid's stalled repo sync).
Now each callback gets a CONNECTIVITY_ACTION receiver on the application context: onAvailable/onCapabilitiesChanged/onLost follow the
real default network; the sticky broadcast delivers the initial state. Adds the Handler overloads (API 26) and requestNetwork (API 21).
Apply when no build runs; commit on jbr-dev in frameworks/base."""
import os
p = os.environ.get("JBR_ROOT", "/Volumes/Android-Source") + "/aosp-4.2.2/frameworks/base/core/java/android/net/ConnectivityManager.java"
s = open(p).read()
if "jbr [C53]" in s: raise SystemExit("already applied")
old = s[s.index("    public void registerNetworkCallback(NetworkRequest request, final NetworkCallback callback) {"):
        s.index("    public void unregisterNetworkCallback(NetworkCallback callback) {\n    }") + len("    public void unregisterNetworkCallback(NetworkCallback callback) {\n    }")]
assert "callback.onAvailable(n);" in old and s.count(old) == 1
new = """    // jbr [C53]: live callbacks driven by the CONNECTIVITY_ACTION broadcast (sticky: the receiver also gets the current state)
    private static final java.util.HashMap<NetworkCallback, android.content.BroadcastReceiver> sJbrCallbacks =
            new java.util.HashMap<NetworkCallback, android.content.BroadcastReceiver>();

    public void registerNetworkCallback(NetworkRequest request, NetworkCallback callback) {
        registerNetworkCallback(request, callback, null);
    }

    public void registerNetworkCallback(NetworkRequest request, final NetworkCallback callback, android.os.Handler handler) {
        if (callback == null) throw new IllegalArgumentException("null NetworkCallback");
        final Context app = android.app.ActivityThread.currentApplication();
        if (app == null) {   // no application (system process / early init): one-shot like before
            final Network n = getActiveNetwork();
            if (n != null) {
                new android.os.Handler(android.os.Looper.getMainLooper()).post(new Runnable() {
                    public void run() {
                        callback.onAvailable(n);
                        callback.onCapabilitiesChanged(n, getNetworkCapabilities(n));
                    }
                });
            }
            return;
        }
        android.content.BroadcastReceiver r = new android.content.BroadcastReceiver() {
            private Network mLast;
            private NetworkCapabilities mLastCaps;
            @Override public void onReceive(Context c, android.content.Intent i) {
                Network n = getActiveNetwork();
                int last = mLast == null ? -1 : mLast.netId, now = n == null ? -1 : n.netId;
                if (last != -1 && last != now) callback.onLost(mLast);
                NetworkCapabilities caps = n == null ? null : getNetworkCapabilities(n);
                if (now != -1 && last != now) {
                    callback.onAvailable(n);
                    callback.onCapabilitiesChanged(n, caps);
                } else if (now != -1 && caps != null && mLastCaps != null && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
                        != mLastCaps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)) {
                    callback.onCapabilitiesChanged(n, caps);
                }
                mLast = n;
                mLastCaps = caps;
            }
        };
        synchronized (sJbrCallbacks) {
            if (sJbrCallbacks.containsKey(callback)) throw new IllegalArgumentException("NetworkCallback was already registered");
            sJbrCallbacks.put(callback, r);
        }
        app.registerReceiver(r, new android.content.IntentFilter(CONNECTIVITY_ACTION), null, handler);
    }

    public void registerDefaultNetworkCallback(NetworkCallback callback) {
        registerNetworkCallback(null, callback, null);
    }

    public void registerDefaultNetworkCallback(NetworkCallback callback, android.os.Handler handler) {
        registerNetworkCallback(null, callback, handler);
    }

    public void requestNetwork(NetworkRequest request, NetworkCallback callback) {
        registerNetworkCallback(request, callback, null);
    }

    public void unregisterNetworkCallback(NetworkCallback callback) {
        android.content.BroadcastReceiver r;
        synchronized (sJbrCallbacks) {
            r = sJbrCallbacks.remove(callback);
        }
        Context app = android.app.ActivityThread.currentApplication();
        if (r != null && app != null) {
            try {
                app.unregisterReceiver(r);
            } catch (IllegalArgumentException e) {
                // already gone
            }
        }
    }"""
s = s.replace(old, new); open(p, "w").write(s); print("C53 applied")
