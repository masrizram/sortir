package id.masrizram.sortir;
import java.util.*;import java.util.regex.*;
class Match{
 static boolean canInspect(int app,String route,int fare){return app==0&&!route.isEmpty()&&fare>0;}
 static String clean(String s){return s.toLowerCase(Locale.ROOT).replaceAll("[^\\p{L}0-9]+"," ").trim();}
 static String route(String s){Matcher m=Pattern.compile("(?m)^(?:\\s*\\[[^\\]\\n]+\\])? *([^>→\\n]{2,65}) *[>→] *([^>→\\n]{2,65})").matcher(s.replaceAll("(?i) *(?:segera |)rp\\s*[0-9]","\nRp "));if(!m.find())return "";String r=clean(m.group(1))+" → "+clean(m.group(2));return m.find()?"":r;}
 static boolean safe(String s){return !clean(s).matches(".*\\b(ambil|terima|tolak|batal|bayar|konfirmasi|geser|accept|swipe|reject|book|mulai|setuju|claim|klaim|selesai|tawar|pesan sekarang)\\b.*");}
 static boolean fits(String r,int f,String text){if(f<=0||r.isEmpty()||!safe(text)||Rules.fare(text)!=f)return false;String x=" "+clean(text)+" ";String[] a=r.split(" → ");if(a.length!=2||a[0].equals(a[1]))return false;int i=x.indexOf(" "+a[0]+" ");return i>=0&&x.indexOf(" "+a[1]+" ",i+a[0].length()+1)>i;}
}