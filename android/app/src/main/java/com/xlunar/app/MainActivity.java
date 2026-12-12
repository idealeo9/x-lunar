package com.xlunar.app;

import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Message;
import android.view.View;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.content.pm.ActivityInfo;
import android.widget.FrameLayout;
import androidx.activity.OnBackPressedCallback;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.core.view.WindowInsetsControllerCompat;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;
import com.getcapacitor.Bridge;
import com.getcapacitor.BridgeActivity;
import com.getcapacitor.BridgeWebChromeClient;
import com.getcapacitor.BridgeWebViewClient;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Collections;
import java.util.HashMap;

public class MainActivity extends BridgeActivity {
    private AdBlocker blocker;
    private ShieldChrome chrome;

    /** Runs in every frame (top + embeds) before page scripts: kills window.open popups from embeds. */
    private static final String FRAME_GUARD =
        "(function(){try{if(window.top===window)return;" +
        "var d={closed:true,close:function(){},focus:function(){},blur:function(){}," +
        "postMessage:function(){},location:{href:''},document:{write:function(){},close:function(){}}};" +
        "Object.defineProperty(window,'open',{value:function(){return d;},writable:false,configurable:false});" +
        "}catch(e){}})();";

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        blocker = new AdBlocker();
        try {
            blocker.loadBlocked(open("adblock-hosts.txt"));
            blocker.loadAllowed(open("adblock-allow.txt"));
            blocker.loadExternalOk(open("adblock-external.txt"));
        } catch (IOException ignored) { }

        Bridge bridge = getBridge();
        WebView wv = bridge.getWebView();

        WebSettings s = wv.getSettings();
        s.setSupportMultipleWindows(true);            // so popups reach onCreateWindow and can be denied
        s.setJavaScriptCanOpenWindowsAutomatically(true);
        s.setMediaPlaybackRequiresUserGesture(false);
        CookieManager.getInstance().setAcceptThirdPartyCookies(wv, true); // players need 3rd-party cookies

        bridge.setWebViewClient(new ShieldClient(bridge, blocker));
        chrome = new ShieldChrome(bridge, blocker);
        wv.setWebChromeClient(chrome);

        if (WebViewFeature.isFeatureSupported(WebViewFeature.DOCUMENT_START_SCRIPT)) {
            WebViewCompat.addDocumentStartJavaScript(wv, FRAME_GUARD, Collections.singleton("*"));
        }

        getOnBackPressedDispatcher().addCallback(this, chrome.backCallback);
    }

    private InputStream open(String name) throws IOException { return getAssets().open(name); }

    private static WebResourceResponse empty() {
        HashMap<String, String> h = new HashMap<>();
        h.put("Access-Control-Allow-Origin", "*");
        return new WebResourceResponse("text/plain", "utf-8", 204, "Blocked",
            h, new ByteArrayInputStream(new byte[0]));
    }

    /** Drops ad/tracker requests in every frame; stops embeds redirecting the app away. */
    private static final class ShieldClient extends BridgeWebViewClient {
        private final AdBlocker b;
        ShieldClient(Bridge bridge, AdBlocker b) { super(bridge); this.b = b; }

        @Override
        public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
            if (b.shouldBlock(r.getUrl().toString())) return empty();
            return super.shouldInterceptRequest(v, r);
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
            String url = r.getUrl().toString();
            if (b.isAppOrigin(url)) return false;
            if (!r.isForMainFrame()) return false;          // embed-internal navigation: let it play
            if (b.shouldBlock(url)) return true;
            // Top-level navigation away from the app: only a real tap on a trusted site, in the browser.
            if (r.hasGesture() && b.isExternalLinkAllowed(url)) return super.shouldOverrideUrlLoading(v, r);
            return true;                                    // scripted redirect / hijack: consume
        }

        @Override
        @SuppressWarnings("deprecation")
        public boolean shouldOverrideUrlLoading(WebView v, String url) {
            return !b.isAppOrigin(url);
        }
    }

    /** Denies popups, opens trusted links externally, and provides fullscreen video. */
    private final class ShieldChrome extends BridgeWebChromeClient {
        private final AdBlocker b;
        private View customView;
        private CustomViewCallback customCb;
        private int oldOrientation;

        final OnBackPressedCallback backCallback = new OnBackPressedCallback(false) {
            @Override public void handleOnBackPressed() { onHideCustomView(); }
        };

        ShieldChrome(Bridge bridge, AdBlocker b) { super(bridge); this.b = b; }

        @Override
        public boolean onCreateWindow(WebView view, boolean isDialog, boolean isUserGesture, Message resultMsg) {
            if (!isUserGesture) return false;               // popunder / auto-popup: dead
            // Resolve the target URL in a throwaway WebView, open only if it is a trusted link.
            final WebView tmp = new WebView(view.getContext());
            tmp.setWebViewClient(new WebViewClient() {
                private boolean handled;
                private void decide(String url) {
                    if (handled) return;
                    handled = true;
                    if (b.isExternalLinkAllowed(url)) {
                        try {
                            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                            MainActivity.this.startActivity(i);
                        } catch (Exception ignored) { }
                    }
                    tmp.post(tmp::destroy);
                }
                @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                    decide(r.getUrl().toString()); return true;
                }
                @Override public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                    if (r.isForMainFrame()) decide(r.getUrl().toString());
                    return empty();
                }
            });
            WebView.WebViewTransport t = (WebView.WebViewTransport) resultMsg.obj;
            t.setWebView(tmp);
            resultMsg.sendToTarget();
            return true;
        }

        @Override
        public void onShowCustomView(View view, CustomViewCallback cb) {
            if (customView != null) { cb.onCustomViewHidden(); return; }
            customView = view; customCb = cb;
            view.setBackgroundColor(Color.BLACK);
            ViewGroup decor = (ViewGroup) getWindow().getDecorView();
            decor.addView(view, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
            WindowInsetsControllerCompat c = WindowCompat.getInsetsController(getWindow(), decor);
            c.setSystemBarsBehavior(WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            c.hide(WindowInsetsCompat.Type.systemBars());
            oldOrientation = getRequestedOrientation();
            setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE);
            backCallback.setEnabled(true);
        }

        @Override
        public void onHideCustomView() {
            if (customView == null) return;
            ViewGroup decor = (ViewGroup) getWindow().getDecorView();
            decor.removeView(customView);
            customView = null;
            WindowCompat.getInsetsController(getWindow(), decor).show(WindowInsetsCompat.Type.systemBars());
            setRequestedOrientation(oldOrientation);
            backCallback.setEnabled(false);
            if (customCb != null) customCb.onCustomViewHidden();
            customCb = null;
        }
    }
}
