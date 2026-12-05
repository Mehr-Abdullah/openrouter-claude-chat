package com.mehar.nexuschat;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.appcompat.app.AppCompatActivity;

import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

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

        webView.addJavascriptInterface(new NexusBridge(), "NexusNative");
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient() {
            @Override
            public void onPageFinished(WebView view, String url) {
                injectKey(view);
            }
        });

        String key = OPENROUTER_API_KEY;
        if (key != null && !key.isEmpty() && !key.startsWith("${")) {
            try {
                InputStream in = getAssets().open("www/index.html");
                byte[] data = new byte[in.available()];
                in.read(data);
                in.close();
                String html = new String(data, StandardCharsets.UTF_8);
                String safe = key.replace("\\", "\\\\").replace("'", "\\'").replace("</", "<\\/");
                String inject = "<script>window.NEXUS_API_KEY='" + safe + "';try{localStorage.setItem('nexus_openrouter_api_key','" + safe + "');}catch(e){}</script>";
                html = html.replaceFirst("(?i)<head>", "<head>" + inject);
                webView.loadDataWithBaseURL("https://nexus.local/", html, "text/html", "utf-8", null);
                return;
            } catch (Exception ignored) {
            }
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

    private class NexusBridge {
        @JavascriptInterface
        public String nexusFetch(String url, String method, String headersJson, String body) {
            HttpURLConnection conn = null;
            try {
                URL u = new URL(url);
                conn = (HttpURLConnection) u.openConnection();
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(30000);
                conn.setRequestMethod(method == null || method.isEmpty() ? "POST" : method);
                conn.setDoInput(true);
                conn.setRequestProperty("Content-Type", "application/json");
                conn.setRequestProperty("HTTP-Referer", "https://github.com/Mehr-Abdullah/openrouter-claude-chat");
                conn.setRequestProperty("X-Title", "Nexus Chat");
                try {
                    JSONObject headers = new JSONObject(headersJson);
                    if (headers.has("Authorization")) {
                        conn.setRequestProperty("Authorization", headers.getString("Authorization"));
                    }
                } catch (Exception ignored) {
                }
                if (body != null) {
                    conn.setDoOutput(true);
                    byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
                    conn.setFixedLengthStreamingMode(bytes.length);
                    OutputStream os = conn.getOutputStream();
                    os.write(bytes);
                    os.close();
                }
                int code = conn.getResponseCode();
                InputStream stream = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
                String resp = "";
                if (stream != null) {
                    BufferedReader br = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = br.readLine()) != null) sb.append(line);
                    br.close();
                    resp = sb.toString();
                }
                JSONObject out = new JSONObject();
                out.put("ok", code >= 200 && code < 300);
                out.put("status", code);
                out.put("body", resp);
                return out.toString();
            } catch (Exception e) {
                try {
                    JSONObject out = new JSONObject();
                    out.put("ok", false);
                    out.put("status", 0);
                    out.put("body", "{\"error\":{\"message\":" + JSONObject.quote(e.getMessage() == null ? "network error" : e.getMessage()) + "}}");
                    return out.toString();
                } catch (Exception e2) {
                    return "{\"ok\":false,\"status\":0,\"body\":\"{\\\"error\\\":{\\\"message\\\":\\\"network error\\\"}}\"}";
                }
            } finally {
                if (conn != null) conn.disconnect();
            }
        }
    }

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }
}