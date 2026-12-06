package com.djys.speedlimiter;

import android.app.Activity;
import android.os.Bundle;
import android.webkit.JavascriptInterface;
import android.webkit.WebChromeClient;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.webkit.WebSettings;
import android.graphics.Color;
import android.view.Window;
import android.view.WindowManager;
import android.os.Build;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private WebView webView;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(Color.rgb(9,13,28));
        getWindow().setNavigationBarColor(Color.rgb(9,13,28));
        if (Build.VERSION.SDK_INT >= 21) getWindow().getDecorView().setSystemUiVisibility(0);
        webView = new WebView(this);
        webView.setBackgroundColor(Color.rgb(9,13,28));
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDefaultTextEncodingName("UTF-8");
        settings.setAllowFileAccess(true);
        settings.setAllowContentAccess(false);
        webView.setWebChromeClient(new WebChromeClient());
        webView.setWebViewClient(new WebViewClient());
        webView.addJavascriptInterface(new AzuraBridge(), "AzuraBridge");
        setContentView(webView);
        webView.loadUrl("file:///android_asset/index.html");
    }

    private class AzuraBridge {
        @JavascriptInterface public void ask(final String question, final String callbackName) {
            executor.execute(() -> {
                String result;
                HttpURLConnection connection = null;
                try {
                    String endpoint = "https://betadash-api-swordslush-production.up.railway.app/opera";
                    String requestUrl = Uri.parse(endpoint).buildUpon().appendQueryParameter("ask", question).build().toString();
                    connection = (HttpURLConnection) new URL(requestUrl).openConnection();
                    connection.setRequestMethod("GET");
                    connection.setConnectTimeout(20000);
                    connection.setReadTimeout(45000);
                    connection.setRequestProperty("Accept", "application/json, text/plain, */*");
                    int code = connection.getResponseCode();
                    InputStream stream = code >= 200 && code < 400 ? connection.getInputStream() : connection.getErrorStream();
                    BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
                    StringBuilder body = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) body.append(line).append('\n');
                    reader.close();
                    result = body.length() == 0 ? "Server returned HTTP " + code : body.toString().trim();
                    if (code < 200 || code >= 400) result = "API error (HTTP " + code + "): " + result;
                } catch (Exception e) {
                    result = "Hindi makakonekta sa AZURA AI API: " + e.getMessage();
                } finally {
                    if (connection != null) connection.disconnect();
                }
                final String response = result;
                main.post(() -> {
                    if (webView != null) {
                        String safe = org.json.JSONObject.quote(response);
                        webView.evaluateJavascript("window[" + org.json.JSONObject.quote(callbackName) + "](" + safe + ")", null);
                    }
                });
            });
        }
    }

    @Override public void onBackPressed() {
        if (webView != null && webView.canGoBack()) webView.goBack();
        else super.onBackPressed();
    }

    @Override protected void onDestroy() {
        if (webView != null) { webView.removeJavascriptInterface("AzuraBridge"); webView.destroy(); webView = null; }
        executor.shutdownNow();
        super.onDestroy();
    }
}