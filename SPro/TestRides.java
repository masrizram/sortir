package id.masrizram.sortir;
import java.util.*;
class TestRides {
 public static void main(String[] args){
 assert Rides.list("Sukmajaya (Rp25.021)\nCar\n49\nSemua\n49").isEmpty();
 String raw="Semua\nRp19.800\nBalai Sidang\nStasiun Palmerah\nRp37.400\nKarawaci\nBubur Ayam\nRp28.200\nWarteg\nApartemen\nRp39.600\nBlok M\nKos 38\nRp27.000\nPlaza\nHotel\nRp18.900\nSquare\nRPTRA\nRp21.900\nIndomaret\nReddoorz";
 List<Rides.Item> rows=Rides.list(raw);assert rows.size()==7;
 String detail="Maxim Indonesia Jakarta\nCar\nRp19.800\ntunai\nBalai Sidang\nStasiun Palmerah\n3.5 km.\nJarak perjalanan\nRp3.000\nMinta Order";
 Rides.Item x=Rides.detail(detail,rows);assert x.fare==19800&&x.drop==3.5&&x.pickup<0&&x.route.equals(rows.get(0).route);
 assert Rules.judge(3,x.fare,x.pickup,x.drop).startsWith("CEK");
 assert Rides.list(detail).isEmpty();
 for(int a=1;a<=2;a++){
 String s=a==1?"gocar\nrp45.000\nterima perjalanan\njarak penjemputan: 800 m\njarak tujuan 10 km":"grabcar\nrp45.000\naccept ride\npickup distance 0,8 km\ntrip distance 10 km";
 assert Rides.offer(s);assert Rides.pickup(s)==0.8&&Rides.drop(s)==10;
 assert Rules.judge(a,Rules.fare(s),Rides.pickup(s),Rides.drop(s)).startsWith("AMBIL");
 assert Rules.judge(a,45000,2.1,10).startsWith("TOLAK");assert Rules.judge(a,45000,1,-1).startsWith("CEK");
 }
 assert !Rides.offer("Promo Rp50.000");System.out.println("Maxim, Gojek dan Grab lulus");
 }
}
