package id.masrizram.sortir;
import java.util.*;
import java.util.regex.*;
class Distance {
 final int seq; final long time;
 String kind="", hint="";
 double p=-1,d=-1; int ps,ds;
 Distance(int s,long t){seq=s;time=t;}
 boolean eligible(long now,int top){return now>=time&&now-time<90000&&top-seq<20&&seq<=top;}
 boolean active(long now,int top){return now>=time&&now-time<25000&&top-seq<20&&seq<=top;}
 static String source(int n){return n==3?"detail":n==2?"kartu":"notifikasi";}
 static String fmt(double x,int n){return x<0?"belum terbaca":Rules.km(x)+" km • "+source(n);}
 String text(){return "Jemput: "+(p<0&&!hint.isEmpty()?"≈ "+hint+" (perkiraan kartu)":fmt(p,ps))+"\nAntar: "+fmt(d,ds)+(p>=0&&d>0?"\nTotal: ≈ "+Rules.km(p+d)+" km":"");}
 boolean update(String raw,int rank){
  String before=text(), t=raw.toLowerCase(Locale.ROOT).replaceAll("\\s+"," ");
  Matcher m=Pattern.compile("perkiraan kartu: ([0-9.,]+ *(?:km|m))\\b").matcher(t);
  if(rank==2&&m.find()&&hint.isEmpty())hint=m.group(1);
  double x=Rules.pickup(t),y=Rules.drop(t);
  if(rank==3&&x>=0&&y<0&&t.contains("dari lokasimu")&&Cards.detail(t)){
   // Only the single distance immediately following the service type.
   String pattern="\\bbarang\\s+(?:prioritas|reguler)\\s+"+Rules.unit;
   Matcher a=Pattern.compile(Rules.unit).matcher(t);int n=0;
   while(a.find())n++;
   if(n==2)y=Rules.dist(t,pattern);
  }
  if(x>=0&&rank>=ps){p=rank==ps&&p!=x?-1:x;ps=rank;}
  if(y>=0&&rank>=ds){d=rank==ds&&d!=y?-1:y;ds=rank;}
  return !before.equals(text());
 }
}
