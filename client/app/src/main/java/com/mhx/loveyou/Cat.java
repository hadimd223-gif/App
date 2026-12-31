package com.mhx.loveyou;
import android.app.*; import android.content.*; import android.graphics.*; import android.graphics.drawable.GradientDrawable; import android.os.*; import android.view.*; import android.widget.*; import android.webkit.WebView;
import java.io.*; import java.net.*; import org.json.*;
public class Cat extends Service {
  WindowManager wm; FrameLayout cat; WebView web; TextView badge; String shown=""; WindowManager.LayoutParams lp; Handler h=new Handler(Looper.getMainLooper()); boolean alive=true; int last=-1,petted=-1; long reset=-1,tap; Runnable open=()->menu();
  View panel,mail;
  public IBinder onBind(Intent i){return null;}
  WindowManager.LayoutParams params(int flags){return new WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,flags|WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);}
  public void onCreate(){
    getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("c","Love",NotificationManager.IMPORTANCE_LOW));
    startForeground(1,new Notification.Builder(this,"c").setSmallIcon(R.drawable.icon).setContentTitle("LOVE YOU").setContentIntent(PendingIntent.getActivity(this,0,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE)).build());
    wm=getSystemService(WindowManager.class); cat=new FrameLayout(this){ public boolean onInterceptTouchEvent(MotionEvent e){return true;} };
    web=view(); cat.addView(web,-1,-1); badge=new TextView(this); badge.setTextColor(Color.WHITE); badge.setBackgroundColor(0xffc0396b); badge.setPadding(12,2,12,2); cat.addView(badge,new FrameLayout.LayoutParams(-2,-2,Gravity.END)); lp=params(0); lp.x=getSharedPreferences("love",0).getInt("x",0); lp.y=getSharedPreferences("love",0).getInt("y",0); wm.addView(cat,lp);
    cat.setOnTouchListener(new View.OnTouchListener(){float x,y; int ox,oy; boolean moved;
      public boolean onTouch(View v,MotionEvent e){
        if(e.getAction()==0){x=e.getRawX();y=e.getRawY();ox=lp.x;oy=lp.y;moved=false;}
        else if(e.getAction()==2){float dx=e.getRawX()-x,dy=e.getRawY()-y; if(Math.hypot(dx,dy)>20)moved=true; if(moved){lp.x=ox+(int)dx;lp.y=oy+(int)dy;wm.updateViewLayout(cat,lp);}}
        else if(e.getAction()==1&&moved)getSharedPreferences("love",0).edit().putInt("x",lp.x).putInt("y",lp.y).apply();
        else if(e.getAction()==1){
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
    int al=p.getInt("alpha",100); cat.setAlpha(al/100f); cat.setVisibility(al==0?View.GONE:View.VISIBLE);
    JSONArray L=d.optJSONArray("letter"); if(L!=null&&mail==null) envelope(L.optInt(0),L.optString(1));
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
  void send(String op,String key,String val,String type){
    new Thread(()->{try{JSONObject o=new JSONObject().put(key,val); if(type!=null)o.put("type",type); post(op,o.toString());}
      catch(Exception x){h.post(()->Toast.makeText(this,"পাঠানো যায়নি, আবার চেষ্টা করো",Toast.LENGTH_SHORT).show());}}).start();
  }
  GradientDrawable box(int color,int r){GradientDrawable g=new GradientDrawable();g.setColor(color);g.setCornerRadius(px(r));g.setStroke(px(1),0xffe8c38a);return g;}
  TextView chip(String s,View.OnClickListener c){TextView t=new TextView(this);t.setText(s);t.setTextColor(Color.WHITE);t.setTextSize(15);t.setGravity(Gravity.CENTER);t.setPadding(px(10),px(8),px(10),px(8));t.setBackground(box(0xff7a2450,18));t.setOnClickListener(c);return t;}
  void close(){if(panel!=null){wm.removeView(panel);panel=null;}}
  void menu(){
    if(panel!=null){close();return;}
    LinearLayout m=new LinearLayout(this);m.setOrientation(1);m.setPadding(px(12),px(12),px(12),px(12));m.setBackground(box(0xf23b0b27,24));
    String[][] moods={{"happy","😄 Happy"},{"sad","😢 Sad"},{"angry","😠 Angry"},{"miss","🥺 Miss"},{"sleepy","😴 Sleepy"},{"busy","💻 Busy"},{"hungry","😋 Hungry"}};
    GridLayout g=new GridLayout(this);g.setColumnCount(3);
    for(String[] k:moods){GridLayout.LayoutParams q=new GridLayout.LayoutParams();q.width=px(88);q.setMargins(px(3),px(3),px(3),px(3));g.addView(chip(k[1],v->{send("mood","mood",k[0],null);close();}),q);}
    m.addView(g);
    LinearLayout row=new LinearLayout(this);
    for(String e:new String[]{"❤️","🥰","😘","🤗","🌹","😠","😭","😄","💋"}){TextView t=new TextView(this);t.setText(e);t.setTextSize(28);t.setPadding(px(6),px(6),px(6),px(6));t.setOnClickListener(v->{send("send","text",e,"emoji");burst(e);});row.addView(t);}
    HorizontalScrollView sc=new HorizontalScrollView(this);sc.addView(row);m.addView(sc,px(282),-2);
    EditText in=new EditText(this);in.setHint("মেসেজ লেখো…");in.setTextColor(Color.WHITE);in.setHintTextColor(0x99ffffff);m.addView(in,px(282),-2);
    m.addView(chip("Send",v->{String s=in.getText().toString().trim();if(s.length()>0){send("send","text",s,"text");close();}}));
    m.addView(chip("App খোলো",v->{close();startActivity(new Intent(this,Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));}));
    WindowManager.LayoutParams q=new WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL|WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,PixelFormat.TRANSLUCENT);
    q.softInputMode=WindowManager.LayoutParams.SOFT_INPUT_ADJUST_PAN;
    m.setOnTouchListener((v,e)->{if(e.getAction()==MotionEvent.ACTION_OUTSIDE)close();return false;});
    panel=m;wm.addView(m,q);m.setAlpha(0);m.setScaleX(.3f);m.setScaleY(.3f);m.setTranslationY(px(60));
    m.animate().alpha(1).scaleX(1).scaleY(1).translationY(0).setDuration(320).setInterpolator(new android.view.animation.OvershootInterpolator()).start();
  }
  void envelope(int id,String text){
    close(); FrameLayout f=new FrameLayout(this);f.setBackgroundColor(0xcc12040c);
    TextView env=new TextView(this);env.setText("💌");env.setTextSize(150);env.setGravity(Gravity.CENTER);f.addView(env,-1,-1);
    mail=f;wm.addView(f,new WindowManager.LayoutParams(-1,-1,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT));
    env.setScaleX(0);env.setScaleY(0);env.animate().scaleX(1).scaleY(1).setDuration(600).start();
    boolean[] done={false};
    Runnable show=()->{ if(done[0]||mail!=f)return; done[0]=true;
      TextView t=new TextView(this);t.setText(text);t.setTextSize(21);t.setTextColor(0xff4a0d2e);t.setTypeface(Typeface.SERIF);t.setPadding(px(24),px(52),px(24),px(28));
      ScrollView paper=new ScrollView(this);paper.setBackground(box(0xfffff4e6,20));paper.addView(t);
      FrameLayout wrap=new FrameLayout(this);wrap.addView(paper,-1,-2);
      TextView x=chip("✕",v->{wm.removeView(f);mail=null;send("opened","id",""+id,null);});
      FrameLayout.LayoutParams xp=new FrameLayout.LayoutParams(px(40),px(40),Gravity.TOP|Gravity.END);xp.setMargins(0,px(8),px(8),0);
      f.removeAllViews();FrameLayout.LayoutParams wp=new FrameLayout.LayoutParams(-1,-2,Gravity.CENTER);wp.setMargins(px(20),px(60),px(20),px(60));f.addView(wrap,wp);
      wrap.setTranslationY(px(500));wrap.animate().translationY(0).setDuration(700).withEndAction(()->wrap.addView(x,xp)).start();
    };
    env.setOnClickListener(v->show.run()); h.postDelayed(show,3000);
  }
  public void onDestroy(){alive=false; close(); if(mail!=null){wm.removeView(mail);mail=null;} if(cat.isAttachedToWindow())wm.removeView(cat);}
}
