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
 static boolean show(Context ctx,String kind,String title,String line,boolean demo){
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
 int color=score==3?Main.mint:score==2?0xfffbbf24:0xffef4444;
 TextView v=new TextView(c);card=v;v.setTextColor(0xfffafafa);v.setTextSize(16);v.setFontFeatureSettings("'tnum' 1");v.setMaxLines(2);v.setEllipsize(android.text.TextUtils.TruncateAt.END);v.setGravity(Gravity.CENTER_VERTICAL);v.setPadding((int)(14*d),0,(int)(8*d),0);
 android.text.SpannableString text=new android.text.SpannableString(title+"\n"+line);text.setSpan(new android.text.style.ForegroundColorSpan(color),0,title.indexOf(' ')>0?title.indexOf(' '):title.length(),33);v.setText(text);v.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
 GradientDrawable g=new GradientDrawable();g.setColor(0xff121216);g.setCornerRadius(15*d);g.setStroke((int)(2*d),color);v.setBackground(g);
 v.setOnTouchListener(new View.OnTouchListener(){float x,y;public boolean onTouch(View a,MotionEvent e){switch(e.getActionMasked()){case 0:x=e.getRawX()-l.x;y=e.getRawY()-l.y;break;case 2:l.x=Math.max(0,Math.min(xmax,(int)(e.getRawX()-x)));l.y=Math.max(0,Math.min(ymax,(int)(e.getRawY()-y)));try{wm.updateViewLayout(v,l);}catch(RuntimeException ignored){}break;case 1:p.edit().putInt("x",l.x).putInt("y",l.y).apply();break;}return true;}});
 try{wm.addView(v,l);h.postDelayed(hide,3000);return true;}catch(RuntimeException ex){clear();return false;}
 }
}
