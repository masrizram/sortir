package id.masrizram.sortir;
final class Profile {
 static final String DEFAULT="Veloz 2015|1509|100000|5|16000|2|50000";
 final String car; final int cost,goods,rides,exception; final double pickup,ridePickup;
 final String[] fields;
 static int money(String s,int min){
  if(!s.matches("[0-9]{1,7}|[0-9]{1,3}(\\.[0-9]{3}){1,2}"))throw new IllegalArgumentException();
  int n=Integer.parseInt(s.replace(".",""));if(n<min||n>9999999)throw new IllegalArgumentException();return n;
 }
 static double km(String s){if(!s.matches("[0-9]{1,3}([.,][0-9]{1,2})?"))throw new IllegalArgumentException();double x=Double.parseDouble(s.replace(',','.'));if(x<=0||x>500)throw new IllegalArgumentException();return x;}
 Profile(String text){fields=text.split("\\|",-1);if(fields.length!=7)throw new IllegalArgumentException();
 car=fields[0].trim();if(car.isEmpty()||car.length()>48||car.contains("\n"))throw new IllegalArgumentException();
 cost=money(fields[1],1);goods=money(fields[2],1);pickup=km(fields[3]);rides=money(fields[4],1);ridePickup=km(fields[5]);exception=money(fields[6],0);
 if(exception!=0&&exception<rides)throw new IllegalArgumentException();}
 String summary(){return car+" • "+Rules.rp(cost)+"/km\n\nLalamove: "+Rules.rp(goods)+" • maks. "+Rules.km(pickup)+" km • Rp2.700/km\n\nGrab, Gojek, Maxim: "+Rules.rp(rides)+" • maks. "+Rules.km(ridePickup)+" km • Rp3.000/km"+(exception==0?"":"\nPengecualian jemput mulai "+Rules.rp(exception))+"\n\nEstimasi komisi 8%, belum termasuk tol, parkir dan waktu tunggu.";}
}
