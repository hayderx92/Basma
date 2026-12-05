package com.hayder.masareef;

import android.app.Activity;
import android.content.ActivityNotFoundException;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Rect;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.os.Bundle;
import android.util.Base64;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import org.json.JSONArray;

import java.io.File;
import java.io.FileOutputStream;

public class MainActivity extends Activity {
    private WebView web;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(Color.parseColor("#F6F4EF"));
        web = new WebView(this);
        web.setBackgroundColor(Color.parseColor("#F6F4EF"));
        WebSettings s = web.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setDatabaseEnabled(true);
        s.setAllowFileAccess(true);
        web.setWebViewClient(new WebViewClient());
        web.addJavascriptInterface(new Bridge(), "Android");
        setContentView(web);
        web.loadUrl("file:///android_asset/index.html");
    }

    private void startShare(final Intent send, final String title) {
        runOnUiThread(new Runnable() {
            public void run() {
                Intent wa = new Intent(send);
                wa.setPackage("com.whatsapp");
                try {
                    startActivity(wa);
                } catch (ActivityNotFoundException e) {
                    startActivity(Intent.createChooser(send, title));
                }
            }
        });
    }

    class Bridge {
        @JavascriptInterface
        public void copy(String text) {
            ClipboardManager cm = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
            cm.setPrimaryClip(ClipData.newPlainText("trip", text));
        }

        @JavascriptInterface
        public void share(String text) {
            Intent i = new Intent(Intent.ACTION_SEND);
            i.setType("text/plain");
            i.putExtra(Intent.EXTRA_TEXT, text);
            startShare(i, "مشاركة الحساب");
        }

        @JavascriptInterface
        public void sharePdf(String json, String name) {
            try {
                JSONArray arr = new JSONArray(json);
                PdfDocument doc = new PdfDocument();
                Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
                for (int i = 0; i < arr.length(); i++) {
                    byte[] b = Base64.decode(arr.getString(i), Base64.DEFAULT);
                    Bitmap bmp = BitmapFactory.decodeByteArray(b, 0, b.length);
                    PdfDocument.PageInfo info = new PdfDocument.PageInfo.Builder(595, 842, i + 1).create();
                    PdfDocument.Page page = doc.startPage(info);
                    page.getCanvas().drawBitmap(bmp, null, new Rect(0, 0, 595, 842), paint);
                    doc.finishPage(page);
                    bmp.recycle();
                }
                File dir = new File(getCacheDir(), "pdf");
                dir.mkdirs();
                File[] old = dir.listFiles();
                if (old != null) for (File f : old) f.delete();
                String safe = name.replaceAll("[\\\\/:*?\"<>|]", "").trim();
                if (safe.isEmpty()) safe = "invoice";
                File out = new File(dir, safe + ".pdf");
                FileOutputStream os = new FileOutputStream(out);
                doc.writeTo(os);
                os.close();
                doc.close();
                Uri uri = FileProvider.getUriForFile(MainActivity.this, "com.hayder.masareef.files", out);
                Intent i = new Intent(Intent.ACTION_SEND);
                i.setType("application/pdf");
                i.putExtra(Intent.EXTRA_STREAM, uri);
                i.setClipData(ClipData.newRawUri("", uri));
                i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                startShare(i, "مشاركة الفاتورة");
            } catch (final Exception e) {
                runOnUiThread(new Runnable() {
                    public void run() {
                        Toast.makeText(MainActivity.this, "تعذر إنشاء الفاتورة", Toast.LENGTH_LONG).show();
                    }
                });
            }
        }
    }

    @Override
    public void onBackPressed() {
        if (web != null && web.canGoBack()) web.goBack(); else super.onBackPressed();
    }
}
