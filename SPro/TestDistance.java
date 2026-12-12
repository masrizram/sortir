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
 System.out.println("13 lulus");
 }
}
