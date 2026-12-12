package id.masrizram.sortir;
import java.util.*;
import java.util.regex.*;
class Distance {
 final int seq; final long time;
 String kind="", hint="";
 double p=-1,d=-1; int ps,ds;
 Distance(int s,long t){seq=s;time=t;}
 boolean active(long now,int top){return now>=time&&now-time<25000&&top-seq<20&&seq<=top;}
 static String source(int n){return n==3?"detail":n==2?"kartu":"notifikasi";}
 static String fmt(double x,int n){return x<0?"belum terbaca":Rules.km(x)+" km • "+source(n);}
 String text(){return "Jemput: "+(p<0&&!hint.isEmpty()?"≈ "+hint+" (perkiraan kartu)":fmt(p,ps))+"\nAntar: "+fmt(d,ds);}
 boolean update(String raw,int rank){
  String before=text(), t=raw.toLowerCase(Locale.ROOT).replaceAll("\\s+"," ");
  Matcher m=Pattern.compile("perkiraan kartu: ([0-9.,]+ *(?:km|m))\\b").matcher(t);
  if(rank==2&&m.find()&&hint.isEmpty())hint=m.group(1);
  double x=Rules.pickup(t),y=Rules.drop(t);
  if(x>=0&&rank>=ps){p=rank==ps&&p!=x?-1:x;ps=rank;}
  if(y>=0&&rank>=ds){d=rank==ds&&d!=y?-1:y;ds=rank;}
  return !before.equals(text());
 }
}
