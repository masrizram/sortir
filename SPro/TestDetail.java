package id.masrizram.sortir;
class TestDetail{public static void main(String[]args){String c=Match.route("[Barang] Cinere > Gambir\nRp72.000");
 assert Rules.judge(0,72000,-1,-1).startsWith("TOLAK");
 assert Match.canInspect(0,c,72000);
 assert Match.fits(c,72000,"Barang Cinere Gambir Rp72.000");
 assert !Match.canInspect(0,"",72000);
 String r=Match.route("[Barang] Depok > Bogor\nSegera Rp120.000");assert r.equals("depok → bogor"):r;assert Match.fits(r,120000,"Depok Bogor Rp120.000");assert !Match.fits(r,120000,"Bogor Depok Rp120.000");assert !Match.fits(r,120000,"Depok Bogor Rp150.000");assert !Match.fits(r,120000,"Depok Bogor Rp120.000 Ambil");assert !Match.fits(r,120000,"Depok Bogor Rp120.000 Geser");assert Match.route("Aaa > Bbb\nCcc > Ddd").isEmpty();System.out.println("11 lulus");}}