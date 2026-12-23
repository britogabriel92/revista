package br.com.b2btech.revista;

import android.app.Activity;
import android.content.ContentValues;
import android.content.Intent;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.MediaStore;
import android.util.Base64;
import android.view.View;
import android.view.Window;
import android.webkit.*;
import android.widget.Toast;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;

public class MainActivity extends Activity {
  static final String URL = "https://britogabriel92.github.io/revista/";
  WebView wv; ValueCallback<Uri[]> pick;

  // JS->Java: grava o arquivo gerado (PDF/JSON) em Downloads
  class Bridge {
    @JavascriptInterface public void save(String name, String mime, String b64) {
      try {
        byte[] d = Base64.decode(b64, Base64.DEFAULT);
        if (Build.VERSION.SDK_INT >= 29) {
          ContentValues v = new ContentValues();
          v.put(MediaStore.Downloads.DISPLAY_NAME, name); v.put(MediaStore.Downloads.MIME_TYPE, mime);
          v.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);
          Uri u = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, v);
          try (OutputStream o = getContentResolver().openOutputStream(u)) { o.write(d); }
        } else {
          File f = new File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS), name);
          try (FileOutputStream o = new FileOutputStream(f)) { o.write(d); }
        }
        toast("Salvo em Downloads: " + name);
      } catch (Exception e) { toast("Erro ao salvar: " + e.getMessage()); }
    }
  }
  void toast(final String s) { runOnUiThread(() -> Toast.makeText(this, s, Toast.LENGTH_LONG).show()); }

  // intercepta <a download href=blob:...> e entrega ao Java
  static final String HOOK =
    "(function(){if(window.__ah)return;window.__ah=1;var o=HTMLAnchorElement.prototype.click;" +
    "function go(a){fetch(a.href).then(function(r){return r.blob()}).then(function(b){var f=new FileReader();" +
    "f.onload=function(){AndroidApp.save(a.download||'arquivo',b.type||'application/octet-stream',String(f.result).split(',')[1])};f.readAsDataURL(b)})}" +
    "HTMLAnchorElement.prototype.click=function(){if(this.download&&/^(blob|data):/.test(this.href)){go(this);return}return o.call(this)};" +
    "document.addEventListener('click',function(e){var a=e.target.closest&&e.target.closest('a[download]');if(a&&/^(blob|data):/.test(a.href)){e.preventDefault();go(a)}},true)})();";

  @Override protected void onCreate(Bundle b) {
    super.onCreate(b);
    WebView.setWebContentsDebuggingEnabled(true);
    wv = new WebView(this); setContentView(wv);
    WebSettings s = wv.getSettings();
    s.setJavaScriptEnabled(true); s.setDomStorageEnabled(true); s.setDatabaseEnabled(true);
    s.setAllowFileAccess(false); s.setMediaPlaybackRequiresUserGesture(false);
    s.setCacheMode(WebSettings.LOAD_DEFAULT); s.setUseWideViewPort(true); s.setLoadWithOverviewMode(false);
    s.setBuiltInZoomControls(false); s.setSupportMultipleWindows(false);
    wv.addJavascriptInterface(new Bridge(), "AndroidApp");
    wv.setWebViewClient(new WebViewClient() {
      @Override public void onPageStarted(WebView v, String u, Bitmap f) { v.evaluateJavascript(HOOK, null); }
      @Override public void onPageFinished(WebView v, String u) { v.evaluateJavascript(HOOK, null); }
      @Override public boolean shouldOverrideUrlLoading(WebView v, WebResourceRequest r) {
        Uri u = r.getUrl();
        if (u.getHost() != null && u.getHost().equals("britogabriel92.github.io")) return false;
        try { startActivity(new Intent(Intent.ACTION_VIEW, u)); } catch (Exception e) {}
        return true;
      }
    });
    wv.setWebChromeClient(new WebChromeClient() {
      @Override public boolean onShowFileChooser(WebView v, ValueCallback<Uri[]> cb, FileChooserParams p) {
        if (pick != null) pick.onReceiveValue(null);
        pick = cb;
        try { startActivityForResult(p.createIntent(), 7); } catch (Exception e) { pick = null; return false; }
        return true;
      }
    });
    if (b != null) wv.restoreState(b); else wv.loadUrl(URL);
  }
  @Override protected void onSaveInstanceState(Bundle o) { super.onSaveInstanceState(o); wv.saveState(o); }
  @Override protected void onActivityResult(int rq, int rs, Intent d) {
    if (rq == 7 && pick != null) { pick.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(rs, d)); pick = null; }
  }
  @Override protected void onResume() { super.onResume(); wv.onResume(); wv.evaluateJavascript("try{cPull()}catch(e){}", null); }
  @Override protected void onPause() { wv.onPause(); super.onPause(); }
  @Override public void onBackPressed() { if (wv.canGoBack()) wv.goBack(); else super.onBackPressed(); }
}
