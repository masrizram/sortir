package id.masrizram.sortir;
import java.util.*;import java.util.regex.*;
class Cards {
 static boolean detail(String s){return Match.clean(s).matches(".*\\b(ambil sekarang|mulai sekarang|penyelesaian dengan pelanggan|ayo mulai)\\b.*");}
 static List<String> parse(String raw){List<String> out=new ArrayList<>();if(detail(raw))return out;
 Matcher m=Pattern.compile("(?s)(?:\\(\\s*~?\\s*(\\d{1,3}(?:[.,]\\d{1,3})?)\\s*(km|m)\\s*\\)\\s*)?pesanan\\s+segera\\s+barang\\s+(?:reguler|prioritas)\\s+([\\p{L} .'-]+?)\\s*\\n\\s*([\\p{L} .'-]+?)\\s*\\n\\s*(?:sedan|mobil(?:\\s+mpv)?|van|mpv|pickup|motor)\\s+(rp\\s*[0-9.,]+)").matcher(raw.toLowerCase(Locale.ROOT));
 while(m.find())if(Rules.fare(m.group(5))>0)out.add("[Barang] "+m.group(3).trim()+" > "+m.group(4).trim()+"\n"+m.group(5)+(m.group(1)==null?"":"\nPerkiraan kartu: "+m.group(1)+" "+m.group(2)));
 return out;}
 static void test(){String a="(~17.6 km) Pesanan Segera\nBarang\nReguler\nCileungsi\nBekasi Utara\nSedan\nRp66.328",b="(~6 km) Pesanan Segera\nBarang\nReguler\nBeji\nCilodong\nSedan\nRp41.800";List<String> c=parse(a+"\n"+b);assert c.size()==2;assert Match.route(c.get(0)).equals("cileungsi → bekasi utara");assert Rules.fare(c.get(0))==66328;assert c.get(0).contains("Perkiraan kartu: 17.6 km");assert !Match.fits(Match.route(c.get(0)),41800,a);assert parse("Ambil Sekarang\n"+a).isEmpty();}
 public static void main(String[]args){test();System.out.println("6 lulus");}
}
