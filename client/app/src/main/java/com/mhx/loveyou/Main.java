package com.mhx.loveyou;
import android.app.Activity; import android.content.*; import android.net.Uri; import android.os.*; import android.provider.Settings; import android.webkit.*;
public class Main extends Activity {
  static final String SERVER="https://zkeftuyj7t.apps.bot-hosting.cloud";
  WebView w; ValueCallback<Uri[]> pick;
  protected void onCreate(Bundle b){super.onCreate(b); w=new WebView(this); setContentView(w);
    w.getSettings().setJavaScriptEnabled(true); w.getSettings().setDomStorageEnabled(true);
    w.addJavascriptInterface(this,"LoveApp");
    w.setWebViewClient(new WebViewClient(){ public boolean shouldOverrideUrlLoading(WebView v,WebResourceRequest r){return !r.getUrl().toString().startsWith(SERVER+"/");}});
    w.setWebChromeClient(new WebChromeClient(){
      public void onPermissionRequest(PermissionRequest r){r.grant(r.getResources());}
      public boolean onShowFileChooser(WebView v,ValueCallback<Uri[]> c,FileChooserParams p){pick=c;startActivityForResult(p.createIntent(),1);return true;}});
    requestPermissions(Build.VERSION.SDK_INT>=33?new String[]{"android.permission.RECORD_AUDIO","android.permission.POST_NOTIFICATIONS"}:new String[]{"android.permission.RECORD_AUDIO"},2);
    w.loadUrl(SERVER+"/love");}
  protected void onActivityResult(int q,int r,Intent d){if(q==1&&pick!=null){pick.onReceiveValue(WebChromeClient.FileChooserParams.parseResult(r,d));pick=null;}}
  public void onBackPressed(){w.evaluateJavascript("!!(window.back1&&back1())",r->{if(!"true".equals(r))finish();});}
  SharedPreferences p(){return getSharedPreferences("love",0);}
  @JavascriptInterface public void login(String c,String k){p().edit().putString("code",c).putString("key",k).apply();}
  @JavascriptInterface public void style(String pet,String glow,int size,int alpha){p().edit().putString("pet",pet).putString("glow",glow).putInt("size",size).putInt("alpha",alpha).apply();}
  @JavascriptInterface public void start(){runOnUiThread(()->{
    if(!Settings.canDrawOverlays(this)) startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));
    else startForegroundService(new Intent(this,Cat.class));});}
  @JavascriptInterface public void copy(String t){runOnUiThread(()->((ClipboardManager)getSystemService(CLIPBOARD_SERVICE)).setPrimaryClip(ClipData.newPlainText("room",t)));}
  @JavascriptInterface public void doll(String svg,String stickers,int size,int alpha){p().edit().putString("doll",svg).putString("stk",stickers).putInt("size",size).putInt("alpha",alpha).apply();}
  @JavascriptInterface public void stop(){stopService(new Intent(this,Cat.class));}
}
