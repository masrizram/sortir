package id.masrizram.sortir;
import android.content.*;
import android.view.*;
import android.widget.*;
import android.os.*;
import android.provider.Settings;
import android.graphics.drawable.GradientDrawable;
import static android.view.WindowManager.LayoutParams.*;
class Hud {
 static Handler h=new Handler(Looper.getMainLooper());static WindowManager wm;static TextView card;static int priority;static Runnable hide=Hud::clear;
 static void clear(){h.removeCallbacks(hide);if(card!=null)try{wm.removeViewImmediate(card);}catch(RuntimeException ignored){}card=null;priority=0;}
 static boolean show(Context ctx,String kind,String title,String line,boolean demo,android.app.PendingIntent target){
 Context c=ctx.getApplicationContext();SharedPreferences p=c.getSharedPreferences("ui",0);
 if(!Settings.canDrawOverlays(c)||!p.getBoolean("hud",false))return false;
 int score=kind.equals("AMBIL")?3:kind.equals("CEK")?2:1;
 if(!demo&&priority>=score)return false;clear();priority=score;
 float d=c.getResources().getDisplayMetrics().density;wm=c.getSystemService(WindowManager.class);
 android.util.DisplayMetrics m=new android.util.DisplayMetrics();wm.getDefaultDisplay().getMetrics(m);
 int w=Math.min((int)(292*d),m.widthPixels-(int)(18*d)),ht=(int)(80*d);
 WindowManager.LayoutParams l=new WindowManager.LayoutParams(w,ht,TYPE_APPLICATION_OVERLAY,FLAG_NOT_FOCUSABLE|FLAG_NOT_TOUCH_MODAL|FLAG_SECURE,android.graphics.PixelFormat.TRANSLUCENT);
 l.gravity=Gravity.TOP|Gravity.LEFT;l.alpha=.92f;
 int xmax=Math.max(0,m.widthPixels-w),ymax=Math.max(0,m.heightPixels-ht-(int)(36*d));
 l.x=Math.min(xmax,p.getInt("x",xmax/2));l.y=Math.min(ymax,p.getInt("y",(int)(74*d)));
 int color=score==3?Main.mint:score==2?Main.gold:Main.coral;
 TextView v=new TextView(c);card=v;v.setTextColor(0xfffafafa);v.setTextSize(16);v.setFontFeatureSettings("'tnum' 1");v.setMaxLines(2);v.setEllipsize(android.text.TextUtils.TruncateAt.END);v.setGravity(Gravity.CENTER_VERTICAL);v.setPadding((int)(14*d),0,(int)(8*d),0);
 android.text.SpannableString text=new android.text.SpannableString(title+"\n"+(target!=null?"Detail ›  ":"")+line.replace("\n"," · "));text.setSpan(new android.text.style.ForegroundColorSpan(color),0,title.indexOf(' ')>0?title.indexOf(' '):title.length(),33);v.setText(text);v.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
 GradientDrawable g=new GradientDrawable();g.setColor(Main.raised);g.setCornerRadius(Main.radius*d);g.setStroke((int)(2*d),color);v.setBackground(g);
 final int slop=ViewConfiguration.get(c).getScaledTouchSlop();
 v.setOnClickListener(view->{
  if(card!=v)return;
  if(demo){Toast.makeText(c,"Ketukan terdeteksi • simulasi",Toast.LENGTH_SHORT).show();clear();return;}
  if(target==null){Toast.makeText(c,"Detail tidak tersedia",Toast.LENGTH_SHORT).show();return;}
  if(!Main.live||!Main.links.containsValue(target)){clear();Toast.makeText(c,"Saran tidak aktif",Toast.LENGTH_SHORT).show();return;}
  try{target.send();}catch(android.app.PendingIntent.CanceledException ex){Toast.makeText(c,"Detail sudah tidak tersedia",Toast.LENGTH_SHORT).show();}
  clear();
 });
 v.setOnTouchListener(new View.OnTouchListener(){float x,y;int startX,startY;boolean drag,cancel;
  public boolean onTouch(View a,MotionEvent e){
   int action=e.getActionMasked();
   if(action==MotionEvent.ACTION_DOWN){x=e.getRawX();y=e.getRawY();startX=l.x;startY=l.y;drag=cancel=false;return true;}
   if(action==MotionEvent.ACTION_CANCEL||action==MotionEvent.ACTION_POINTER_DOWN)cancel=true;
   if(cancel||card!=v)return true;
   float dx=e.getRawX()-x,dy=e.getRawY()-y;
   if(dx*dx+dy*dy>slop*slop)drag=true;
   if(action==MotionEvent.ACTION_MOVE&&drag){
    l.x=Math.max(0,Math.min(xmax,startX+Math.round(dx)));l.y=Math.max(0,Math.min(ymax,startY+Math.round(dy)));
    try{wm.updateViewLayout(v,l);}catch(RuntimeException ignored){cancel=true;}
   }else if(action==MotionEvent.ACTION_UP){
    if(drag)p.edit().putInt("x",l.x).putInt("y",l.y).apply();
    else if(e.getEventTime()-e.getDownTime()<ViewConfiguration.getLongPressTimeout())a.performClick();
   }
   return true;
  }
 });
 try{wm.addView(v,l);h.postDelayed(hide,3000);return true;}catch(RuntimeException ex){clear();return false;}
 }
}
