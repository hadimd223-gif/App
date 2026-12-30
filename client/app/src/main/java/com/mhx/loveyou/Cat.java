package com.mhx.loveyou;
import android.app.*; import android.content.*; import android.graphics.*; import android.graphics.drawable.GradientDrawable; import android.os.*; import android.view.*; import android.widget.*; import android.webkit.WebView;
import java.io.*; import java.net.*; import org.json.*;
public class Cat extends Service {
  WindowManager wm; FrameLayout cat; WebView web; TextView badge; String shown=""; WindowManager.LayoutParams lp; Handler h=new Handler(Looper.getMainLooper()); boolean alive=true; int last=-1,petted=-1; long reset=-1,tap; Runnable open=()->startActivity(new Intent(this,Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
  public IBinder onBind(Intent i){return null;}
  WindowManager.LayoutParams params(int flags){return new WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,flags|WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);}
  public void onCreate(){
    getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("c","Love",NotificationManager.IMPORTANCE_LOW));
    startForeground(1,new Notification.Builder(this,"c").setSmallIcon(R.drawable.icon).setContentTitle("LOVE YOU").setContentIntent(PendingIntent.getActivity(this,0,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE)).build());
    wm=getSystemService(WindowManager.class); cat=new FrameLayout(this){ public boolean onInterceptTouchEvent(MotionEvent e){return true;} };
    web=view(); cat.addView(web,-1,-1); badge=new TextView(this); badge.setTextColor(Color.WHITE); badge.setBackgroundColor(0xffc0396b); badge.setPadding(12,2,12,2); cat.addView(badge,new FrameLayout.LayoutParams(-2,-2,Gravity.END)); lp=params(0); wm.addView(cat,lp);
    cat.setOnTouchListener(new View.OnTouchListener(){float x,y; int ox,oy; boolean moved;
      public boolean onTouch(View v,MotionEvent e){
        if(e.getAction()==0){x=e.getRawX();y=e.getRawY();ox=lp.x;oy=lp.y;moved=false;}
        else if(e.getAction()==2){float dx=e.getRawX()-x,dy=e.getRawY()-y; if(Math.hypot(dx,dy)>20)moved=true; if(moved){lp.x=ox+(int)dx;lp.y=oy+(int)dy;wm.updateViewLayout(cat,lp);}}
        else if(e.getAction()==1&&!moved){
          if(e.getEventTime()-tap<300){h.removeCallbacks(open);cat.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);burst("\u2764\uFE0F");new Thread(()->{try{post("pet","{}");}catch(Exception x){}}).start();}
          else h.postDelayed(open,310);
          tap=e.getEventTime();}
        return true;}});
    new Thread(()->{while(alive){try{poll();Thread.sleep(1200);}catch(Exception e){SystemClock.sleep(5000);}}}).start();
  }
  JSONObject post(String op,String body) throws Exception{
    SharedPreferences p=getSharedPreferences("love",0);
    HttpURLConnection c=(HttpURLConnection)new URL(Main.SERVER+"/love/"+op).openConnection();
    c.setConnectTimeout(8000);c.setReadTimeout(8000);c.setDoOutput(true);
    c.setRequestProperty("Content-Type","application/json");c.setRequestProperty("X-Room",p.getString("code",""));c.setRequestProperty("X-Key",p.getString("key",""));
    try(OutputStream o=c.getOutputStream()){o.write(body.getBytes());}
    ByteArrayOutputStream b=new ByteArrayOutputStream(); try(InputStream in=c.getInputStream()){byte[] a=new byte[4096];int n;while((n=in.read(a))>0)b.write(a,0,n);}
    return new JSONObject(b.toString("UTF-8"));
  }
  void poll() throws Exception{
    JSONObject d=post("sync","{\"after\":"+Math.max(last,0)+"}"); h.post(()->{if(alive)show(d,getSharedPreferences("love",0));});
  }
  WebView view(){ WebView v=new WebView(this); v.setBackgroundColor(0); v.getSettings().setJavaScriptEnabled(true); return v; }
  void load(WebView v,String svg){ v.loadDataWithBaseURL(null,"<style>body{margin:0;background:transparent}svg{width:100vw;height:96vh;animation:f 1.6s ease-in-out infinite alternate}@keyframes f{to{transform:translateY(3vh) rotate(3deg)}}</style><body>"+svg+"</body>","text/html","utf-8",null); }
  int px(int n){ return (int)(n*getResources().getDisplayMetrics().density); }
  void show(JSONObject d,SharedPreferences p){
    if(reset>=0&&d.optLong("reset")!=reset){lp.x=0;lp.y=0;p.edit().putInt("size",48).putInt("alpha",100).apply();} reset=d.optLong("reset");
    if(petted>=0&&d.optInt("petted")>petted)burst("\u2764\uFE0F"); petted=d.optInt("petted");
    String svg=p.getString("doll","");
    if(!svg.equals(shown)){shown=svg;load(web,svg);}
    web.evaluateJavascript("document.body.className="+JSONObject.quote(d.optString("mood")),null);
    int size=p.getInt("size",48),w=px(size*2); if(lp.width!=w){lp.width=w;lp.height=w*13/12;} wm.updateViewLayout(cat,lp);
    cat.setAlpha(p.getInt("alpha",100)/100f);
    int un=d.optInt("unread"); badge.setText(""+un); badge.setVisibility(un>0?View.VISIBLE:View.GONE);
    JSONArray e=d.optJSONArray("emoji");
    if(last>=0&&e!=null&&e.length()>0) burst(e.optJSONArray(e.length()-1).optString(1));
    last=d.optInt("last");
  }
  void burst(String s){
    String svg; try{JSONObject k=new JSONObject(getSharedPreferences("love",0).getString("stk","{}")); svg=k.optString(s,k.optString("\u2764\uFE0F"));}catch(Exception x){return;}
    WebView t=view(); load(t,svg);
    // NOT_TOUCHABLE with alpha <= 0.8 lets touches reach the app underneath (Android 12+)
    WindowManager.LayoutParams q=params(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE); q.alpha=0.8f; q.width=q.height=px(200); wm.addView(t,q);
    h.postDelayed(()->{if(t.isAttachedToWindow()){wm.removeView(t);t.destroy();}},2600);
  }
  public void onDestroy(){alive=false; if(cat.isAttachedToWindow())wm.removeView(cat);}
}
