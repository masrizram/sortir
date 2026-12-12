package id.masrizram.sortir;
import java.util.*;
import java.util.regex.*;
class Rules {
 static String[] packages={"com.lalamove.global.driver.sea","com.gojek.partner","com.grabtaxi.driver2","com.taxsee.driver"}, names={"Lalamove","Gojek","Grab","Maxim"};
 static int app(String p){return Arrays.asList(packages).indexOf(p);}
 static String rp(long x){return "Rp"+String.format(Locale.US,"%,d",x).replace(',','.');}
 static String judge(int a,int f,double p,double d){
 return judge(a,f,p,d,new Profile(Profile.DEFAULT));}
 static String judge(int a,int f,double p,double d,Profile v){
 boolean l=a==0;
 if(f<=0||f>9999999)return "CEK • Tarif belum jelas";
 if(f<(l?v.goods:v.rides))return "TOLAK • Tarif di bawah batas";
 if(!(p>=0&&p<=500))return "CEK • Jarak jemput belum jelas";
 if(l?p>v.pickup:p>v.ridePickup&&(v.exception==0||f<v.exception))return "TOLAK • Jemput terlalu jauh";
 if(!(d>0&&d<=500))return "CEK • Jarak antar belum jelas";
 double km=p+d;
 if(km>Math.round(f*10.0/(l?2700:3000))/10.0+1e-8)return "TOLAK • Total jarak terlalu jauh";
 double profit=f*.92-km*(double)v.cost;
 if(profit<=0)return "TOLAK • Biaya jalan melebihi pendapatan";
 return "AMBIL • Est. laba "+rp(Math.round(profit))+" • Pulang 12 km: "+rp(Math.round(profit-12*(double)v.cost));
 }
 static boolean offer(String s){return Pattern.compile("(?im)^\\s*(terima(?: order| pesanan)?|minta order|ambil order|ambil sekarang|geser untuk mengambil pesanan|accept)\\s*$").matcher(s).find();}
 static boolean ignore(String s){return s.matches("(?s).*(promo|bonus hingga|dibatalkan|selesaikan trip|akhiri perjalanan|sudah sampai|auto tidak aktif|tips untuk|mulai kerja, yuk).*" );}
 static int fare(String t){Matcher m=Pattern.compile("(?i)(?:rp|idr)\\.?\\s*(\\d{1,3}(?:[.,]\\d{3})+|\\d{4,7})(?![\\d.,])").matcher(t);int n=0;while(m.find()){String v=m.group(1).replaceAll("\\D","");if(v.length()>7)return 0;int x=Integer.parseInt(v);if(n!=0&&x!=n)return 0;n=x;}return n;}
 static String unit="(\\d{1,3}(?:[.,]\\d{1,3})?)\\s*(km|m)\\b";
 static double dist(String t,String pattern){Matcher m=Pattern.compile(pattern).matcher(t);double r=-1;while(m.find()){double x=Double.parseDouble(m.group(1).replace(',','.'))/(m.group(2).equals("m")?1000:1);if(r>=0&&x!=r)return -1;r=x;}return r;}
 static double pickup(String s){double p=dist(s,unit+"\\s*(?:dari (?:lokasimu|lokasi jemput|titik jemput)|ke titik jemput)");return p<0?dist(s,"(?:penjemputan berada|jarak jemput|ke lokasi jemput)[: ]*"+unit):p;}
 static double drop(String s){double d=dist(s,"(?:jarak perjalanan|jarak antar|jarak hantar|jarak pengantaran)[: ]*"+unit);return d<0?dist(s,unit+"[ .]*jarak perjalanan"):d;}
 static String km(double x){return x<0?"?":String.format(Locale.US,"%.2f",x).replace('.',',');}
}
