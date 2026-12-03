package il.trip.rebbe;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;

import androidx.webkit.WebViewAssetLoader;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Scanner;

public class MainActivity extends Activity {
    private static final String HOST = "appassets.androidplatform.net";
    private static final String REPO = "sw0555041250-code/-";
    private WebView web;
    private ValueCallback<Uri[]> chooser;

    @SuppressLint("SetJavaScriptEnabled")
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().setStatusBarColor(Color.parseColor("#e8f0f2"));
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        web = new WebView(this);
        setContentView(web);
        final WebViewAssetLoader loader = new WebViewAssetLoader.Builder()
                .addPathHandler("/assets/", new WebViewAssetLoader.AssetsPathHandler(this)).build();
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(false);
        s.setAllowContentAccess(true);
        s.setCacheMode(WebSettings.LOAD_DEFAULT);
        web.setWebViewClient(new android.webkit.WebViewClient() {
            @Override
            public WebResourceResponse shouldInterceptRequest(WebView v, WebResourceRequest r) {
                return loader.shouldInterceptRequest(r.getUrl());
            }
            @Override
            public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
                if (HOST.equals(r.getUrl().getHost())) return false;
                try { startActivity(new Intent(Intent.ACTION_VIEW, r.getUrl())); } catch (Exception e) { }
                return true;
            }
        });
        web.setWebChromeClient(new WebChromeClient() {
            @Override
            public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
                if (chooser != null) chooser.onReceiveValue(null);
                chooser = cb;
                try { startActivityForResult(p.createIntent(), 7); } catch (Exception e) { chooser = null; return false; }
                return true;
            }
        });
        web.loadUrl("https://" + HOST + "/assets/index.html");
        new Thread(this::checkUpdate).start();
    }

    @Override
    protected void onActivityResult(int req, int res, Intent data) {
        if (req == 7 && chooser != null) {
            chooser.onReceiveValue(android.webkit.WebChromeClient.FileChooserParams.parseResult(res, data));
            chooser = null;
        }
    }

    @Override
    public void onBackPressed() {
        if (web.canGoBack()) web.goBack(); else super.onBackPressed();
    }

    /** בודק בגיטהאב אם יצאה גרסה חדשה ומציע להוריד אותה. */
    private void checkUpdate() {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL("https://api.github.com/repos/" + REPO + "/releases?per_page=30").openConnection();
            c.setConnectTimeout(8000); c.setReadTimeout(8000);
            c.setRequestProperty("Accept", "application/vnd.github+json");
            InputStream in = c.getInputStream();
            String txt = new Scanner(in, "UTF-8").useDelimiter("\\A").next();
            JSONArray arr = new JSONArray(txt);
            int best = BuildConfig.VERSION_CODE; String url = null;
            for (int i = 0; i < arr.length(); i++) {
                JSONObject r = arr.getJSONObject(i);
                String tag = r.optString("tag_name");
                if (!tag.startsWith("trip-v")) continue;
                int n = Integer.parseInt(tag.substring(6));
                if (n > best) {
                    JSONArray as = r.getJSONArray("assets");
                    for (int k = 0; k < as.length(); k++) {
                        String u = as.getJSONObject(k).optString("browser_download_url");
                        if (u.endsWith(".apk")) { best = n; url = u; }
                    }
                }
            }
            final String fu = url;
            if (fu != null) runOnUiThread(() -> new AlertDialog.Builder(this)
                    .setTitle("יש גרסה חדשה")
                    .setMessage("יצאה גרסה מעודכנת של האפליקציה. להוריד ולהתקין?")
                    .setPositiveButton("הורד", (d, w) -> startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(fu))))
                    .setNegativeButton("אחר כך", null).show());
        } catch (Exception ignored) { }
    }
}
