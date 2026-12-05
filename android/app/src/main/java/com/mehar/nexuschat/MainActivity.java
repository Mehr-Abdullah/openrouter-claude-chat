package com.mehar.nexuschat;

import android.annotation.SuppressLint;
import android.os.Bundle;
import android.webkit.WebChromeClient;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.JavascriptInterface;
import android.webkit.WebViewClient;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {
    private WebView webView;
    private static final String OPENROUTER_API_KEY = "${OPENROUTER_API_KEY}";

    @SuppressLint("SetJavaScriptEnabled")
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

    @Override
    public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }

    private class NexusBridge {
        @JavascriptInterface
        public String nexusFetch(String url, String method, String headersJson, String body) {
            HttpURLConnection conn = null;
            try {
                URL u = new URL(url);
                conn = (HttpURLConnection) u.openConnection();
                conn.setConnectTimeout(60000);
                conn.setReadTimeout(120000);
                conn.setRequestMethod(method == null || method.isEmpty() ? "POST" : method);
                conn.setDoInput(true);
                if (headersJson != null && headersJson.length() > 2) {
                    // simple parse Authorization and Content-Type only via crude splits
                    if (headersJson.contains("Authorization")) {
                        int i = headersJson.indexOf("Authorization");
                        int c = headersJson.indexOf(':', i);
                        int q1 = headersJson.indexOf('"', c + 1);
                        int q2 = headersJson.indexOf('"', q1 + 1);
                        if (q1 >= 0 && q2 > q1) conn.setRequestProperty("Authorization", headersJson.substring(q1 + 1, q2));
                    }
                    conn.setRequestProperty("Content-Type", "application/json");
                    conn.setRequestProperty("HTTP-Referer", "https://github.com/Mehr-Abdullah/openrouter-claude-chat");
                    conn.setRequestProperty("X-Title", "Nexus Chat");
                }
                if (body != null) {
                    conn.setDoOutput(true);
                    byte[] bytes = body.getBytes(java.nio.charset.StandardCharsets.UTF_8);
                    conn.setFixedLengthStreamingMode(bytes.length);
                    OutputStream os = conn.getOutputStream();
                    os.write(bytes);
                    os.close();
                }
                int code = conn.getResponseCode();
                java.io.InputStream stream = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
                if (stream == null) return "{\"__http\":"+code+",\"error\":{\"message\":\"empty body\"}}";
                BufferedReader br = new BufferedReader(new InputStreamReader(stream, java.nio.charset.StandardCharsets.UTF_8));
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
                br.close();
                String resp = sb.toString();
                if (resp.length() == 0) resp = "{}";
                // wrap with status for JS
                return "{\"__http\":"+code+",\"__body\":"+resp+"}";
            } catch (Exception e) {
                String msg = e.getMessage() == null ? "native fetch failed" : e.getMessage().replace("\\","\\\\").replace("\"","\\\"");
                return "{\"__http\":0,\"error\":{\"message\":\""+msg+"\"}}";
            } finally {
                if (conn != null) conn.disconnect();
            }
        }
    }

}
