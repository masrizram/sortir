package id.masrizram.sortir;
import android.app.*;
import android.os.*;
import android.content.*;
import android.widget.*;
import android.view.*;
import android.graphics.drawable.GradientDrawable;
import android.location.*;
import android.service.notification.*;
import android.accessibilityservice.*;
import android.view.accessibility.*;
import java.util.*;
import java.util.regex.*;
import static id.masrizram.sortir.Rules.*;
public class Main extends Activity {
 static Map<String,Long> recent=new HashMap<>();static boolean live,screen,inbox; static Location loc;
 static int mint=0xff10B981,bg=0xff09090B,white=0xfff2fcfa,muted=0xffacc6c7;
 static SharedPreferences pref(Context c){return c.getSharedPreferences("local",0);}
 static NotificationManager nm(Context c){return c.getSystemService(NotificationManager.class);}
 static void channels(Context c){nm(c).createNotificationChannel(new NotificationChannel("work","Sesi kerja",2));nm(c).createNotificationChannel(new NotificationChannel("offers","Saran order",4));nm(c).createNotificationChannel(new NotificationChannel("review","CEK • tanpa suara",2));}
 static Notification.Builder msg(Context c,String channel,String title,String text){return new Notification.Builder(c,channel).setSmallIcon(R.drawable.logo).setColor(mint).setContentTitle(title).setContentText(text).setStyle(new Notification.BigTextStyle().bigText(text)).setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(PendingIntent.getActivity(c,0,new Intent(c,Main.class),PendingIntent.FLAG_IMMUTABLE));}
 LinearLayout box; TextView state,report,action; Handler h=new Handler(); boolean wizardAuto;

 int dp(int n){return (int)(n*getResources().getDisplayMetrics().density);}
 TextView row(String t,int size,int color,int fill){TextView v=new TextView(this);v.setFontFeatureSettings("'tnum' 1");v.setMinHeight(dp(48));v.setGravity(Gravity.CENTER_VERTICAL);v.setText(t);v.setTextSize(size);v.setTextColor(color);v.setLineSpacing(dp(3),1);v.setPadding(dp(14),dp(12),dp(14),dp(12));GradientDrawable g=new GradientDrawable();g.setColor(fill);g.setCornerRadius(dp(16));v.setBackground(g);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(9);box.addView(v,p);return v;}
 void button(String s,View.OnClickListener fn){TextView v=row(s,16,mint,0xff121216);v.setOnClickListener(fn);}
 void open(String s){try{startActivity(new Intent("android.settings."+s));}catch(Exception e){toast("Buka Setelan Android secara langsung");}}
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 boolean gps(){return checkSelfPermission("android.permission.ACCESS_FINE_LOCATION")==0;}
 boolean enabledService(String setting,String needle){String v=android.provider.Settings.Secure.getString(getContentResolver(),setting);return v!=null&&v.toLowerCase(Locale.ROOT).contains(needle.toLowerCase(Locale.ROOT));}
 boolean accessibilityReady(){return enabledService(android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES,getPackageName());}
 boolean notificationAccessReady(){return enabledService("enabled_notification_listeners",getPackageName());}
 boolean overlayReady(){return Build.VERSION.SDK_INT<23||android.provider.Settings.canDrawOverlays(this);}
 String permissionStatus(){return "01 Notifikasi aplikasi       "+(nm(this).areNotificationsEnabled()?"SIAP":"BELUM")+"\n02 Akses notifikasi order     "+(notificationAccessReady()?"SIAP":"BELUM")+"\n03 Baca layar aksesibilitas   "+(accessibilityReady()?"SIAP":"BELUM")+"\n04 Lokasi presisi             "+(gps()?"SIAP":"BELUM")+"\n05 HUD tampil di atas app     "+(overlayReady()?"SIAP":"OPSIONAL");}
 void openPermissionStep(){
  if(Build.VERSION.SDK_INT>=33&&!nm(this).areNotificationsEnabled()){requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);return;}
  if(!notificationAccessReady()){open("ACTION_NOTIFICATION_LISTENER_SETTINGS");return;}
  if(!accessibilityReady()){open("ACCESSIBILITY_SETTINGS");return;}
  if(!gps()){if(live){toast("Hentikan sesi sebelum mengubah lokasi");return;}requestPermissions(new String[]{"android.permission.ACCESS_COARSE_LOCATION","android.permission.ACCESS_FINE_LOCATION"},2);return;}
  if(!overlayReady()){try{startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,android.net.Uri.parse("package:"+getPackageName())));}catch(Exception e){toast("Aktifkan izin tampil di atas aplikasi lain");}return;}
  toast("Semua izin wajib sudah siap");
 }
 void wizard(){wizardAuto=true;
  final AlertDialog d=new AlertDialog.Builder(this).setTitle("Panduan izin Sortir Pro").setMessage(permissionStatus()+"\n\nAndroid tidak mengizinkan aplikasi mengaktifkan izin sensitif sendiri. Tekan LANJUTKAN; Sortir akan membuka halaman izin yang belum selesai satu per satu. Kembali ke aplikasi setelah mengaktifkan izin.").setNegativeButton("Tutup",null).setPositiveButton("LANJUTKAN",null).create();
  d.setOnShowListener(x->{d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{openPermissionStep();d.dismiss();});});d.show();
 }
 public void onCreate(Bundle b){super.onCreate(b);channels(this);getWindow().setStatusBarColor(bg);getWindow().setNavigationBarColor(bg);ScrollView sc=new ScrollView(this);sc.setBackgroundColor(bg);box=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(16),dp(18),dp(16),dp(30));sc.addView(box);LinearLayout frame=new LinearLayout(this);frame.setOrientation(1);frame.setBackgroundColor(bg);frame.setPadding(0,0,0,dp(12));frame.addView(sc,new LinearLayout.LayoutParams(-1,0,1));setContentView(frame);
 row("SORTIR   /   PRO     •     1.6 BETA",15,mint,bg);row("Sesi pengemudi",28,white,bg);state=row("",16,white,0xff121216);action=row("MULAI KERJA",18,bg,mint);box.removeView(action);LinearLayout.LayoutParams foot=new LinearLayout.LayoutParams(-1,dp(56));foot.setMargins(dp(16),dp(8),dp(16),0);frame.addView(action,foot);action.setPadding(0,0,0,0);action.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);action.setGravity(Gravity.CENTER);action.setOnClickListener(v->{if(live){stopService(new Intent(this,Work.class));return;}if(getSharedPreferences("ui",0).getInt("apps",15)==0){toast("Pilih minimal satu platform");return;}if(!nm(this).areNotificationsEnabled()){if(Build.VERSION.SDK_INT>=33)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);else open("APPLICATION_SETTINGS");return;}if(!screen&&!inbox){toast("Hubungkan pembaca layar atau akses notifikasi di bawah");return;}try{startForegroundService(new Intent(this,Work.class));}catch(Exception ex){toast("Gagal memulai sesi");}});
 
 SharedPreferences ui=getSharedPreferences("ui",0);
 row("PLATFORM   /   PANTAU",13,mint,bg);
 LinearLayout pair=null;
 for(int i:new int[]{2,1,0,3}){final int bit=1<<i;
 if(i==2||i==0){pair=new LinearLayout(this);box.addView(pair);}
 Switch sw=new Switch(this);sw.setText(new String[]{"Lalamove","GoCar","GrabCar","Maxim"}[i]);sw.setTextColor(white);sw.setTextSize(14);sw.setChecked((ui.getInt("apps",15)&bit)!=0);sw.setPadding(dp(8),0,dp(6),0);sw.setBackgroundColor(0xff121216);sw.setThumbTintList(android.content.res.ColorStateList.valueOf(sw.isChecked()?mint:muted));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,dp(54),1);lp.setMargins(dp(2),0,dp(2),dp(6));pair.addView(sw,lp);
 sw.setOnCheckedChangeListener((v,on)->{int mask=ui.getInt("apps",15);ui.edit().putInt("apps",on?mask|bit:mask&~bit).apply();sw.setThumbTintList(android.content.res.ColorStateList.valueOf(on?mint:muted));Hud.clear();nm(this).cancel(40);Focus.until=0;});}
 report=row("",15,white,0xff121216);
 hud=row("",16,mint,0xff121216);hud.setOnClickListener(v->{boolean on=ui.getBoolean("hud",false)&&android.provider.Settings.canDrawOverlays(this);ui.edit().putBoolean("hud",!on).apply();if(on)Hud.clear();else if(!android.provider.Settings.canDrawOverlays(this))try{startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,android.net.Uri.parse("package:"+getPackageName())));}catch(Exception e){toast("Aktifkan izin tampil di atas aplikasi lain");}});
 button("Uji HUD   /   3 detik",v->{if(!live&&!Hud.show(this,"AMBIL","GAS   •   SIMULASI","Rp150.000   ·   Jemput 3,2 km",true))toast("Aktifkan HUD dan izin overlay terlebih dahulu");else if(live)toast("Hentikan sesi untuk simulasi");});
 String[] modes={"Fokus • AMBIL + CEK senyap","Hanya AMBIL","Panel saja • tanpa saran di notifikasi"};
 TextView choose=row(modes[ui.getInt("mode",0)]+"  ▾",17,mint,0xff121216);
 choose.setOnClickListener(v->new AlertDialog.Builder(this).setTitle("Saran selama bekerja").setSingleChoiceItems(modes,ui.getInt("mode",0),(dialog,k)->{ui.edit().putInt("mode",k).apply();choose.setText(modes[k]+"  ▾");nm(this).cancel(40);Focus.until=0;dialog.dismiss();}).show());
 row("Satu saran selama 12 detik. AMBIL didahulukan. TOLAK hanya di rekap. Notifikasi aplikasi driver tetap aktif.",14,muted,bg);
 button("Atur suara & banner Sortir  ›",v->{try{startActivity(new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName()));}catch(Exception e){toast("Buka pengaturan notifikasi Sortir");}});
button("Cadangkan setelan",v->backup(true));button("Pulihkan setelan",v->backup(false));button("Cek pembaruan GitHub  ›",v->Updates.check(this,true));row("Cek versi otomatis setiap 6 jam saat membuka panel di luar sesi kerja. Data order tetap di HP.",14,muted,bg);
 button("Panduan pemasangan & pembaruan  ›",v->new AlertDialog.Builder(this).setTitle("Sortir Pro 1.6 beta").setMessage("Pertama kali? Hubungkan baca layar dan akses notifikasi, izinkan lokasi presisi, lalu uji notifikasi.\n\nUntuk memperbarui: hentikan sesi, buka APK resmi dari sumber yang sama, lalu pilih Perbarui. Tidak perlu hapus aplikasi. Periksa kembali izin sebelum bekerja.").setPositiveButton("Mengerti",null).show());
 row("PENGATURAN   /   AKSES",13,mint,bg);row("Wizard izin memeriksa semua akses dan membuka langkah berikutnya otomatis. Izin sensitif tetap memerlukan persetujuan Bapak di Setelan Android.",14,muted,0xff121216);
 row("Izin Android bersifat luas. Saat sesi aktif, Sortir hanya memproses teks layar dan notifikasi Lalamove, Gojek, Grab dan Maxim. Lokasi untuk perkiraan jemput. Data tetap di HP. Ketukan notifikasi membuka kartu Lalamove yang cocok, bukan menerima order.",14,muted,bg);
 button("WIZARD IZIN   /   SETUP OTOMATIS  ›",v->wizard());button("01    Baca layar   ›   Sortir Pro",v->open("ACCESSIBILITY_SETTINGS"));button("02    Akses notifikasi   ›   Sortir Pro",v->open("ACTION_NOTIFICATION_LISTENER_SETTINGS"));button("03    Izinkan lokasi presisi",v->{if(live)toast("Berhenti dulu sebelum mengubah GPS");else requestPermissions(new String[]{"android.permission.ACCESS_COARSE_LOCATION","android.permission.ACCESS_FINE_LOCATION"},2);});button("04    Uji notifikasi contoh",v->{if(Build.VERSION.SDK_INT>=33&&!nm(this).areNotificationsEnabled()){requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);return;}nm(this).notify(25,msg(this,"offers","SIMULASI • Lalamove  Rp150.000",judge(0,150000,4,20)).setTimeoutAfter(10000).build());});
 row("ATURAN   /   VELOZ 2015",13,mint,bg);row("Lalamove\nRp100.000+  ·  maks. 5 km  ·  Rp2.700/km\n\nGrab  /  Gojek  /  Maxim\nRp16.000+  ·  2 km*  ·  Rp3.000/km\n*Pengecualian jemput mulai Rp50.000.\n\nBatas total dibulatkan 0,1 km. Estimasi: komisi 8%, Rp1.509/km. Belum termasuk tol, parkir dan waktu tunggu. Peta: © OpenStreetMap contributors, ODbL, openstreetmap.org/copyright",15,muted,0xff121216);
 }
 TextView hud;
 protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(result!=RESULT_OK||data==null||data.getData()==null||live)return;SharedPreferences u=getSharedPreferences("ui",0);
 try{if(request==81){try(java.io.DataOutputStream o=new java.io.DataOutputStream(getContentResolver().openOutputStream(data.getData()))){o.writeUTF("SPRO1");o.writeInt(u.getInt("mode",0));o.writeInt(u.getInt("apps",15));o.writeBoolean(u.getBoolean("hud",false));}toast("Setelan dicadangkan");}
 if(request==82){try(java.io.DataInputStream r=new java.io.DataInputStream(getContentResolver().openInputStream(data.getData()))){if(!"SPRO1".equals(r.readUTF()))throw new Exception();int mode=r.readInt(),mask=r.readInt();boolean enabled=r.readBoolean();if(mode<0||mode>2||mask<0||mask>15)throw new Exception();u.edit().putInt("mode",mode).putInt("apps",mask).putBoolean("hud",enabled).apply();toast("Setelan dipulihkan. Periksa izin Android.");recreate();}}}catch(Exception e){toast("Berkas setelan gagal diproses");}}
 void backup(boolean save){if(live){toast("Hentikan sesi terlebih dahulu");return;}try{startActivityForResult(new Intent(save?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(save?"application/octet-stream":"*/*").putExtra(Intent.EXTRA_TITLE,"Sortir.setelan"),save?81:82);}catch(Exception e){toast("Pengelola berkas tidak tersedia");}}
 Runnable refresh=new Runnable(){public void run(){SharedPreferences p=pref(Main.this);state.setText((live?"●   BEKERJA":"○   BERHENTI")+"\nLayar  "+(screen?"terhubung":"belum aktif")+"    /    Notif  "+(inbox?"terhubung":"belum aktif")+"\nGPS  "+(!gps()?"tanpa izin presisi":fresh()?"siap":live?"menunggu sinyal":"siaga"));hud.setText("HUD melayang    /    "+(!getSharedPreferences("ui",0).getBoolean("hud",false)?"OFF":android.provider.Settings.canDrawOverlays(Main.this)?"ON":"Izinkan overlay"));((GradientDrawable)action.getBackground()).setColor(live?0xffef4444:mint);action.setText(live?"STOP KERJA":"MULAI KERJA");report.setText("REKAP SESI TERAKHIR\n"+p.getInt("AMBIL",0)+" ambil    ·    "+p.getInt("TOLAK",0)+" tolak    ·    "+p.getInt("CEK",0)+" cek\n\n"+p.getString("last","Belum ada saran. Aktifkan izin di bawah.")+"\n\nSaran, bukan transaksi aktual.");h.postDelayed(this,1000);}};
 protected void onResume(){super.onResume();refresh.run();Updates.check(this,false);if(wizardAuto){wizardAuto=false;h.postDelayed(()->{if(!nm(this).areNotificationsEnabled()||!notificationAccessReady()||!accessibilityReady()||!gps()||!overlayReady()){wizard();}else toast("Semua izin Sortir sudah siap");},350);}}protected void onPause(){h.removeCallbacks(refresh);super.onPause();}
 static boolean fresh(){return loc!=null&&loc.hasAccuracy()&&loc.getAccuracy()<=40&&SystemClock.elapsedRealtimeNanos()-loc.getElapsedRealtimeNanos()<20000000000L;}
 public static class Work extends Service implements LocationListener {
 LocationManager lm;
 public IBinder onBind(Intent i){return null;}
 public int onStartCommand(Intent i,int flags,int id){if(i!=null&&"STOP".equals(i.getAction())){stopSelf();return START_NOT_STICKY;}channels(this);PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,Work.class).setAction("STOP"),PendingIntent.FLAG_IMMUTABLE);
 startForeground(10,msg(this,"work","Sortir Pro • sesi kerja","Ketuk untuk memeriksa izin dan rekap").setOngoing(true).addAction(android.R.drawable.ic_delete,"Berhenti",stop).build());
 if(!live){pref(this).edit().clear().apply();recent.clear();Focus.until=0;Arrays.fill(keys,"");live=true;lm=getSystemService(LocationManager.class);for(String provider:new String[]{"gps","network"})try{lm.requestLocationUpdates(provider,5000,0,this);}catch(RuntimeException ignored){}}
 return START_NOT_STICKY;}
 public void onLocationChanged(Location l){if(!fresh()||l.getAccuracy()<=40)loc=l;}public void onProviderEnabled(String s){} public void onProviderDisabled(String s){}public void onStatusChanged(String s,int i,Bundle b){}
 public void onDestroy(){live=false;Hud.clear();loc=null;if(lm!=null)lm.removeUpdates(this);nm(this).cancelAll();super.onDestroy();}
 }
 static String[] keys=new String[4];static long[] times=new long[4];
 static org.json.JSONObject map;
 static org.json.JSONArray point(Context c,String t)throws Exception{if(map==null){try(java.io.InputStream in=c.getAssets().open("map.json");Scanner q=new Scanner(in)){map=new org.json.JSONObject(q.useDelimiter("\\A").next());}}return map.optJSONArray(t.trim().replaceAll("[ _]",""));}
 static PendingIntent launcher(Context c,int a){
 Intent i=c.getPackageManager().getLaunchIntentForPackage(packages[a]);
 if(i==null)return null;
 return PendingIntent.getActivity(c,100+a,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
 }
 static void read(Context c,int a,String raw,boolean ui,PendingIntent original){if(!live||a<0||raw.length()>16000)return;String t=raw.toLowerCase(Locale.ROOT);if(ignore(t))return;
 if(a==0&&ui){if(Cards.detail(t))return;if(t.contains("pesanan segera")){for(String card:Cards.parse(raw))read(c,0,card,false,null);return;}}
 if(ui&&!offer(t))return;
 if(!ui&&!t.matches("(?s).*(\\[.+?\\].+?>|order .*masuk|order baru|pesanan baru|tawaran|segera ambil|permintaan perjalanan).*"))return;
 String flat=t.replaceAll("\\s+"," ");int f=fare(flat);double p=pickup(flat),d=drop(flat);boolean est=false;
 if(a==0&&p<0&&f>=100000&&fresh())try{Matcher m=Pattern.compile("\\[.*?\\] *([^>\\n]+)>([^\\n]+)").matcher(t);if(m.find()){org.json.JSONArray x=point(c,m.group(1)),y=point(c,m.group(2));if(x!=null&&y!=null){float[] z=new float[1];Location.distanceBetween(loc.getLatitude(),loc.getLongitude(),x.getDouble(0),x.getDouble(1),z);p=z[0]*.0013;Location.distanceBetween(x.getDouble(0),x.getDouble(1),y.getDouble(0),y.getDouble(1),z);d=z[0]*.0013;est=true;}}}catch(Exception ignored){}
 String result=judge(a,f,p,d);if(est&&result.startsWith("AMBIL"))result="CEK • Perkiraan wilayah saja, pastikan jemput ≤5 km";
 String route=a==0?Match.route(raw):"";String kind=result.split(" ")[0],key=route+f+":"+p+":"+d+":"+kind;long now=SystemClock.elapsedRealtime();if(a==0){if(route.isEmpty()||f<=0)return;String k=route+":"+f;if(recent.size()>300)recent.clear();Long prev=recent.get(k);if(prev!=null&&now-prev<25000)return;recent.put(k,now);}
 if(key.equals(keys[a])&&now-times[a]<45000){times[a]=now;return;}if(a!=0&&!ui&&kind.equals("CEK")&&now-times[a]<4000&&keys[a]!=null&&!keys[a].endsWith("CEK"))return;keys[a]=key;times[a]=now;
 String label=kind.equals("AMBIL")?"GAS":kind.equals("TOLAK")?"SKIP":"CEK";String title=label+" • "+names[a]+(f>0?"  "+rp(f):"");String desc=(route.isEmpty()?"":route+"\n")+(est?"Est. kecamatan · ":"")+"Jemput "+km(p)+" km · Antar "+km(d)+" km\n"+result.substring(kind.length()+3);
 SharedPreferences sp=pref(c);sp.edit().putInt(kind,sp.getInt(kind,0)+1).putString("last",new java.text.SimpleDateFormat("HH:mm:ss",Locale.US).format(new Date())+"  "+title+"\n"+desc).apply();int mode=c.getSharedPreferences("ui",0).getInt("mode",0);if(mode==0&&kind.equals("TOLAK")&&now>=Focus.until)Hud.show(c,kind,title,"Jemput "+km(p)+" km",false);if(!Focus.show(mode,kind,a+key,now))return;boolean floating=Hud.show(c,kind,title,(est?"Est. ":"")+"Jemput "+km(p)+" km · Antar "+km(d)+" km",false);PendingIntent home=launcher(c,a);
 boolean direct=original!=null&&packages[a].equals(original.getCreatorPackage())&&(Build.VERSION.SDK_INT<31||original.isActivity());
 Notification.Builder advice=msg(c,floating||kind.equals("CEK")?"review":"offers",title,desc).setAutoCancel(true).setTimeoutAfter(12000);
 if(a==0&&!route.isEmpty()&&f>0){
 String id="sortir:"+java.util.UUID.randomUUID();
 advice.setContentIntent(Detail.link(c,route,f,direct?original:null,id)).setSubText("Cari detail • "+route);
 nm(c).notify(40,advice.build());return;}
 if(direct){advice.setContentIntent(original).setSubText("Ketuk seperti notifikasi asli");if(home!=null)advice.addAction(android.R.drawable.ic_menu_view,"Buka "+names[a],home);}
 else if(home!=null)advice.setContentIntent(home).setSubText("Ketuk untuk membuka "+names[a]);
 else advice.setSubText("Ketuk untuk panel Sortir");
 nm(c).notify(40,advice.build());}
 public static class Inbox extends NotificationListenerService{
 public void onListenerConnected(){inbox=true;}public void onListenerDisconnected(){inbox=false;}public void onDestroy(){inbox=false;super.onDestroy();}
 public void onNotificationPosted(StatusBarNotification n){if(!live||n==null)return;int a=app(n.getPackageName());if(a<0||(getSharedPreferences("ui",0).getInt("apps",15)&(1<<a))==0)return;Bundle b=n.getNotification().extras;if(b==null)return;read(this,a,b.getCharSequence("android.title","")+"\n"+b.getCharSequence("android.bigText",b.getCharSequence("android.text","")),false,n.getNotification().contentIntent);}}
 public static class Screen extends AccessibilityService{
 protected void onServiceConnected(){screen=true;Detail.service=this;}public void onDestroy(){Detail.service=null;screen=false;super.onDestroy();}public void onInterrupt(){}
 int count;
 void collect(AccessibilityNodeInfo n,StringBuilder s,int depth,String pkg){if(n==null||depth>24||++count>350||!pkg.contentEquals(String.valueOf(n.getPackageName())))return;if(n.isVisibleToUser()&&!n.isPassword()){CharSequence t=n.getText();if(t==null)t=n.getContentDescription();if(t!=null)s.append(t).append('\n');}for(int j=0;j<n.getChildCount()&&count<350;j++)collect(n.getChild(j),s,depth+1,pkg);}
 public void onAccessibilityEvent(AccessibilityEvent e){if(!live||e==null)return;String pkg=String.valueOf(e.getPackageName());int a=app(pkg);if(a<0||(getSharedPreferences("ui",0).getInt("apps",15)&(1<<a))==0)return;StringBuilder b=new StringBuilder();count=0;collect(getRootInActiveWindow(),b,0,pkg);read(this,a,b.toString(),true,null);}}
}
