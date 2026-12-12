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
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.materialswitch.MaterialSwitch;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.chip.Chip;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.appbar.MaterialToolbar;
public class Main extends androidx.appcompat.app.AppCompatActivity {
 static Map<String,Distance> recent=new HashMap<>();static boolean live,screen,inbox; static Location loc;
 static final int mint=0xff59d9ac,bg=0xff090f11,white=0xffF2F7F5,muted=0xffB1C3BC;
 static final int panel=0xff151e20,raised=0xff30383e,border=0xff353c41,coral=0xffFCA5A5,gold=0xffF59E0B;
 static final int radius=18,buttonHeight=48;
 TextView access,connection;TextView[] chips=new TextView[3];MaterialSwitch[] switches=new MaterialSwitch[4];
 LinearLayout section;
 int decision,platform;
 String[] kinds={"Semua","Ambil","Cek","Tolak"};
 String[] platforms={"Semua platform","Lalamove","Gojek","Grab","Maxim"};
 static String currentDay="";
 static SharedPreferences todayStore;
 static SharedPreferences pref(Context c){
  String day=java.time.LocalDate.now().toString();
  if(!day.equals(currentDay)){
   todayStore=c.getSharedPreferences("daily-"+day,0);currentDay=day;
   links.clear();recent.clear();maxRows.clear();Arrays.fill(keys,"");Focus.until=0;lastAdvice=-1;
  }
  return todayStore;
 }
 int offset;String viewDate="";TextView dayLabel;
 SharedPreferences history(){return viewDate.isEmpty()?pref(this):getSharedPreferences("daily-"+viewDate,0);}
 void redraw(){rendered=null;h.removeCallbacks(refresh);refresh.run();}
 void dayPicker(){
  java.time.LocalDate date=java.time.LocalDate.parse(viewDate.isEmpty()?currentDay:viewDate);
  DatePickerDialog picker=new DatePickerDialog(this,(v,y,m,d)->{
   String value=java.time.LocalDate.of(y,m+1,d).toString();viewDate=value.equals(currentDay)?"":value;offset=0;redraw();
  },date.getYear(),date.getMonthValue()-1,date.getDayOfMonth());
  picker.getDatePicker().setMaxDate(System.currentTimeMillis());picker.show();
 }
 void turn(int index){offset=index;redraw();scroll.scrollTo(0,0);}
 void drawHistory(SharedPreferences store){
  paint(store);feed.removeAllViews();int seq=store.getInt("seq",0),shown=0;
  if(offset>0){outline(feed,"Terbaru").setOnClickListener(v->turn(0));}
  for(int n=offset==0?seq:Math.min(seq,offset);n>0;n--){
   String value=store.getString("row"+n,"");if(value.isEmpty())continue;
   int before=feed.getChildCount();offerCard(feed,value,viewDate.isEmpty()?n:-n);
   if(feed.getChildCount()>before&&++shown==20){if(n>1){final int next=n-1;outline(feed,"Lebih lama").setOnClickListener(v->turn(next));}break;}
  }
  if(shown==0)caption(feed,"Tidak ada saran sesuai filter.",15,muted);
 }
 static NotificationManager nm(Context c){return c.getSystemService(NotificationManager.class);}
 static void channels(Context c){nm(c).createNotificationChannel(new NotificationChannel("work","Sesi kerja",2));nm(c).createNotificationChannel(new NotificationChannel("offers","Saran order",4));nm(c).createNotificationChannel(new NotificationChannel("review","CEK • tanpa suara",2));}
 static Notification.Builder msg(Context c,String channel,String title,String text){return new Notification.Builder(c,channel).setSmallIcon(R.drawable.logo).setColor(mint).setContentTitle(title).setContentText(text).setStyle(new Notification.BigTextStyle().bigText(text)).setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(PendingIntent.getActivity(c,0,new Intent(c,Main.class),PendingIntent.FLAG_IMMUTABLE));}
 LinearLayout box; TextView state,report,action; Handler h=new Handler(); boolean wizardAuto;

 int dp(int n){return (int)(n*getResources().getDisplayMetrics().density);}
 TextView row(String t,int size,int color,int fill){TextView v=new com.google.android.material.textview.MaterialTextView(this);v.setFontFeatureSettings("'tnum' 1");v.setMinHeight(dp(48));v.setGravity(Gravity.CENTER_VERTICAL);v.setText(t);v.setTextSize(size);v.setTextColor(color);v.setLineSpacing(dp(3),1);v.setPadding(dp(14),dp(12),dp(14),dp(12));GradientDrawable g=new GradientDrawable();g.setColor(fill);g.setCornerRadius(dp(radius));v.setBackground(g);LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.bottomMargin=dp(9);box.addView(v,p);return v;}
 void button(String text,View.OnClickListener fn){
  String name=text.replace("›","").replaceAll(" +"," ").trim();
  TextView v;
  if(section==null){v=row(name,15,mint,raised);v.setGravity(Gravity.CENTER);v.setBackground(shape(raised,radius));}
  else v=navItem(name);
  v.setMinHeight(dp(buttonHeight));v.setOnClickListener(fn);
 }
 void group(String name){title(name);section=card(box,panel);section.setPadding(dp(12),dp(4),dp(12),dp(4));}
 TextView navItem(String name){
  if(section.getChildCount()>0){View line=new View(this);line.setBackgroundColor(border);section.addView(line,-1,dp(1));}
  TextView v=caption(section,name,15,white);v.setGravity(Gravity.CENTER_VERTICAL);v.setMinHeight(dp(buttonHeight));
  int id=name.contains("Cadang")?android.R.drawable.ic_menu_save:name.contains("Pulih")?android.R.drawable.ic_menu_revert:name.contains("pembaruan")?android.R.drawable.ic_menu_rotate:name.contains("izin")||name.contains("Akses")?R.drawable.orders:name.contains("Diagnostik")?R.drawable.chart:R.drawable.tune;
  android.graphics.drawable.Drawable icon=getDrawable(id).mutate();icon.setBounds(0,0,dp(20),dp(20));icon.setTint(mint);
  android.graphics.drawable.Drawable end=getDrawable(R.drawable.next);end.setBounds(0,0,dp(16),dp(16));
  v.setCompoundDrawables(icon,null,end,null);v.setCompoundDrawablePadding(dp(10));return v;
 }
 void more(String caption,String full){TextView v=navItem(caption);v.setTextSize(13);v.setTextColor(muted);v.setOnClickListener(x->new MaterialAlertDialogBuilder(this).setTitle(caption).setMessage(full).setPositiveButton("Tutup",null).show());}
 void pill(TextView v,int color){v.setBackground(shape((color&0xffffff)|0x21000000,22));v.setTextColor(color);v.setGravity(Gravity.CENTER);v.setPadding(dp(9),dp(5),dp(9),dp(5));}
 MaterialToolbar heading;BottomNavigationView nav;TextView[] quick=new TextView[8];
 void filters(boolean ignored){
  HorizontalScrollView sc=new HorizontalScrollView(this);sc.setHorizontalScrollBarEnabled(false);box.addView(sc,-1,-2);
  LinearLayout bar=new LinearLayout(this);sc.addView(bar);
  for(int i=0;i<8;i++){
   final int k=i;Chip v=new Chip(this);quick[i]=v;v.setText(i<4?kinds[i]:platforms[i-3]);v.setCheckable(true);v.setEnsureMinTouchTargetSize(true);bar.addView(v);
   LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-2,-2);lp.setMargins(0,dp(6),dp(6),dp(8));v.setLayoutParams(lp);v.setMinHeight(dp(36));
   v.setOnClickListener(x->{if(k==0){decision=platform=0;}else if(k<=3)decision=decision==k?0:k;else platform=platform==k-3?0:k-3;offset=0;redraw();});
  }
 }
 void paint(SharedPreferences p){for(int i=0;i<8;i++){
  TextView v=quick[i];boolean selected=i==0?decision==0&&platform==0:i<4?decision==i:platform==i-3;
  if(i>0&&i<4)v.setText(kinds[i]+" ("+p.getInt(kinds[i].toUpperCase(Locale.ROOT),0)+")");
  Chip chip=(Chip)v;chip.setChecked(selected);chip.setChipBackgroundColor(android.content.res.ColorStateList.valueOf(selected?mint:panel));chip.setTextColor(selected?bg:i==1?mint:i==2?gold:i==3?coral:muted);
 }}
 TextView tag(LinearLayout r,String label,int color,int fill){TextView v=caption(r,label,13,color);v.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));v.setPadding(dp(8),dp(4),dp(8),dp(4));v.setBackground(shape(fill,14));return v;}
 TextView outline(LinearLayout r,String label){MaterialButton v=new MaterialButton(this,null,com.google.android.material.R.attr.materialButtonOutlinedStyle);v.setText(label);v.setClickable(false);r.addView(v,-1,-2);return v;}
 void kv(LinearLayout parent,String key,String value){View line=new View(this);line.setBackgroundColor(border);parent.addView(line,-1,dp(1));LinearLayout r=strip(parent);r.setPadding(0,dp(6),0,dp(6));TextView k=caption(r,key,13,muted),v=caption(r,value,14,white);k.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1));v.setLayoutParams(new LinearLayout.LayoutParams(0,-2,1.8f));}
 void profile(){Profile p=DriverForm.load(this);LinearLayout r=card(box,panel);
  tag(r,p.car+" • "+rp(p.cost)+"/km",white,raised);
  kv(r,"Lalamove",rp(p.goods)+" • maks. "+km(p.pickup)+" km • Rp2.700/km");
  kv(r,"Grab, GoCar, Maxim",rp(p.rides)+" • maks. "+km(p.ridePickup)+" km • Rp3.000/km");
  kv(r,"Pengecualian",p.exception==0?"Nonaktif":"Jemput mulai "+rp(p.exception));kv(r,"Komisi","Est. 8%, belum termasuk tol, parkir dan waktu tunggu");outline(r,"Simulasi tarif & jarak").setOnClickListener(v->Simulation.show(this));}














 void open(String s){try{startActivity(new Intent("android.settings."+s));}catch(Exception e){toast("Buka Setelan Android secara langsung");}}
 void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
 boolean gps(){return checkSelfPermission("android.permission.ACCESS_FINE_LOCATION")==0;}

 LinearLayout root,feed,latest; ScrollView scroll;
 TextView[] tabs=new TextView[4], totals=new TextView[3];
 TextView signal,summary,activityTitle; int tab; String rendered=null;

 GradientDrawable shape(int color,int radius){GradientDrawable g=new GradientDrawable();g.setCornerRadius(dp(radius));g.setColor(color);if(color==panel||color==raised)g.setStroke(dp(1),border);return g;}
 LinearLayout strip(LinearLayout parent){LinearLayout r=new LinearLayout(this);r.setGravity(Gravity.CENTER_VERTICAL);parent.addView(r,-1,-2);return r;}
 TextView cell(LinearLayout r,String t,int size,int color){TextView v=new com.google.android.material.textview.MaterialTextView(this);v.setFontFeatureSettings("'tnum' 1");v.setText(t);v.setGravity(Gravity.CENTER);v.setTextSize(size);v.setTextColor(color);v.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);v.setMinHeight(dp(52));r.addView(v,new LinearLayout.LayoutParams(0,-2,1));return v;}
 LinearLayout card(LinearLayout parent,int color){LinearLayout r=new LinearLayout(this);r.setOrientation(1);r.setPadding(dp(12),dp(12),dp(12),dp(12));MaterialCardView surface=new MaterialCardView(this);surface.setRadius(dp(20));surface.setCardElevation(0);surface.setStrokeWidth(dp(1));surface.setStrokeColor(border);surface.setCardBackgroundColor(color);surface.addView(r,-1,-2);LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(-1,-2);lp.bottomMargin=dp(12);parent.addView(surface,lp);return r;}
 TextView caption(LinearLayout r,String t,int size,int color){TextView v=new com.google.android.material.textview.MaterialTextView(this);v.setFontFeatureSettings("'tnum' 1");v.setText(t);v.setTextSize(size);v.setTextColor(color);v.setPadding(0,dp(3),0,dp(3));r.addView(v,-1,-2);return v;}
 void title(String t){TextView v=caption(box,t,18,white);v.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);v.setPadding(0,dp(12),0,dp(12));}
 LinearLayout[] pages=new LinearLayout[4];
 void page(int n){box=pages[n]=new LinearLayout(this);box.setOrientation(1);box.setPadding(dp(16),dp(8),dp(16),dp(40));}
 void select(int n){tab=n;heading.setTitle(new String[]{"Sortir Pro","Order","Aktivitas","Setelan"}[n]);access.setVisibility(n==0?View.VISIBLE:View.GONE);scroll.removeAllViews();scroll.addView(pages[n]);scroll.scrollTo(0,0);if(!currentDay.isEmpty())redraw();
 nav.getMenu().getItem(n).setChecked(true);}
 public void onBackPressed(){if(tab!=0)select(0);else super.onBackPressed();}
 protected void onSaveInstanceState(Bundle b){super.onSaveInstanceState(b);b.putInt("tab",tab);}
 static final Map<Integer,PendingIntent> links=new HashMap<>();
 void offerCard(LinearLayout parent,String data,int seq){
  boolean history=parent==feed;
  String[] lines=data.split("\\n");String head=lines[0];int at=head.indexOf("Rp");
  int kind=head.contains("GAS")?1:head.contains("SKIP")?3:2;
  if(history&&((decision>0&&kind!=decision)||(platform>0&&!head.contains(platforms[platform]))))return;
  LinearLayout r=card(parent,panel);

 if(data.isEmpty()){caption(r,live?"●   Menunggu tawaran":"Belum ada tawaran",17,live?mint:white);caption(r,live?"Saran akan muncul di sini.":"Mulai sesi untuk memantau order.",14,muted);return;}
 LinearLayout top=strip(r);int color=kind==1?mint:kind==2?gold:coral;
 tag(top,head.substring(0,Math.min(8,head.length())),muted,raised);
 String app=head.contains("•")?head.substring(head.indexOf("•")+1,at>head.indexOf("•")?at:head.length()).trim():"";
 TextView badge=tag(top,kinds[kind].toUpperCase(Locale.ROOT)+" • "+app,kind==2?bg:white,kind==1?0xff087753:kind==2?gold:0xffbf4143);((LinearLayout.LayoutParams)badge.getLayoutParams()).leftMargin=dp(6);
 caption(r,at<0?"—":head.substring(at).trim(),30,white).setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
 for(int i=1;i<lines.length;i++){
  String t=lines[i].replace("? km","belum terbaca");
  if(t.startsWith("Jemput:")&&i+1<lines.length&&lines[i+1].startsWith("Antar:"))t+="  ·  "+lines[++i];
  if(i==lines.length-1){TextView reason=tag(r,(kind==1?"✓ ":"⚠ ")+t,color,kind==1?0xff15382e:kind==2?0xff392e19:0xff402426);((LinearLayout.LayoutParams)reason.getLayoutParams()).topMargin=dp(6);}
  else if(t.contains("→")){TextView route=caption(r,t,15,white);route.setCompoundDrawablesWithIntrinsicBounds(android.R.drawable.ic_menu_mylocation,0,0,0);route.setCompoundDrawablePadding(dp(4));}
  else caption(r,t,13,muted);
 }
 if(history&&head.contains("Lalamove"))outline(r,links.get(seq)!=null?"Buka Lalamove":"Buka Lalamove secara manual");
 if(!history){TextView recap=caption(r,"Lihat rekap sesi  ›",15,mint);recap.setMinHeight(dp(44));recap.setGravity(Gravity.CENTER_VERTICAL);recap.setOnClickListener(v->select(2));}
















 PendingIntent target=links.get(seq);
 if(target==null&&data.split("\\n",2)[0].contains("Lalamove")){

  r.setOnClickListener(v->Detail.manual(this));
 }else if(target!=null){

  r.setOnClickListener(v->{
   if(!live||links.get(seq)!=target){toast("Saran sudah tidak aktif");return;}
   try{target.send();}catch(PendingIntent.CanceledException e){toast("Tawaran tidak tersedia lagi");}
  });
 }



 }
 public void onCreate(Bundle b){super.onCreate(b);channels(this);getWindow().setStatusBarColor(panel);getWindow().setNavigationBarColor(panel);
 root=new LinearLayout(this);root.setOrientation(1);root.setBackgroundColor(bg);setContentView(root);scroll=new ScrollView(this);root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
page(0);heading=new MaterialToolbar(this);heading.setTitleTextColor(white);heading.setBackgroundColor(panel);root.addView(heading,0,new LinearLayout.LayoutParams(-1,dp(60)));
 access=new MaterialButton(this,null,com.google.android.material.R.attr.materialButtonOutlinedStyle);access.setOnClickListener(v->wizard());heading.addView(access,new androidx.appcompat.widget.Toolbar.LayoutParams(-2,-2,Gravity.END|Gravity.CENTER_VERTICAL));
 LinearLayout hero=card(box,0xff142e2d);
 summary=caption(hero,"",13,mint);summary.setLayoutParams(new LinearLayout.LayoutParams(-2,-2));state=caption(hero,"",25,white);state.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
 LinearLayout sensors=strip(hero);for(int j=0;j<3;j++){chips[j]=cell(sensors,"",13,muted);((LinearLayout.LayoutParams)chips[j].getLayoutParams()).setMargins(dp(2),dp(6),dp(2),0);}
 chips[0].setOnClickListener(v->open("ACCESSIBILITY_SETTINGS"));chips[1].setOnClickListener(v->{if(!nm(this).areNotificationsEnabled())appSettings();else open("ACTION_NOTIFICATION_LISTENER_SETTINGS");});chips[2].setOnClickListener(v->{if(!gps())appSettings();else open("LOCATION_SOURCE_SETTINGS");});
 title("Platform pilihan");
 SharedPreferences ui=getSharedPreferences("ui",0);
 LinearLayout pair=null;
 for(int i:new int[]{2,1,0,3}){final int bit=1<<i;
 if(i==2||i==0){pair=new LinearLayout(this);pair.setGravity(Gravity.CENTER_VERTICAL);box.addView(pair);}
 MaterialSwitch sw=switches[i]=new MaterialSwitch(this);sw.setSwitchMinWidth(dp(38));sw.setSwitchPadding(dp(3));sw.setText(new String[]{"Lalamove","GoCar","GrabCar","Maxim"}[i]);sw.setTextColor(white);sw.setTextSize(14);sw.setChecked((ui.getInt("apps",15)&bit)!=0);sw.setPadding(dp(8),0,dp(6),0);sw.setBackground(shape(panel,radius));sw.setTrackTintList(android.content.res.ColorStateList.valueOf(sw.isChecked()?0xff256655:border));sw.setThumbTintList(android.content.res.ColorStateList.valueOf(sw.isChecked()?mint:muted));LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);lp.setMargins(i%2==0?0:dp(4),0,i%2==0?dp(4):0,dp(8));sw.setMinHeight(dp(48));pair.addView(sw,lp);
 sw.setOnCheckedChangeListener((v,on)->{int mask=ui.getInt("apps",15);ui.edit().putInt("apps",on?mask|bit:mask&~bit).apply();sw.setThumbTintList(android.content.res.ColorStateList.valueOf(on?mint:muted));sw.setTrackTintList(android.content.res.ColorStateList.valueOf(on?0xff256655:border));Hud.clear();nm(this).cancel(40);Focus.until=0;});}

 title("Saran terbaru");latest=new LinearLayout(this);latest.setOrientation(1);box.addView(latest);latest.setOnClickListener(v->select(1));

 page(1);dayLabel=row("Pilih tanggal",15,mint,panel);dayLabel.setOnClickListener(v->dayPicker());section=card(box,panel);section.setPadding(dp(12),0,dp(12),0);button("Hitung jarak & tarif manual",v->Simulation.show(this));section=null;filters(false);row("ⓘ  20 saran per halaman • Bukan transaksi aktual",13,muted,0xff1b2632);feed=new LinearLayout(this);feed.setOrientation(1);box.addView(feed);
 page(2);activityTitle=caption(box,"",16,white);activityTitle.setMinHeight(dp(48));activityTitle.setOnClickListener(v->dayPicker());LinearLayout stats=card(box,panel);LinearLayout counts=strip(stats);for(int i=0;i<3;i++){LinearLayout metric=new LinearLayout(this);metric.setOrientation(1);metric.setBackground(shape(new int[]{0xff12392f,0xff392f1c,0xff3e2327}[i],9));metric.setPadding(0,dp(6),0,dp(6));counts.addView(metric,new LinearLayout.LayoutParams(0,-2,1));((LinearLayout.LayoutParams)metric.getLayoutParams()).setMargins(dp(3),0,dp(3),0);totals[i]=caption(metric,"0",30,new int[]{mint,gold,coral}[i]);totals[i].setGravity(Gravity.CENTER);totals[i].setTypeface(android.graphics.Typeface.DEFAULT_BOLD);caption(metric,kinds[i+1],14,muted).setGravity(Gravity.CENTER);}caption(stats,"Jumlah saran, bukan transaksi aktual.",13,muted);outline(stats,"Lihat order").setOnClickListener(v->select(1));
 title("Profil pengemudi");profile();

 page(3);section=card(box,panel);section.setPadding(dp(12),0,dp(12),0);button("Mobil & batas order   ›",v->DriverForm.show(this,false));
 connection=navItem("");diag=new com.google.android.material.textview.MaterialTextView(this);
 connection.setOnClickListener(v->new MaterialAlertDialogBuilder(this).setTitle("Pembacaan sesi").setMessage("Aksesibilitas: "+(screen?"terhubung":"mati")+"\n"+diagnostic+"\n"+preview+"\n"+matchStatus+"\n\nBuka daftar lalu detail Lalamove saat sesi aktif. Notifikasi saja sering tidak memuat km. Tidak ada alamat dalam laporan ini.").setPositiveButton("Tutup",null).show());button("Panduan izin Android   ›",v->wizard());group("Tampilan & suara");
 hud=navItem("");hud.setOnClickListener(v->{boolean on=ui.getBoolean("hud",false)&&android.provider.Settings.canDrawOverlays(this);ui.edit().putBoolean("hud",!on).apply();if(on)Hud.clear();else if(!android.provider.Settings.canDrawOverlays(this))try{startActivity(new Intent(android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,android.net.Uri.parse("package:"+getPackageName())));}catch(Exception e){toast("Aktifkan izin tampil di atas aplikasi lain");}});
 button("Uji HUD   /   3 detik",v->{if(!live&&!Hud.show(this,"AMBIL","GAS   •   SIMULASI","Rp150.000   ·   Jemput 3,2 km",true,null))toast("Aktifkan HUD dan izin overlay terlebih dahulu");else if(live)toast("Hentikan sesi untuk simulasi");});
 String[] modes={"Fokus • AMBIL + CEK senyap","Hanya AMBIL","Panel saja • tanpa saran di notifikasi"};
 TextView choose=navItem(modes[ui.getInt("mode",0)]);
 choose.setOnClickListener(v->new MaterialAlertDialogBuilder(this).setTitle("Saran selama bekerja").setSingleChoiceItems(modes,ui.getInt("mode",0),(dialog,k)->{ui.edit().putInt("mode",k).apply();choose.setText(modes[k]);nm(this).cancel(40);Focus.until=0;dialog.dismiss();}).show());
 more("Fokus • Satu saran per 12 detik","Satu saran selama 12 detik. AMBIL didahulukan. TOLAK tersimpan di Order. Notifikasi aplikasi driver tetap aktif.");
 button("Atur suara & banner Sortir  ›",v->{try{startActivity(new Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(android.provider.Settings.EXTRA_APP_PACKAGE,getPackageName()));}catch(Exception e){toast("Buka pengaturan notifikasi Sortir");}});
 group("Data & aplikasi");
button("Cadangkan setelan",v->backup(true));button("Pulihkan setelan",v->backup(false));button("Cek pembaruan GitHub  ›",v->Updates.check(this,true));caption(section,"Cek otomatis tiap 6 jam di luar sesi.",13,muted);
 button("Panduan pemasangan & pembaruan  ›",v->new MaterialAlertDialogBuilder(this).setTitle("Sortir Pro 2.0.1").setMessage("Pertama kali? Hubungkan baca layar dan akses notifikasi, izinkan lokasi presisi, lalu uji notifikasi.\n\nUntuk memperbarui: hentikan sesi, buka APK resmi dari sumber yang sama, lalu pilih Perbarui. Tidak perlu hapus aplikasi. Periksa kembali izin sebelum bekerja.").setPositiveButton("Mengerti",null).show());
 group("Akses & privasi");
 more("Privasi • Data order tetap di HP","Izin Android bersifat luas. Saat sesi aktif, Sortir hanya memproses teks layar dan notifikasi Lalamove, Gojek, Grab dan Maxim. GPS hanya untuk status sinyal. Jarak berasal dari teks tawaran. Data tetap di HP. Ketukan notifikasi membuka kartu Lalamove yang cocok, bukan menerima order.");
 button("Baca layar   ›   Sortir Pro",v->open("ACCESSIBILITY_SETTINGS"));button("Akses notifikasi   ›   Sortir Pro",v->open("ACTION_NOTIFICATION_LISTENER_SETTINGS"));button("Izinkan lokasi presisi",v->{if(live)toast("Berhenti dulu sebelum mengubah GPS");else requestPermissions(new String[]{"android.permission.ACCESS_COARSE_LOCATION","android.permission.ACCESS_FINE_LOCATION"},2);});button("Uji notifikasi contoh",v->{if(Build.VERSION.SDK_INT>=33&&!nm(this).areNotificationsEnabled()){requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);return;}nm(this).notify(25,msg(this,"offers","SIMULASI • Lalamove  Rp150.000",judge(0,150000,4,20,DriverForm.load(this))).setTimeoutAfter(10000).build());});
 section=null;
 pageFooter();select(b==null?0:b.getInt("tab",0));
 }
 void pageFooter(){LinearLayout frame=root;
 action=new MaterialButton(this);action.setTextSize(17);action.setTextColor(bg);LinearLayout.LayoutParams foot=new LinearLayout.LayoutParams(-1,-2);foot.setMargins(dp(16),dp(8),dp(16),dp(8));frame.addView(action,foot);action.setMinHeight(dp(buttonHeight));((MaterialButton)action).setCornerRadius(dp(24));action.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);action.setGravity(Gravity.CENTER);action.setOnClickListener(v->{if(live){stopService(new Intent(this,Work.class));return;}if(getSharedPreferences("ui",0).getInt("apps",15)==0){toast("Pilih minimal satu platform");return;}if(!nm(this).areNotificationsEnabled()){if(Build.VERSION.SDK_INT>=33)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);else appSettings();return;}if(!screen&&!inbox){wizard();return;}try{startForegroundService(new Intent(this,Work.class));}catch(Exception ex){toast("Gagal memulai sesi");}});

 nav=new BottomNavigationView(this);nav.setLabelVisibilityMode(1);nav.setBackgroundColor(panel);
 for(int i=0;i<4;i++)nav.getMenu().add(0,100+i,i,new String[]{"Beranda","Order","Aktivitas","Setelan"}[i]).setIcon(new int[]{R.drawable.home,R.drawable.orders,R.drawable.chart,R.drawable.tune}[i]);
 nav.setOnItemSelectedListener(item->{select(item.getItemId()-100);return true;});root.addView(nav,-1,-2);}
 void appSettings(){try{startActivity(new Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,android.net.Uri.parse("package:"+getPackageName())));}catch(Exception ex){toast("Buka Info aplikasi Sortir Pro");}}
 void wizard(){step(0);}
 int next;
 void step(int n){boolean[] ok={nm(this).areNotificationsEnabled(),inbox,screen,gps(),android.provider.Settings.canDrawOverlays(this)};
 while(n<5&&ok[n])n++;if(n==5){toast("Panduan selesai. Cek koneksi di Beranda.");return;}
 final int i=n;String[] labels={"Notifikasi Sortir","Baca notifikasi","Baca layar","Lokasi presisi","Kartu melayang"};
 String[] hints={"Menampilkan status sesi dan saran order.","Membaca tawaran dari notifikasi platform pilihan. Android memberi akses luas. Aktifkan Sortir Pro lalu kembali.","Mengenali tawaran di layar aplikasi driver. Aktifkan Sortir Pro di Aksesibilitas lalu kembali.","Opsional. Membantu memperkirakan jarak jemput saat bekerja.","Opsional. Menampilkan saran di atas aplikasi lain. Nyalakan HUD di Setelan bila diperlukan."};
 new MaterialAlertDialogBuilder(this).setTitle((i+1)+" / 5    "+labels[i]).setMessage(hints[i]).setNegativeButton("Tutup",null).setNeutralButton("Lewati",(d,w)->step(i+1)).setPositiveButton("Lanjutkan",(d,w)->{next=i+1;wizardAuto=true;
 if(i==0){if(Build.VERSION.SDK_INT>=33&&checkSelfPermission("android.permission.POST_NOTIFICATIONS")!=0)requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"},1);else appSettings();}
 if(i==1)open("ACTION_NOTIFICATION_LISTENER_SETTINGS");if(i==2)open("ACCESSIBILITY_SETTINGS");if(i==3){if(live){wizardAuto=false;toast("Hentikan sesi terlebih dahulu");}else requestPermissions(new String[]{"android.permission.ACCESS_COARSE_LOCATION","android.permission.ACCESS_FINE_LOCATION"},2);}
 if(i==4)open("action.MANAGE_OVERLAY_PERMISSION");}).show();}
 TextView hud;
 protected void onActivityResult(int request,int result,Intent data){super.onActivityResult(request,result,data);if(result!=RESULT_OK||data==null||data.getData()==null||live)return;SharedPreferences u=getSharedPreferences("ui",0);
 try{if(request==81){try(java.io.DataOutputStream o=new java.io.DataOutputStream(getContentResolver().openOutputStream(data.getData()))){o.writeUTF("SPRO2");o.writeUTF(u.getString("driver",Profile.DEFAULT));o.writeInt(u.getInt("mode",0));o.writeInt(u.getInt("apps",15));o.writeBoolean(u.getBoolean("hud",false));}toast("Setelan dicadangkan");}
 if(request==82){try(java.io.DataInputStream r=new java.io.DataInputStream(getContentResolver().openInputStream(data.getData()))){String magic=r.readUTF();if(!magic.equals("SPRO1")&&!magic.equals("SPRO2"))throw new Exception();String profile=magic.equals("SPRO2")?r.readUTF():u.getString("driver",Profile.DEFAULT);new Profile(profile);int mode=r.readInt(),mask=r.readInt();boolean enabled=r.readBoolean();if(mode<0||mode>2||mask<0||mask>15)throw new Exception();u.edit().putString("driver",profile).putInt("mode",mode).putInt("apps",mask).putBoolean("hud",enabled).apply();toast("Setelan dipulihkan. Periksa izin Android.");recreate();}}}catch(Exception e){toast("Berkas setelan gagal diproses");}}
 void backup(boolean save){if(live){toast("Hentikan sesi terlebih dahulu");return;}try{startActivityForResult(new Intent(save?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType(save?"application/octet-stream":"*/*").putExtra(Intent.EXTRA_TITLE,"Sortir.setelan"),save?81:82);}catch(Exception e){toast("Pengelola berkas tidak tersedia");}}

 Runnable refresh=new Runnable(){public void run(){SharedPreferences p=pref(Main.this),u=getSharedPreferences("ui",0);String status=(diagnostic+"\n"+preview+"\n"+matchStatus).trim().replace("\n\n","\n");
 connection.setText(screen?"Diagnostik Lalamove • Terhubung  ●":"Diagnostik Lalamove • Terputus  ●");connection.setTextColor(screen?mint:gold);
 if(!status.contentEquals(diag.getText()))diag.setText(status);
 int count=Integer.bitCount(u.getInt("apps",15));
 summary.setText((live?"●  SESI AKTIF":"○  OFFLINE")+"   ·   "+count+" platform");pill(summary,mint);
 boolean notif=nm(Main.this).areNotificationsEnabled()&&inbox;
 boolean ready=screen&&notif&&gps();access.setText(ready?"✓ Izin siap":"Atur izin  ›");access.setTextColor(mint);
 for(int i=0;i<4;i++){MaterialSwitch sw=switches[i];boolean active=live&&sw.isChecked()&&(screen||inbox);String label=new String[]{"Lalamove","GoCar","GrabCar","Maxim"}[i];String text=label+(sw.isChecked()?"  ●":"  ○");if(!text.contentEquals(sw.getText()))sw.setText(text);sw.setTextColor(active?mint:sw.isChecked()?white:muted);}

 state.setText(count==0?"Pilih platform":!nm(Main.this).areNotificationsEnabled()?"Izinkan notifikasi":!screen&&!inbox?"Cek akses order":live?"Sedang memantau":"Siap kerja");
 boolean[] ok={screen,notif,gps()&&(!live||fresh())};for(int i=0;i<3;i++){TextView v=chips[i];String label=new String[]{"Layar","Notif","GPS"}[i]+(ok[i]?" ✓":i==2&&gps()?" …":" !");if(!label.contentEquals(v.getText())){v.setText(label);v.setTextColor(ok[i]?mint:gold);}}

 SharedPreferences archive=history();
 String date=viewDate.isEmpty()?currentDay:viewDate;
 String label=(viewDate.isEmpty()?"Hari ini • ":"")+date+"  ·  "+archive.getInt("seq",0)+" saran  ▾";
 if(!label.contentEquals(dayLabel.getText())){dayLabel.setText(label);activityTitle.setText(label);}
 String[] names={"AMBIL","CEK","TOLAK"};for(int i=0;i<3;i++)totals[i].setText(String.valueOf(archive.getInt(names[i],0)));
 String key=tab+":"+date+":"+live+":"+archive.getInt("revision",0)+":"+currentDay+":"+p.getInt("revision",0);
 if(!key.equals(rendered)){
  rendered=key;
  if(tab==0){latest.removeAllViews();int seq=p.getInt("seq",0);offerCard(latest,p.getString("row"+seq,""),seq);}
  if(tab==1)drawHistory(archive);
 }
 hud.setText("HUD melayang    ·    "+(!u.getBoolean("hud",false)?"Nonaktif":android.provider.Settings.canDrawOverlays(Main.this)?"Aktif":"Izinkan overlay"));action.setBackgroundTintList(android.content.res.ColorStateList.valueOf(live?coral:mint));action.setText(live?"Hentikan sesi":"Mulai kerja");h.postDelayed(this,1000);}};
 protected void onResume(){super.onResume();refresh.run();if(wizardAuto){wizardAuto=false;step(next);}else Updates.check(this,false);}protected void onPause(){h.removeCallbacks(refresh);super.onPause();}
 static boolean fresh(){return loc!=null&&loc.hasAccuracy()&&loc.getAccuracy()<=40&&SystemClock.elapsedRealtimeNanos()-loc.getElapsedRealtimeNanos()<20000000000L;}
 public static class Work extends Service implements LocationListener {
 LocationManager lm;
 public IBinder onBind(Intent i){return null;}
 public int onStartCommand(Intent i,int flags,int id){if(i!=null&&"STOP".equals(i.getAction())){stopSelf();return START_NOT_STICKY;}channels(this);PendingIntent stop=PendingIntent.getService(this,1,new Intent(this,Work.class).setAction("STOP"),PendingIntent.FLAG_IMMUTABLE);
 startForeground(10,msg(this,"work","Sortir Pro • sesi kerja","Ketuk untuk memeriksa izin dan rekap").setOngoing(true).addAction(android.R.drawable.ic_delete,"Berhenti",stop).build());
 if(!live){pref(this);links.clear();recent.clear();maxRows.clear();preview="";diagnostic="Belum ada layar Lalamove";matchStatus="";Focus.until=0;Arrays.fill(keys,"");live=true;lm=getSystemService(LocationManager.class);for(String provider:new String[]{"gps","network"})try{lm.requestLocationUpdates(provider,5000,0,this);}catch(RuntimeException ignored){}}
 return START_NOT_STICKY;}
 public void onLocationChanged(Location l){if(!fresh()||l.getAccuracy()<=40)loc=l;}public void onProviderEnabled(String s){} public void onProviderDisabled(String s){}public void onStatusChanged(String s,int i,Bundle b){}
 public void onDestroy(){live=false;links.clear();Detail.generation++;Hud.clear();loc=null;if(lm!=null)lm.removeUpdates(this);nm(this).cancelAll();super.onDestroy();}
 }
 static String[] keys=new String[4];static long[] times=new long[4];
 static org.json.JSONObject map;
 static org.json.JSONArray point(Context c,String t)throws Exception{if(map==null){try(java.io.InputStream in=c.getAssets().open("map.json");Scanner q=new Scanner(in)){map=new org.json.JSONObject(q.useDelimiter("\\A").next());}}return map.optJSONArray(t.trim().replaceAll("[ _]",""));}
 static PendingIntent launcher(Context c,int a){
 Intent i=c.getPackageManager().getLaunchIntentForPackage(packages[a]);
 if(i==null)return null;
 return PendingIntent.getActivity(c,100+a,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
 }
 TextView diag;static String preview="";
 static String diagnostic="Belum ada layar Lalamove",matchStatus="";
 static int lastAdvice=-1;
 static final Map<String,Rides.Item> maxRows=new LinkedHashMap<>();
 static void read(Context c,int a,String raw,boolean ui,PendingIntent original){
  if(!live||a<0||raw.length()>16000)return;
  if(a==3&&ui){
   pref(c);long now=SystemClock.elapsedRealtime();
   maxRows.values().removeIf(x->now-x.time>180000);
   if(Rules.offer(raw)){
    Rides.Item x=Rides.detail(raw,maxRows.values());if(x!=null)process(c,a,raw,ui,original,x);
   }else for(Rides.Item x:Rides.list(raw))process(c,a,raw,ui,original,x);
   return;
  }
  process(c,a,raw,ui,original,null);
 }
 static void process(Context c,int a,String raw,boolean ui,PendingIntent original,Rides.Item ride){if(!live||a<0||raw.length()>16000)return;raw=raw.replace('\u00a0',' ').replace('\u202f',' ');String t=raw.toLowerCase(Locale.ROOT);if(ignore(t))return;
 boolean detail=a==0&&ui&&(Cards.detail(t)||(t.contains("dari lokasimu")&&t.contains("barang")&&!t.contains("pesanan segera")));
 if(ui&&a==0){int units=0;Matcher unitMatch=Pattern.compile(Rules.unit).matcher(t);while(unitMatch.find())units++;
 diagnostic=(detail?"Detail":"Daftar / layar lain")+" • angka jarak: "+units+" • tarif unik: "+(fare(t)>0?"ya":"tidak");
 if(detail){Distance snapshot=new Distance(0,0);snapshot.update(raw,3);
 preview="Detail terakhir • "+new java.text.SimpleDateFormat("HH:mm:ss",Locale.US).format(new Date())+"\n"+snapshot.text();
 matchStatus=fare(t)<=0?"Tarif tidak unik / tidak terbaca":"Detail belum cocok dengan riwayat";}
 }
 if(a==0&&ui&&!detail){if(t.matches("(?s).*pesanan\\s+segera.*")){List<String> parsed=Cards.parse(raw);diagnostic+=" • kartu: "+parsed.size();for(String card:parsed)read(c,0,card,false,null);return;}}
 if(ui&&ride==null&&!detail&&!(a==1||a==2?Rides.offer(t):offer(t)))return;
 if(!ui&&!t.matches("(?s).*(\\[.+?\\].+?>|order .*masuk|order baru|pesanan baru|tawaran|segera ambil|permintaan perjalanan).*"))return;
 String flat=t.replaceAll("\\s+"," ");int f=fare(flat);double p=pickup(flat),d=drop(flat);long now=SystemClock.elapsedRealtime();
 SharedPreferences sp=pref(c);int top=sp.getInt("seq",0);
 String route=ride!=null?ride.route:a==0?Match.route(raw):"";
 if(a==1||a==2){p=Rides.pickup(flat);d=Rides.drop(flat);}
 Rides.Item oldMax=null;
 if(ride!=null){
  f=ride.fare;p=ride.pickup;d=ride.drop;
  if(!route.isEmpty()){
   String identity=f+":"+route;oldMax=maxRows.get(identity);
   if(oldMax!=null&&(!ride.detail||oldMax.detail&&oldMax.pickup==p&&oldMax.drop==d))return;
   if(oldMax!=null&&oldMax.detail&&p<0&&d<0)return;
   ride.time=now;ride.seq=oldMax==null?top+1:oldMax.seq;
   if(maxRows.size()>=300&&oldMax==null)maxRows.remove(maxRows.keySet().iterator().next());
   maxRows.put(identity,ride);
  }
 }
 Distance dist=null; boolean correction=false;
 if(a==0){
  if(f<=0)return;
  if(detail&&route.isEmpty()){
   String clean=" "+Match.clean(raw)+" ";
   for(Map.Entry<String,Distance> e:recent.entrySet()){
    String id=e.getKey();if(!id.endsWith(":"+f)||!e.getValue().eligible(now,top))continue;
    String candidate=id.substring(0,id.lastIndexOf(':'));String[] pair=candidate.split(" → ");
    if(pair.length!=2||pair[0].equals(pair[1]))continue;
    int start=clean.indexOf(" "+pair[0]+" ");if(start<0||clean.indexOf(" "+pair[1]+" ",start+pair[0].length()+1)<0)continue;
    if(!route.isEmpty())return;route=candidate;
   }
  }
  if(route.isEmpty())return;String id=route+":"+f;
  dist=recent.get(id);correction=dist!=null&&(detail?dist.eligible(now,top):dist.active(now,top));
  if(detail&&!correction)return;
  if(detail)matchStatus="Detail cocok";
  if(!correction){recent.entrySet().removeIf(e->!e.getValue().eligible(now,top));dist=new Distance(top+1,now);recent.put(id,dist);}
  boolean changed=dist.update(raw,detail?3:original==null&&raw.startsWith("[Barang] ")?2:1);if(detail)matchStatus+=" • jemput: "+(dist.p>=0?"ya":"tidak")+" • antar: "+(dist.d>0?"ya":"tidak");if(!changed&&correction)return;
  p=dist.p;d=dist.d;
 }
 String result=judge(a,f,p,d,DriverForm.load(c)),kind=result.split(" ")[0],key=route+f+":"+p+":"+d+":"+kind;
 if(a!=0&&(ride==null||route.isEmpty())&&key.equals(keys[a])&&now-times[a]<45000){times[a]=now;return;}if(a!=0&&!ui&&kind.equals("CEK")&&now-times[a]<4000&&keys[a]!=null&&!keys[a].endsWith("CEK"))return;keys[a]=key;times[a]=now;
 String label=kind.equals("AMBIL")?"GAS":kind.equals("TOLAK")?"SKIP":"CEK";String title=label+" • "+names[a]+(f>0?"  "+rp(f):"");String kmText=dist!=null?dist.text():"Jemput "+km(p)+" km · Antar "+km(d)+" km";
 String desc=(route.isEmpty()?"":route+"\n")+kmText+"\n"+result.substring(kind.length()+3);
 SharedPreferences.Editor edit=sp.edit();if(oldMax!=null)correction=true;
 int seq=oldMax!=null?oldMax.seq:correction?dist.seq:top+1;
 if(ride!=null)ride.kind=kind;
 String slot="row"+seq;
 String stamp=new java.text.SimpleDateFormat("HH:mm:ss",Locale.US).format(new Date());
 if(!correction){
  edit.putInt("seq",seq).putInt(kind,sp.getInt(kind,0)+1);
 }else{
  stamp=sp.getString(slot,stamp).substring(0,8);
  String prevKind=oldMax!=null?oldMax.kind:dist.kind;
  if(!kind.equals(prevKind))edit.putInt(prevKind,Math.max(0,sp.getInt(prevKind,0)-1)).putInt(kind,sp.getInt(kind,0)+1);
 }
 if(dist!=null)dist.kind=kind;
 edit.putInt("revision",sp.getInt("revision",0)+1).putString(slot,stamp+"  "+title+"\n"+desc).apply();
 if(ride!=null&&!ride.detail)return;
 if(detail&&!dist.active(now,top))return;
 if(correction&&lastAdvice==seq){nm(c).cancel(40);Hud.clear();Focus.until=0;}
 boolean direct=original!=null&&packages[a].equals(original.getCreatorPackage())&&(Build.VERSION.SDK_INT<31||original.isActivity());

 links.remove(seq-20);
 if(!correction&&Match.canInspect(a,route,f)){
  links.put(seq,Detail.link(c,route,f,direct?original:null,"sortir:"+UUID.randomUUID()));
 }
 int mode=c.getSharedPreferences("ui",0).getInt("mode",0);if(mode==0&&kind.equals("TOLAK")&&now>=Focus.until)Hud.show(c,kind,title,kmText,false,links.get(seq));if(!Focus.show(mode,kind,a+key,now))return;boolean floating=Hud.show(c,kind,title,kmText,false,links.get(seq));PendingIntent home=launcher(c,a);
 lastAdvice=seq;Notification.Builder advice=msg(c,floating||kind.equals("CEK")?"review":"offers",title,desc).setAutoCancel(true).setTimeoutAfter(12000);
 if(links.containsKey(seq)){

 advice.setContentIntent(links.get(seq)).setSubText("Cari detail • "+route);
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
 void collect(AccessibilityNodeInfo n,StringBuilder s,int depth,String pkg){if(n==null||depth>24||++count>350||!pkg.contentEquals(String.valueOf(n.getPackageName())))return;if(n.isVisibleToUser()&&!n.isPassword()){CharSequence t=n.getText();CharSequence desc=n.getContentDescription();if(t!=null&&t.length()>0)s.append(t).append('\n');if(desc!=null&&(t==null||t.length()==0||pkg.equals(packages[0])&&!t.toString().contains(desc)&&Pattern.compile(Rules.unit,Pattern.CASE_INSENSITIVE).matcher(desc).find()))s.append(desc).append('\n');}for(int j=0;j<n.getChildCount()&&count<350;j++)collect(n.getChild(j),s,depth+1,pkg);}
 public void onAccessibilityEvent(AccessibilityEvent e){if(!live||e==null)return;String pkg=String.valueOf(e.getPackageName());int a=app(pkg);if(a<0||(getSharedPreferences("ui",0).getInt("apps",15)&(1<<a))==0)return;scan(pkg,a);if(a==0){handler.removeCallbacks(recheck);handler.postDelayed(recheck,600);}}
 final Handler handler=new Handler(Looper.getMainLooper());
 final Runnable recheck=()->{if(live&&screen&&Detail.service==this&&(getSharedPreferences("ui",0).getInt("apps",15)&1)!=0)scan(packages[0],0);};
 void scan(String pkg,int a){StringBuilder b=new StringBuilder();count=0;AccessibilityNodeInfo root=getRootInActiveWindow();if(root==null||!pkg.contentEquals(root.getPackageName()==null?"":root.getPackageName()))return;collect(root,b,0,pkg);read(this,a,b.toString(),true,null);}}
}
