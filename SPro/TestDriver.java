package id.masrizram.sortir;
class TestDriver {
 public static void main(String[] args){
 Profile v=new Profile("MPV|1200|60.000|3,5|20000|1|0");
 String n="[Barang] Cinere > Gambir\nRp90.000";
 Distance x=new Distance(1,0);
 assert !x.update(n,1);
 String card=Cards.parse("(~3.5 km) Pesanan Segera\nBarang Prioritas\nCinere\nGambir\nMobil MPV\nRp90.000").get(0);
 assert Match.route(n).equals(Match.route(card));
 assert x.update(card,2);
 assert Rules.judge(0,90000,x.p,x.d,v).startsWith("CEK");
 assert x.eligible(80000,1)&&!x.active(80000,1)&&!x.eligible(90000,1);
 assert x.update("Ambil Sekarang ~3,5 km dari lokasimu sekarang Barang Prioritas 20 km Cinere Gambir Rp90.000",3);
 assert Rules.judge(0,90000,x.p,x.d,v).startsWith("AMBIL");
 assert Rules.judge(0,90000,x.p,x.d).startsWith("TOLAK");
 assert Rules.judge(0,90000,3.51,20,v).startsWith("TOLAK");
 assert Rules.judge(2,90000,2,20,v).startsWith("TOLAK");
 try{new Profile("MPV|1200|0|3|1000|1|0");throw new AssertionError();}catch(IllegalArgumentException ok){}
 System.out.println("Profil dan simulasi berurutan lulus");
 }
}
