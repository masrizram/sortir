package id.masrizram.sortir;
class Focus {
 static long until;static int rank;static String last="";
 static boolean show(int mode,String kind,String key,long t){
 int score="AMBIL".equals(kind)?2:"CEK".equals(kind)?1:0;
 if(score==0||mode==2||mode==1&&score<2)return false;
 if(t<until&&(score<rank||last.equals(key)||score==rank&&until-t>9000))return false;
 last=key;rank=score;until=t+12000;return true;
 }
 public static void main(String[]args){assert !show(0,"TOLAK","a",0);assert show(0,"CEK","a",1);assert !show(0,"CEK","b",100);assert show(0,"AMBIL","c",200);assert !show(0,"CEK","d",5000);assert !show(0,"AMBIL","c",5001);assert !show(1,"CEK","a",20000);assert show(1,"AMBIL","a",20001);assert !show(2,"AMBIL","b",40000);System.out.println("9 lulus");}
}
