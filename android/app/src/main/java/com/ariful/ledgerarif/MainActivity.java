package com.ariful.ledgerarif;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Intent;
import android.content.pm.ApplicationInfo;
import android.graphics.Color;
import android.graphics.Insets;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.view.WindowInsets;
import android.webkit.JavascriptInterface;
import android.webkit.ValueCallback;
import android.webkit.WebChromeClient;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.FrameLayout;
import android.widget.Toast;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

public class MainActivity extends Activity {
    // Saved data belongs to this origin. NEVER change it, or existing entries become invisible.
    private static final String HOST = "appassets.androidplatform.net";
    private static final String START_URL = "https://" + HOST + "/index.html";
    private static final int PICK_FILE = 1;
    private static final int SAVE_FILE = 2;

    // The page's Backup button clicks a blob: link, which WebView cannot download by itself.
    private static final String BACKUP_HOOK =
        "(function(){if(window.__ledgerHook)return;window.__ledgerHook=1;"
        + "document.addEventListener('click',function(e){"
        + "var a=e.target&&e.target.closest?e.target.closest('a[download]'):null;"
        + "if(!a||a.href.indexOf('blob:')!==0)return;e.preventDefault();var n=a.download;"
        + "fetch(a.href).then(function(r){return r.text();})"
        + ".then(function(t){LedgerNative.saveBackup(n,t);})"
        + ".catch(function(){LedgerNative.saveFailed();});},true);})();";

    private WebView web;
    private ValueCallback<Uri[]> fileCallback;
    private String pendingText;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if ((getApplicationInfo().flags & ApplicationInfo.FLAG_DEBUGGABLE) != 0) {
            WebView.setWebContentsDebuggingEnabled(true);
        }

        FrameLayout root = new FrameLayout(this);
        root.setBackgroundColor(Color.rgb(2, 6, 23));
        web = new WebView(this);
        web.setBackgroundColor(Color.rgb(2, 6, 23));
        root.addView(web);
        setContentView(root);

        // Keep content clear of the status bar, navigation bar, cutout and keyboard.
        if (Build.VERSION.SDK_INT >= 30) {
            root.setOnApplyWindowInsetsListener((v, insets) -> {
                Insets i = insets.getInsets(WindowInsets.Type.systemBars()
                        | WindowInsets.Type.displayCutout() | WindowInsets.Type.ime());
                v.setPadding(i.left, i.top, i.right, i.bottom);
                return WindowInsets.CONSUMED;
            });
        }

        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);          // LocalStorage
        s.setAllowFileAccess(false);
        s.setTextZoom(100);

        web.addJavascriptInterface(new Bridge(), "LedgerNative");
        web.setWebViewClient(new LocalClient());
        web.setWebChromeClient(new Chooser());
        web.loadUrl(START_URL);
    }

    private class LocalClient extends WebViewClient {
        @Override
        public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
            Uri url = request.getUrl();
            if ("fonts.googleapis.com".equals(url.getHost())) {
                return asset("fonts/fonts.css", "text/css");
            }
            if (!HOST.equals(url.getHost())) return null;
            String path = url.getPath() == null ? "" : url.getPath().substring(1);
            if (path.isEmpty()) path = "index.html";
            String dir = path.startsWith("fonts/") ? "" : "www/";
            return asset(dir + path, mime(path));
        }

        @Override
        public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
            // Only the bundled page may load here, because it can reach the native bridge.
            return !HOST.equals(request.getUrl().getHost());
        }

        @Override
        public void onPageFinished(WebView view, String url) {
            view.evaluateJavascript(BACKUP_HOOK, null);
        }
    }

    private WebResourceResponse asset(String path, String type) {
        try {
            InputStream in = getAssets().open(path);
            return new WebResourceResponse(type, "utf-8", in);
        } catch (IOException e) {
            return new WebResourceResponse("text/plain", "utf-8", 404, "Not Found", null,
                    new ByteArrayInputStream(new byte[0]));
        }
    }

    private static String mime(String path) {
        if (path.endsWith(".html")) return "text/html";
        if (path.endsWith(".png")) return "image/png";
        if (path.endsWith(".webmanifest")) return "application/manifest+json";
        if (path.endsWith(".woff2")) return "font/woff2";
        return "application/octet-stream";
    }

    // Upload button: <input type="file">
    private class Chooser extends WebChromeClient {
        @Override
        public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> callback, FileChooserParams params) {
            if (fileCallback != null) fileCallback.onReceiveValue(null);
            fileCallback = callback;
            // Any type: many file managers do not label .json files as application/json.
            Intent i = new Intent(Intent.ACTION_GET_CONTENT)
                    .addCategory(Intent.CATEGORY_OPENABLE).setType("*/*");
            try {
                startActivityForResult(i, PICK_FILE);
            } catch (ActivityNotFoundException e) {
                fileCallback = null;
                return false;
            }
            return true;
        }
    }

    private class Bridge {
        @JavascriptInterface
        public void saveBackup(String name, String text) {
            runOnUiThread(() -> save(name.replaceAll("[^A-Za-z0-9._-]", "_"), text));
        }

        @JavascriptInterface
        public void saveFailed() {
            runOnUiThread(() -> toast("ব্যাকআপ সেভ করা যায়নি!"));
        }
    }

    private void save(String name, String text) {
        if (Build.VERSION.SDK_INT >= 29) {
            ContentResolver cr = getContentResolver();
            ContentValues v = new ContentValues();
            v.put(MediaStore.Downloads.DISPLAY_NAME, name);
            v.put(MediaStore.Downloads.MIME_TYPE, "application/json");
            v.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
            Uri uri = null;
            try {
                uri = cr.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
                write(uri, text);
                toast("Download ফোল্ডারে সেভ হয়েছে: " + name);
            } catch (Exception e) {
                if (uri != null) cr.delete(uri, null, null);
                toast("ব্যাকআপ সেভ করা যায়নি!");
            }
        } else {
            // Android 9 and older: let the person choose where to save (no storage permission needed).
            pendingText = text;
            Intent i = new Intent(Intent.ACTION_CREATE_DOCUMENT)
                    .addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("application/json")
                    .putExtra(Intent.EXTRA_TITLE, name);
            try {
                startActivityForResult(i, SAVE_FILE);
            } catch (ActivityNotFoundException e) {
                toast("ব্যাকআপ সেভ করা যায়নি!");
            }
        }
    }

    private void write(Uri uri, String text) throws IOException {
        try (OutputStream out = getContentResolver().openOutputStream(uri)) {
            if (out == null) throw new IOException("no stream");
            out.write(text.getBytes(StandardCharsets.UTF_8));
        }
    }

    @Override
    protected void onActivityResult(int code, int result, Intent data) {
        super.onActivityResult(code, result, data);
        Uri uri = (result == RESULT_OK && data != null) ? data.getData() : null;
        if (code == PICK_FILE && fileCallback != null) {
            fileCallback.onReceiveValue(uri == null ? null : new Uri[]{uri});
            fileCallback = null;
        } else if (code == SAVE_FILE) {
            if (uri != null && pendingText != null) {
                try {
                    write(uri, pendingText);
                    toast("ব্যাকআপ সেভ হয়েছে।");
                } catch (IOException e) {
                    toast("ব্যাকআপ সেভ করা যায়নি!");
                }
            } else {
                toast("ব্যাকআপ সেভ করা হয়নি।");
            }
            pendingText = null;
        }
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
