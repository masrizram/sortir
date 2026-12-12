package id.masrizram.sortir;
import android.app.AlertDialog;
import android.content.*;
import android.net.Uri;
import android.widget.Toast;
import java.io.*;
import java.net.*;
import org.json.*;
class Updates {
 static final String repo="masrizram/sortir";
 static boolean busy;
 static int newer(String a,String b){String[] x=a.split("[-.]");String[] y=b.split("[-.]");for(int i=0;i<3;i++){int d=Integer.compare(i<x.length&&!x[i].equals("beta")?Integer.parseInt(x[i]):0,i<y.length&&!y[i].equals("beta")?Integer.parseInt(y[i]):0);if(d!=0)return d;}return Boolean.compare(b.endsWith("-beta"),a.endsWith("-beta"));}
 static String find(String version)throws Exception{
 HttpURLConnection c=(HttpURLConnection)new URL("https://api.github.com/repos/"+repo+"/releases?per_page=15").openConnection();c.setConnectTimeout(7000);c.setReadTimeout(7000);c.setRequestProperty("User-Agent","Sortir-Pro");c.setInstanceFollowRedirects(false);
 try(BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),"UTF-8"))){StringBuilder s=new StringBuilder();String line;while((line=r.readLine())!=null){s.append(line);if(s.length()>1500000)throw new IOException();}
 JSONArray list=new JSONArray(s.toString());String link=null;
 for(int i=0;i<list.length();i++){JSONObject item=list.getJSONObject(i);String tag=item.optString("tag_name");if(item.optBoolean("draft")||!tag.matches("v[0-9]{1,5}\\.[0-9]{1,5}(\\.[0-9]{1,5})?(-beta)?")||newer(tag.substring(1),version)<=0)continue;
 String name="Sortir-Pro-"+tag.substring(1).replace("-beta","")+".apk";JSONArray assets=item.getJSONArray("assets");for(int j=0;j<assets.length();j++){JSONObject f=assets.getJSONObject(j);if(name.equals(f.optString("name"))&&f.optLong("size")>0){version=tag.substring(1);link="https://github.com/"+repo+"/releases/download/"+tag+"/"+name;}}}return link;}finally{c.disconnect();}}
 static void check(Main a,boolean manual){if(Main.live){if(manual)Toast.makeText(a,"Hentikan sesi sebelum memperbarui",1).show();return;}
 android.content.SharedPreferences p=a.getSharedPreferences("updates",0);if(busy||(!manual&&System.currentTimeMillis()-p.getLong("last",0)<21600000))return;busy=true;
 if(manual)Toast.makeText(a,"Memeriksa GitHub…",0).show();new Thread(()->{String url=null;boolean error=false;try{url=find(a.getPackageManager().getPackageInfo(a.getPackageName(),0).versionName);p.edit().putLong("last",System.currentTimeMillis()).apply();}catch(Exception e){error=true;}String u=url;boolean bad=error;a.runOnUiThread(()->{busy=false;if(a.isDestroyed()||a.isFinishing()||Main.live||!a.hasWindowFocus()&&!manual)return;if(u==null){if(manual)Toast.makeText(a,bad?"Gagal menghubungi GitHub. Coba lagi.":"Tidak ada versi yang lebih baru",1).show();return;}
 new AlertDialog.Builder(a).setTitle("Pembaruan Sortir Pro").setMessage(Uri.parse(u).getLastPathSegment()+" tersedia di GitHub. Buka APK setelah diunduh lalu pilih Perbarui. Jangan copot aplikasi lama.").setNegativeButton("Nanti",null).setPositiveButton("Unduh",(d,w)->{try{a.startActivity(new Intent(Intent.ACTION_VIEW,Uri.parse(u)));}catch(Exception e){Toast.makeText(a,"Buka GitHub Releases melalui browser",1).show();}}).show();});}).start();}
}
