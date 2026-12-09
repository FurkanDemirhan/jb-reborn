/* jbr [compat API 24]: hand-written. The 4.2.2 WebView has no service workers: the controller exists (apps call getInstance() unconditionally), accepts a client and never uses it. */
package android.webkit;

/**
 * jbr [compat API 24]: see above.
 * @hide
 */
public abstract class ServiceWorkerController {
    private static ServiceWorkerController sInstance;

    public ServiceWorkerController() { }

    public static synchronized ServiceWorkerController getInstance() {
        if (sInstance == null) {
            sInstance = new ServiceWorkerController() {
                private final ServiceWorkerWebSettings mSettings = new ServiceWorkerWebSettings() {
                    private boolean mBlockNetwork, mAllowContent = true, mAllowFile;
                    private int mCacheMode = -1;
                    public void setCacheMode(int m) { mCacheMode = m; }
                    public int getCacheMode() { return mCacheMode; }
                    public void setAllowContentAccess(boolean a) { mAllowContent = a; }
                    public boolean getAllowContentAccess() { return mAllowContent; }
                    public void setAllowFileAccess(boolean a) { mAllowFile = a; }
                    public boolean getAllowFileAccess() { return mAllowFile; }
                    public void setBlockNetworkLoads(boolean b) { mBlockNetwork = b; }
                    public boolean getBlockNetworkLoads() { return mBlockNetwork; }
                };
                public ServiceWorkerWebSettings getServiceWorkerWebSettings() { return mSettings; }
                public void setServiceWorkerClient(ServiceWorkerClient client) { }
            };
        }
        return sInstance;
    }

    public abstract ServiceWorkerWebSettings getServiceWorkerWebSettings();

    public abstract void setServiceWorkerClient(ServiceWorkerClient client);
}
