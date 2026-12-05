package com.mehar.nexuschat;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    private WebView webView;
    private static final String OPENROUTER_API_KEY = "${OPENROUTER_API_KEY}";

    @SuppressLint({"SetJavaScriptEnabled", "AddJavascriptInterface"})
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        webView = new WebView(this);
        setContentView(webView);

        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(true);
        settings.setLoadWithOverviewMode(true);
        settings.setUseWideViewPort(true);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.JELLY_BEAN) {
            settings.setAllowFileAccessFromFileURLs(true);
            settings.setAllowUniversalAccessFromFileURLs(true);
        }

        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                injectKey(view);
            }
        });

        // Prefer loading HTML with key prepended when available at runtime after CI replace
        String key = OPENROUTER_API_KEY;
        if (key != null && !key.isEmpty() && !key.startsWith("${")) {
            try {
                java.io.InputStream in = getAssets().open("www/index.html");
                byte[] data = new byte[in.available()];
                in.read(data);
                in.close();
                String html = new String(data, java.nio.charset.StandardCharsets.UTF_8);
                String safe = key.replace("\\", "\\\\").replace("'", "\\'").replace("</", "<\\/");
                String inject = "<script>window.NEXUS_API_KEY='" + safe + "';try{localStorage.setItem('nexus_openrouter_api_key','" + safe + "');}catch(e){}</script>";
                html = html.replaceFirst("(?i)<head>", "<head>" + inject);
                webView.loadDataWithBaseURL("file:///android_asset/www/", html, "text/html", "utf-8", null);
                return;
            } catch (Exception ignored) {}
        }
        webView.loadUrl("file:///android_asset/www/index.html");
    }

    private void injectKey(WebView view) {
        String key = OPENROUTER_API_KEY;
        if (key == null || key.isEmpty() || key.startsWith("${")) return;
        String safe = key.replace("\\", "\\\\").replace("'", "\\'");
        view.evaluateJavascript(
                "window.NEXUS_API_KEY='" + safe + "';" +
                        "try{localStorage.setItem('nexus_openrouter_api_key','" + safe + "');}catch(e){};" +
                        "if(window.nexusApplyKey){window.nexusApplyKey();}",
                null
        );
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }
}
