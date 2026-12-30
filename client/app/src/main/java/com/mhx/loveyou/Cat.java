package com.mhx.loveyou;
import android.app.*; import android.content.*; import android.graphics.*; import android.graphics.drawable.GradientDrawable; import android.os.*; import android.view.*; import android.widget.TextView;
import java.io.*; import java.net.*; import org.json.*;
public class Cat extends Service {
  WindowManager wm; TextView cat; WindowManager.LayoutParams lp; Handler h=new Handler(Looper.getMainLooper()); boolean alive=true; int last=-1,tick,petted=-1; long reset=-1,tap; Runnable open=()->startActivity(new Intent(this,Main.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
  public IBinder onBind(Intent i){return null;}
  WindowManager.LayoutParams params(int flags){return new WindowManager.LayoutParams(-2,-2,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,flags|WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,PixelFormat.TRANSLUCENT);}
  public void onCreate(){
    getSystemService(NotificationManager.class).createNotificationChannel(new NotificationChannel("c","Love",NotificationManager.IMPORTANCE_LOW));
    startForeground(1,new Notification.Builder(this,"c").setSmallIcon(R.drawable.icon).setContentTitle("LOVE YOU 💗").setContentIntent(PendingIntent.getActivity(this,0,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE)).build());
    wm=getSystemService(WindowManager.class); cat=new TextView(this); cat.setGravity(Gravity.CENTER); lp=params(0); wm.addView(cat,lp);
    cat.setOnTouchListener(new View.OnTouchListener(){float x,y; int ox,oy; boolean moved;
      public boolean onTouch(View v,MotionEvent e){
        if(e.getAction()==0){x=e.getRawX();y=e.getRawY();ox=lp.x;oy=lp.y;moved=false;}
        else if(e.getAction()==2){float dx=e.getRawX()-x,dy=e.getRawY()-y; if(Math.hypot(dx,dy)>20)moved=true; if(moved){lp.x=ox+(int)dx;lp.y=oy+(int)dy;wm.updateViewLayout(cat,lp);}}
        else if(e.getAction()==1&&!moved){
          if(e.getEventTime()-tap<300){h.removeCallbacks(open);cat.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);burst("😻 purr…");new Thread(()->{try{post("pet","{}");}catch(Exception x){}}).start();}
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
  void show(JSONObject d,SharedPreferences p){
    String mood=d.optString("mood"); String[] st=p.getString("pet","🐱|").split("\\|",-1); String pet=st[0];
    if(reset>=0&&d.optLong("reset")!=reset){lp.x=0;lp.y=0;wm.updateViewLayout(cat,lp);p.edit().putInt("size",48).putInt("alpha",100).apply();} reset=d.optLong("reset");
    if(petted>=0&&d.optInt("petted")>petted)burst("💞"); petted=d.optInt("petted");
    if(pet.equals("🐱")) pet=mood.equals("angry")?"😾":mood.equals("sad")?"😿":"😺"; else pet+=mood.equals("angry")?"💢":mood.equals("sad")?"💧":"";
    if(mood.equals("miss"))pet+="🥺"; if(mood.equals("sleepy"))pet+="💤"; if(mood.equals("busy"))pet+="💼"; if(mood.equals("hungry"))pet+="🍜";
    if(st.length>1&&!st[1].isEmpty())pet=st[1]+"\n"+pet;
    int un=d.optInt("unread"); cat.setText((un>0?"💌"+un+"\n":"")+pet);
    int size=p.getInt("size",48); cat.setTextSize(size*0.75f); cat.setAlpha(p.getInt("alpha",100)/100f);
    GradientDrawable g=new GradientDrawable(); g.setCornerRadius(100); g.setColor(Color.parseColor(p.getString("glow","#ff8fb1"))&0x66ffffff); cat.setBackground(g); cat.setPadding(12,6,12,6);
    tick++; cat.animate().rotation(tick%6==0?360:tick%2==0?8:-8).translationY(tick%2==0?-8:0).translationX(tick%8<4?18:-18).setDuration(900).withEndAction(()->cat.setRotation(cat.getRotation()%360)).start();
    JSONArray e=d.optJSONArray("emoji");
    if(last>=0&&e!=null&&e.length()>0) burst(e.optJSONArray(e.length()-1).optString(1));
    last=d.optInt("last");
  }
  void burst(String s){
    TextView t=new TextView(this); t.setText(s); t.setTextSize(110);
    // NOT_TOUCHABLE with alpha <= 0.8 lets touches reach the app underneath (Android 12+)
    WindowManager.LayoutParams q=params(WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE); q.alpha=0.8f; wm.addView(t,q);
    t.setScaleX(.2f);t.setScaleY(.2f); t.animate().scaleX(1).scaleY(1).setDuration(700).start();
    h.postDelayed(()->{if(t.isAttachedToWindow())wm.removeView(t);},2600);
  }
  public void onDestroy(){alive=false; if(cat.isAttachedToWindow())wm.removeView(cat);}
}
