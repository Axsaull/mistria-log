package com.mistrialog.fieldsofmistria;

import android.app.Activity;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.content.res.Configuration;
import android.net.Uri;
import android.os.Binder;
import android.os.Bundle;
import android.os.IBinder;
import android.os.Parcel;
import android.util.SparseArray;
import android.webkit.CookieManager;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import java.util.Arrays;
import java.util.List;

/**
 * Launches Mistria Log as a verified full-screen Trusted Web Activity (TWA)
 * with dynamic Light (Sunlit Mistria Meadow) and Dark (Caldarus Grove) Android
 * system status and navigation bar colors.
 */
public class LauncherActivity extends Activity {
    private static final String APP_HOST = "mistria-companion.cloud.run";
    private static final String APP_URL = "https://" + APP_HOST;

    private static final String ACTION_CUSTOM_TABS_CONNECTION =
            "android.support.customtabs.action.CustomTabsService";
    private static final String CUSTOM_TABS_INTERFACE =
            "android.support.customtabs.ICustomTabsService";
    private static final String EXTRA_SESSION =
            "android.support.customtabs.extra.SESSION";
    private static final String EXTRA_TOOLBAR_COLOR =
            "android.support.customtabs.extra.TOOLBAR_COLOR";
    private static final String EXTRA_NAV_BAR_COLOR =
            "androidx.browser.customtabs.extra.NAVIGATION_BAR_COLOR";
    private static final String EXTRA_NAV_BAR_DIVIDER_COLOR =
            "androidx.browser.customtabs.extra.NAVIGATION_BAR_DIVIDER_COLOR";
    private static final String EXTRA_COLOR_SCHEME =
            "androidx.browser.customtabs.extra.COLOR_SCHEME";
    private static final String EXTRA_COLOR_SCHEME_PARAMS =
            "androidx.browser.customtabs.extra.COLOR_SCHEME_PARAMS";
    private static final String EXTRA_LAUNCH_AS_TWA =
            "android.support.customtabs.extra.LAUNCH_AS_TRUSTED_WEB_ACTIVITY";
    private static final String EXTRA_ENABLE_URLBAR_HIDING =
            "android.support.customtabs.extra.ENABLE_URLBAR_HIDING";
    private static final String EXTRA_TITLE_VISIBILITY =
            "android.support.customtabs.extra.TITLE_VISIBILITY";

    private static final int COLOR_SCHEME_SYSTEM = 0;
    private static final int COLOR_SCHEME_LIGHT = 1;
    private static final int COLOR_SCHEME_DARK = 2;

    // Caldarus Emerald & Moonstone Light (Sunlit Mistria Meadow)
    private static final int LIGHT_TOOLBAR = 0xFFEDF6F1;
    private static final int LIGHT_NAV_BAR = 0xFFEDF6F1;
    private static final int LIGHT_NAV_DIVIDER = 0x00000000;

    // Caldarus Emerald & Moonstone Dark (Caldarus Grove)
    private static final int DARK_TOOLBAR = 0xFF0A1713;
    private static final int DARK_NAV_BAR = 0xFF0A1713;
    private static final int DARK_NAV_DIVIDER = 0x00000000;

    private static final int TRANSACTION_WARMUP = IBinder.FIRST_CALL_TRANSACTION + 1;
    private static final int TRANSACTION_NEW_SESSION = IBinder.FIRST_CALL_TRANSACTION + 2;

    private static final List<String> PREFERRED_PROVIDERS = Arrays.asList(
            "com.android.chrome",
            "com.chrome.beta",
            "com.chrome.dev",
            "com.google.android.apps.chrome"
    );

    private ServiceConnection serviceConnection;
    private boolean launchedTwa = false;
    private WebView fallbackWebView;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        applySystemBarColors();
        String targetUrl = resolveInitialUrl(getIntent());
        String providerPackage = findCustomTabsProvider();
        if (providerPackage != null) {
            bindAndLaunchTwa(providerPackage, targetUrl);
        } else {
            openWebViewFallback(targetUrl);
        }
    }

    private boolean isNightMode() {
        int nightFlags = getResources().getConfiguration().uiMode
                & Configuration.UI_MODE_NIGHT_MASK;
        return nightFlags == Configuration.UI_MODE_NIGHT_YES;
    }

    private void applySystemBarColors() {
        boolean dark = isNightMode();
        getWindow().setStatusBarColor(dark ? DARK_TOOLBAR : LIGHT_TOOLBAR);
        getWindow().setNavigationBarColor(dark ? DARK_NAV_BAR : LIGHT_NAV_BAR);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) {
            getWindow().setNavigationBarDividerColor(0x00000000);
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            getWindow().setNavigationBarContrastEnforced(false);
        }
    }

    @Override
    protected void onRestart() {
        super.onRestart();
        if (launchedTwa && fallbackWebView == null) {
            finish();
        }
    }

    @Override
    protected void onDestroy() {
        if (serviceConnection != null) {
            try {
                unbindService(serviceConnection);
            } catch (IllegalArgumentException ignored) {
            }
            serviceConnection = null;
        }
        super.onDestroy();
    }

    @Override
    public void onBackPressed() {
        if (fallbackWebView != null && fallbackWebView.canGoBack()) {
            fallbackWebView.goBack();
            return;
        }
        super.onBackPressed();
    }

    private String resolveInitialUrl(Intent intent) {
        if (intent != null && intent.getData() != null) {
            Uri data = intent.getData();
            if ("https".equalsIgnoreCase(data.getScheme())
                    && APP_HOST.equalsIgnoreCase(data.getHost())) {
                return data.toString();
            }
        }
        return APP_URL;
    }

    private String findCustomTabsProvider() {
        PackageManager pm = getPackageManager();
        for (String pkg : PREFERRED_PROVIDERS) {
            Intent serviceIntent = new Intent(ACTION_CUSTOM_TABS_CONNECTION);
            serviceIntent.setPackage(pkg);
            if (pm.resolveService(serviceIntent, 0) != null) {
                return pkg;
            }
        }
        Intent genericIntent = new Intent(ACTION_CUSTOM_TABS_CONNECTION);
        List<ResolveInfo> services = pm.queryIntentServices(genericIntent, 0);
        if (services != null && !services.isEmpty()) {
            return services.get(0).serviceInfo.packageName;
        }
        return null;
    }

    private void bindAndLaunchTwa(final String providerPackage, final String url) {
        final Binder callbackBinder = new Binder();
        serviceConnection = new ServiceConnection() {
            @Override
            public void onServiceConnected(ComponentName name, IBinder service) {
                boolean sessionReady = false;
                try {
                    callWarmup(service);
                    sessionReady = callNewSession(service, callbackBinder);
                } catch (Exception ignored) {
                }
                launchCustomTabIntent(providerPackage, url, sessionReady ? callbackBinder : null);
            }

            @Override
            public void onServiceDisconnected(ComponentName name) {
            }
        };

        Intent bindIntent = new Intent(ACTION_CUSTOM_TABS_CONNECTION);
        bindIntent.setPackage(providerPackage);
        boolean bound = false;
        try {
            bound = bindService(bindIntent, serviceConnection, Context.BIND_AUTO_CREATE);
        } catch (SecurityException ignored) {
        }
        if (!bound) {
            launchCustomTabIntent(providerPackage, url, null);
        }
    }

    private void callWarmup(IBinder service) throws android.os.RemoteException {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInterfaceToken(CUSTOM_TABS_INTERFACE);
            data.writeLong(0L);
            service.transact(TRANSACTION_WARMUP, data, reply, 0);
            reply.readException();
        } finally {
            reply.recycle();
            data.recycle();
        }
    }

    private boolean callNewSession(IBinder service, IBinder callback) throws android.os.RemoteException {
        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInterfaceToken(CUSTOM_TABS_INTERFACE);
            data.writeStrongBinder(callback);
            service.transact(TRANSACTION_NEW_SESSION, data, reply, 0);
            reply.readException();
            return reply.readInt() != 0;
        } finally {
            reply.recycle();
            data.recycle();
        }
    }

    private void launchCustomTabIntent(String providerPackage, String url, IBinder sessionBinder) {
        try {
            boolean dark = isNightMode();

            Bundle lightParams = new Bundle();
            lightParams.putInt(EXTRA_TOOLBAR_COLOR, LIGHT_TOOLBAR);
            lightParams.putInt(EXTRA_NAV_BAR_COLOR, LIGHT_NAV_BAR);
            lightParams.putInt(EXTRA_NAV_BAR_DIVIDER_COLOR, LIGHT_NAV_DIVIDER);

            Bundle darkParams = new Bundle();
            darkParams.putInt(EXTRA_TOOLBAR_COLOR, DARK_TOOLBAR);
            darkParams.putInt(EXTRA_NAV_BAR_COLOR, DARK_NAV_BAR);
            darkParams.putInt(EXTRA_NAV_BAR_DIVIDER_COLOR, DARK_NAV_DIVIDER);

            SparseArray<Bundle> colorSchemeParams = new SparseArray<>();
            colorSchemeParams.put(COLOR_SCHEME_LIGHT, lightParams);
            colorSchemeParams.put(COLOR_SCHEME_DARK, darkParams);

            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            intent.setPackage(providerPackage);
            Bundle extras = new Bundle();
            extras.putBinder(EXTRA_SESSION, sessionBinder);
            extras.putSparseParcelableArray(EXTRA_COLOR_SCHEME_PARAMS, colorSchemeParams);
            intent.putExtras(extras);
            intent.putExtra(EXTRA_COLOR_SCHEME, COLOR_SCHEME_SYSTEM);
            intent.putExtra(EXTRA_LAUNCH_AS_TWA, true);
            intent.putExtra(EXTRA_TOOLBAR_COLOR, dark ? DARK_TOOLBAR : LIGHT_TOOLBAR);
            intent.putExtra(EXTRA_NAV_BAR_COLOR, dark ? DARK_NAV_BAR : LIGHT_NAV_BAR);
            intent.putExtra(EXTRA_NAV_BAR_DIVIDER_COLOR, dark ? DARK_NAV_DIVIDER : LIGHT_NAV_DIVIDER);
            intent.putExtra(EXTRA_ENABLE_URLBAR_HIDING, true);
            intent.putExtra(EXTRA_TITLE_VISIBILITY, 0);
            launchedTwa = true;
            startActivity(intent);
        } catch (Exception e) {
            launchedTwa = false;
            openWebViewFallback(url);
        }
    }

    private void openWebViewFallback(String url) {
        WebView webView = new WebView(this);
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setUseWideViewPort(true);
        settings.setLoadWithOverviewMode(true);
        CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true);
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri target = request.getUrl();
                String host = target.getHost() != null ? target.getHost() : "";
                if (host.contains("accounts.google.com") || host.contains("firebaseapp.com")) {
                    Intent external = new Intent(Intent.ACTION_VIEW, target);
                    startActivity(external);
                    return true;
                }
                return false;
            }
        });
        fallbackWebView = webView;
        setContentView(webView);
        webView.loadUrl(url);
    }
}
