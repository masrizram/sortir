package id.masrizram.sortir;
import java.util.*;
import java.util.regex.*;
final class Rides {
 static final Pattern PRICE=Pattern.compile("(?i)^rp\\s*[0-9.,]+(?:\\s*[★☆↑ ]*)?$");
 static final Pattern PAY=Pattern.compile("(?i)^(?:tunai|non[- ]?tunai|kartu|cash)$");
 static final class Item {
  int fare,seq; long time; String kind,route; double pickup=-1,drop=-1; boolean detail;
  Item(int f,String r){fare=f;route=r;}
 }
 static String normalize(String s){return s.replace('\u00a0',' ').replace('\u202f',' ').replaceAll("[ \\t]+"," ").trim();}
 static List<Item> list(String raw){
  List<Item> result=new ArrayList<>();String[] lines=normalize(raw).split("\\s*\\n\\s*");
  if(Rules.offer(raw)||raw.toLowerCase(Locale.ROOT).contains("jarak perjalanan"))return result;
  for(int i=0;i+2<lines.length;i++){
   if(!PRICE.matcher(lines[i]).matches())continue;
   int f=Rules.fare(lines[i]);String from=lines[i+1],to=lines[i+2];
   if(f<=0||!place(from)||!place(to)||PAY.matcher(from).matches())continue;
   result.add(new Item(f,from+" → "+to));i+=2;
  }return result;
 }
 static boolean place(String s){return s.length()>=2&&s.length()<=100&&s.matches(".*\\p{L}.*")&&!s.matches("(?i)^(rp\\s*\\d.*|auto|car|semua|reservasi|aktif|pelanggan|minta order|saldo)$");}
 static Item detail(String raw,Collection<Item> seen){
  String t=normalize(raw).toLowerCase(Locale.ROOT);if(!Rules.offer(t))return null;
  String main=t.split("jarak perjalanan",2)[0];int f=Rules.fare(main);
  if(f==0&&!t.contains("jarak perjalanan"))return null;
  if(f==0)return null;
  String clean=" "+Match.clean(t)+" ";Item found=new Item(f,"");found.detail=true;
  for(Item old:seen){if(old.fare!=f)continue;String[] pair=old.route.split(" → ");if(pair.length!=2)continue;
   String a=Match.clean(pair[0]),b=Match.clean(pair[1]);int i=clean.indexOf(" "+a+" ");
   if(i>=0&&clean.indexOf(" "+b+" ",i+a.length()+1)>i){if(!found.route.isEmpty())return null;found.route=old.route;}
  }
  String flat=t.replaceAll("\\s+"," ");found.pickup=Rules.pickup(flat);found.drop=Rules.drop(flat);return found;
 }
 static boolean offer(String t){return Rules.offer(t)||Pattern.compile("(?im)^\\s*(?:terima perjalanan|terima tawaran|ambil perjalanan|accept ride|geser untuk menerima(?: order)?)\\s*$").matcher(t).find();}
 static double pickup(String t){double d=Rules.pickup(t);return d>=0?d:Rules.dist(t,"(?:jarak penjemputan|jarak ke titik jemput|pickup distance)[: ]*"+Rules.unit);}
 static double drop(String t){double d=Rules.drop(t);return d>=0?d:Rules.dist(t,"(?:jarak tujuan|jarak pengantaran|trip distance)[: ]*"+Rules.unit);}
}
