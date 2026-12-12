package id.masrizram.sortir;
import java.util.*;import java.util.regex.*;
class Cards {
 static boolean detail(String s){return Match.clean(s).matches(".*\\b(ambil sekarang|mulai sekarang|penyelesaian dengan pelanggan|ayo mulai)\\b.*");}
 static List<String> parse(String raw){List<String> out=new ArrayList<>();if(detail(raw))return out;
 for(String part:raw.toLowerCase(Locale.ROOT).split("pesanan\\s+segera",-1)){
 Matcher m=Pattern.compile("(?s)^\\s*barang\\s+reguler\\s+([\\p{L} .'-]+?)\\s*\\n\\s*([\\p{L} .'-]+?)\\s*\\n\\s*(?:sedan|mobil|van|mpv|pickup|motor)\\s+(rp\\s*[0-9.,]+)").matcher(part);
 if(m.find()&&Rules.fare(m.group(3))>0)out.add("[Barang] "+m.group(1).trim()+" > "+m.group(2).trim()+"\n"+m.group(3));}
 return out;}
 static void test(){String a="(~17.6 km) Pesanan Segera\nBarang\nReguler\nCileungsi\nBekasi Utara\nSedan\nRp66.328",b="(~6 km) Pesanan Segera\nBarang\nReguler\nBeji\nCilodong\nSedan\nRp41.800";List<String> c=parse(a+"\n"+b);assert c.size()==2;assert Match.route(c.get(0)).equals("cileungsi → bekasi utara");assert Rules.fare(c.get(0))==66328;assert Rules.fare(c.get(1))==41800;assert !Match.fits(Match.route(c.get(0)),41800,a);assert parse("Ambil Sekarang\n"+a).isEmpty();}
 public static void main(String[]args){test();System.out.println("6 lulus");}
}