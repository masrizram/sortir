package id.masrizram.sortir;
class TestDistance {
 public static void main(String[] a){
 String body="Pesanan Segera\nBarang\nReguler\nCinere\nGambir\nSedan\nRp120.000";
 String card=Cards.parse("(~3,2 km) "+body).get(0);
 Distance x=new Distance(1,100);
 assert x.update(card,2);
 assert x.text().contains("3,2 km");
 assert Rules.judge(0,120000,x.p,x.d).startsWith("CEK");
 assert !x.update(card,2);
 assert x.update("Jarak jemput: 800 m",1);
 assert x.p==0.8;
 assert x.update("Jarak jemput: 5,1 km\nJarak antar: 20 km",3);
 assert x.d==20&&Rules.judge(0,120000,x.p,x.d).startsWith("TOLAK");
 assert !x.update("Jarak jemput: 1 km",1);
 assert x.active(25099,20)&&!x.active(25100,20)&&!x.active(500,21);
 assert Cards.parse(body).size()==1;
 assert !Cards.parse(body+"\n(~1 km) "+body).get(0).contains("1 km");
 assert x.update("Jarak jemput 3 km",3)&&x.p<0;
 String first="(~22.7 km) Pesanan Segera\nBarang Prioritas\nGunung Sindur\nCilandak\nSedan\nRp67.350";
 String second="(~7,7 km) Pesanan Segera\nBarang Prioritas\nJagakarsa\nLimo\nMobil MPV\nRp61.600 + 1.957";
 java.util.List<String> rows=Cards.parse(first+"\n"+second);
 assert rows.size()==2;
 assert Match.route(rows.get(0)).equals("gunung sindur → cilandak");
 assert Rules.fare(rows.get(1))==61600&&rows.get(1).contains("7,7 km");
 Distance r=new Distance(1,0);
 assert r.update(rows.get(0),2)&&r.text().contains("22.7 km")&&r.d<0;
 String info="Ambil Sekarang\n~22.7 km dari lokasimu sekarang\nBarang\nPrioritas\n24.3 km\nGunung Sindur\nCilandak\nSedan\nRp67.350";
 assert r.update(info,3)&&r.p==22.7&&r.d==24.3;
 assert r.text().contains("47,00 km");
 assert Rules.judge(0,67350,r.p,r.d).startsWith("TOLAK");
 Distance ambiguous=new Distance(2,0);ambiguous.update(info+"\n5 km",3);assert ambiguous.d<0;
 Distance q=new Distance(0,0);
 q.update("Ambil Sekarang Barang 24.3 km Sedan ~22.7 km dari lokasimu",3);
 assert q.p==22.7&&q.d==24.3;
 Distance z=new Distance(0,0);z.update("Ambil Sekarang Barang 24.3 km",3);assert z.p<0&&z.d<0;
 System.out.println("23 lulus");
 }
}
