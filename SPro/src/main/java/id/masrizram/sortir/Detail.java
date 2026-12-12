package id.masrizram.sortir;
import android.app.*;import android.os.*;import android.content.*;import android.widget.Toast;import android.view.accessibility.*;import java.util.*;
public class Detail extends Activity{
 static void manual(Activity a){
  new AlertDialog.Builder(a).setTitle("Saran lama").setMessage("Detail tidak lagi dicocokkan otomatis. Buka Lalamove untuk memeriksa daftar sendiri?").setNegativeButton("Batal",null).setPositiveButton("Buka",(d,w)->{
   try{a.startActivity(a.getPackageManager().getLaunchIntentForPackage(Rules.packages[0]));}catch(Exception ex){say(a,"Lalamove tidak dapat dibuka");}
  }).setOnDismissListener(d->{if(a instanceof Detail)a.finish();}).show();
 }
 static Main.Screen service;static int generation;
 static PendingIntent link(Context c,String route,int fare,PendingIntent original,String id){
 Intent i=new Intent(c,Detail.class).setAction(id).putExtra("r",route).putExtra("f",fare).putExtra("time",SystemClock.elapsedRealtime()).putExtra("original",original);
 return PendingIntent.getActivity(c,0,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);}
 static void say(Context c,String s){Toast.makeText(c,s,Toast.LENGTH_LONG).show();}
 protected void onCreate(Bundle b){super.onCreate(b);int token=++generation;Intent i=getIntent();String r=i.getStringExtra("r");int f=i.getIntExtra("f",0);
 if(b!=null||(getSharedPreferences("ui",0).getInt("apps",15)&1)==0||!Main.live){say(this,"Sesi atau tawaran sudah berakhir");finish();return;}
 if(SystemClock.elapsedRealtime()-i.getLongExtra("time",0)>23000){manual(this);return;}
 PendingIntent p=i.getParcelableExtra("original"); boolean opened=false;
 if(p!=null)try{p.send();opened=true;}catch(Exception ignored){}
 if(!opened)try{startActivity(getPackageManager().getLaunchIntentForPackage(Rules.packages[0]));opened=true;}catch(Exception ignored){}
 if(!opened)say(this,"Lalamove tidak dapat dibuka");else if(service==null||r==null||r.isEmpty()||f<=0)say(this,"Detail belum bisa dicocokkan: "+r+" "+Rules.rp(f));else new Find(token,r,f).start();finish();}
 static class Find implements Runnable{
 int token,f,n;String r;Handler h=new Handler(Looper.getMainLooper());List<AccessibilityNodeInfo> hits=new ArrayList<>();int count;boolean detail,clicked;
 Find(int t,String route,int fare){token=t;r=route;f=fare;}
 void start(){h.postDelayed(this,480);}
 String walk(AccessibilityNodeInfo x,int depth){if(x==null||!x.isVisibleToUser()||!Rules.packages[0].contentEquals(String.valueOf(x.getPackageName())))return "";
 if(++count>550||depth>30)throw new IllegalStateException();String text=(x.getText()==null?"":x.getText().toString())+" "+(x.getContentDescription()==null?"":x.getContentDescription().toString());
 String label=Match.clean(text);if(Cards.detail(label))detail=true;if(label.matches("(detail|rincian) (order|pesanan|pengiriman).*"))detail=true;
 int before=hits.size();String cls=String.valueOf(x.getClassName());boolean blocked=cls.contains("Button")||cls.contains("Switch")||x.isCheckable()||x.isEditable();
 if(blocked&&!cls.contains("Button"))return "";
 for(int j=0;j<x.getChildCount();j++)text+=" "+walk(x.getChild(j),depth+1);
 if(depth>0&&before==hits.size()&&x.isClickable()&&x.isEnabled()&&!x.isScrollable()&&!x.isCheckable()&&(!blocked||Match.clean(text).contains("pesanan segera"))&&Match.clean(text).contains("barang")&&text.toLowerCase().indexOf("pesanan segera")==text.toLowerCase().lastIndexOf("pesanan segera")&&text.length()<700&&Match.fits(r,f,text))hits.add(x);
 return text;}
 public void run(){Main.Screen s=service;if(s==null||token!=generation||!Main.live||(s.getSharedPreferences("ui",0).getInt("apps",15)&1)==0)return;
 try{hits.clear();count=0;detail=false;AccessibilityNodeInfo root=s.getRootInActiveWindow();String all=walk(root,0);if(detail||Cards.detail(all)){if(Rules.fare(all)==f&&Match.clean(all).contains(r.split(" → ")[0])&&Match.clean(all).contains(r.split(" → ")[1]))say(s,"Detail cocok: "+r+" · "+Rules.rp(f));else say(s,"Pastikan detail: "+r+" · "+Rules.rp(f));return;}if(clicked){if(++n<17)h.postDelayed(this,220);else say(s,"Detail belum terkonfirmasi: "+r);return;}
 if(hits.size()>1){say(s,"Lebih dari satu kecocokan: "+r+" "+Rules.rp(f));return;}
 if(hits.size()==1){AccessibilityNodeInfo x=hits.get(0);if(x.refresh()&&x.isVisibleToUser()&&x.isClickable()&&x.isEnabled()&&x.performAction(AccessibilityNodeInfo.ACTION_CLICK)){clicked=true;h.postDelayed(this,320);return;}}
 }catch(RuntimeException err){say(s,"Kartu tidak dapat diverifikasi: "+r);return;}
 if(++n<15)h.postDelayed(this,320);else say(s,"Periksa detail: "+r+" · "+Rules.rp(f));}
 }
}
